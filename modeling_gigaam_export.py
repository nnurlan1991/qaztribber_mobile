"""Thin wrapper: reuse the HF custom-code export helpers for component graphs."""

import importlib

import torch
from torch import nn


class JointTail(nn.Module):
    """Joint network without the enc projection: enc is pre-projected by the
    DualASRExport encoder graph (head_outputs already passed joint.enc)."""

    def __init__(self, joint):
        super().__init__()
        self.joint = joint

    def forward(self, enc, dec):
        # enc [b, T, J] (pre-projected), dec [b, 1, P]
        pred = self.joint.pred(dec)
        return self.joint.joint_net(enc.unsqueeze(2) + pred.unsqueeze(1)).log_softmax(-1)


def export_head_components(asr, out_dir, prefix):
    """Export per-head RNNT decoder (prediction LSTM) + joint-tail graphs."""
    mod = importlib.import_module(type(asr).__module__)
    mod._export_heads(asr, out_dir, prefix)  # decoder graphs (+full joints, unused)

    head = asr.heads["e2e"]
    joint_tail = JointTail(head.joint).eval()
    joint_size = head.joint.enc.out_features
    pred_hidden = head.joint.pred.in_features
    mod.onnx_converter(
        f"{prefix}_e2e_joint",
        joint_tail,
        out_dir,
        inputs=(torch.zeros(1, 1, joint_size), torch.zeros(1, 1, pred_hidden)),
        input_names=["enc", "dec"],
        output_names=["joint"],
        dynamic_axes={"enc": {0: "batch"}, "dec": {0: "batch"}},
    )
