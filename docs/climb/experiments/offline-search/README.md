# Query-time offline search (withdrawn)

Runs 051 to 054 published a full-text and embedding index with every site: BM25 postings, 32-dimensional word and declaration vectors, a term lookup in Markdown, and a guide with a ranking command. It was removed from the generator on 2026-11-28. In runs 054 to 061, while it was published, no free-navigation session on a generated site opened the guide, the data or the ranking command, and run 054's directed arm doubled tokens. The generator now puts each declaration on one searchable line instead. [Runs 062–064](../../discovery.md#runs-062064--one-declaration-one-line)

These files were moved here unchanged from `doclet/src/main/resources/dev/elide/apidocs/renderer/offline-search/`, so the JAR no longer carries the 1.3 MB vocabulary. The vocabulary itself, `vocabulary.json.gz`, is not in the repository; [the semantic experiment](../semantic/README.md) regenerates it.

| File | Role |
| --- | --- |
| `build.mjs` | Builds the index and adds the search links to pages; called from the runner |
| `fields.mjs` | Bundled `search-fields.ts`: plain-text fields per declaration |
| `guide.md` | Published as `search/offline-api.md`; its ranking command already uses `python3 -c`, which runs in a read-only sandbox |
| `LICENSE.txt` | License of the teacher vocabulary (`vocabulary.json.gz`, regenerated, not committed) |
| `check.py` | The smoke check that exercised the published guide |
| `search-fields.patch` | The `search-fields.ts` section removed from `docs/climb/experiments/renderer-contracts.patch` |
| `update-renderer.diff` | The lines removed from `scripts/update-renderer` that bundled `fields.mjs` |

To restore it, regenerate the vocabulary, move it and the first four files back to `renderer/offline-search/`, reapply the two patches, and in `runner.mjs` import `addOfflineSearch` and `searchFields` and call `addOfflineSearch(files, searchFields(JSON.parse(model)))` after `api.render(...)`. The pages it links from are now written with one line per declaration, so its Markdown heading hook (`# title`) still applies.
