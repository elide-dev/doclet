"""Check that a text search of Javadoc's smoke site returns short, complete, citable lines."""
from html import unescape
from pathlib import Path
import re
import sys

root = Path(sys.argv[1]).resolve()
page = root / "default-package/Example.html"
markdown = page.with_suffix(".md").read_text()

# No HTML page is one long line, and recursive search tools skip the copies of the pages.
for html in root.rglob("*.html"):
    assert max(map(len, html.read_text().splitlines())) < 4096, html
ignored = (root / ".ignore").read_text().splitlines()
assert "*.html" in ignored and "/api.json" in ignored and "/llms-full.txt" in ignored, ignored

# A word from one overload's summary matches one line, and that line leads the declaration: anchor, signature,
# first sentence and the address to cite. The rest follows a sentence per line.
hits = [line for line in markdown.splitlines() if "database" in line]
assert hits == ['<a id="select(int,int,int,java.sql.Date)"></a>`public void select(int a, int b, int c, Date date)`. '
                "Selects a database date. Cite: `default-package/Example.html#select(int,int,int,java.sql.Date)`"], hits
assert "## API at a glance" not in markdown and "```java\npublic void select" not in markdown

# Every stated address resolves to an id in the HTML page, on every Markdown page of the site.
cited = [href for md in root.rglob("*.md") for href in re.findall(r"Cite: `([^`\n]+)`$", md.read_text(), re.M)]
assert "default-package/Example.html#select(int,int,int,java.util.Date)" in cited, cited
for href in cited:
    path, _, anchor = href.partition("#")
    # Pages are minified: an id's value is quoted only where HTML needs it.
    assert re.search(rf'id="?{re.escape(anchor)}"?[\s>]', unescape((root / path).read_text())), href
