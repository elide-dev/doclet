// Run with Bun to import the search function from the same TypeScript used to build the UI.
import { readFileSync } from "node:fs";
import { resolve, basename } from "node:path";
import { pathToFileURL } from "node:url";
import { gzipSync } from "node:zlib";

const [component, site, questionsFile, ...archives] = process.argv.slice(2);
const { search } = await import(pathToFileURL(resolve(component, "src/client/search.ts")).href);
function payload(file, global) {
  const source = readFileSync(resolve(site, "assets", file), "utf8");
  const prefix = "window." + global + "=";
  if (!source.startsWith(prefix) || !source.endsWith(";\n")) throw Error("Invalid index wrapper: " + file);
  return JSON.parse(source.slice(prefix.length, -2));
}
const entries = payload("search-index.js", "apidocsSearch");
const index = payload("full-text.js", "apidocsFullText");
const lexical = { ...index, postings: Object.fromEntries(Object.entries(index.postings).filter(([key]) => !key.startsWith("without:"))) };
const cases = JSON.parse(readFileSync(questionsFile, "utf8"));
function trial(id, query) {
  const expected = cases[id - 1];
  const ranks = {};
  for (const [arm, data] of [["names", undefined], ["terms", lexical], ["normalized", index]]) {
    const hits = search(entries, query, 40, data);
    const rank = hits.findIndex(entry => {
      const [page, anchor] = decodeURIComponent(entry[2]).split("#");
      return basename(page, ".html") === expected.page && expected.anchors.includes(anchor);
    });
    ranks[arm] = rank < 0 ? null : rank + 1;
  }
  return { id, query, ranks };
}
const questions = cases.map((item, i) => trial(i + 1, item.question));
const misses = new Map();
for (const file of archives) {
  for (const result of JSON.parse(readFileSync(file, "utf8")).results) {
    if (result.site === "javadoc") continue;
    for (let i = 1; i < result.trace.length; i++) {
      const command = result.trace[i - 1].command;
      if (!command?.query || !/No (?:more )?literal matches in this document\./.test(result.trace[i].observation.text)) continue;
      const key = result.case + ":" + command.query.toLowerCase();
      if (!misses.has(key)) misses.set(key, trial(result.case, command.query));
    }
  }
}
const timings = [];
for (let round = 0; round < 51; round++) {
  for (const { question } of cases) {
    const start = performance.now();
    search(entries, question, 40, index);
    if (round) timings.push(performance.now() - start);
  }
}
timings.sort((a, b) => a - b);
const bytes = readFileSync(resolve(site, "assets/full-text.js"));
console.log(JSON.stringify({
  entries: entries.length, terms: Object.keys(index.postings).length,
  bytes: bytes.length, gzipBytes: gzipSync(bytes).length,
  warmMedianMs: timings[Math.floor(timings.length / 2)], warmP95Ms: timings[Math.floor(timings.length * .95)],
  questions, previousEmptyQueries: [...misses.values()],
}, null, 2));
