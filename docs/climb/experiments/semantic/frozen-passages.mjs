// Only the unit of pooling changes. Use the published 052 query codebook and lexical ranking.
import assert from "node:assert/strict";
import { readFileSync, writeFileSync } from "node:fs";
import { join, basename, resolve } from "node:path";
import { pathToFileURL } from "node:url";
import { embedQuery, combine } from "./encoder.mjs";
const [previousWork, work, output] = process.argv.slice(2);
const json = p => JSON.parse(readFileSync(p));
const old = json(new URL("../../runs/052-site-embeddings.json", import.meta.url));
const report = {};
for (const [lib, archived] of Object.entries(old.sites)) {
  const site = pathToFileURL(resolve(previousWork,lib) + "/");
  const {openSearch} = await import(new URL("search-semantic.mjs",site));
  const {model,ranks,entries} = openSearch(site,"32.bin");
  assert.deepEqual(json(join(work,lib+"-docs.json")), json(join(previousWork,lib,"docs.json")));
  const groups = json(join(work,lib+"-passages.json")).map(parts => parts.map(part => {
    const v = embedQuery(model,part);
    if (!v) return null;
    const quantized = v.map(x => Math.round(127*x)), norm = Math.hypot(...quantized);
    return quantized.map(x => x/norm);
  }).filter(Boolean));
  const fixtures = json(`samples/evals/${lib}/questions.json`);
  const items = archived.items.map(({set,id,query,ranks:baseline}) => {
    const q = embedQuery(model,query);
    const scores = groups.map((group,i) => {
      let best = -Infinity;
      if (q) for (const v of group) best = Math.max(best, v.reduce((sum,x,j)=>sum + x*q[j],0));
      return [i,best];
    });
    const semantic = scores.filter(([,v])=>Number.isFinite(v)).sort((a,b)=>b[1]-a[1] || a[0]-b[0]).slice(0,40).map(([i])=>i);
    function position(ids) {
      const target = fixtures[id-1];
      const n = ids.findIndex(i => {
        const [page,anchor] = decodeURIComponent(entries[i][2]).split("#");
        return basename(page,".html") === target.page && target.anchors.includes(anchor);
      });
      return n<0?null:n+1;
    }
    const lexical = ranks(query,"lexical");
    assert.equal(position(lexical),baseline.lexical);
    assert.equal(position(ranks(query,"dense")),baseline.dense32);
    return {set,id,query,declaration:baseline.dense32,sentence:position(semantic),
      declarationHybrid:baseline.hybrid32,sentenceHybrid:position(combine(lexical,semantic))};
  });
  report[lib] = {entries:entries.length,vectors:groups.reduce((n,g)=>n+g.length,0),items};
}
writeFileSync(output,JSON.stringify(report,null,2)+"\n");
