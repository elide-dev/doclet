import { readFileSync } from "node:fs";
import { createHash } from "node:crypto";
import { pathToFileURL } from "node:url";
import { resolve } from "node:path";
import { decodeIndex, vectorRanks, combine } from "./encoder.mjs";
import { search } from "./lexical.mjs";

function readBinding(bytes, name) {
  const prefix = "window." + name + "=", text = bytes.toString("utf8");
  if (!text.startsWith(prefix) || !text.endsWith(";\n")) throw Error("Invalid " + name + " index");
  return JSON.parse(text.slice(prefix.length, -2));
}

export function openSearch(directory = new URL(".", import.meta.url), weights = "semantic.bin") {
  const read = name => readFileSync(new URL(name, directory));
  const bytes = read("search-index.js");
  const entries = readBinding(bytes, "apidocsSearch");
  let postings;
  const model = decodeIndex(read(weights));
  if (model.tableSha256 !== createHash("sha256").update(bytes).digest("hex") || entries.length !== model.norms.length)
    throw Error("Declaration table and semantic index differ");
  const positions = new Map(entries.map((e,i) => [e,i]));
  function ranks(query, mode) {
    if (mode === "dense") return vectorRanks(model, query);
    postings ??= readBinding(read("full-text.js"), "apidocsFullText");
    const lex = search(entries, query, 40, postings).map(e => positions.get(e));
    if (mode === "lexical") return lex;
    if (mode !== "hybrid") throw Error("Use lexical, dense or hybrid");
    return combine(lex, vectorRanks(model, query));
  }
  return { entries, model, ranks };
}

if (process.argv[1] && import.meta.url === pathToFileURL(resolve(process.argv[1])).href) {
  const [mode, ...words] = process.argv.slice(2);
  if (!words.length) throw Error('Usage: node assets/search-semantic.mjs lexical|dense|hybrid "question"');
  const { ranks, entries } = openSearch();
  for (const id of ranks(words.join(" "), mode).slice(0,5)) {
    const [label, kind, html, owner, summary] = entries[id];
    console.log(JSON.stringify({ owner, label, kind, href: html.replace(/\.html(?=#|$)/, ".md"), summary }));
  }
}
