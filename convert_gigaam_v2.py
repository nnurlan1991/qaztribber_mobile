"""Convert GigaAM-Multilingual-v2 (RNN-T) to Android-ready ONNX artifacts.

Produces in --out_dir (final names match ModelStorage.kt):
  v2_encoder.onnx    — INT8 энкодер: audio_signal[1,64,T] + length[1] + language_vector[1,32]
                       -> encoded_len[1], head_outputs[2,1,T',320] (проекции joint обеих голов)
  v2_decoder.onnx    — предикшн-LSTM e2e-головы: x[1,1]i64 + hi/ci[L,1,P] -> dec[1,1,P], ho, co
  v2_joint.onnx      — joint-хвост e2e-головы: enc[1,1,320] + dec[1,1,P] -> joint[1,1,1,V+1]
  mel_filters.json   — mel filterbank [161, 64] (n_fft=320, hop=160, center=false — как в v1)
  lang_vectors.json  — one-hot векторы языкового кондиционирования (auto, ru, en, kk, ...)
  tokens_e2e.json    — id -> SentencePiece piece (e2e-голова, 4026 кусочков)

Жадный RNN-T-декод живёт в Kotlin (GigaAMEngine.greedyDecode): blank -> следующий
кадр, иначе эмит токена + новый предикшн, максимум 10 токенов на кадр.

Примечание: встроенный в модель `to_onnx()` экспорт единого greedy-decode графа
(advance) ломается в torch 2.8 (trace-inside-script -> ArgMax с 13 входами),
поэтому экспортируем компоненты через _export_heads + JointTail-обёртку.

Запуск: python3 convert_gigaam_v2.py [--out_dir exported_models_v2]
"""

import argparse
import json
import os
import shutil
import subprocess
import time

import numpy as np
import onnx
import torch
from onnxruntime.quantization import QuantType, quantize_dynamic
from transformers import AutoModel

from modeling_gigaam_export import export_head_components

ANDROID_SAFE_QUANTIZED_OPS = ["MatMul", "Gemm"]
MODEL_ID = "ai-sage/GigaAM-Multilingual-v2"
TMP = "/tmp/gigaam_v2_convert"


def quantize_android_safe(src, dst):
    quantize_dynamic(
        model_input=src,
        model_output=dst,
        weight_type=QuantType.QInt8,
        op_types_to_quantize=ANDROID_SAFE_QUANTIZED_OPS,
    )


def export_sidecars(asr, out_dir):
    cfg = asr.cfg
    fb = asr.preprocessor.featurizer[0].mel_scale.fb.cpu().numpy().tolist()
    with open(os.path.join(out_dir, "mel_filters.json"), "w", encoding="utf-8") as f:
        json.dump(fb, f)
    pre = cfg.preprocessor
    featurizer = asr.preprocessor.featurizer[0]
    mel_info = dict(
        n_mels=int(pre.features),
        n_fft=int(getattr(featurizer, "n_fft", pre.get("n_fft", pre.sample_rate // 40))),
        hop_length=int(getattr(featurizer, "hop_length", pre.get("hop_length", pre.sample_rate // 100))),
        win_length=int(getattr(featurizer, "win_length", pre.get("win_length", pre.sample_rate // 40))),
        center=bool(getattr(featurizer, "center", pre.get("center", False))),
        sample_rate=int(pre.sample_rate),
    )

    emb = asr.language_embedding
    languages = ["auto", *emb.languages]
    lang_vectors = {code: emb.encode_tags(code, 1)[0].cpu().numpy().tolist() for code in languages}
    with open(os.path.join(out_dir, "lang_vectors.json"), "w", encoding="utf-8") as f:
        json.dump(lang_vectors, f, ensure_ascii=False)

    tok = asr.decodings["e2e"].tokenizer
    pieces = [tok.id_to_str(i) for i in range(len(tok))]
    with open(os.path.join(out_dir, "tokens_e2e.json"), "w", encoding="utf-8") as f:
        json.dump(pieces, f, ensure_ascii=False)
    return mel_info, languages, len(pieces)


def detokenize_simple(pieces, ids):
    out = []
    for i in ids:
        if 0 <= i < len(pieces):
            piece = pieces[i]
            if piece.startswith("<") and piece.endswith(">"):
                continue
            out.append(piece)
    return "".join(out).replace("\u2581", " ").strip()


def make_speech_wav(path, text):
    subprocess.run(["say", "-o", path, "--data-format=LEF32@16000", text], check=True)
    import soundfile as sf

    data, _ = sf.read(path, dtype="float32")
    if data.ndim > 1:
        data = data.mean(axis=1)
    return torch.from_numpy(data)[None, :]


def parity_test(asr, out_dir, lang="ru"):
    """Сквозной паритет: python-модель vs ONNX-графы (encoder int8 + компоненты)."""
    import onnxruntime as ort

    pieces = json.load(open(os.path.join(out_dir, "tokens_e2e.json"), encoding="utf-8"))
    blank = len(pieces)
    max_symbols = 10

    wav = make_speech_wav("/tmp/parity_speech.wav", "Привет, это проверка распознавания речи моделью GigaAM.")
    lengths = torch.tensor([wav.shape[-1]])
    with torch.no_grad():
        features, feat_lengths = asr.preprocessor(wav, lengths)
        lang_vec = asr.language_embedding.encode_tags(lang, 1)
        emb = asr.language_embedding.forward_for_export(lang_vec)
        encoded, enc_len = asr.encoder(features, feat_lengths, lang_embedding=emb)
        if asr.language_fusion is not None:
            encoded = asr.language_fusion(encoded, emb)
        ref = asr._decode(encoded, enc_len, lengths, word_timestamps=True)
    ref_text = ref["e2e"][0][0]

    sess = ort.InferenceSession(os.path.join(out_dir, "v2_encoder.onnx"), providers=["CPUExecutionProvider"])
    dec_sess = ort.InferenceSession(os.path.join(out_dir, "v2_decoder.onnx"), providers=["CPUExecutionProvider"])
    joint_sess = ort.InferenceSession(os.path.join(out_dir, "v2_joint.onnx"), providers=["CPUExecutionProvider"])

    enc_out = sess.run(
        None,
        {
            "audio_signal": features.numpy().astype(np.float32),
            "length": feat_lengths.numpy().astype(np.int64),
            "language_vector": np.array([lang_vec[0].numpy()], dtype=np.float32),
        },
    )
    encoded_len, head_outputs = int(enc_out[0][0]), enc_out[1][0]  # e2e-голова

    pred_hidden = dec_sess.get_inputs()[1].shape[2]
    layers = dec_sess.get_inputs()[1].shape[0]
    hi = np.zeros((layers, 1, pred_hidden), dtype=np.float32)
    ci = np.zeros((layers, 1, pred_hidden), dtype=np.float32)
    prev = np.array([[blank]], dtype=np.int64)
    g, hi, ci = dec_sess.run(None, {"x": prev, "hi": hi, "ci": ci})
    tokens = []
    t = 0
    repeats = 0
    while t < encoded_len:
        frame = head_outputs[:, t].reshape(1, 1, -1).astype(np.float32)
        (logits,) = joint_sess.run(None, {"enc": frame, "dec": g})
        token = int(np.argmax(logits[0, 0, 0]))
        if token == blank:
            t += 1
            repeats = 0
            continue
        tokens.append(token)
        repeats += 1
        prev = np.array([[token]], dtype=np.int64)
        g, hi, ci = dec_sess.run(None, {"x": prev, "hi": hi, "ci": ci})
        if repeats >= max_symbols:
            t += 1
            repeats = 0

    text_onnx = detokenize_simple(pieces, tokens)
    ok = text_onnx == ref_text
    print(f"parity: onnx={text_onnx!r}")
    print(f"parity: ref ={ref_text!r}")
    print(f"PARITY={'OK' if ok else 'MISMATCH'}")
    return ok


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--out_dir", default="exported_models_v2")
    args = parser.parse_args()
    os.makedirs(args.out_dir, exist_ok=True)
    t0 = time.time()

    print(f"Loading {MODEL_ID} (revision rnnt)...")
    model = AutoModel.from_pretrained(MODEL_ID, revision="rnnt", trust_remote_code=True).eval()
    asr = model.model

    mel_info, languages, vocab_size = export_sidecars(asr, args.out_dir)
    print(f"Mel: {mel_info}")
    print(f"Languages ({len(languages)}): {languages}")
    print(f"Vocab e2e: {vocab_size}")

    # 1. Энкодер: официальный full-context экспорт (DualASRExport, проекции joint внутри)
    print("Exporting encoder (full-context, DualASRExport)...")
    tmp = os.path.join(TMP, "enc")
    shutil.rmtree(TMP, ignore_errors=True)
    os.makedirs(tmp, exist_ok=True)
    model.to_onnx(tmp)  # пишет {model_name}_encoder.onnx (+advance, не используем)
    src_enc = next(p for p in os.listdir(tmp) if p.endswith("_encoder.onnx"))
    enc_fp32 = os.path.join(tmp, src_enc)

    # 2. Компоненты RNN-T e2e-головы (decoder LSTM + joint-хвост)
    print("Exporting decoder/joint components...")
    export_head_components(asr, os.path.join(TMP, "comp"), "v2")

    # 3. INT8 для энкодера (MatMul/Gemm, Android-safe); компоненты остаются f32
    print("Quantizing encoder to INT8...")
    enc_int8 = os.path.join(args.out_dir, "v2_encoder.onnx")
    quantize_android_safe(enc_fp32, enc_int8)

    shutil.copy(os.path.join(TMP, "comp", "v2_e2e_decoder.onnx"), os.path.join(args.out_dir, "v2_decoder.onnx"))
    shutil.copy(os.path.join(TMP, "comp", "v2_e2e_joint.onnx"), os.path.join(args.out_dir, "v2_joint.onnx"))

    sizes = {p: os.path.getsize(os.path.join(args.out_dir, p)) / 1e6
             for p in ("v2_encoder.onnx", "v2_decoder.onnx", "v2_joint.onnx")}
    print("Sizes (MB): " + ", ".join(f"{k}={v:.1f}" for k, v in sizes.items()))

    print("Running parity test (macOS say speech)...")
    if not parity_test(asr, args.out_dir):
        raise SystemExit("Parity FAILED — do not ship these artifacts")

    with open(os.path.join(args.out_dir, "conversion_meta.json"), "w", encoding="utf-8") as f:
        json.dump(dict(mel=mel_info, languages=languages, vocab_e2e=vocab_size,
                       sizes_mb={k: round(v) for k, v in sizes.items()},
                       elapsed_s=round(time.time() - t0)), f, ensure_ascii=False, indent=2)
    print(f"Done in {(time.time() - t0) / 60:.1f} min")
    print("Upload to VPS: v2_encoder.onnx v2_decoder.onnx v2_joint.onnx -> https://qaztribber.aidi-lab.kz/models/")


if __name__ == "__main__":
    main()
