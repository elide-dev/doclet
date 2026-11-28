"""Build the related-operation Markdown index arm from a rendered behavior site."""
import argparse
from collections import defaultdict
import json
from pathlib import Path
import re
import shutil
from urllib.parse import unquote


WORD = re.compile(r"[A-Z]+(?=[A-Z][a-z]|\d|$)|[A-Z]?[a-z]+|[0-9]+|[A-Z]+")
ROW = re.compile(r"^- (\[`[^`\n]+`\]\(([^\s)]+)\)), method\b", re.MULTILINE)


def words(name):
    return [word.lower() for word in WORD.findall(name)]


def operation_groups(records):
    groups = defaultdict(list)
    for record in records:
        name = record["name"]
        if record["kind"] != "method" or not name[0].islower():
            continue
        tokens = words(name)
        if not tokens:
            continue
        verb, *stem = tokens
        result = words(record.get("returns", {}).get("type", ""))
        if result and stem[-len(result):] == result:
            stem = stem[:-len(result)]
        if sum(word.isalpha() for word in stem) >= 2:
            owner, anchor = record["href"].split("#", 1)
            groups[owner, tuple(stem)].append((verb, (owner, unquote(anchor))))
    return [group for group in groups.values()
            if 2 <= len(group) <= 4 and len({verb for verb, _ in group}) >= 2]


def related_index(index, records, *, evidence_rows=False):
    links = {}
    for row in ROW.finditer(index):
        path, anchor = row[2].split("#", 1)
        key = (str(Path(unquote(path)).with_suffix(".html")), unquote(anchor))
        if key in links:
            raise ValueError(f"Duplicate Markdown row for {key}")
        links[key] = row

    insertions = []
    for group in operation_groups(records):
        entries = {}
        for _, key in group:
            row = links[key]
            end = re.search(r"\n(?=- |\n|$)", index[row.end():])
            position = row.end() + end.start() if end else len(index)
            entries[key] = (position, index[row.start():position])
        for verb, key in group:
            siblings = [other for other_verb, other in group if other_verb != verb]
            if evidence_rows:
                # Nest each sibling's original row, preserving its first link and all qualifications.
                suffix = "".join("\n  " + entries[other][1].replace("\n", "\n  ") for other in siblings)
            else:
                suffix = " · Related: " + ", ".join(links[other][1] for other in siblings)
            insertions.append((entries[key][0], suffix))
    for position, suffix in sorted(insertions, reverse=True):
        index = index[:position] + suffix + index[position:]
    return index


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("source", type=Path)
    parser.add_argument("target", type=Path)
    parser.add_argument("--evidence-rows", action="store_true", help="Nest each related method's own index row")
    args = parser.parse_args()
    source, target = args.source.resolve(), args.target.resolve()
    if target.exists() or source in target.parents:
        parser.error("Choose a new destination outside the source site")
    index = (source / "index-all.md").read_text()
    with (source / "contracts.ndjson").open() as contracts:
        updated = related_index(index, map(json.loads, contracts), evidence_rows=args.evidence_rows)
    shutil.copytree(source, target)
    (target / "index-all.md").write_text(updated)


if __name__ == "__main__":
    main()
