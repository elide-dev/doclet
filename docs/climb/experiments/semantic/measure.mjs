// Invoke from the repo root with the experiment workspace prepared as in the ledger.
import { readFileSync, writeFileSync } from "node:fs";
import { createHash } from "node:crypto";
import { resolve, basename } from "node:path";
import { pathToFileURL } from "node:url";
import { gzipSync } from "node:zlib";
const [work, out] = process.argv.slice(2);
const readJson = p => JSON.parse(readFileSync(p));
const probesPath = new URL("paraphrases.json", import.meta.url);
const probes = readJson(probesPath);
const report = { teacher: "minishlab/potion-base-2M@389b9f64be5aa4ae7a6bc6fe95ef20ce485ae5da",
  probeSha256: createHash("sha256").update(readFileSync(probesPath)).digest("hex"), sites: {} };
for (const site of Object.keys(probes)) {
  const directory = pathToFileURL(resolve(work, site) + "/");
  const {openSearch} = await import(new URL("search-semantic.mjs", directory));
  const fixtures = readJson(`samples/evals/${site}/questions.json`);
  const items = fixtures.map(({question},i) => ({set:"original", id:i+1, query:question}))
    .concat(probes[site].map(([id, query]) => ({set:"paraphrase", id, query})));
  const sizes = {}, times = {};
  for (const dims of [16, 32]) {
    const file = dims + ".bin";
    const bytes = readFileSync(new URL(file, directory));
    const {entries, model, ranks} = openSearch(directory,file);
    sizes[dims] = {bytes:bytes.length, gzip:gzipSync(bytes).length, rows:entries.length, words:model.ids.size};
    for (const item of items) {
      item.ranks ??= {};
      const expected = fixtures[item.id - 1];
      for (const mode of ["lexical", "dense", "hybrid"]) {
        const key = mode === "lexical" ? mode : mode + dims;
        const hits = ranks(item.query,mode);
        const rank = hits.findIndex(i => {
          const [page,anchor] = decodeURIComponent(entries[i][2]).split("#");
          return basename(page,".html") === expected.page && expected.anchors.includes(anchor);
        });
        item.ranks[key] = rank === -1 ? null : rank+1;
      }
    }
    const latencies = [];
    for(let i=0;i<31;i++) for(const {query} of items) {
      const start = performance.now();
      ranks(query,"dense");
      if(i) latencies.push(performance.now()-start);
    }
    latencies.sort((a,b)=>a-b);
    times[dims] = {warmMedianMs:latencies[Math.floor(latencies.length/2)],warmP95Ms:latencies[Math.floor(latencies.length*0.95)]};
  }
  report.sites[site] = {sizes,times,items};
}
writeFileSync(out,JSON.stringify(report,null,2)+"\n");
