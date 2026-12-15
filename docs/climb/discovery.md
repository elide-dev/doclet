# Reproduce the discovery treatment

The generated sites use the same saved API model, assets, renderer entry point and theme. The control uses the renderer at `d498661`. The qualified-symbol treatment at `90747f3` adds a searchable `symbol` to each declaration record and describes that lookup in the HTML head and `llms.txt`. The linked treatment at `f2646f5` also adds exact member fragment links to the API-at-a-glance summaries on type Markdown pages. The balanced treatment at `94019a2` restores the control’s link order in the HTML head. Its `llms.txt` points behavior searches to the alphabetical index and known-member lookups to the declaration contracts. The fixed treatment at `4a4581f` also resolves links in the combined Markdown document from its published root. The indexed treatment at `e5d527c` adds owner-qualified labels in the existing alphabetical Markdown file and promotes it in the HTML head. Each library’s original Javadoc directory supplies the JDK comparison.

From the repository root, build the libraries with JDK 25 and Elide. The fixture READMEs identify the required source archives and checksums. [Gson fixture](../../samples/evals/holdout/README.md) · [JCommander fixture](../../samples/evals/jcommander/README.md) · [CommonMark fixture](../../samples/evals/commonmark/README.md) · [Codec fixture](../../samples/evals/codec/README.md)

```sh
scripts/build-eval-holdout
scripts/build-eval-jcommander
scripts/build-eval-commonmark
scripts/build-eval-codec

renderer=doclet/src/main/resources/dev/elide/apidocs/renderer
mkdir -p .dev/discovery-render
git show "d498661:$renderer/render.js" > .dev/discovery-render/baseline.js
git show "90747f3:$renderer/render.js" > .dev/discovery-render/qualified.js
git show "f2646f5:$renderer/render.js" > .dev/discovery-render/linked.js
git show "94019a2:$renderer/render.js" > .dev/discovery-render/balanced.js
git show "4a4581f:$renderer/render.js" > .dev/discovery-render/fixed.js
git show "e5d527c:$renderer/render.js" > .dev/discovery-render/indexed.js

render_variants() {
  local name="$1" model="$2" arm bundle
  shift 2
  for arm in control treated linked balanced fixed indexed; do
    case "$arm" in
      control) bundle=.dev/discovery-render/baseline.js ;;
      treated) bundle=.dev/discovery-render/qualified.js ;;
      linked) bundle=.dev/discovery-render/linked.js ;;
      balanced) bundle=.dev/discovery-render/balanced.js ;;
      fixed|indexed) bundle=".dev/discovery-render/$arm.js" ;;
    esac
    node "$renderer/runner.mjs" --bundle "$bundle" --assets "$renderer/assets" \
      --model "$model" --out ".dev/discovery-$arm/$name" "$@"
  done
}

render_variants gson .dev/eval-holdout/markdown/api.json
render_variants jcommander .dev/eval-jcommander/markdown/api.json
render_variants commonmark .dev/eval-commonmark/markdown/api.json
render_variants codec .dev/eval-codec/markdown/api.json
```

These libraries use the default theme. To include the Runtime Kit development sample, run `scripts/build-samples`, then `render_variants runtime .dev/pages/signal/api.json --theme samples/themes/signal.json`. The control and qualified-symbol sites have identical Markdown twins and `llms-full.txt`. Between the qualified and linked sites, only type Markdown and its copy in `llms-full.txt` change. The linked and balanced sites have identical Markdown and declaration records. Every arm uses the same canonical member anchors, model, and assets.

## Run the navigation benchmark

Install the Python dependencies locally with uv and authenticate the Codex CLI with the account used for evaluation. Each site starts at its own `index.html`. The driver fixes the model to Luna low, keeps every case in a separate conversation, and rotates site order by case. Run one comparison at a time for the wall-clock measurements.

```sh
uv run --no-project --with tiktoken==0.12.0 python scripts/eval-browse.py \
  --questions samples/evals/commonmark/questions.json --cases 7 8 9 10 12 --offset 1 \
  --site javadoc=.dev/eval-commonmark/javadoc --site balanced=.dev/discovery-balanced/commonmark \
  --output .dev/commonmark-routing.json
python3 scripts/report-browse.py .dev/commonmark-routing.json --traces
```

For run 038, supply `samples/evals/codec/questions.json`, `--cases 1 3 5 8 10 --offset 0`, and sites in the order `javadoc=.dev/eval-codec/javadoc`, `fixed=.dev/discovery-fixed/codec`, `indexed=.dev/discovery-indexed/codec`.

For this campaign, `codex mcp list --json` returned an empty configured-server list. The harness also ignored user configuration, disabled the shell, apps, plugins, and web search, and inspected the emitted event types on every turn. Run 037 still encountered an MCP event. The original harness discarded the trial and resumed from its last completed case. Starting with `e645538`, an out-of-browser event stops the trial, scores a miss, charges its provider tokens and elapsed time, and stores only the event types. [OpenAI configuration reference](https://learn.chatgpt.com/docs/config-file/config-reference)

The archives contain the hashes of each input site, the questions, and the three reader source files. Reproduce the original reader with `90caaf1` for run 033, `cfdb62a` for runs 034–037, and `e5dced1` for run 038. To resume an interrupted comparison, pass `--resume` with the identical inputs and reader.

## Searchability of the Markdown index

Across the three Java libraries below, the `fixed` and `indexed` arms have identical structured records. We counted method links whose *visible label* begins with the declaring type (including nesting), a period, the exact method name and an opening parenthesis. Each check matched the decoded link destination against the method’s canonical contract href. The indexed labels also include the complete compact parameter list. A reader can disambiguate same-named parameter types from different packages by following the canonical link.

| Library | Methods with searchable labels, before → after | Alphabetical index bytes, before → after | Structured records, bytes |
| --- | ---: | ---: | ---: |
| Apache Commons Codec | 0 → 675 | 198,778 → 194,887 | 583,599 |
| CommonMark | 0 → 493 | 99,480 → 97,276 | 233,634 |
| JCommander | 0 → 187 | 49,918 → 48,558 | 117,888 |

For Codec, reading the entire new alphabetical index would take 51,792 o200k_base tokens versus 138,135 for the structured records. The model-directed trials charge only the displayed windows for document tokens and the provider's full usage for model tokens.

## Reading the scores

The automatic grade checks the answer, the expected declaration anchor, and the cited text. A checksum-bound review can add credit when a JDK table cell or a generated summary identifies the declaration and supports the answer even though the automatic grader loses its anchor. An answer that names the right fact about the wrong owner still fails. Reviewed scores retain the observed costs for every session, including abstentions. To inspect an individual answer, use the report command and look up its cited evidence IDs in the archived JSON.

```sh
python3 scripts/report-browse.py docs/climb/runs/035-commonmark-navigation.json \
  --reviews docs/climb/reviews.json --traces
```

Run 033 dispatched commands from the final response only. Runs 034–038 used the first syntactically valid command emitted in chronological order, including a command in commentary. The selection rule never consulted the fixture. Run 033 also lost declaration provenance in the aggregate file. In runs 034–037 the static browser used filenames in `llms-full.txt` source comments as link bases. A regular Markdown client resolves links relative to the file it fetched. Offline replay confirmed every displayed view, final citation and file read in runs 034–037 (49 sessions, 205 views, 139 fetches). One failed trial in run 036 followed a fragment to a different file under the old rule. Every reviewed pass was independent of this discrepancy. Run 038 uses regular URL resolution for all three sites. Its Javadoc reader also preserves the member linked by native deprecated-list summary rows.

## Isolating the type-directory hint

Run 039 uses the same `indexed` Codec snapshot as 038. To build its second arm, copy that directory to `.dev/discovery-typed/codec`. Change only the following strings, once each.

| File | Location | Original text | Trial text |
| --- | --- | --- | --- |
| `index.html` | `title` of the HTML head’s Markdown alternate for `index.md` | This page as Markdown | Module type directory in Markdown. Find the named type and open its page. |
| `llms.txt` | Description after the overview link `[⬢ commons-codec](index.md)` | packages and types | type directory. Find the named type, open its page, and match the member signature. |

Run the reader at `e645538` with `--cases 5 8 10 --offset 1`, the Codec questions, and sites `indexed=.dev/discovery-indexed/codec` and `typed=.dev/discovery-typed/codec`. The files grew by 52 and 65 bytes, respectively. All 256 other files have identical SHA-256 hashes.

In 038, those three named-owner questions took 1,922,658 bytes on the indexed site. The module HTML, the advertised `index.md` and the three type pages would cost 305,250 bytes when charged cold for each question. Each full member section contains all facts required by its question. This is the size of an available route. The trace records the route Luna actually chose. Stock Javadoc fetched 184,476 bytes for these three questions. On the entire five-question run its entry HTML cost 26,365 bytes across five cold reads, versus 347,735 for the generated module HTML.

## Completed navigation runs

Visible tokens count the exact documentation views Luna received, including repeated views. Provider input also includes prior conversation, instructions and cached tokens. The efficiency column counts reviewed grounded answers per 100,000 provider input plus output tokens. Each trial starts cold. Wall seconds are summed across trials. The reports also list cold bytes, cache hits, and costs on questions answered correctly by every arm.

| Run | Site | Frozen | Reviewed | Turns | Visible tokens | Provider input | Output | Wall s | Answers / 100k |
| --- | --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| [033](runs/033-jcommander-navigation.json) | javadoc | 5/8 | 5/8 | 33 | 8,889 | 501,278 | 1,517 | 148.8 | 0.99 |
| [033](runs/033-jcommander-navigation.json) | published | 4/8 | 7/8 | 28 | 12,395 | 400,587 | 1,104 | 116.5 | 1.74 |
| [033](runs/033-jcommander-navigation.json) | qualified | 3/8 | 3/8 | 23 | 7,703 | 273,930 | 1,038 | 89.5 | 1.09 |
| [034](runs/034-jcommander-linked.json) | qualified | 2/4 | 3/4 | 14 | 5,403 | 231,387 | 801 | 59.3 | 1.29 |
| [034](runs/034-jcommander-linked.json) | linked | 2/4 | 2/4 | 13 | 5,744 | 202,056 | 538 | 54.5 | 0.99 |
| [035](runs/035-commonmark-navigation.json) | javadoc | 2/5 | 3/5 | 22 | 8,820 | 351,057 | 1,450 | 102.7 | 0.85 |
| [035](runs/035-commonmark-navigation.json) | published | 2/5 | 3/5 | 22 | 9,722 | 313,893 | 853 | 93.0 | 0.95 |
| [035](runs/035-commonmark-navigation.json) | linked | 3/5 | 3/5 | 23 | 5,914 | 323,326 | 1,323 | 101.9 | 0.92 |
| [036](runs/036-jcommander-routing.json) | javadoc | 2/4 | 2/4 | 19 | 5,222 | 238,020 | 764 | 75.3 | 0.84 |
| [036](runs/036-jcommander-routing.json) | published | 4/4 | 4/4 | 20 | 8,048 | 299,909 | 907 | 80.5 | 1.33 |
| [036](runs/036-jcommander-routing.json) | linked | 4/4 | 4/4 | 10 | 3,856 | 119,689 | 703 | 53.1 | 3.32 |
| [036](runs/036-jcommander-routing.json) | balanced | 2/4 | 3/4 | 17 | 6,694 | 289,205 | 854 | 76.3 | 1.03 |
| [037](runs/037-commonmark-routing.json) | javadoc | 1/5 | 1/5 | 24 | 8,508 | 527,539 | 1,395 | 124.5 | 0.19 |
| [037](runs/037-commonmark-routing.json) | balanced | 3/5 | 3/5 | 21 | 9,395 | 397,855 | 1,161 | 101.7 | 0.75 |
| [038](runs/038-codec-indexed.json) | javadoc | 3/5 | 3/5 | 29 | 10,745 | 478,254 | 1,540 | 135.4 | 0.63 |
| [038](runs/038-codec-indexed.json) | fixed | 2/5 | 2/5 | 21 | 8,530 | 252,521 | 1,144 | 91.7 | 0.79 |
| [038](runs/038-codec-indexed.json) | indexed | 4/5 | 4/5 | 23 | 7,440 | 301,289 | 1,056 | 92.8 | 1.32 |
| [039](runs/039-codec-type-route.json) | indexed | 2/3 | 2/3 | 13 | 4,891 | 171,902 | 736 | 53.5 | 1.16 |
| [039](runs/039-codec-type-route.json) | typed | 2/3 | 2/3 | 14 | 5,843 | 272,883 | 741 | 64.4 | 0.73 |

## Reproduce the structural routing experiment

Run 040 uses the shipped Codec site from run 038. Both experimental sites start with a compact variant of the same renderer. Above 32 module types, the HTML overview lists direct type links and leaves full type descriptions on the package and type pages. The cutoff defines this experiment. On Codec, the compact HTML is 26,224 bytes versus 69,547 for the original, or 5,128 versus 8,727 at gzip level 6. The benchmark charges uncompressed file bytes. The compact overview retains all 110 type destinations, seven package links and HTML IDs. Runtime Kit and Gson are below the cutoff and produced byte-identical sites.

Build the experimental bundle in a scratch directory with the same dependencies as `scripts/update-renderer`. Set `components` to a local checkout containing the pinned renderer commit. Run from the Doclet repository root after generating the Codec fixture and the `indexed` control above.

```sh
trial=.dev/compact-renderer-040
mkdir -p "$trial"
git -C "$components" archive 84a7ea0c8aedf0fa3ee36a40be6c03afbe542671 | tar -x -C "$trial"
patch -s -d "$trial" -p1 < docs/climb/experiments/renderer-contracts.patch
patch -s -d "$trial" -p1 < docs/climb/experiments/compact-entry.patch
(
  cd "$trial"
  bun install --frozen-lockfile --ignore-scripts
  bun run --filter '@elide/tokens' build
  cd packages/apidocs && bun run build
)
renderer=doclet/src/main/resources/dev/elide/apidocs/renderer
node "$renderer/runner.mjs" --bundle "$trial/packages/apidocs/dist/render.js" \
  --assets "$renderer/assets" --model .dev/eval-codec/markdown/api.json --out .dev/discovery-lean/codec
python3 docs/climb/experiments/direct-type-links.py .dev/discovery-lean/codec .dev/discovery-lean-direct/codec
python3 docs/climb/experiments/package-contracts.py .dev/discovery-lean/codec .dev/discovery-lean-packages/codec
```

The direct variant adds links to Markdown type pages grouped by declaring package. The module head advertises the directory via a same-page fragment. The package variant publishes a Markdown list per package, with one row per existing structured declaration. Each row links to the canonical Markdown twin or member anchor and carries the documented summary, supplementary text, parameters, return, throws and deprecation fields when present. The module head exposes each list with the package's own description. Codec's seven lists cover all 1,007 declaration destinations. Their sizes range from 626 to 124,793 bytes. Both sites still expose the full global index and reference.

```sh
uv run --no-project --with tiktoken==0.12.0 python scripts/eval-browse.py \
  --questions samples/evals/codec/questions.json --cases 1 3 5 8 10 --offset 1 \
  --site indexed=.dev/discovery-indexed/codec --site direct=.dev/discovery-lean-direct/codec \
  --site packages=.dev/discovery-lean-packages/codec --output .dev/040.json
```

For reviewed grading, pass `--reviews docs/climb/reviews.json` to `scripts/report-browse.py` on the archived report. Reviews are bound to the exact file checksum.

### Isolate the compact entry and index evidence

Run 041 keeps the navigation links and their order identical to the shipped renderer. The `lean` arm changes just the module HTML. The `evidence` arm also appends complete documented contract fields to existing Markdown alphabetical rows, up to 320 characters of added text per row. It prioritizes deprecation, exceptions, returns, then supplementary prose. A link to the exact declaration already appears on every member row; a cue points readers there if a field exceeds the budget. Codec's aggregate reference has no copy of the alphabetical index. Relative to `lean`, only `index-all.md` changes. On Codec it grows from 194,887 to 298,916 bytes as 774 of 897 member rows gain evidence or a cue.

```sh
python3 docs/climb/experiments/index-evidence.py .dev/discovery-lean/codec .dev/discovery-lean-evidence/codec
uv run --no-project --with tiktoken==0.12.0 python scripts/eval-browse.py \
  --questions samples/evals/codec/questions.json --cases 1 3 5 8 10 --offset 2 \
  --site javadoc=.dev/eval-codec/javadoc --site indexed=.dev/discovery-indexed/codec \
  --site lean=.dev/discovery-lean/codec --site evidence=.dev/discovery-lean-evidence/codec \
  --output .dev/041.json
```

With the literal queries Luna used successfully in run 038 for Base64, Hex and the Soundex setter, the enriched index can expose all required evidence in the first 1,800-character view of that file for all three declarations. The original index required a follow-up read in those three cases. This offline check establishes what the new rows contain. Only a model-selected citation receives credit in run 041.

For a shipping implementation, the contract suffix belongs after the whole logical Markdown row. In the run 041 reconstruction, two Codec constructor summaries contain a code span across a physical newline. The experimental script inserted the suffix at the end of the first physical line for those rows. The upstream renderer prototype appends after the complete summary and preserves the original code span. Reproduce it by also applying [index-evidence.patch](experiments/index-evidence.patch) after the compact-entry patch, before building the experimental bundle. Its Codec site SHA-256 is `3a26f3bf172c76694571ef957c7783bb40dfc6a411247de121bab5ec8de2ac7b`. This candidate was built and frozen before any reserved-case run. The two affected overloads are `DecoderException(Throwable)` and `EncoderException(Throwable)`.

## Selective evidence on alphabetical Markdown rows

Run 042 changes only `index-all.md`. The candidate adds at most one documented field to an existing, overload-specific row. It prioritizes a complete deprecation reason (220 characters), supplementary prose for a field or enum constant (220 characters), then the documented condition for a single exception (160 characters). Longer fields stay at the exact declaration link. Ordinary summaries and canonical links remain in each row. The Codec index grows from 194,887 to 226,748 bytes. The broader evidence prototype from run 041 grew to 298,916 bytes and also used a compact HTML entry.

To reproduce, apply [index-evidence-selective.patch](experiments/index-evidence-selective.patch) after the production renderer patch in a scratch components checkout. Build and render the same Codec model using the commands above with the compact-entry patch omitted. Save the output to `.dev/discovery-markdown-042/codec`.

Run the frozen reader at `a32952f` with `--cases 1 3 5 8 10 --offset 0` and sites in this order: `javadoc=.dev/eval-codec/javadoc`, `indexed=.dev/discovery-indexed/codec`, and `selective=.dev/discovery-markdown-042/codec`. This repeats five development questions with Luna low. For a reserved-case run, require more grounded answers, fewer total model tokens and shorter total wall time than stock Javadoc, plus at least as many grounded answers as the shipped Doclet.

The candidate grounded 3/5 versus 4/5 for Javadoc and 2/5 for the shipped index. It used 182,120 total model tokens and 62.93 seconds versus Javadoc's 384,158 and 98.52. Luna cited the enriched Hex exception and Soundex setter rows directly. It guessed the wrong Soundex constant on the behavior-only question without a citation. Three out-of-browser attempts are charged misses in the controls, two for shipped and one for Javadoc. The candidate missed the accuracy gate. The deployed renderer stays on the current index and the reserved questions remain available. [Run 042](runs/042-codec-selective-markdown.json)

## Behavior-focused Markdown across three models

Runs 043–045 apply [behavior-markdown.patch](experiments/behavior-markdown.patch) after the production renderer patch, with the compact-entry patch omitted. Only `index-all.md` and `llms.txt` differ from the shipped Codec site. The index adds short supplementary return behavior to eligible rows and puts the Base64 method's string return type, URL safety, lack of chunking and lack of padding together. The two Soundex constants retain their exact links and documented qualifications. The Markdown index and its link in `llms.txt` suggest searching by a distinctive word when the declaration name is unknown.

Run the previous command with `--model gpt-6-luna`, `--model gpt-6.2-sol` and `--model gpt-6.2-astra` in separate sequential runs. Use the same five development cases (1, 3, 5, 8, 10), stock Javadoc and shipped controls, and `--site behavior=.dev/discovery-markdown-043/codec`. Use low effort for all three. Model selection changes the CLI argument and archive metadata. Each arm gets the same browser, instructions, and six-action budget.

| Model, low effort | Site | Grounded, automatic | Grounded, reviewed | Total model tokens | Wall seconds |
| --- | --- | ---: | ---: | ---: | ---: |
| Luna | Stock Javadoc | 3/5 | 3/5 | 393,568 | 104.19 |
| Luna | Shipped Doclet | 2/5 | 2/5 | 290,517 | 90.82 |
| Luna | Candidate | 4/5 | 5/5 | 323,479 | 91.41 |
| Sol | Stock Javadoc | 4/5 | 5/5 | 130,702 | 57.68 |
| Sol | Shipped Doclet | 2/5 | 5/5 | 119,983 | 51.17 |
| Sol | Candidate | 4/5 | 5/5 | 143,144 | 59.24 |
| Astra | Stock Javadoc | 4/5 | 5/5 | 117,657 | 59.43 |
| Astra | Shipped Doclet | 4/5 | 5/5 | 96,673 | 47.04 |
| Astra | Candidate | 4/5 | 5/5 | 88,848 | 44.13 |

The reviewed grade accepts equivalent wording when the actual cited declaration establishes all conditions. On Luna, an out-of-browser attempt occurred in each control and counts as a charged miss. Each run's published observations and automatic grades remain in its archive. [Luna](runs/043-luna-codec-behavior.json) · [Sol](runs/044-sol-codec-behavior.json) · [Astra](runs/045-astra-codec-behavior.json) · [Citation reviews](reviews.json)

Run 046 freezes the same candidate for Luna on the five reserved cases (2, 4, 6, 7, 9) and rotates arm order with `--offset 1`. The sources, questions, and site digests are recorded in each archive.

The reserved Luna run grounded 4/5 with the candidate, 3/5 with the shipped site and 4/5 with stock Javadoc. The candidate used 258,283 total tokens and 71.67 seconds versus Javadoc's 424,223 tokens and 104.90 seconds. The candidate's sole miss was a charged out-of-browser stop on the ByteBuffer question. The shipped Base64 builder answer cited the default mode but omitted evidence that passing null selects it. The candidate failed the 100% gate, so the reserved repeat and promotion were skipped. [Reserved Luna run](runs/046-luna-codec-behavior-holdout.json)

### Where to cut turns while preserving grounding

Across the five development questions, the candidate took 21 Luna turns, 19 Sol turns and 12 Astra turns. Turns beyond the second on each question accounted for 153,335, 70,183 and 15,337 provider tokens respectively. These are observed costs, including some turns needed to find evidence. They do not estimate savings from deleting those turns.

- **Make the shortest route clear at the entry.** The Luna URLCodec trial spent 33.37 seconds and 136,445 input tokens moving through the full bundle and `llms.txt` before finding the type Markdown. Sol used the full bundle on Base64 and Soundex. Test more explicit HTML link titles that identify the alphabetical Markdown index as the declaration lookup and the full bundle as a bulk download. Keep both routes and their destinations.
- **Make one index result sufficient when the source is short.** The offline frozen grader finds complete evidence in one current index row for four of ten Codec questions. A fifth, Base64, has equivalent evidence on the row and passed citation review. The others need conditions omitted by the current prioritization. Test wording from whole source clauses and documented parameter notes. The ByteBuffer overload documents that all remaining bytes are consumed and `remaining()` becomes zero. The PercentCodec constructor documents the character in its Boolean parameter note. The Base64 builder needs both its decoding-only description and the null-reset parameter note. Preserve both safe-set predicates for URLCodec and the null outcome for Charsets. For a longer contract, keep the canonical link so readers can open the full declaration.
- **Measure each change independently.** Benchmark the clearer link titles and the evidence selection separately against the behavior candidate and stock Javadoc with the same reader. Require five grounded answers before comparing total tokens or wall time. Track whether the model finds and cites a complete row in its first lookup. Repeat the best candidate on fresh questions, since this Codec set has already informed the design. Report out-of-browser attempts as paid misses.

### Link labels versus fuller member rows

Run 047 compares stock Javadoc, the behavior candidate from run 043, and two isolated treatments. The labels treatment replaces two HTML head titles. It calls the Markdown index a declaration lookup and the aggregate file a bulk download. Its Markdown is byte-identical to the behavior candidate. The rows treatment keeps the original HTML metadata and extends eligible alphabetical Markdown rows with complete parameter notes and source paragraphs within a 520-character suffix budget. It retains every original summary and link. The Codec index increases from 231,752 to 315,815 bytes. The ByteBuffer and Base64 builder rows gain the missing details. The URLCodec safe-set paragraph still does not fit alongside the earlier notes.

Apply [behavior-markdown.patch](experiments/behavior-markdown.patch) after the production renderer patch, then apply either [declaration-link-labels.patch](experiments/declaration-link-labels.patch) or [complete-member-rows.patch](experiments/complete-member-rows.patch) to independent copies before building. Run Luna low with `--cases 1 3 4 7 8 --offset 2`. These five known Codec questions exercise behavior routing, the ByteBuffer and builder contracts, and URLCodec. Put the arms in the order Javadoc, behavior, labels, rows. The frozen reader and six-action budget are identical for all arms.

| Site | Grounded, reviewed | Total model tokens | Wall seconds |
| --- | ---: | ---: | ---: |
| Stock Javadoc | 4/5 | 379,322 | 98.49 |
| Behavior candidate | 3/5 | 261,591 | 73.72 |
| Clearer link labels | 3/5 | 252,326 | 72.06 |
| Fuller rows | 2/5 | 335,350 | 91.07 |

The labels arm never fetched the full bundle. Luna still missed the Base64 string method after searching for phrases that did not match the row. The fuller rows enabled a two-turn answer directly from the exact ByteBuffer row, down from four turns with the behavior candidate. The fuller rows also grounded the null-reset builder answer after a follow-up read of the type page, where the other generated arms abstained. They lost the Soundex and URLCodec groundings, and the resulting index was 36% larger. Neither treatment passed 5/5. The prototypes remain experimental. [Run 047](runs/047-codec-labels-vs-rows.json) · [Citation review](reviews.json)

### Proposed next experiment · link related operations from plausible search hits

In run 047, Luna searched for `URL-safe Base64 string` and reached a decoder that **accepts** a string. The question asks for an encoder that **returns** a string. That decoder is a reasonable search hit. Its alphabetical row gives the reader no direct route to the encoder. Both methods have full documentation and distinct canonical anchors.

Test one change to the run 043 behavior index. Append ordinary Markdown links to related operations on the same declaring type. Each link names the exact signature. The linked declaration supplies its own evidence. Preserve the alphabetical order and existing summaries. This hypothesis targets searches that land on a related operation. Empty literal searches are a separate failure mode.

**Offline feasibility check.** Split lower-camel method names into case-insensitive words, separating acronyms and digit runs. Remove the first word and an exact trailing sequence spelling the declared return type, if present. Group by declaring type and remaining word sequence, requiring at least two alphabetic words. Keep groups of two to four declarations with different leading words. Append links from each row to the members with a different leading word, in contract-file order. Reuse their exact index link labels and destinations. This rule uses declaration metadata alone. Similar names justify a navigation link and imply no shared behavior.

On Codec this changes 15 rows in six groups and grows the behavior index from 231,752 to 234,344 bytes (+1.1%). The same rule finds 13 groups in CommonMark, four in JCommander, one in Gson and zero in Runtime Kit. Examples include CommonMark fence getters and setters and Gson's `toJsonTree` and `fromJsonTree`. These counts measure applicability only.

From the Codec module entry, replaying `open` on the alphabetical index with either archived query `URL-safe Base64` or `URL-safe Base64 string` puts the exact string encoder link in the first 1,800-character view of the prototype. The behavior index shows that link for neither query. Following it once yields the canonical declaration and passes the frozen evidence check for return type, chunking and padding. Both sites still miss the literal `without padding`. The replay deliberately followed the target link to verify the route. A model must choose that link and cite the evidence to earn credit.

**Decision rule.** Compare stock Javadoc, the run 043 behavior index, and behavior plus related links on run 047's five development cases (1, 3, 4, 7 and 8). Use Luna low, the frozen reader and rotated arm order. Record the first search hit, whether Luna follows a related link, whether its citation grounds the exact overload, total provider input and output, and elapsed time. Five grounded answers are required to advance. Report tokens and time for every attempt. For a shipping decision, repeat the comparison on fresh questions from another library, with both a supported operation family and unrelated cases. Require full grounding on both independent passes and lower total tokens and wall time than stock Javadoc on each pass. Report accuracy ties as ties.

If the builder question still fails, isolate the next change there. Its structured record has the null-reset parameter note and `detailsOmitted: true`. The type Markdown also has the missing encoding qualification. Test making that omission and the exact Markdown fragment discoverable where the reader chose the record. Keep that follow-up separate so a gain can be attributed to its cause.

### Run 048 · related-operation links

The related index grounded 4/5. Citation review agreed with the automatic grade on all 15 trials. Luna followed zero of the added links. On the Base64 question it named the correct encoder from a decoder row and cited that row. The row links to the encoder but contains no evidence for its return type, padding or chunking. This counts as a miss. [Archived answers, observations and usage](runs/048-codec-related-operations.json)

| Site | Grounded | Model turns | Provider input | Provider output | Total tokens | Wall seconds |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Stock Javadoc | 3/5 | 22 | 358,056 | 1,137 | 359,193 | 88.44 |
| Behavior index | 3/5 | 23 | 358,249 | 1,316 | 359,565 | 97.91 |
| Related links | 4/5 | 21 | 408,613 | 1,402 | 410,015 | 94.12 |

| Case | Candidate's first search | Evidence used for the answer |
| --- | --- | --- |
| 1 · Base64 encoder | `Base64` in the HTML overview found the binary package description. | A subsequent `URL-safe` lookup showed the decoder's related links. Luna cited the decoder and stopped. |
| 3 · Soundex constant | `H and W` in `llms.txt` had no literal match. | The same search in the alphabetical index supplied the exact constant and its separator behavior. |
| 4 · ByteBuffer | `Hex.encodeHex(ByteBuffer)` found the exact index row. | Its original member link led to the zero-remaining-bytes guarantee. |
| 7 · Builder null reset | `Base64.Builder` found the type in `llms.txt`. | Luna opened the type via the overview and cited the decoding-only condition, default table and null-reset note. |
| 8 · URLCodec safe set | `URLCodec.decodeUrl` found the BitSet overload. | Its original member link led to both safe-set conditions. |

Javadoc incurred two charged out-of-browser misses, on Soundex and URLCodec. The extra grounded answer over the behavior control came from the existing Soundex row. These five development questions give no evidence that following a related link improved grounding. The candidate used 14.1% more total model tokens and 6.4% more wall time than Javadoc. The failed development gate ends this candidate before fresh questions or publication. All three arms grounded the builder question.

To reproduce, start with the run 043 behavior site and the stock Javadoc generated from the same sources. The snapshot builder reads the published declaration records. It changes only `index-all.md`. Across Codec, CommonMark, Gson and JCommander, the added links resolve to exact member anchors. Runtime Kit has no qualifying groups. [Experiment script](experiments/related-operations.py)

```sh
python3 docs/climb/experiments/related-operations.py \
  .dev/discovery-markdown-043/codec .dev/discovery-related-048/codec
uv run --no-project --with tiktoken==0.12.0 python scripts/eval-browse.py \
  --questions samples/evals/codec/questions.json --cases 1 3 4 7 8 --offset 0 \
  --site javadoc=.dev/eval-codec/javadoc --site behavior=.dev/discovery-markdown-043/codec \
  --site related=.dev/discovery-related-048/codec --output .dev/048.json
```

### Run 049 · citable rows for related operations

The candidate uses the same operation groups and method order as run 048. Each related operation appears as a nested Markdown bullet containing its own original alphabetical entry, including its overload link and available documentation. Every added row on Codec copies the target declaration's text. The index adds 20 rows beneath 15 methods and grows to 236,908 bytes, compared with 234,344 bytes for inline links and 231,752 for the behavior index.

The frozen browser attributes each nested bullet to its first link. Replaying the previous literal searches for `URL-safe Base64` and `URL-safe Base64 string`, and the matching-row search for `URL-safe`, displays the exact string encoder, return type, lack of chunking and lack of padding in the first index view. This verifies the opportunity to cite a single row. The live run starts at the HTML entry and lets Luna choose its own route.

The four arms share the reader, source fixture and six-action limit. The inline-links control isolates the effect of the new row format. The behavior control measures the effect of adding related operations at all. The untouched Javadoc is the external comparison. Rebuild the inline-links site as in run 048, then run the following commands.

```sh
python3 docs/climb/experiments/related-operations.py --evidence-rows \
  .dev/discovery-markdown-043/codec .dev/discovery-related-049/codec
uv run --no-project --with tiktoken==0.12.0 python scripts/eval-browse.py \
  --questions samples/evals/codec/questions.json --cases 1 3 4 7 8 --offset 1 \
  --site javadoc=.dev/eval-codec/javadoc --site behavior=.dev/discovery-markdown-043/codec \
  --site related=.dev/discovery-related-048/codec --site rows=.dev/discovery-related-049/codec \
  --output .dev/049.json
```

| Site | Grounded | Turns | Provider input | Provider output | Total tokens | Wall seconds |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Stock Javadoc | 3/5 | 29 | 629,556 | 1,593 | 631,149 | 131.96 |
| Behavior index | 2/5 | 16 | 217,082 | 806 | 217,888 | 64.00 |
| Inline related links | 4/5 | 20 | 339,451 | 1,300 | 340,751 | 95.20 |
| Citable related rows | 4/5 | 19 | 342,692 | 1,121 | 343,813 | 86.62 |

The row candidate used 45.5% fewer total tokens and 34.4% less wall time than Javadoc on this run. Against inline related links it took 9.0% less time and used 0.9% more tokens. Both generated variants grounded four answers, on different questions. Inline links grounded the Base64 encoder and missed Soundex. The row candidate grounded Soundex, ByteBuffer, the builder and URLCodec using existing documentation. The behavior control incurred two charged out-of-browser stops. All 20 trials count in the totals. Citation review agreed with the automatic scores. [Run archive](runs/049-codec-related-evidence-rows.json)

On Base64 the row candidate searched the index for `Base64`, found a builder description, and followed its type link to the top of `Base64.md`. Its final view showed `builder()` and four decoder overloads. Luna abstained with three navigation actions remaining. The string encoder never appeared on screen. In the inline-links control, Luna searched the index for `URL-safe Base64`, followed the encoder link on a decoder row and cited the exact signature, behavior and return description on the type page. No live answer cited an added nested row. The candidate failed the development gate and the experiment ended before fresh-question verification.

### Run 050 · distinct method names and compact symbols

This round tests the first screen of a type's Markdown page. Run 049 ended its encoder search at the top of `Base64.md`, where the glance section displayed a builder and four decoding overloads. The control is the run 049 site with citable related rows. The two candidates replace the glance section on types with more than eight distinct explicit method or function names. Each name appears once, in declaration order, linked to its first overload. A common return type appears only if every overload documents the same type. Each group of two or more shows its declaration count. A deprecation label applies only when every overload is deprecated. Exact signatures and full contracts remain in the member sections.

Both candidates change seven type pages and their copies in the Markdown bundle. All HTML, the alphabetical index, and `llms.txt` are byte-identical to the run 049 control. The text candidate uses words for returns, overload counts and deprecation. The symbols candidate uses `→`, `×N` and `🚫`, with a short legend on each changed page. All 143 method-name links have the same destination and order in both arms. Each destination resolves to an existing declaration. The first 1,800-character view of `Base64.md` shows the exact string encoder in both candidates, and its destination documents the return type and both behavior conditions.

**What the symbols cost.** These counts cover the complete seven glance sections, including links and legends, using `o200k_base`. Each individual substitution starts from the same text directory. The combined substitution reproduces the rendered symbol sections exactly. The original eight-entry glance sections on those pages cost 3,049 tokens. Listing more methods increases coverage and total section tokens. [Local token counter](experiments/score-glance-symbols.py)

| Directory notation | UTF-8 bytes | Tokens | Token change from text |
| --- | ---: | ---: | ---: |
| Words | 10,009 | 3,569 | — |
| Return arrow only | 9,592 | 3,597 | +28 |
| Overload count as ×N only | 9,654 | 3,475 | −94 |
| Deprecation emoji only | 9,946 | 3,600 | +31 |
| All three | 9,194 | 3,534 | −35 |

To reproduce, start with the run 043 renderer and apply [operation-glance.patch](experiments/operation-glance.patch) for the text candidate. Apply [operation-glance-symbols.patch](experiments/operation-glance-symbols.patch) on top for the symbols candidate. Build each renderer and render the same Codec model using the run 043 instructions, then run `related-operations.py --evidence-rows` on each site as in run 049. The commands below assume the output paths from this run.

```sh
uv run --no-project --with tiktoken==0.12.0 python docs/climb/experiments/score-glance-symbols.py \
  .dev/glance-050/text .dev/glance-050/symbols
uv run --no-project --with tiktoken==0.12.0 python scripts/eval-browse.py \
  --questions samples/evals/codec/questions.json --cases 1 3 4 7 8 --offset 2 \
  --site javadoc=.dev/eval-codec/javadoc --site rows=.dev/discovery-related-049/codec \
  --site text=.dev/glance-050/text --site symbols=.dev/glance-050/symbols --output .dev/050.json
```

| Homepage entry | Grounded | Turns | Provider input | Provider output | Total tokens | Wall seconds |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Stock Javadoc | 3/5 | 25 | 398,492 | 1,734 | 400,226 | 108.29 |
| Run 049 control | 2/5 | 22 | 343,899 | 1,179 | 345,078 | 90.18 |
| Method directory with words | 2/5 | 20 | 303,990 | 1,190 | 305,180 | 83.05 |
| Method directory with symbols | 2/5 | 18 | 298,812 | 998 | 299,810 | 80.20 |

All 20 attempts count. Citation review agreed with the automatic grades. The text arm grounded Soundex and URLCodec. The symbols arm grounded ByteBuffer and the builder. Across those two arms, zero of ten trials displayed a changed directory row. On Base64 the text arm opened the type with the literal search `without padding`, which returned an empty view. The symbols arm searched the global index and never opened the type. These observed totals cannot establish a causal saving from shorter notation. Both candidates missed the 5/5 development gate. [Homepage trials](runs/050-codec-glance-symbols.json)

**Direct type-page check.** To measure how a reader uses the directory once it reaches the type, start the same Base64 question on the canonical type page on each site. This is a separate one-question diagnostic. The driver changes the starting page, verifies the original reader, site and fixture hashes, and retains the same prompt, navigation actions, citation rubric and full site root. Site order is control, Javadoc, symbols, words. [Entry driver](experiments/type-entry.py)

```sh
type_page=org/apache/commons/codec/binary/Base64
uv run --no-project --with tiktoken==0.12.0 python docs/climb/experiments/type-entry.py \
  docs/climb/runs/050-codec-glance-symbols.json samples/evals/codec/questions.json 1 .dev/050b.json \
  --site rows .dev/discovery-related-049/codec "$type_page.md" \
  --site javadoc .dev/eval-codec/javadoc "$type_page.html" \
  --site symbols .dev/glance-050/symbols "$type_page.md" \
  --site text .dev/glance-050/text "$type_page.md"
```

| Base64 type-page entry | Grounded | Actions before answer | Total model tokens | Wall seconds |
| --- | ---: | ---: | ---: | ---: |
| Stock Javadoc | 1/1 | 1 | 22,401 | 7.07 |
| Run 049 control | 1/1 | 3 | 38,453 | 13.18 |
| Method directory with words | 1/1 | 1 | 22,723 | 10.14 |
| Method directory with symbols | 1/1 | 1 | 30,323 | 9.52 |

Both directories put the encoder link on the initial screen. Luna opened it as its first action and cited the exact declaration, including the padding and chunking conditions. Javadoc also took a single action. The previous Markdown took three searches. The symbols version used more total model tokens than words in this one paired task even though its Base64 glance section was one token smaller. Across the seven directories, overload-count notation was the only individual substitution that reduced encoded tokens after its legend. [Type-page trials](runs/050b-codec-glance-type-entry.json)

### Run 051 · offline full-text search and a Markdown term index

The existing search box ranks declaration names and context. This experiment indexes source descriptions, parameter notes, signatures, returns and exceptions at build time. A sparse inverted index stores document lengths and delta-coded document IDs with capped term frequencies. The generated search box keeps existing name matches first and fills remaining result slots with BM25 results. Both routes return exact declaration fragments. A query for `without X` can match a complete source sentence such as “No X is added.” Search vocabulary helps locate the source. The canonical overload supplies the evidence. The prototype uses no embedding model or remote search service.

**Using the documentation offline.** Extract the text-only edition and start at `llms.txt`. For a known name, use the alphabetical index. For a behavior, follow **Offline behavior search** to `assets/search/terms.md`. Find a distinctive word or indexed phrase, open its results, then open the exact overload and read its conditions. Each relative link resolves from the file containing it. All lookup pages are generated ahead of time. A consumer needs local file reading and literal text search. It can also scan a file it has already read.

For example, `no padding / without padding` lists `Base64.encodeBase64URLSafeString(byte[])` and the byte-array variant separately. The first declaration documents its string result, lack of chunking and lack of padding. In the final sample the lookup uses four files: `llms.txt`, the term directory, `assets/search/terms-27.md` and `org/apache/commons/codec/binary/Base64.md`. The term index groups up to 32 headwords per file and lists up to five declarations per headword. The final directory is 54,304 bytes and covers 1,499 term groups. It preserves hyphenated spellings such as `URL-safe` and `URL-safe Base64`. We verified all 6,926 generated term-index links and anchors. The ZIP contains `llms.txt` and 171 generated Markdown files plus the upstream license and notice in Markdown files. It is 358,936 bytes. It has no executable or database dependency.

A complete site also publishes `assets/search.mjs` and a lazily loaded `assets/full-text.js`. A consumer with Node can submit an arbitrary query using `node assets/search.mjs "without padding"`. It prints up to five JSON lines with owner, signature label, summary and canonical HTML and Markdown links. The same ranker powers the search box. A browser test opened the Codec site via `file://` with networking disabled, searched for the phrase, followed the first result and verified the exact target anchor. The index loaded on search, and focusing the search field loaded only the original name table. The Markdown-only export omits the CLI and its instructions.

**Offline retrieval.** Scoring uses the exact target type and overload, with each original fixture question submitted verbatim. The target appeared in the top three for all 31 existing questions. These are retrieval results on development fixtures. A grounded answer still requires selecting and citing supporting facts. The original name search had zero top-three hits for these complete questions.

| Fixture | Questions | Exact target at rank 1 | In top 3 | Index bytes, gzip | Warm median query |
| --- | ---: | ---: | ---: | ---: | ---: |
| Codec | 10 | 9 | 10 | 26,012 | 0.61 ms |
| CommonMark | 13 | 11 | 13 | 12,271 | 0.36 ms |
| JCommander | 8 | 8 | 8 | 5,673 | 0.19 ms |

The times measure the in-memory ranker in Bun after warm-up. Codec's uncompressed sidecar is 90,077 bytes. For the 16 distinct case/query pairs that returned an empty literal view in generated-site runs 047–050, the exact member was in the top three for 5 with name search, 9 with lexical full-text and 10 after normalizing absence terms. The specific query `without padding` moved the string overload from rank 27 to rank 1. Its byte-returning sibling is also valid for that short query. Both original source declarations remain available. [Per-query rankings](runs/051-offline-rankings.json) · [Measurement script](experiments/measure-full-text.mjs)

| Homepage entry, Luna low | Reviewed grounded | Total model tokens | Wall seconds |
| --- | ---: | ---: | ---: |
| Stock Javadoc | 1/5 | 400,629 | 99.23 |
| Run 049 Markdown | 3/5 | 165,733 | 47.28 |
| Search prototype | 3/5 | 476,269 | 96.84 |

The homepage benchmark uses the frozen literal reader. It cannot execute the JavaScript search. The prototype's Markdown also gives the two encoders a source-backed search alias. Luna used the alias in its actual index lookup and cited the correct overload. Both generated arms received a checksum-bound review for equivalent return wording. Out-of-browser attempts remain paid misses. This score misses the 5/5 gate. [Homepage archive](runs/051-codec-offline-search.json) · [Reviews](reviews.json)

Starting from the local CLI's result list on the same five questions, Luna grounded 4/5 in 172,614 tokens and 48.87 seconds, including Node startup and search. The driver submitted the full question verbatim. Luna chose which results to open and cite. It selected the genealogy Soundex constant whose documentation contradicts the requested behavior. This diagnostic bypasses homepage discovery. [CLI trials](runs/051b-codec-cli-entry.json) · [Driver](experiments/search-entry.py)

**Markdown-only trials.** Run 051c removes scripts, HTML, JSON, the CLI and the aggregate bundle from both sites and starts each session at `llms.txt`. The control retains the alphabetical index and the new absence aliases. The candidate adds a linked directory of terms and result pages. The control grounded 2/5 after citation review (245,496 tokens, 81.78 seconds). The candidate grounded 3/5 (332,681 tokens, 79.44 seconds). On Base64 it searched for `url-safe base64` and `url-safe`, spellings the initial tokenizer had split into separate words. A manual replay of `without padding` on that edition did reach the exact declaration. The subsequent spelling patch preserves source hyphenation without using fixture-specific words. Luna inference used the signed-in Codex account throughout. All documentation retrieval used local files. [Paired text-only trials](runs/051c-codec-markdown-entry.json) · [Export](experiments/markdown-edition.py) · [Driver](experiments/llms-entry.py)

**Reproduction.** Start with the run 043 behavior renderer. Apply [offline-full-text.patch](experiments/offline-full-text.patch), build the renderer **and its client assets**, render the original Codec model, then run `related-operations.py --evidence-rows` on the result. That is the immutable homepage candidate for run 051. The [sidecar patch](experiments/offline-full-text-sidecar.patch) separates postings from the name asset and builds the Node companion. Its Markdown matches the homepage candidate byte for byte. Apply the [term pages patch](experiments/offline-term-pages.patch) for 051c and the [spelling patch](experiments/offline-term-spellings.patch) for the final edition. Rebuild after each change using `bun run build` in `packages/apidocs`. Pass its `dist/render.js` and `dist/assets` to the renderer, apply the same related-rows script and run the export script for a text-only copy.

Run `measure-full-text.mjs` with Bun, passing the patched apidocs package directory, generated site root, fixture questions file, and optionally the run 047–050 archive paths for the Codec empty-query replay. Run the normal homepage benchmark on cases 1, 3, 4, 7 and 8 with arms in the table's order (`javadoc`, `rows`, `search`) and offset 1. The separate CLI and text-entry drivers accept that archive and verify reader and fixture digests.

In run 051d the revised Markdown-only edition grounded 2/5 in 239,970 total tokens and 57.53 seconds. Luna grounded the encoder by searching the alphabetical index, then finding `without padding` on its type page. It also grounded the builder. It abstained on Soundex and made two charged out-of-browser attempts. It did not open the new term directory on this pass. Deterministic local lookup verifies the directory's links, while the autonomous results show that choosing that route and the correct overload remains an open problem. The prototype stays experimental. [Final Markdown-only trials](runs/051d-codec-term-spellings.json)

The 120 repository eval tests pass. In the upstream scratch renderer, the final targeted suite had 102 passes, four skips and the same six failures seen in the prior control checkout. The inherited behavior patch also carries two strict TypeScript diagnostics on an optional throws entry. The renderer bundles built and the browser, CLI and pure-file checks ran against their generated output.

### Run 052 · site-specific offline embeddings

Can a reader find an exact overload when its question uses vocabulary outside the source description? We added a small JavaScript query encoder to the downloaded Markdown edition and measured retrieval across Commons Codec, CommonMark and JCommander. We wrote four paraphrases per library before scoring. They reuse the original target overloads and are development probes. Corpus extraction verifies that the public lexical postings match the source texts used to build the vectors. The vector builder receives only that corpus and its declaration table. [Questions](experiments/semantic/paraphrases.json) · [Build and reproduction](experiments/semantic/README.md)

At build time, the prototype averages pretrained word-piece embeddings, learns a projection from each library’s documentation and quantizes the word and declaration vectors to 16 or 32 signed bytes per vector. The query vocabulary includes the site’s words and up to two additional close teacher words per source word. The downloadable table contains everything needed to encode a new query. At runtime, JavaScript looks up known query words, sums their vectors, normalizes and ranks declarations by cosine similarity. A query with no known words yields no dense results. Hybrid search combines the first 40 lexical and dense hits with equal-weight reciprocal rank fusion. [Pinned teacher](https://huggingface.co/minishlab/potion-base-2M/tree/389b9f64be5aa4ae7a6bc6fe95ef20ce485ae5da) · [Encoder](experiments/semantic/encoder.mjs)

| Retrieval mode | Original top 1 / 3 / 5, of 31 | Paraphrase top 1 / 3 / 5, of 12 |
| --- | ---: | ---: |
| Run 051 lexical | 28 / 31 / 31 | 3 / 6 / 7 |
| 16-dimensional dense | 16 / 22 / 25 | 1 / 2 / 2 |
| Lexical + 16-dimensional dense | 24 / 29 / 31 | 3 / 4 / 4 |
| 32-dimensional dense | 20 / 30 / 31 | 2 / 2 / 3 |
| Lexical + 32-dimensional dense | 28 / 31 / 31 | 3 / 5 / 7 |

The correct overload for “no trailing equals signs or line breaks” appeared at dense rank 25 and outside the lexical and hybrid top 40. Hybrid search moved the Soundex question about repeated consonants from 17th to 4th, but moved the question about changing a Soundex key’s length from 3rd to 17th. None of the five rankings found the JCommander target for a user-supplied option versus its default in the top 40. Keep lexical search as the preferred experimental entry. The small vectors retrieved some missed declarations, but equal-weight fusion lost a top-three paraphrase hit overall. These counts measure exact-declaration retrieval. Run 052 has no answer trials, model-token measurements or end-to-end timing. [Per-query ranks and timings](runs/052-site-embeddings.json)

| Library | Indexed entries | Query vocabulary | 32D index bytes | Gzip bytes | Warm dense median / p95 |
| --- | ---: | ---: | ---: | ---: | ---: |
| Commons Codec | 1,014 | 2,510 | 147,432 | 121,839 | 0.125 / 0.171 ms |
| CommonMark | 661 | 1,599 | 94,353 | 79,242 | 0.075 / 0.084 ms |
| JCommander | 325 | 867 | 50,059 | 42,498 | 0.033 / 0.038 ms |

Size includes the query vocabulary, word vectors, scales and declaration vectors. Latency covers encoding and ranking after loading in Node on the development machine. The Codec demo combines the 32D table, executable search and the existing file-only Markdown term directory. All three CLI modes ran with OS network access denied. Offline Chromium and Node agreed on the top five for three nonempty queries and returned no hits for the empty query.

### Run 053 · discoverable offline search and contract sentences

The generator now publishes full-text and embedding search with each API site. From a cold start, the HTML head and footer, Markdown, and `llms.txt` lead to the local search guide. A text-only reader can search a Markdown table. Each matching line includes its declaration link and the words for which it ranked among the first three lexical or semantic results. A reader with a shell can query the same precomputed word lists using awk. For an arbitrary whole question, it can read two data files and run BM25 and cosine ranking in its own standard-library interpreter. The site supplies data and a readable example. A manifest lists the files and complete reference to keep before going offline. The generator's model vocabulary is bundled in the JAR. The published index includes only words from the library and their learned neighbors. [Search guide source](../../doclet/src/main/resources/dev/elide/apidocs/renderer/offline-search/guide.md) · [Model and license](https://huggingface.co/minishlab/potion-base-2M/tree/389b9f64be5aa4ae7a6bc6fe95ef20ce485ae5da)

**Controlled sentence ablation.** Start with the run 052 32-dimensional codebooks, query encoder, 31 fixture questions, 12 development paraphrases and lexical ranks. We verified the reconstructed declaration texts against run 052, then pooled the same source fields by sentence. Each hit maps back to its declaration, ranked by the best sentence cosine. All scores use exact type and overload. Grouping by sentence raised the vector count from 2,000 to 8,408 across the three libraries. For “no trailing equals signs or line breaks,” the correct Base64 method fell from dense rank 25 to outside the top 40. Keep one vector per declaration. [Frozen experiment](experiments/semantic/frozen-passages.mjs) · [Per-question ranks](runs/053-frozen-passages.json)

| Run 052 weights and query encoder | Original top 1 / 3 / 5, of 31 | Paraphrase top 1 / 3 / 5, of 12 |
| --- | ---: | ---: |
| Dense declaration | 20 / 30 / 31 | 2 / 2 / 3 |
| Dense best sentence | 19 / 29 / 30 | 0 / 2 / 2 |
| Lexical + declaration | 28 / 31 / 31 | 3 / 5 / 7 |
| Lexical + best sentence | 25 / 31 / 31 | 1 / 3 / 5 |

The shipping encoder uses a single 32-dimensional projection of the teacher and precomputes its candidate neighbor words once. Generators can then build sites offline with the same JavaScript runtime they already require. In a separate measurement using this encoder, the published whole-question BM25 had 30/31 original and 6/12 paraphrase top-three hits. Declaration cosine had 25/31 and 1/12. Best-sentence cosine had 26/31 and 1/12. The earlier experimental lexical implementation scored 31/31 and 6/12. The site exposes full-text and semantic rankings separately. These are development questions about three Java libraries. [Shipping-encoder ablation](runs/053-passages.json)

**Fresh client runs.** Each run starts from an isolated copy of the generated site. The prompt supplies an entry page and a question. We checked recorded tool calls separately from the model’s description of how it searched. Two five-question runs on Commons Codec used intermediate versions of the discovery guide. The final two probes used the inline Markdown result links. This is a tool-uptake experiment with normal client tools and a hosted model. Its token counts do not share the frozen reader's prompt or tools. [Recorded answers, calls, and usage](runs/053-agent-discovery.json) · [Reproduction driver](experiments/semantic/cold-start.py)

| Luna low, five Codec questions | Correct answer with exact declaration | Executed ranked lookup | Provider input / output | Wall seconds |
| --- | ---: | ---: | ---: | ---: |
| Start at llms.txt, no search direction | 5/5 | 0/5 | 402,252 / 1,965 | 59.60 |
| Start at index.html, request use of the published search | 4/5 | 3/5 | 637,884 / 2,824 | 82.24 |

In the directed run Luna selected the Soundex field whose documentation explicitly says H and W do not separate duplicate codes. It had executed a word lookup. In the five natural tasks Luna used ordinary text search and declaration pages. The different prompts, entry points and guide revisions preclude a causal token or wall-time comparison.

On the final site, a fresh Luna starting at `llms.txt` was asked to report the first lexical and semantic hit for the SHA3-384 factory question. Its prompt gave no commands, filenames beyond the entry, or tool configuration. It discovered the guide, ran the whole-question ranking procedure, and verified `DigestUtils.getSha3_384Digest()` at its declaration. The factory ranked first in BM25 and second in cosine. The first cosine hit was a constructor. Luna used 173,564 provider input and 1,613 output tokens over 36.98 seconds, including a read of the entire Markdown lookup. In the undirected final Base64 paraphrase it cited the right overload via ordinary Markdown (79,632 input, 368 output, 15.73 seconds). The Claude Code file-only smoke attempt stopped at its expired OAuth session before any site read. Autonomous Claude behavior remains unverified.

A separate OS-sandboxed run denied network access and filesystem writes and reproduced the SHA3-384 result with the public Python recipe. We resolved all 2,000 published target URLs and fragments in the three fixtures. The Javadoc smoke test exercises both published recipes and the Markdown links. Gradle and Maven consumer smoke tests check the generated indexes. The full JVM suite, repository eval tests and seven sample-site size budgets passed.

### Run 054 · whole-question search across Luna, Sol and Astra

We ran five Commons Codec questions (1, 3, 4, 7 and 8) once per model and condition, for 45 fresh, read-only Codex sessions. Every agent started at `index.html` with an isolated copy of its site, local file tools and the original question. We asked for a short supporting quotation and the exact relative declaration URL. Both free-navigation arms received the same prompt. The directed arm also asked the agent to run the site's full-text and embedding rankings on the whole question before verifying the source. Stock Javadoc and the generated site came from the same library version. The report records both site hashes. We rotated model and condition order within question and timed one process at a time. [Trial driver](experiments/semantic/trial-matrix.py) · [Reviewed answers, calls and measurements](runs/054-codec-cold-matrix.json)

| Model, low effort | Condition | Grounded | Input | Cached input subset | Output | Total tokens | Wall seconds | Queries returning both rankings |
| --- | --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| Luna | Stock Javadoc | 5/5 | 331,874 | 275,968 | 1,551 | 333,425 | 52.06 | — |
| Luna | Generated, free navigation | 4/5 | 366,852 | 310,272 | 1,729 | 368,581 | 56.14 | 0/5 |
| Luna | Generated, requested search | 5/5 | 936,294 | 809,344 | 6,947 | 943,241 | 169.49 | 2/5 |
| Sol | Stock Javadoc | 5/5 | 345,603 | 280,064 | 1,448 | 347,051 | 59.91 | — |
| Sol | Generated, free navigation | 5/5 | 386,375 | 317,696 | 1,573 | 387,948 | 57.76 | 0/5 |
| Sol | Generated, requested search | 5/5 | 642,811 | 579,584 | 2,914 | 645,725 | 100.69 | 5/5 |
| Astra | Stock Javadoc | 5/5 | 280,600 | 255,488 | 1,355 | 281,955 | 69.93 | — |
| Astra | Generated, free navigation | 5/5 | 376,731 | 301,696 | 1,603 | 378,334 | 78.61 | 0/5 |
| Astra | Generated, requested search | 5/5 | 553,050 | 436,864 | 1,890 | 554,940 | 97.57 | 5/5 |

Each row sums five independent CLI launches. Time starts after copying the site and includes process startup, local navigation, hosted inference, and the final answer. Provider input is cumulative across tool calls and includes cache hits. Output includes reasoning. Correctness required the documented behavior and a citation resolving to the exact declaration. We compared the quoted evidence with the fixture and the recorded tool outputs. All 45 agents gave the correct substantive answer. Luna's free-navigation answer on the builder linked to `#method-detail`, so it missed the grounding gate.

Across the models, free navigation used 1,134,863 tokens and 192.51 seconds for 14/15 grounded, versus 962,431 tokens and 181.90 seconds for 15/15 with stock Javadoc. Sol was 2.15 seconds faster on the generated site and used 40,897 additional tokens. No free-navigation agent executed the whole-question ranker. With the search request, all 15 answers were grounded, using 2,143,906 tokens and 367.75 seconds. Sol and Astra each returned both rankings on 5/5 tasks. Luna returned both on 2/5, produced empty results twice and verified one answer without observed ranked output. All five directed Luna runs count in the totals. These repeated development questions frequently name the class and method. One observation per model and condition on each question gives no estimate of run-to-run timing variance or accuracy on unfamiliar tasks.

To reproduce from the repository root, run the matrix driver with the generated site, stock site and a new scratch directory. The runner verifies the saved plan and site hashes on resume. It writes raw CLI events in the scratch directory for source and tool-use review.

```sh
python3 docs/climb/experiments/semantic/trial-matrix.py \
  .dev/search-053/published/codec .dev/eval-codec/javadoc .dev/repeat-054
```

### Runs 055–061 · output shaped for text search

Runs 062 to 064 supersede the generator described here: the complete glance rows, the `Cite:` lines and the published query-time search gave way to one line per declaration. The diagnosis, the HTML line breaks, `.ignore` and the landing page carry over. [Runs 062–064](#runs-062064--one-declaration-one-line)

**What run 054 was measuring.** The archived commands settle the reversal without another model call. Both free-navigation arms made the same 53 requests. The generated site cost 171,881 more input tokens, and tool output accounts for it: 2,311,290 bytes against 160,176. No agent browsed. Each listed the directory, then ran `rg` or `sed` over `index.html` and the type page it guessed from the question. The generated HTML was minified, so one match returned the page: `index.html` was a single 69,683-character line, `Base64.html` had lines of 36,083, and `api.json` was one line of 1.85 MB. Stock Javadoc's longest line in those sessions was 1,353 characters. Every request also resends the harness context, 16,544 tokens when measured with a one-word prompt in either site's directory. [Cost model](eval/README.md#where-the-tokens-go)

In sequence 31 the exact anchor was on screen. The first 3 KB of Luna's result held the Markdown glance link and `<a id="setDecodeTableFormat(…)">`. Luna cited the HTML page with `#method-detail`, an id that the generated page does not have and stock Javadoc does. In sequence 7 the published ranking command could not start: zsh needs a temporary file for a here-document and the sandbox is read-only. Luna's one-line rewrite doubled a backslash in the token pattern, so both lists came back empty. Across runs 054 to 061, none of the 95 free-navigation sessions on a generated site opened the search guide, the search data or `llms.txt`.

**What changed in the generator.** The renderer's runner now shapes its output after rendering, so Javadoc, Gradle, Maven and Dokka builds all receive it. [Shaping pass](../../doclet/src/main/resources/dev/elide/apidocs/renderer/offline-search/grep.mjs)

- **Line-oriented HTML.** A line ends inside the opening tag of each block element, where white space is never content. The longest line across 298 pages of three libraries is 2,774 characters, and stripping the breaks restores the original bytes.
- **A citable address beside the text.** Under each member's Markdown anchor, `Cite:` gives the HTML address relative to the site root.
- **Complete rows.** "API at a glance" lists every documented member on one line with its signature, behavior, parameters, result, exceptions and address. A description over 700 characters keeps its first sentence and its highest-IDF sentences in source order.
- **One copy per search.** A root `.ignore` keeps recursive `rg`, `ag` and `fd` out of the bundles and, where Markdown twins exist, out of the HTML pages. A named file is still searched. Codec's listing drops from 12,682 bytes to 6,137; stock's is 8,620.
- **A lighter landing page** for modules with more than 32 types. `index.html` lists each package's types as links by name and `index.md` names them; signatures and summaries stay on the package pages. Codec's `index.html` drops from 69,700 bytes to 26,400 and `index.md` from 17,480 to 3,844. Stock's `index.html` is 5,273.
- **A ranking command that runs in a read-only sandbox.** The guide passes the program with `-c` instead of a here-document.

Two ideas were built and removed. Complete rows in `index-all.md` returned every declaration a second or third time when an agent searched the page and the index together (run 056, question 1: five commands and 148,402 tokens). Alias terms from the embedding vocabulary would have added almost nothing: its neighbor lists for Codec's words are inflections such as `chunk`/`chunks`.

**Trials.** Each session is a fresh read-only Codex process at low effort, starting at `index.html` with the prompt of run 054, one process at a time. Grading is automatic and reproduces the 45 reviewed verdicts of run 054. Tokens are provider input including cache hits plus output. [Protocol and scripts](eval/README.md)

| Run | Library, model | Site | Grounded | Commands | Total tokens | Wall seconds |
| --- | --- | --- | ---: | ---: | ---: | ---: |
| 057, 058 | Codec, Luna, two repeats | Stock Javadoc | 9/10 | 28 | 774,103 | 113.37 |
| 059 | Codec, Luna, two repeats | Run 059 generator | 10/10 | 27 | 755,396 | 116.85 |
| 058 | CommonMark, Luna | Stock Javadoc | 5/5 | 13 | 332,203 | 49.89 |
| 059 | CommonMark, Luna | Run 059 generator | 5/5 | 10 | 281,962 | 44.51 |
| 058 | JCommander, Luna | Stock Javadoc | 5/5 | 13 | 330,973 | 50.44 |
| 059 | JCommander, Luna | Run 059 generator | 4/5 | 8 | 234,969 | 41.49 |
| 060 | Codec, Sol | Stock Javadoc | 5/5 | 11 | 306,938 | 55.69 |
| 060 | Codec, Sol | Run 059 generator | 5/5 | 11 | 341,854 | 55.37 |
| 060 | Codec, Astra | Stock Javadoc | 5/5 | 13 | 327,164 | 70.35 |
| 060 | Codec, Astra | Run 059 generator | 5/5 | 12 | 311,951 | 64.88 |

Run 060 is paired: both sites alternate in one run. Run 059 ran its generator alone, 30 to 60 minutes after the stock sessions of runs 057 and 058, so its wall times are a same-day comparison and not a paired one. Codec uses questions 1, 3, 4, 7 and 8, CommonMark 2, 3, 5, 9 and 12, and JCommander 1, 2, 3, 5 and 8. The CommonMark and JCommander questions were chosen before any session and played no part in shaping the generator; earlier experiments had used them.

The JCommander miss is a session in which Luna ran no command and said it had no way to read files. Two more such sessions occurred later in the day on an unshipped variant. The site cannot have caused them: the agent had seen none of it, and the starting context is the same 16,544 tokens in a stock and a generated directory. On the 19 questions both Luna arms attempted, the run 059 generator grounded 19/19 against 18/19, with 45 commands against 52, 1,255,679 tokens against 1,382,235 (9.2% fewer), 5,722 output tokens against 6,035 and 199.31 s against 204.46. Stock's miss is a correct answer whose citation fragment began with an encoded `#`.

**Reading the result.** For Luna the run 059 generator needs fewer commands than stock Javadoc and spends fewer tokens on every library; wall time follows the command count and is ahead on CommonMark and JCommander, behind by 3% on Codec. Astra is ahead on all three measures. Sol is level on commands and time and spends 11% more tokens: it reaches stock's two-command floor already, and its broad searches of `index.html` return more from the generated page's head and type links than from stock's 5 KB page. The gains are in the range the cost model allows. A session at the two-command floor costs about 55,000 tokens on either site, against stock's Luna average of 71,864.

The same question on the same site does not take the same number of commands twice: stock question 8 took Luna 3, 2, 3, 3 and 3 commands in runs 054 to 058. One command is about 20,000 tokens, so a difference of one command in five sessions is noise. The 20-question totals are the comparison to trust.

**Steps on the way.** Each row is five Codec questions on Luna, paired with stock Javadoc in the same run.

| Run | Generated site | Grounded | Commands | Total tokens | Wall seconds | Stock in the same run |
| --- | --- | ---: | ---: | ---: | ---: | --- |
| 055 | Line-oriented HTML, `Cite:` lines, complete rows in the index and the first eight glance rows | 5/5 | 14 | 422,145 | 60.03 | 5/5 after review, 14, 366,667, 56.63 s |
| 056 | 055 with the landing page's type list reduced to names | 5/5 | 14 | 416,859 | 56.88 | 5/5, 14, 381,158, 55.49 s |
| 057 | 056 with short index rows and HTML pages left out of recursive searches | 5/5 | 12 | 334,910 | 52.55 | 4/5, 14, 388,957, 57.38 s |
| 058 | Repeat of 057 | 5/5 | 12 | 368,108 | 56.57 | 5/5, 14, 385,146, 55.99 s |

Run 059 added a complete row for every member, where 057 completed the first eight, and the lighter Markdown landing page. On the same 20 questions the 057 generator used 45 commands and 1,290,868 tokens, the 059 generator 45 and 1,272,327; the replay showed the anchor and deciding clause on screen in 10 of 15 recorded sessions against 7. Run 061 removed the type links from the landing page. Sol's tokens fell to 326,344, and Astra then needed a third command in four of five sessions (14 commands, 371,007 tokens) because its first search of `index.html` for the class no longer found a link. The type links stayed.

Coarser HTML lines, with each member's signature and prose directly under its `id`, were tested with the replay alone: 25 of 40 recorded sessions reached the evidence against 26, for 9% more bytes. They were not built into a trial.

**Reproduce.**

```sh
R=doclet/src/main/resources/dev/elide/apidocs/renderer
node $R/runner.mjs --bundle $R/render.js --assets $R/assets \
  --model .dev/search-053/published/codec/api.json --out .dev/repeat-059/codec
python3 docs/climb/eval/replay.py javadoc=.dev/eval-codec/javadoc \
  shipped-053=.dev/search-053/published/codec candidate=.dev/repeat-059/codec
python3 docs/climb/eval/live.py .dev/repeat-059-trial javadoc=.dev/eval-codec/javadoc candidate=.dev/repeat-059/codec
```

The first command rebuilds the Codec site from its model in under a second; its hash matches `.dev/grep-059/codec`. The second costs nothing. The third starts ten sessions. [Archives](runs/) are named by run number; each records its site hashes, commands, answers and usage.

### Runs 062–064 · one declaration, one line

**The change.** A text search returns lines, so the unit a reader retrieves from a Markdown page is one line. In runs 057 to 061 the generator added a complete row for each member above the full section, which put every declaration on the page twice. Traces showed the cost: after finding the row, Luna spent two more commands locating and reading the section below it (Codec question 1, run 059: four commands, 103,644 and 117,184 tokens), and a broad search returned both copies.

The generator now writes each member section as one line and drops "API at a glance". The line holds the anchor, signature, version and deprecation notes, every sentence of the description, parameters, result, exceptions and the address to cite. Example code and tables follow it as blocks. Links to other pages become their labels on these lines. Across the 1,720 members of Codec, CommonMark and JCommander, the only words removed are the `java` tags of the signature fences; all 1,720 stated addresses resolve to an id in the HTML page. Codec's Markdown pages total 913 KB, against 1,217 KB as rendered and 1,614 KB with the rows of run 059.

The query-time search is no longer published. No session used it, and it shipped a 1.3 MB vocabulary in the JAR. Its sources are kept in [experiments/offline-search](experiments/offline-search/README.md). On the landing page of a large module, a type's name is now the link's own text, as in stock Javadoc; run 063 showed Astra's pattern for the class link (`href="…">Hex`) failing on a name wrapped in `<code>`.

**Trials.** All runs are paired: both sites alternate within one run, at low effort, with the protocol of runs 055 to 061. A session in which the agent ran no command is now kept and rerun, because it says nothing about either site. That happened five times in the 40 Luna sessions: three times on stock Javadoc, one session twice, and twice on the generated sites.

| Run | Library, model | Site | Grounded | Commands | Total tokens | Output tokens | Wall seconds |
| --- | --- | --- | ---: | ---: | ---: | ---: | ---: |
| 062 | Codec, Luna, two runs | Stock Javadoc | 10/10 after review | 25 | 693,099 | 3,095 | 106.54 |
| 062 | Codec, Luna, two runs | Generated | 10/10 | 24 | 680,530 | 3,262 | 107.75 |
| 062 | CommonMark, Luna | Stock Javadoc | 5/5 | 14 | 369,937 | 1,433 | 52.01 |
| 062 | CommonMark, Luna | Generated | 5/5 | 11 | 312,858 | 1,319 | 48.47 |
| 062 | JCommander, Luna | Stock Javadoc | 5/5 | 12 | 311,850 | 1,373 | 49.12 |
| 062 | JCommander, Luna | Generated | 5/5 | 10 | 272,219 | 1,240 | 45.19 |
| 062 | All three, Luna | Stock Javadoc | 20/20 after review | 51 | 1,374,886 | 5,901 | 207.67 |
| 062 | All three, Luna | Generated | 20/20 | 45 | 1,265,607 | 5,821 | 201.41 |
| 063 | Codec, Sol | Stock Javadoc | 5/5 | 11 | 308,889 | 1,412 | 58.70 |
| 063 | Codec, Sol | Generated, run 062 build | 5/5 | 13 | 372,252 | 1,534 | 59.38 |
| 063 | Codec, Astra | Stock Javadoc | 5/5 | 10 | 289,069 | 1,321 | 63.14 |
| 063 | Codec, Astra | Generated, run 062 build | 5/5 | 11 | 309,936 | 1,416 | 73.05 |
| 064 | Codec, Sol | Stock Javadoc | 5/5 | 12 | 334,669 | 1,420 | 59.67 |
| 064 | Codec, Sol | Generated, run 064 build | 5/5 | 11 | 322,497 | 1,356 | 61.23 |
| 064 | Codec, Astra | Stock Javadoc | 5/5 | 13 | 345,919 | 1,487 | 72.55 |
| 064 | Codec, Astra | Generated, run 064 build | 5/5 | 10 | 292,225 | 1,283 | 62.65 |

The run 064 build differs from the run 062 build in one file per site, `index.html`, where each type link lost its `<code>` wrapper. The Luna rows were measured on the run 062 build. The one automatic miss in run 062 is stock Javadoc's answer to Codec question 8, which states both conditions and cites the exact fragment; the pattern expects both sentences of the clause.

**Reading the result.** Over 20 paired questions Luna needs 45 commands on the generated sites against 51, and spends 7.9% fewer tokens and 3.0% less time. The gain is on CommonMark and JCommander (15.4% and 12.7% fewer tokens, 6.8% and 8.0% less time). Codec is level: one command fewer in ten sessions, 1.8% fewer tokens, 1.1% more time and 5.4% more output tokens.

Sol and Astra split by run. On the run 062 build both lost: 13 commands against 11 and 11 against 10. On the run 064 build both took fewer commands and tokens than stock, and Astra reached the floor of two commands on every question; Sol was 2.6% slower. Taking each model's two runs together, Sol is at 24 commands and 694,749 tokens against 23 and 643,558, and Astra at 21 and 602,161 against 23 and 634,988. These models answer from stock Javadoc in 2.3 commands a question with about 3 KB of tool output a session. A generated site can match that and cannot do much better.

Two costs remain where the generated site is heavier than stock, and both are in the renderer's HTML.

- **The HTML route.** In about three sessions in ten Luna lists `*.html` explicitly and works in the HTML pages. A name there matches four lines per overload (summary row, id, anchor, signature), each carrying a span per token: `rg encodeHex Hex.html` returns 14,681 bytes against stock's 7,042. Two more line shapes were tried by replay and rejected: signature and prose directly under the id (25 of 40 sessions reached the evidence against 26, 9% more bytes), and a whole member per line (33 of 50 against 34, 25% more bytes).
- **The landing page.** `index.html` is 24,801 bytes for Codec against stock's 5,273; 8.4 KB of that precedes the content.

**Reproduce.**

```sh
R=doclet/src/main/resources/dev/elide/apidocs/renderer
node $R/runner.mjs --bundle $R/render.js --assets $R/assets \
  --model .dev/search-053/published/codec/api.json --out .dev/repeat-064/codec
python3 docs/climb/eval/replay.py javadoc=.dev/eval-codec/javadoc \
  shipped-053=.dev/search-053/published/codec now=.dev/repeat-064/codec
python3 docs/climb/eval/live.py .dev/repeat-064-trial javadoc=.dev/eval-codec/javadoc candidate=.dev/repeat-064/codec
```

The rebuilt site is byte-identical to `.dev/grep-064/codec`. On run 054's recorded commands the replay returns 446,689 bytes from it, against 4,229,938 from the run 053 site and 160,186 from stock Javadoc.

### Run 065 · the shaping moved into the renderer

Runs 055 to 064 shaped the renderer's output after the fact: a module called by the runner rewrote the rendered HTML and Markdown with patterns. That was a workaround for a missing checkout. The pinned renderer revision is on `origin/perf/apidocs-size` of `elide-dev/components`; with it fetched, `scripts/update-renderer` rebuilds the bundle byte for byte, and the changes now live in the renderer source through [renderer-contracts.patch](../../docs/climb/experiments/renderer-contracts.patch). The runner is the upstream file again and the post-render module is retired. [Retired module](experiments/post-render/README.md)

- **Markdown writer.** `memberMarkdown` writes each member as one line and no longer builds sections for a later pass to flatten. A parameter or result with no documentation is left to the signature, which removes 42, 419 and 289 "No description." entries from Codec, CommonMark and JCommander. A type in a parameter or result is one code span. `llms-full.txt` is written by the same function and has the same lines. Apart from those entries and the `java` fence tags, every word of the member documentation is still present, and all 1,720 addresses resolve.
- **HTML serializer.** `render` breaks lines as it serializes each page.
- **HTML weight, which a post-render pass could not touch.** A type page's head no longer lists member names; they put two long lines, the keywords and the JSON-LD graph, into every search for a member. A member's own link is a fragment, so the page's name no longer matches on every member. JSON-LD has one property per line. A member's summary sentence, held in an attribute of its row, is on a line of its own. `rg encodeHex Hex.html` now returns 10,498 bytes, against 14,681 in run 064 and 7,042 from stock.
- **Landing page.** The overview component lists type names as links for modules over 32 types, and the package name is its link's own text.
- **`.ignore`** is written by `render`.

**Trials.** Paired, low effort, the protocol of run 062.

| Library, model | Site | Grounded | Commands | Total tokens | Output tokens | Wall seconds |
| --- | --- | ---: | ---: | ---: | ---: | ---: |
| Codec, Luna, two runs | Stock Javadoc | 9/10 after review | 30 | 803,138 | 3,453 | 118.54 |
| Codec, Luna, two runs | Generated | 9/10 | 25 | 716,560 | 3,141 | 104.46 |
| CommonMark, Luna | Stock Javadoc | 4/5 | 13 | 356,836 | 1,456 | 51.95 |
| CommonMark, Luna | Generated | 5/5 | 12 | 318,297 | 1,223 | 46.51 |
| JCommander, Luna | Stock Javadoc | 5/5 | 12 | 331,555 | 1,481 | 51.50 |
| JCommander, Luna | Generated | 4/5 | 13 | 344,108 | 1,448 | 51.89 |
| All three, Luna | Stock Javadoc | 18/20 after review | 55 | 1,491,529 | 6,390 | 221.99 |
| All three, Luna | Generated | 18/20 | 50 | 1,378,965 | 5,812 | 202.86 |
| Codec, Sol | Stock Javadoc | 5/5 | 11 | 312,411 | 1,385 | 56.12 |
| Codec, Sol | Generated | 5/5 | 12 | 352,001 | 1,521 | 62.04 |
| Codec, Astra | Stock Javadoc | 5/5 | 12 | 328,069 | 1,401 | 71.34 |
| Codec, Astra | Generated | 5/5 | 11 | 309,676 | 1,396 | 68.17 |

For Luna the generated sites take 9% fewer commands, 7.5% fewer tokens, 9% fewer output tokens and 8.6% less time. Codec, level in run 062, is ahead on every measure here; JCommander, ahead in run 062, is one command behind. Both are within what one command in five sessions moves.

Four answers missed on review, two on each side. Three are correct answers with a citation that does not resolve: stock's Codec question 7 (the fragment begins with a space), stock's CommonMark question 9 and the generated site's JCommander question 3 (the page without its fragment, though the line Luna quoted states the address). The fourth is wrong: on the generated Codec site Luna inverted question 8's condition and supplied a quotation that is not in the reference. The correct sentence was in both of its tool results, at byte 9,919 of 20,256 and at byte 27,196 of 37,325; the second result began with the whole of `index.html`. Results of that size are clipped before the model reads them.

**Across runs.** Each generation of the generator was paired with stock Javadoc on the same 20 Luna questions, and the three generations agree.

| Model | Sessions | Site | Grounded, automatic | Commands | Total tokens | Wall seconds |
| --- | ---: | --- | ---: | ---: | ---: | ---: |
| Luna, runs 057–058, 062, 065 | 60 | Stock Javadoc | 55/60 | 160 | 4,303,694 | 643.36 |
| Luna, runs 057–058, 062, 065 | 60 | Generated | 58/60 | 140 | 3,935,440 | 601.78 |
| Sol, runs 060, 063, 064, 065 | 20 | Stock Javadoc | 20/20 | 45 | 1,262,907 | 230.18 |
| Sol, runs 060, 063, 064, 065 | 20 | Generated | 20/20 | 47 | 1,388,604 | 238.02 |
| Astra, runs 060, 063, 064, 065 | 20 | Stock Javadoc | 20/20 | 48 | 1,290,221 | 277.38 |
| Astra, runs 060, 063, 064, 065 | 20 | Generated | 20/20 | 44 | 1,223,788 | 268.75 |

Luna is 8.6% lower on tokens and 6.5% on time over 60 paired sessions, and Astra 5.1% and 3.1% over 20. Sol is 10% higher on tokens and 3.4% on time. Sol reaches stock's floor of two commands with about 4 KB of tool output a session; on the generated site its searches of `index.html` for `href=` or a package name return 5 to 16 KB, and a search for a member's `id` with eight lines of context stops short of the parameter notes, which stock prints within that distance.

**What is left.** Both items are in the renderer and can now be changed there.

- **The landing page.** `index.html` is 24.8 KB for Codec against stock's 5.3 KB. It costs Sol on every search of it, and it pushed the answer out of view in Luna's wrong answer above. Removing the type links helped Sol and cost Astra a command in run 061, because recursive searches no longer list HTML files and Astra then had no path to the class.
- **Lines per member in HTML.** A member's parameters, result and exceptions each take four lines. Written one block per line, a search for the member's `id` with a few lines of context would reach them, as it does in stock.

**Reproduce.**

```sh
git -C ../elide-components fetch origin
scripts/update-renderer ../elide-components   # rebuilds render.js from the pinned revision and the patch
R=doclet/src/main/resources/dev/elide/apidocs/renderer
node $R/runner.mjs --bundle $R/render.js --assets $R/assets \
  --model .dev/search-053/published/codec/api.json --out .dev/repeat-065/codec
python3 docs/climb/eval/live.py .dev/repeat-065-trial javadoc=.dev/eval-codec/javadoc candidate=.dev/repeat-065/codec
```

The rebuilt bundle is byte-identical to the one in `doclet/src/main/resources`, and the rebuilt site to `.dev/grep-065/codec`.

