"""Export llms.txt and Markdown pages from a generated site, preserving relative paths."""
import argparse
from pathlib import Path
import shutil


def export(source, dest):
    if dest.exists() or source == dest or source in dest.parents:
        raise ValueError("Choose a new directory outside the source")
    for doc in source.rglob("*.md"):
        out = dest / doc.relative_to(source)
        out.parent.mkdir(parents=True, exist_ok=True)
        shutil.copyfile(doc, out)
    lines = []
    for line in (source / "llms.txt").read_text().splitlines():
        if line.startswith("Each page below is Markdown;"):
            line = "This offline edition contains Markdown pages. Open links relative to the file containing them."
        if line.startswith(("- For a full-question search in a complete local copy", "- [Declaration contracts](contracts.ndjson)",
                            "- [llms-full.txt](llms-full.txt)", "- [api.json](api.json)")):
            continue
        lines.append(line)
    (dest / "llms.txt").write_text("\n".join(lines) + "\n")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("source", type=Path)
    parser.add_argument("dest", type=Path)
    args = parser.parse_args()
    export(args.source.resolve(), args.dest.resolve())
