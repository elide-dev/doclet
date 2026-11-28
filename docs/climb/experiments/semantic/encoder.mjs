// Portable inference over a per-site vocabulary. No imports, network access or native runtime.
export function decodeIndex(bytes) {
  const view = new DataView(bytes.buffer, bytes.byteOffset, bytes.byteLength);
  if (new TextDecoder().decode(bytes.subarray(0, 4)) !== "EDV1") throw Error("Unsupported semantic index");
  const size = view.getUint32(4, true);
  const header = JSON.parse(new TextDecoder().decode(bytes.subarray(8, 8 + size)));
  const { dims, tokens, rows } = header;
  const count = tokens.length;
  const scaleStart = 8 + size, wordStart = scaleStart + count * 4, docStart = wordStart + count * dims;
  if (docStart + rows * dims !== bytes.byteLength) throw Error("Incomplete semantic index");
  const scales = Float32Array.from(tokens, (_, i) => view.getFloat32(scaleStart + i * 4, true));
  const signed = new Int8Array(bytes.buffer, bytes.byteOffset, bytes.byteLength);
  const docs = signed.subarray(docStart);
  const norms = new Float32Array(rows);
  for (let i = 0; i < rows; i++) {
    let squared = 0;
    for (let d = 0; d < dims; d++) squared += docs[i * dims + d] ** 2;
    norms[i] = Math.sqrt(squared);
  }
  return { dims, scales, docs, norms, tableSha256: header.tableSha256,
    words: signed.subarray(wordStart, docStart), ids: new Map(tokens.map((w, i) => [w, i])) };
}

export function embedQuery(index, query) {
  const { dims, ids, scales, words } = index;
  const components = new Float64Array(dims);
  const normalized = query.replace(/([A-Z])([A-Z][a-z])/g, "$1 $2").replace(/([a-z0-9])([A-Z])/g, "$1 $2")
    .normalize("NFKC").toLowerCase();
  for (const word of normalized.match(/[\p{L}\p{N}]+/gu) ?? []) {
    const id = ids.get(word);
    if (id === undefined) continue;
    for (let d = 0; d < dims; d++) components[d] += scales[id] * words[id * dims + d];
  }
  const length = Math.hypot(...components);
  if (!length) return null;
  return components.map(value => value / length);
}

export function vectorRanks(index, query, limit = 40) {
  const vector = embedQuery(index, query);
  if (!vector) return [];
  const { dims, docs, norms } = index;
  const hits = [];
  for (let i = 0; i < norms.length; i++) {
    if (!norms[i]) continue;
    let dot = 0;
    for (let d = 0; d < dims; d++) dot += vector[d] * docs[i * dims + d];
    hits.push([i, dot / norms[i]]);
  }
  return hits.sort((a,b) => b[1] - a[1] || a[0] - b[0]).slice(0,limit).map(([i]) => i);
}

// Equal-weight reciprocal rank fusion, fixed before evaluation.
export function combine(lexical, dense, limit = 40) {
  const scores = new Map();
  for (const list of [lexical, dense]) {
    list.forEach((id, i) => scores.set(id, (scores.get(id) ?? 0) + 1 / (60 + i + 1)));
  }
  return [...scores].sort((a,b) => b[1] - a[1] || a[0] - b[0]).slice(0,limit).map(([i]) => i);
}
