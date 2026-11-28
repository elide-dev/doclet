// Reconstruct the public search table's source text and verify it against the published postings.
import assert from "node:assert/strict";
import { readFileSync, writeFileSync } from "node:fs";
import { resolve } from "node:path";
import { pathToFileURL } from "node:url";

const [pkg, site, output, passageOutput] = process.argv.slice(2);
const moduleAt = path => import(pathToFileURL(resolve(pkg, "src", path)).href);
const { blockText } = await moduleAt("structure.ts");
const { typePage } = await moduleAt("site.ts");
const { buildFullText } = await moduleAt("full-text.ts");
const asset = (name, binding) => {
  const raw = readFileSync(resolve(site, "assets", name), "utf8");
  const prefix = "window." + binding + "=";
  assert(raw.startsWith(prefix) && raw.endsWith(";\n"));
  return JSON.parse(raw.slice(prefix.length, -2));
};
const entries = asset("search-index.js", "apidocsSearch");
const bodies = new Map();
for (const p of JSON.parse(readFileSync(resolve(site, "api.json"))).packages) {
  for (const t of p.types ?? []) {
    for (const m of t.members ?? []) {
      const href = typePage(p,t) + ".html#" + m.anchor.replace(/[<> %"]/g, encodeURIComponent);
      bodies.set(href, [blockText(m.doc?.body), blockText(m.deprecated?.doc), blockText(m.returns?.doc),
        ...(m.params ?? []).map(x => blockText(x.doc)), ...(m.throws ?? []).map(x => blockText(x.doc)),
        (m.signature ?? []).map(x => x.text).join("")]);
    }
  }
}
const docs = entries.map(([label,,href,owner,summary]) => [owner,label,label,summary,bodies.get(href)?.join(" ")].join(" "));
assert.deepEqual(buildFullText(docs), asset("full-text.js", "apidocsFullText"));
writeFileSync(output, JSON.stringify(docs));

if (passageOutput) {
  const passages = entries.map(([label,,href,owner,summary]) => {
    const fields = [[owner,label,label].join(" "), summary, ...(bodies.get(href) ?? [])];
    return [...new Set(fields.filter(Boolean).flatMap(field => field.split(/(?<=[.!?])\s+(?=[\p{Lu}\d])/u)))];
  });
  writeFileSync(passageOutput, JSON.stringify(passages));
}
