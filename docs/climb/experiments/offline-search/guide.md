# Search this API offline

Use the local indexes to find a declaration by behavior or name. Start with full text for identifiers and exact conditions. Compare the semantic results for unfamiliar wording. Open the exact overload and read its conditions before citing it.

**Markdown only.** Find a distinctive word in the [term lookup](term-lookup.md). Each matching line includes a declaration link and the terms for which it ranked in the top three for full text or embeddings. Open that link to verify the contract.

**Fast lookup with file tools.** Find a lower-case query word in [lookup.tsv](lookup.tsv). Each row gives the three best full-text and three nearby embedding matches as one-based line numbers in [targets.tsv](targets.tsv). Read those lines and open their first field relative to the site root. Try two distinctive words and look for a shared target. On larger sites the single-word semantic lookup uses a shortlist.

With a shell, this standard command looks up a word in both indexes and prints the candidate declarations. Run from the directory containing `llms.txt`. Substitute one lower-case word for `encoding`.

```sh
awk -F '\t' -v word='encoding' '
  NR==FNR { path[FNR]=$1; next }
  FNR>1 && $1==word {
    for (col=2; col<=3; col++) {
      n=split($col, lines, " ")
      for (rank=1; rank<=n; rank++)
        print (col==2 ? "full-text" : "semantic"), rank, path[lines[rank]]
    }
    exit
  }' search/targets.tsv search/lookup.tsv
```

**Saving a hosted reference for offline use.** The [manifest](manifest.json) lists the local files for search. While connected, save its entry, guide, indexes, and [complete Markdown reference](../llms-full.txt) with their relative paths. All manifest paths are relative to the manifest. Target URLs are relative to its base. Each target page is marked in the reference by `<!-- path/to/Page.md -->`. When only HTML pages are published, look for the matching `.md` marker. Open only targets under this reference root.

**Rank a whole question.** The following Python 3 standard-library example reads [terms.jsonl](terms.jsonl) and the targets. Run it from the directory containing `llms.txt`, passing the question as the last argument. Keep the question in the argument and the program fixed. The command creates no file, so it also runs in a read-only sandbox. The only inputs from the site are JSON and signed 32-byte vectors. The output shows separate top-five full-text and semantic lists for comparison.

```sh
python3 -I -S -c '
import base64, collections, json, math, re, struct, sys, unicodedata
def rows(name):
    with open("search/" + name + ".jsonl", encoding="utf-8") as f:
        yield from map(json.loads, f)
def vector(encoded):
    return struct.unpack("32b", base64.b64decode(encoded, validate=True))
query = re.sub(r"([A-Z])([A-Z][a-z])", r"\1 \2", sys.argv[1])
query = re.sub(r"([a-z0-9])([A-Z])", r"\1 \2", query)
words = collections.Counter(re.findall(r"[^\W_]+", unicodedata.normalize("NFKC", query).lower()))
lexical, dense = collections.Counter(), {}
q = [0.0] * 32
for word, hits, _, scale, encoded in rows("terms"):
    if word in words:
        lexical.update(dict(hits))
        for i, value in enumerate(vector(encoded)):
            q[i] += value * scale * words[word]
targets = {}
with open("search/targets.tsv", encoding="utf-8") as f:
    declarations = [line.rstrip("\n").split("\t") for line in f]
for line, (href, encoded) in enumerate(declarations, 1):
    targets[line] = href
    if any(q):
        v = vector(encoded)
        norm = math.sqrt(sum(x*x for x in v))
        if norm:
            dense[line] = sum(a*b for a,b in zip(q, v)) / norm
for mode, scores in [("full-text", lexical), ("semantic", dense)]:
    hits = sorted(scores, key=lambda i: (-scores[i], i))[:5]
    print(json.dumps([mode, [targets[i] for i in hits]], ensure_ascii=True))
' 'your question here'
```

Full-text weights are BM25 contributions multiplied by 1000 and rounded. Sum once per distinct query term. Query embeddings sum scaled signed int8 word vectors, including repeated words. Rank by cosine similarity. The common query norm cancels during ranking. Each target has one signed int8 declaration vector. An unknown query word contributes zero. [Model license](LICENSE.txt)
