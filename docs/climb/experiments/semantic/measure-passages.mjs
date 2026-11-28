// Run after rendering all three fixtures with the shipping generator.
import { readFileSync, writeFileSync } from "node:fs";
import { join, basename } from "node:path";
import { performance } from "node:perf_hooks";
import { buildIndex, corpus } from "../offline-search/build.mjs";

import { searchFields } from "../offline-search/fields.mjs";

const [work, output] = process.argv.slice(2);
const probes = JSON.parse(readFileSync(new URL("paraphrases.json", import.meta.url)));
const previous = JSON.parse(readFileSync(new URL("../../runs/052-site-embeddings.json", import.meta.url)));
const scaleVector = (encoded, scale) => Float64Array.from(new Int8Array(Buffer.from(encoded, "base64")), v => v * scale);
const sorted = scores => [...scores.keys()].sort((a,b) => scores.get(b)-scores.get(a) || a-b).slice(0, 40);

function ranker({terms, targets}) {
  const vocab = new Map(terms.map(([word, postings,,scale, encoded]) => [word, [postings,scaleVector(encoded,scale)]]));
  const vectors = targets.map(([,pack]) => pack.match(/.{44}/g).map(encoded => {
    const v = scaleVector(encoded,1);
    const n = Math.hypot(...v);
    return n ? v.map(x => x/n) : null;
  }).filter(Boolean));
  return query => {
    const words = query.replace(/([A-Z])([A-Z][a-z])/g, "$1 $2").replace(/([a-z0-9])([A-Z])/g, "$1 $2")
      .normalize("NFKC").toLowerCase().match(/[\p{L}\p{N}]+/gu) ?? [];
    const q = new Float64Array(32), lexical = new Map(), dense = new Map();
    for (const w of words) {
      const term = vocab.get(w);
      if (term) term[1].forEach((x,i) => q[i] += x);
    }
    for (const w of new Set(words)) for (const [line, contribution] of vocab.get(w)?.[0] ?? []) {
      lexical.set(line-1, (lexical.get(line-1) ?? 0) + contribution);
    }
    if (q.some(Boolean)) vectors.forEach((rows,i) => {
      if (rows.length) dense.set(i, Math.max(...rows.map(v => v.reduce((sum,x,j) => sum+x*q[j],0))));
    });
    const lex = sorted(lexical), semantic = sorted(dense), merged = new Map();
    for (const list of [lex, semantic]) list.forEach((id,i) => merged.set(id,(merged.get(id) ?? 0)+1/(61+i)));
    return {lexical: lex, semantic, hybrid: sorted(merged)};
  };
}
const report = {};
for (const lib of Object.keys(probes)) {
  const root = join(work,lib), read = name => readFileSync(join(root,name),"utf8");
  const model = JSON.parse(read("api.json"));
  const files = {"contracts.ndjson": read("contracts.ndjson"), "assets/search-index.js": read("assets/search-index.js")};
  const docs = corpus(searchFields(model),files);
  const fixtures = JSON.parse(readFileSync(`samples/evals/${lib}/questions.json`));
  const cases = [...fixtures.map((f,i) => ["original",i+1,f.question]), ...probes[lib].map(([id,q]) => ["paraphrase",id,q])];
  report[lib] = {};
  for (const [arm,sentences] of [["declaration",false], ["sentence",true]]) {
    const index = buildIndex(docs,{sentences});
    const rank = ranker(index);
    const timings = [];
    const items = cases.map(([set,id,query]) => {
      const hits = rank(query), expected=fixtures[id-1];
      const ranks = Object.fromEntries(Object.entries(hits).map(([mode,ids]) => {
        const n = ids.findIndex(i => {
          const [page, anchor] = decodeURIComponent(docs[i].target).split("#");
          return basename(page,".html")===expected.page && expected.anchors.includes(anchor);
        });
        return [mode,n<0?null:n+1];
      }));
      return {set,id,query,ranks};
    });
    for (let i=0;i<6;i++) for (const [,,q] of cases) {
      const start = performance.now(); rank(q); if(i) timings.push(performance.now()-start);
    }
    timings.sort((a,b)=>a-b);
    report[lib][arm] = {vectors:index.targets.reduce((sum,[,v])=>sum+v.length/44,0),
      warmMedianAllModesMs:timings[Math.floor(timings.length/2)],items};
    if (items.some((item,i)=>item.query!==previous.sites[lib].items[i].query)) throw Error("Question drift");
  }
}
writeFileSync(output,JSON.stringify(report,null,2)+"\n");
