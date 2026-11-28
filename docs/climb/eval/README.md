# Cold-agent eval

Two scripts measure what an unconfigured coding agent pays to answer an API question from a generated site, against stock Javadoc for the same library. Run both from the repository root.

| Script | Model calls | Time | Answers |
| --- | --- | --- | --- |
| [replay.py](replay.py) | none | about 3 s | What would the commands agents already ran have returned from this build? |
| [live.py](live.py) | one fresh session per question and site | about 11 s and 55,000 to 85,000 provider tokens per session | Does a real agent ground the answer, and in how many commands, tokens and seconds? |

Iterate with the replay. Spend model calls when the replay says a build is worth confirming.

## Where the tokens go

In run 054 both free-navigation arms made the same 53 requests. The generated site still cost 18% more input, and all of it came from tool output: 2.3 MB against 160 KB. Each request resends the harness context: 16,544 tokens with a one-word prompt in either site's directory, about 17,500 once the question and the agent's own messages are included. A session's input is close to

    17,500 × (commands + 1) + tool output carried forward

A site controls two terms: how many commands the agent needs, and how many bytes each command returns. Stock Javadoc spends 97% of its input on the fixed term. A generated site wins on tokens by saving commands, and only if its output stays as small as stock's.

This bounds the result. Luna averages 2.6 to 2.7 commands a question on stock Javadoc, and a listing followed by one search is the practical floor, so a perfect site reaches about 1.2 times stock's answers per token under this protocol. A fivefold gain cannot come from the site alone; it would need a harness with a smaller fixed context or an agent that answers from its first command.

## Replay

```sh
python3 docs/climb/eval/replay.py javadoc=.dev/eval-codec/javadoc \
  shipped=.dev/search-053/published/codec candidate=path/to/new/site
```

The replay reads a trial archive, runs every recorded command against a private copy of each site, and reports the bytes returned, the longest line, how many results exceed the assumed visible window, and the step at which the exact anchor and the fixture's deciding clause were both on screen. Commands recorded on stock Javadoc replay against the site labeled `javadoc`; commands recorded on a generated site replay against every other label. Pass `--trace` more than once to pool archives, including `results.json` files written by `live.py`. Only read-only text tools run (`rg`, `sed`, `head`, `cat` and similar); anything else keeps its recorded size.

Read it as a regression check on output size and on whether the evidence is reachable. It cannot predict which command an agent chooses next, so a build that changes what agents see first needs a live run. Recursive `rg` prints files in a nondeterministic order, which moves the visibility columns by a session or so between runs.

To rebuild a site from an existing model in under a second:

```sh
R=doclet/src/main/resources/dev/elide/apidocs/renderer
node $R/runner.mjs --bundle $R/render.js --assets $R/assets \
  --model .dev/search-053/published/codec/api.json --out path/to/new/site
```

## Live

```sh
python3 docs/climb/eval/live.py .dev/trial-NNN javadoc=.dev/eval-codec/javadoc candidate=path/to/new/site
```

Each session is a fresh read-only Codex process in a private copy of one site, starting at `index.html` with the prompt of run 054. Sites alternate within a question and the first site rotates; one process runs at a time so wall time is comparable. Defaults are Luna at low effort and Codec questions 1, 3, 4, 7 and 8. Use `--fixture` and `--cases` for another library, `--model` for Sol or Astra, and `--repeats` for independent repeats. A work directory records its plan and site hashes, resumes unfinished sessions, and refuses to continue if a site changed.

Grading is automatic. An answer is grounded when it matches the fixture's answer pattern or quotes its deciding clause, and cites the exact declaration: the right page, HTML or Markdown, with the exact fragment. The grader reproduces all 45 reviewed verdicts of run 054. It is strict about fragments, so read the printed misses; a malformed fragment on a correct answer is a real grounding miss, and a paraphrase the patterns do not cover needs a reviewer.

A session in which the agent runs no command is a refusal by the model and says nothing about the site. `live.py` keeps its transcript, runs the session again (twice at most), and counts it in the last column; its 16,600 tokens are not in the totals. Luna did this in about one session in eight on the afternoon of run 062, on both sites.

`summary.py` pools any number of archives into one table, for example the four Luna archives of run 062.

One session per question is a noisy observation. Whether Luna needs two commands or three on the same question and site changes from run to run, and one extra command is about 25,000 tokens. Compare totals over at least ten paired sessions, report commands alongside tokens, and treat a difference of one command in five sessions as noise.
