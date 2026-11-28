"""Count each notation change on actual generated directories, including each page's legend."""
import argparse
from pathlib import Path
import re

import tiktoken


def glance(page):
    heading = "## API at a glance\n\n"
    if heading not in page:
        return ""
    # The next block after the list is the breadcrumb paragraph.
    blocks = page.split(heading, 1)[1].split("\n\n")
    return "\n\n".join(blocks[:2] if blocks[0].startswith("→ return type") else blocks[:1])


def substitute(source, features):
    rows = source.splitlines()
    legend = []
    if "return" in features:
        legend.append("→ return type")
        rows = [line.replace(") returns `", ") → `") for line in rows]
    if "count" in features:
        legend.append("× overload count")
        rows = [re.sub(r" (\d+) overloads(?= deprecated$|$)", r" ×\1", line) for line in rows]
    if "deprecated" in features and any(line.endswith(" deprecated") for line in rows):
        legend.append("🚫 deprecated")
        rows = [line.removesuffix(" deprecated") + " 🚫" if line.endswith(" deprecated") else line for line in rows]
    return (" · ".join(legend) + "\n\n" if legend else "") + "\n".join(rows)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("text_site", type=Path)
    parser.add_argument("symbol_site", type=Path)
    args = parser.parse_args()
    encoding = tiktoken.get_encoding("o200k_base")
    pairs = []
    for file in args.text_site.rglob("*.md"):
        plain = glance(file.read_text())
        symbols = glance((args.symbol_site / file.relative_to(args.text_site)).read_text())
        if plain != symbols:
            pairs.append((plain, symbols))
    if not pairs:
        raise ValueError("No changed method directories")
    for features in ((), ("return",), ("count",), ("deprecated",), ("return", "count", "deprecated")):
        sections = [substitute(plain, features) for plain, _ in pairs]
        if len(features) == 3 and sections != [symbols for _, symbols in pairs]:
            raise ValueError("Combined substitution differs from the generated symbol site")
        size = sum(len(section.encode()) for section in sections)
        tokens = sum(len(encoding.encode_ordinary(section)) for section in sections)
        print(f"{','.join(features) or 'text'}: {size} bytes, {tokens} tokens")


if __name__ == "__main__":
    main()
