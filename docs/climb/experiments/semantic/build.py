"""Build a site-specific query encoder and declaration vectors from a pinned static teacher."""
import argparse
from hashlib import sha256
import json
from pathlib import Path
import re
import struct
import unicodedata

import numpy as np
from safetensors.numpy import load_file
from tokenizers import Tokenizer

MODEL_SHA = "f95ffde02ad06f63ae38eb9d400038cd5ccaf8411ec3cb650c6025113f96cbb8"
TOKENIZER_SHA = "e67e803f624fb4d67dea1c730d06e1067e1b14d830e2c2202569e3ef0f70bb50"


def words(text):
    text = re.sub(r"([A-Z])([A-Z][a-z])", r"\1 \2", text)
    text = re.sub(r"([a-z0-9])([A-Z])", r"\1 \2", text)
    text = unicodedata.normalize("NFKC", text).lower()
    return re.findall(r"[^\W_]+", text)


def unit(matrix):
    return matrix / np.maximum(np.linalg.norm(matrix, axis=1, keepdims=True), 1e-12)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("model", type=Path)
    parser.add_argument("corpus", type=Path)
    parser.add_argument("site", type=Path)
    parser.add_argument("output", type=Path)
    parser.add_argument("--dims", type=int, choices=(16, 32, 64), required=True)
    args = parser.parse_args()
    model = args.model / "model.safetensors"
    tokenizer_path = args.model / "tokenizer.json"
    for path, digest in [(model, MODEL_SHA), (tokenizer_path, TOKENIZER_SHA)]:
        if sha256(path.read_bytes()).hexdigest() != digest:
            raise ValueError(f"Unexpected teacher file: {path.name}")
    teacher = load_file(model)["embeddings"]
    tokenizer = Tokenizer.from_file(str(tokenizer_path))
    docs = [words(doc) for doc in json.loads(args.corpus.read_bytes())]
    vocab = sorted({word for doc in docs for word in doc})
    # Use the mean of each word's teacher pieces, preserving the teacher's token weights.
    values = np.zeros((len(vocab), teacher.shape[1]), dtype=np.float32)
    unknown_id = tokenizer.token_to_id("[UNK]")
    for i, enc in enumerate(tokenizer.encode_batch(vocab, add_special_tokens=False)):
        known = [j for j in enc.ids if j != unknown_id]
        if known:
            values[i] = teacher[known].mean(axis=0)
    ids = {word: i for i, word in enumerate(vocab)}
    doc_ids = [[ids[w] for w in doc] for doc in docs]
    def pool(table):
        return np.stack([table[idx].mean(axis=0) if idx else np.zeros(table.shape[1], dtype=np.float32) for idx in doc_ids])
    # Fit only on the site's texts. Questions and expected targets never enter this process.
    training = unit(pool(values))
    _, axes = np.linalg.eigh(training.T @ training)
    projection = axes[:, -args.dims:][:, ::-1]
    # Admit up to two related whole words per source word, using teacher cosine similarity.
    # This provides vocabulary for new queries without shipping the teacher's full lexicon.
    extra = sorted(w for w in tokenizer.get_vocab() if w.isascii() and w.isalpha() and w not in ids)
    extra_values = teacher[[tokenizer.token_to_id(w) for w in extra]]
    candidates = unit(extra_values)
    chosen = set()
    for start in range(0, len(vocab), 64):
        similarity = unit(values[start:start + 64]) @ candidates.T
        for row in similarity:
            best = np.argpartition(-row, 2)[:2]
            chosen.update(i for i in best if row[i] >= 0.65)
    extra_ids = sorted(chosen)
    tokens = vocab + [extra[i] for i in extra_ids]
    projected = np.vstack([values, extra_values[extra_ids]]) @ projection
    scales = np.maximum(abs(projected).max(axis=1), 1e-12) / 127
    codebook = np.rint(projected / scales[:, None]).astype("i1")
    vectors = np.rint(unit(pool(codebook * scales[:, None])) * 127).astype("i1")
    # Bind row IDs to the exact declaration table. Little-endian scale factors.
    manifest = {"dims":args.dims, "rows":len(docs), "sourceWords":len(vocab),
                "tableSha256":sha256((args.site / "assets/search-index.js").read_bytes()).hexdigest(),
                "tokens":tokens}
    header = json.dumps(manifest, separators=(",",":"), ensure_ascii=False).encode()
    out = b"EDV1" + struct.pack("<I", len(header)) + header + scales.astype("<f4").tobytes() + codebook.tobytes() + vectors.tobytes()
    args.output.write_bytes(out)


if __name__ == "__main__":
    main()
