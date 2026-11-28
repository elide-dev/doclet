"""Prepare the generator's static vocabulary from the pinned run 052 teacher."""
import base64
import gzip
import json
from pathlib import Path
import sys

import numpy as np
from safetensors.numpy import load_file
from tokenizers import Tokenizer

from hashlib import sha256

from build import MODEL_SHA, TOKENIZER_SHA, unit

model, output = map(Path, sys.argv[1:])
model_file = model / "model.safetensors"
tokenizer_file = model / "tokenizer.json"
assert sha256(model_file.read_bytes()).hexdigest() == MODEL_SHA
assert sha256(tokenizer_file.read_bytes()).hexdigest() == TOKENIZER_SHA
matrix = load_file(model_file)["embeddings"]
vocab = Tokenizer.from_file(str(tokenizer_file)).get_vocab()
tokens = sorted(w for w in vocab if w.isalnum() or (w.startswith("##") and w[2:].isalnum()))
values = matrix[[vocab[w] for w in tokens]]
_, axes = np.linalg.eigh(values.T @ values)
projected = values @ axes[:, -32:]
scales = np.maximum(np.abs(projected).max(axis=1), 1e-12) / 127
quantized = np.rint(projected / scales[:, None]).astype("i1")
# Compute neighbors once for the generator. Each site keeps only its words and their neighbors.
candidates = np.array([i for i, w in enumerate(tokens) if w.isascii() and w.isalpha()])
directions = unit(values)
neighbors = []
for pos in range(0, len(tokens), 96):
    sims = directions[pos:pos+96] @ directions[candidates].T
    for row_id, row in enumerate(sims, pos):
        best = np.argpartition(-row, 3)[:3]
        neighbors.append([int(candidates[i]) for i in sorted(best, key=lambda i: -row[i])
                          if row[i] >= .65 and candidates[i] != row_id][:2])
table = [[w, round(float(scale), 8), base64.b64encode(v.tobytes()).decode(), near]
         for w, scale, v, near in zip(tokens, scales, quantized, neighbors)]
output.write_bytes(gzip.compress(json.dumps(table, separators=(",", ":"), ensure_ascii=False).encode(), mtime=0))
