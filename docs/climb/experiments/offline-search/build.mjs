// Build-only module. The published site contains data and Markdown.
import { readFileSync } from "node:fs";
import { gunzipSync } from "node:zlib";
import { posix } from "node:path";

const dimensions = 32;
const stop = new Set("a an and are as at be by can do does for from how i if in into is it of on or that the this to what when which with".split(" "));
const words = text => text.replace(/([A-Z])([A-Z][a-z])/g, "$1 $2").replace(/([a-z0-9])([A-Z])/g, "$1 $2")
  .normalize("NFKC").toLowerCase().match(/[\p{L}\p{N}]+/gu) ?? [];
const bytes = values => Buffer.from(Int8Array.from(values)).toString("base64");
const empty = () => new Float64Array(dimensions);

export function corpus(fields, files) {
  const prefix = "window.apidocsSearch=";
  const asset = files["assets/search-index.js"];
  if (!asset.startsWith(prefix) || !asset.endsWith(";\n")) throw Error("Unknown renderer search table");
  const entries = JSON.parse(asset.slice(prefix.length, -2));
  const seen = new Set(entries.map(e => e[2]));
  // The browser table can omit file-level Kotlin declarations.
  for (const line of (files["contracts.ndjson"] ?? "").trim().split("\n").filter(Boolean)) {
    const c = JSON.parse(line);
    if (!seen.has(c.href)) entries.push([c.symbol ?? c.name, c.kind, c.href, "", c.summary ?? ""]);
  }
  return entries.map(([label,,href,owner,summary]) => {
    const [page] = href.split("#");
    const target = files[page.replace(/\.html$/, ".md")] ? href.replace(/\.html(?=#|$)/, ".md") : href;
    const clauses = [summary, ...(fields.get(href) ?? [])].filter(Boolean)
      .flatMap(field => field.split(/(?<=[.!?])\s+(?=[\p{Lu}\d])/u));
    return {target, name: [owner, label].join(" "), clauses, document: [owner, label, label, ...clauses].join(" ")};
  });
}

function loadTeacher() {
  const rows = JSON.parse(gunzipSync(readFileSync(new URL("vocabulary.json.gz", import.meta.url))));
  return new Map(rows.map(([word, scale, encoded, neighbors]) => [word, {
    vector: Float64Array.from(new Int8Array(Buffer.from(encoded, "base64")), v => v * scale),
    neighbors: neighbors.map(i => rows[i][0]),
  }]));
}

function encodeWord(word, teacher) {
  if (teacher.has(word)) return teacher.get(word).vector;
  // Greedy WordPiece. Unknown identifiers still participate in full-text search.
  if (word.length > 100) return empty();
  const result = empty();
  let offset = 0, count = 0;
  while (offset < word.length) {
    let end = word.length;
    let piece;
    while (end > offset) {
      piece = teacher.get((offset ? "##" : "") + word.slice(offset, end));
      if (piece) break;
      end--;
    }
    if (!piece) return empty();
    for (let i = 0; i < dimensions; i++) result[i] += piece.vector[i];
    offset = end;
    count++;
  }
  return result.map(x => x / count);
}

function vectorOf(tokens, vocab) {
  const vector = empty();
  for (const word of tokens) {
    const item = vocab.get(word);
    if (item) for (let i = 0; i < dimensions; i++) vector[i] += item.vector[i];
  }
  const norm = Math.hypot(...vector) || 1;
  return bytes(vector.map(x => Math.round(127 * x / norm)));
}

export function buildIndex(records, {sentences = false} = {}) {
  const teacher = loadTeacher();
  const tokens = records.map(r => words(r.document));
  const lengths = tokens.map(row => row.filter(w => !stop.has(w)).length);
  const mean = lengths.reduce((a,b) => a+b, 0) / lengths.length || 1;
  const vocab = new Map();
  function term(word) {
    if (!vocab.has(word)) vocab.set(word, {vector: encodeWord(word, teacher), related: new Set(), postings: []});
    return vocab.get(word);
  }
  for (const [id, row] of tokens.entries()) {
    const counts = new Map();
    for (const word of row) {
      term(word);
      if (!stop.has(word)) counts.set(word, (counts.get(word) ?? 0) + 1);
    }
    for (const [word, n] of counts) term(word).postings.push([id+1, n]);
  }
  for (const word of [...vocab.keys()]) {
    for (const near of teacher.get(word)?.neighbors ?? []) {
      term(near).related.add(word);
      if (term(near).postings.length) term(word).related.add(near);
    }
  }
  const terms = [];
  for (const [word, {vector, related, postings}] of vocab) {
    const idf = Math.log1p((records.length - postings.length + .5) / (postings.length + .5));
    for (const hit of postings) {
      const [id, n] = hit;
      hit[1] = Math.round(1000 * idf * n * 2.2 / (n + 1.2 * (.25 + .75 * lengths[id-1] / mean)));
    }
    postings.sort((a,b) => b[1]-a[1] || a[0]-b[0]);
    const scale = Math.max(...vector.map(Math.abs)) / 127 || 1;
    terms.push([word, postings, [...related].sort(), +scale.toPrecision(7), bytes(vector.map(x => Math.round(x/scale)))]);
  }
  terms.sort(([a], [b]) => a < b ? -1 : a > b ? 1 : 0);
  const targets = records.map((record, id) => {
    const rows = sentences ? [record.name, ...new Set(record.clauses)].map(words) : [tokens[id]];
    return [record.target, rows.map(row => vectorOf(row, vocab)).join("")];
  });
  return {terms, targets};
}

// Precompute word searches for readers with only text tools. On larger sites shortlist
// declarations by their strongest coordinates before comparing full cosine scores.
function wordLookup(terms, targets) {
  const vectors = targets.map(([, encoded]) => {
    const v = new Int8Array(Buffer.from(encoded, "base64"));
    const norm = Math.hypot(...v);
    return norm ? Float64Array.from(v, x => x / norm) : null;
  });
  const all = vectors.flatMap((v,i) => v ? [i] : []);
  const buckets = all.length <= 256 ? [] : Array.from({length: dimensions * 2}, (_, k) => {
    const d = Math.floor(k/2), sign = k % 2 ? -1 : 1;
    return [...all].sort((a,b) => sign * (vectors[b][d] - vectors[a][d]) || a-b).slice(0,64);
  });
  const axes = Array.from({length: dimensions}, (_,i) => i);
  const rows = ["word\tfull-text target lines\tsemantic target lines"];
  const termsByTarget = targets.map(() => ({lexical: [], semantic: []}));
  for (const [word, hits, , , encoded] of terms) {
    const lex = hits.slice(0,3).map(([line]) => line);
    const q = new Int8Array(Buffer.from(encoded, "base64"));
    let dense = [];
    if (q.some(Boolean)) {
      let candidates = all;
      if (buckets.length) {
        const strongest = [...axes].sort((a,b) => Math.abs(q[b])-Math.abs(q[a])).slice(0,3);
        candidates = [...new Set([...lex.map(i => i-1), ...strongest.flatMap(d => buckets[2*d + Number(q[d]<0)])])];
      }
      dense = candidates.filter(i => vectors[i]).map(i => [i, vectors[i].reduce((sum,x,d) => sum+x*q[d],0)])
        .sort((a,b) => b[1]-a[1] || a[0]-b[0]).slice(0,3).map(([i]) => i+1);
    }
    rows.push([word, lex.join(" "), dense.join(" ")].join("\t"));
    for (const line of lex) termsByTarget[line-1].lexical.push(word);
    for (const line of dense) termsByTarget[line-1].semantic.push(word);
  }
  const markdown = ["# Offline term lookup", "",
    "Find a distinctive word. Each matching row links to a declaration in its top three full-text or embedding results.",
    "", "| Declaration | Full-text terms | Embedding terms |", "| --- | --- | --- |"];
  for (const [i, {lexical, semantic}] of termsByTarget.entries()) {
    if (!lexical.length && !semantic.length) continue;
    const href = targets[i][0];
    const [page, fragment] = href.split("#");
    const label = decodeURIComponent(fragment || posix.basename(page, posix.extname(page)))
      .replace(/[\\[\]|`<>]/g, ch => "\\" + ch);
    markdown.push("| [" + label + "](<../" + href.replace(/>/g, "%3E") + ">) | " +
      lexical.join(" ") + " | " + semantic.join(" ") + " |");
  }
  return {tsv: rows.join("\n") + "\n", markdown: markdown.join("\n") + "\n"};
}

export function addOfflineSearch(files, fields) {
  if (!files["llms.txt"]) return;
  const {terms, targets} = buildIndex(corpus(fields, files));
  const lines = rows => rows.map(row => JSON.stringify(row)).join("\n") + (rows.length ? "\n" : "");
  const lookup = wordLookup(terms, targets);
  files["search/lookup.tsv"] = lookup.tsv;
  files["search/term-lookup.md"] = lookup.markdown;
  files["search/terms.jsonl"] = lines(terms);
  files["search/targets.tsv"] = targets.map(([href, vector]) => {
    if (/[\t\r\n]/.test(href)) throw Error("Invalid control character in a search target");
    return href + "\t" + vector + "\n";
  }).join("");
  files["search/manifest.json"] = JSON.stringify({
    format: "elide-doc-search/1", base: "../", entry: "../llms.txt", guide: "offline-api.md", lookup: "lookup.tsv", markdown: "term-lookup.md", terms: "terms.jsonl",
    targets: "targets.tsv", reference: "../llms-full.txt", dimensions, encoding: "base64-int8",
    targetLineBase: 1, fullText: "BM25", semantic: "cosine",
  }) + "\n";
  files["search/offline-api.md"] = readFileSync(new URL("guide.md", import.meta.url), "utf8");
  files["search/LICENSE.txt"] = readFileSync(new URL("LICENSE.txt", import.meta.url), "utf8");
  for (const path of Object.keys(files)) {
    const href = posix.relative(posix.dirname(path), "search/offline-api.md");
    if (path.endsWith(".html")) {
      files[path] = files[path].replace("</head>", '<link rel="search" type="text/markdown" title="Offline API search" href="' + href + '"/></head>')
        .replace(/(<footer class="footer"><p>)/, '$1<a href="' + href + '">Offline API search</a>, ');
    } else if (path.endsWith(".md") && path !== "search/offline-api.md" && path !== "search/term-lookup.md") {
      files[path] = files[path].replace(/^# .+$/m, heading => heading + "\n\n[Offline API search](" + href + ")");
    }
  }
  files["llms-full.txt"] = files["llms-full.txt"].replace(/^# .+$/m, heading =>
    heading + "\n\n[Offline API search](search/offline-api.md)");
  files["llms.txt"] = files["llms.txt"].replace(/^# .+$/m, heading =>
    heading + "\n\nFor behavior questions, find a descriptive word in the [ranked term lookup](search/term-lookup.md). Each matching row links to the declaration and lists its full-text and embedding terms. To rank a whole question, use [offline API search](search/offline-api.md).");
}
