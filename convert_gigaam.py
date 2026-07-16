import os
import json
import argparse
import torch
import torch.nn as nn
from transformers import AutoModel
import onnx
from onnxruntime.quantization import quantize_dynamic, QuantType

# The stock Android CPU build of ONNX Runtime does not implement ConvInteger.
# Quantizing only the dense projection layers preserves most of the size benefit
# while keeping the Conformer convolution blocks executable on mobile devices.
ANDROID_SAFE_QUANTIZED_OPS = ["MatMul", "Gemm"]

# Define the wrapper class for end-to-end inference (raw waveform -> logits)
class EndToEndGigaAM(nn.Module):
    def __init__(self, model):
        super().__init__()
        # model is an instance of GigaAMModel, model.model is GigaAMASR
        self.preprocessor = model.model.preprocessor
        self.encoder = model.model.encoder
        self.head = model.model.head

    def forward(self, audio_signal: torch.Tensor, length: torch.Tensor):
        # audio_signal: [batch_size, num_samples]
        # length: [batch_size]
        features, feature_lengths = self.preprocessor(audio_signal, length)
        encoded, encoded_len = self.encoder(features, feature_lengths)
        log_probs = self.head(encoded)
        return log_probs, encoded_len

def export_e2e_onnx(model, out_path):
    print("Attempting to export End-to-End model (waveform -> logits) to ONNX...")
    e2e_model = EndToEndGigaAM(model)
    e2e_model.eval()
    
    # Create dummy inputs: 1 second of 16kHz audio
    dummy_audio = torch.randn(1, 16000)
    dummy_length = torch.tensor([16000], dtype=torch.long)
    
    # We must disable flash_attn and sdpa in conformer layers for ONNX export
    saved_attn_modes = []
    for layer in e2e_model.encoder.layers:
        attn = layer.self_attn
        saved_attn_modes.append((attn.flash_attn, attn.torch_sdpa_attn))
        attn.flash_attn = False
        attn.torch_sdpa_attn = False
        
    try:
        torch.onnx.export(
            e2e_model,
            (dummy_audio, dummy_length),
            out_path,
            input_names=["audio_signal", "length"],
            output_names=["log_probs", "encoded_lengths"],
            dynamic_axes={
                "audio_signal": {0: "batch_size", 1: "num_samples"},
                "length": {0: "batch_size"},
                "log_probs": {0: "batch_size", 1: "seq_len"},
                "encoded_lengths": {0: "batch_size"},
            },
            opset_version=17,
            do_constant_folding=True
        )
        print(f"Successfully exported End-to-End ONNX model to {out_path}")
        return True
    except Exception as e:
        print(f"Failed to export End-to-End ONNX model: {e}")
        return False
    finally:
        # Restore attention modes
        for layer, (fa, sdpa) in zip(e2e_model.encoder.layers, saved_attn_modes):
            layer.self_attn.flash_attn = fa
            layer.self_attn.torch_sdpa_attn = sdpa

def validate_android_model(model_path):
    """Fail conversion early if it produced an operator absent from ORT Android."""
    model = onnx.load(model_path, load_external_data=False)
    onnx.checker.check_model(model)
    unsupported = [node.name or node.op_type for node in model.graph.node if node.op_type == "ConvInteger"]
    if unsupported:
        raise RuntimeError(f"Android-incompatible ConvInteger nodes found: {unsupported[:3]}")


def main():
    parser = argparse.ArgumentParser(description="Convert GigaAM-Multilingual to ONNX and quantize to INT8")
    parser.add_argument("--model", type=str, choices=["200m", "600m"], default="200m",
                        help="Model version: 200m (ctc) or 600m (large_ctc)")
    parser.add_argument("--out_dir", type=str, default="exported_models",
                        help="Directory to save the exported models")
    args = parser.parse_args()

    os.makedirs(args.out_dir, exist_ok=True)
    
    revision = "ctc" if args.model == "200m" else "large_ctc"
    model_name = f"gigaam_{args.model}"
    
    print(f"Loading GigaAM-Multilingual model ({args.model}, revision: {revision})...")
    model = AutoModel.from_pretrained(
        "ai-sage/GigaAM-Multilingual",
        revision=revision,
        trust_remote_code=True
    )
    model.eval()
    print("Model loaded successfully.")

    # 1. Extract vocabulary
    print("Extracting vocabulary mapping...")
    vocab = list(model.model.decoding.tokenizer.vocab)
    vocab_path = os.path.join(args.out_dir, f"vocab.json")
    with open(vocab_path, "w", encoding="utf-8") as f:
        json.dump(vocab, f, ensure_ascii=False, indent=2)
    print(f"Vocabulary saved to {vocab_path} (size: {len(vocab)})")

    # 2. Export to ONNX
    onnx_path = os.path.join(args.out_dir, f"{model_name}.onnx")
    onnx_quant_path = os.path.join(args.out_dir, f"{model_name}_int8.onnx")
    
    # Export Mel filterbank weights from preprocessor
    print("Exporting Mel filterbank weights from preprocessor...")
    try:
        fb_tensor = model.model.preprocessor.featurizer[0].mel_scale.fb
        # fb_tensor shape is [n_freqs, n_mels] -> [161, 64]
        fb_list = fb_tensor.cpu().numpy().tolist()
        mel_path = os.path.join(args.out_dir, "mel_filters.json")
        with open(mel_path, "w", encoding="utf-8") as f:
            json.dump(fb_list, f)
        print(f"Mel filters saved to {mel_path} (shape: {len(fb_list)}x{len(fb_list[0])})")
    except Exception as e:
        print(f"Failed to export Mel filterbank: {e}")

    # Fallback to standard feature-to-logits ONNX export directly
    print("Exporting standard feature-to-logits ONNX model...")
    model.to_onnx(dir_path=args.out_dir)
    
    import shutil
    import time
    time.sleep(3)  # Let Windows release file locks
    
    exported_name = model.model.cfg.model_name
    src_path = os.path.join(args.out_dir, f"{exported_name}.onnx")
    
    if os.path.exists(src_path):
        try:
            shutil.copy(src_path, onnx_path)
            try:
                os.remove(src_path)
            except Exception:
                pass
            print(f"Successfully copied standard ONNX model to {onnx_path}")
        except Exception as e:
            print(f"Could not copy file: {e}. Using original export path directly.")
            onnx_path = src_path
    else:
        print("Could not find standard exported ONNX file!")
        return

    # 3. INT8 Quantization
    print(f"Performing Android-safe dynamic INT8 quantization on {onnx_path}...")
    quantize_dynamic(
        model_input=onnx_path,
        model_output=onnx_quant_path,
        weight_type=QuantType.QInt8,
        op_types_to_quantize=ANDROID_SAFE_QUANTIZED_OPS,
    )
    validate_android_model(onnx_quant_path)
    print(f"Successfully quantized model saved to {onnx_quant_path}")
    print(f"Original size: {os.path.getsize(onnx_path) / (1024*1024):.2f} MB")
    print(f"Quantized size: {os.path.getsize(onnx_quant_path) / (1024*1024):.2f} MB")

if __name__ == "__main__":
    main()
