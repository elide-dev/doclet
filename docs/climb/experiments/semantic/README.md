# Offline embedding experiment

Run from the repository root. Prepare the run 051 renderer with all four patches and the three eval API models as described in the [discovery ledger](../../discovery.md). The example uses Bun for the renderer, Node for inference, and uv with Python 3.12 for building vectors. Only the initial tool and teacher downloads need a network connection.

```sh
experiment=docs/climb/experiments/semantic
work=.dev/embed-052
pkg=.dev/fts-051/packages/apidocs
renderer=doclet/src/main/resources/dev/elide/apidocs/renderer
teacher=https://huggingface.co/minishlab/potion-base-2M/resolve/389b9f64be5aa4ae7a6bc6fe95ef20ce485ae5da
mkdir -p "$work/model"
for file in model.safetensors tokenizer.json LICENSE; do
  curl -fsSL "$teacher/$file" -o "$work/model/$file" || exit 1
done
uv venv --python 3.12 "$work/venv"
uv pip install --python "$work/venv/bin/python" numpy==2.5.5 safetensors==0.8.0 tokenizers==0.23.3
bun build "$pkg/src/client/search.ts" --target=browser --format=esm --outfile="$work/lexical.mjs"
for lib in codec commonmark jcommander; do
  site="$work/$lib-site"
  out="$work/$lib"
  mkdir -p "$out"
  node "$renderer/runner.mjs" --bundle "$pkg/dist/render.js" --assets "$pkg/dist/assets" \
    --model ".dev/eval-$lib/markdown/api.json" --out "$site" || exit 1
  bun "$experiment/corpus.mjs" "$pkg" "$site" "$out/docs.json" || exit 1
  cp "$site/assets/search-index.js" "$site/assets/full-text.js" "$work/lexical.mjs" \
    "$experiment/encoder.mjs" "$experiment/search-semantic.mjs" "$out/"
  for dims in 16 32; do
    "$work/venv/bin/python" "$experiment/build.py" "$work/model" "$out/docs.json" \
      "$site" "$out/$dims.bin" --dims "$dims" || exit 1
  done
done
node "$experiment/measure.mjs" "$work" "$work/report.json"
python3 "$experiment/package.py" .dev/fts-051/plain "$work" "$work/codec-offline-semantic.zip"
```

Extract the ZIP and start at `llms.txt`. A tool-capable reader can run the following command in the extracted directory. Open the returned `href` in the local Markdown and check the declaration. The modes are `lexical`, `dense` and `hybrid`. A file-only reader can follow the linked term directory.

```sh
node assets/search-semantic.mjs dense "When turning a NIO buffer into hexadecimal characters, is any unread input left afterwards?"
```

The browser-compatible module takes the same bytes as the CLI. Given a locally selected `File` and the corresponding search table, result IDs are zero-based offsets into that table. The Node wrapper verifies the SHA-256 binding between the two files.

```js
import { decodeIndex, vectorRanks } from "./assets/encoder.mjs";
const index = decodeIndex(new Uint8Array(await file.arrayBuffer()));
const ids = vectorRanks(index, "hexadecimal characters from a buffer", 5);
```

## Round 053

The JAR of runs 052 to 061 contained a quantized 32-dimensional teacher vocabulary. It is no longer shipped or committed. To regenerate its build-time weights with the pinned downloads and environment above, run:

```sh
resources=doclet/src/main/resources/dev/elide/apidocs/renderer
"$work/venv/bin/python" "$experiment/pack-teacher.py" "$work/model" docs/climb/experiments/offline-search/vocabulary.json.gz
```

The generator and readers work offline with the checked-in artifact. To reproduce both passage comparisons, begin with the three round 052 workspaces. Use the site made by the final 051 renderer for each library in the corpus step below. The extracted document lists are checked against round 052 and the old lexical and dense control ranks must reproduce exactly.

```sh
next=.dev/search-053
mkdir -p "$next/published"
for lib in codec commonmark jcommander; do
  bun "$experiment/corpus.mjs" "$pkg" "$work/$lib-site" "$next/$lib-docs.json" "$next/$lib-passages.json"
  node "$resources/runner.mjs" --bundle "$resources/render.js" --assets "$resources/assets" \
    --model ".dev/eval-$lib/markdown/api.json" --out "$next/published/$lib"
done
node "$experiment/frozen-passages.mjs" "$work" "$next" "$next/frozen-ranks.json"
node "$experiment/measure-passages.mjs" "$next/published" "$next/shipping-ranks.json"
python3 "$experiment/cold-start.py" codex "$next/published/codec" llms.txt \
  'Which factory method obtains a SHA3-384 MessageDigest?' "$next/cold-codex.json"
```

Choose `claude` for a restricted, file-only client smoke run using the local Claude Code sign-in. Read the recorded tool calls to distinguish use of ranked search from a plain text lookup. The score ledger links the archived results.
