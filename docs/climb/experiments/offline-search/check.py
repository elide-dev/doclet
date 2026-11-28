"""Check discovery and execute the published data-only recipes on Javadoc's smoke site."""
import json
from html import unescape
from html.parser import HTMLParser
from pathlib import Path
import re
import shlex
import subprocess
import sys
from urllib.parse import unquote

root = Path(sys.argv[1]).resolve()
page = root / "default-package/Example.html"


class SearchLink(HTMLParser):
    href = None

    def handle_starttag(self, tag, attrs):
        values = dict(attrs)
        if tag == "link" and values.get("rel") == "search":
            self.href = values["href"]


head = SearchLink()
head.feed(page.read_text())
guide = (page.parent / head.href).resolve()
relative = guide.relative_to(root).as_posix()
assert f"]({relative})" in (root / "llms.txt").read_text()
assert f"]({head.href})" in page.with_suffix(".md").read_text()
text = guide.read_text()

# A text search returns short lines: no page is one long line, and recursive tools skip the bundled copies.
assert max(map(len, page.read_text().splitlines())) < 4096
ignored = (root / ".ignore").read_text().splitlines()
assert "*.html" in ignored and "/api.json" in ignored and "!/search/offline-api.md" in ignored
# Each Markdown declaration states an address that resolves in the HTML page.
cited = re.findall(r"^Cite: `([^`\n]+)`$", page.with_suffix(".md").read_text(), re.M)
assert "default-package/Example.html#select(int,int,int,java.sql.Date)" in cited, cited
for href in cited:
    path, _, anchor = href.partition("#")
    assert f'id="{anchor}"' in unescape((root / path).read_text()), href
manifest = json.loads((guide.parent / "manifest.json").read_text())
for key in ("terms", "targets", "reference", "markdown", "lookup", "entry", "guide"):
    path = (guide.parent / manifest[key]).resolve()
    assert path.is_relative_to(root) and path.is_file(), key

# A text search matches a citable link on the same Markdown row, even in a file-only reader.
lookup = (guide.parent / manifest["markdown"]).read_text()
targets = [row.split("\t")[0] for row in (guide.parent / manifest["targets"]).read_text().splitlines()]
links = re.findall(r"\]\(<\.\./([^>]+)>\)", lookup)
assert links and len(set(links)) == len(links)
assert any("database" in row and "#select(int,int,int,java.sql.Date)" in row for row in lookup.splitlines())
for href in links:
    assert href in targets
    path, _, anchor = href.partition("#")
    doc = (root / path).resolve()
    assert doc.is_relative_to(root) and doc.is_file()
    if anchor:
        assert f'id="{unquote(anchor)}"' in unescape(doc.read_text()), href

# Run the fixed, reviewed recipe as published: one shell word, no temporary file. The question is an argv item.
command = shlex.split("python3 -I -S -c '" + text.split("python3 -I -S -c '", 1)[1].split("\n```", 1)[0])
assert command[:4] == ["python3", "-I", "-S", "-c"] and command[5:] == ["your question here"]
def query(question):
    result = subprocess.check_output([sys.executable, "-I", "-S", "-c", command[4], question], text=True, cwd=root)
    return dict(json.loads(line) for line in result.splitlines())

scores = query("database date")
assert scores["full-text"][0].endswith("#select(int,int,int,java.sql.Date)"), scores
assert scores["semantic"] and all(href in targets for href in scores["semantic"])
assert query("jjjjzzzzzqqqq") == {"full-text": [], "semantic": []}


# Exercise the ordinary shell lookup as published, retaining both ranking labels and exact URLs.
awk = text.split("awk -F ", 1)[1].split("\n```", 1)[0]
command = shlex.split("awk -F " + awk)
command[command.index("word=encoding")] = "word=database"
hits = subprocess.check_output(command, cwd=root, text=True).splitlines()
assert hits[0].startswith("full-text 1 ") and hits[0].endswith("#select(int,int,int,java.sql.Date)")
assert any(hit.startswith("semantic 1 ") for hit in hits)
