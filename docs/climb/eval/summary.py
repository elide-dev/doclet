"""Pool live-trial archives into one table. Run from the repo root.

Each argument is a results.json written by live.py, or a run archive in docs/climb/runs. Rows are grouped
by site label; add `:label` to an archive to rename every site in it, or `site>label` to rename one.

    python3 docs/climb/eval/summary.py .dev/trial-057/results.json .dev/trial-059-codec/results.json:final
"""
import json
from pathlib import Path
import sys

groups = {}
for argument in sys.argv[1:]:
    path, _, rename = argument.partition(":")
    for row in json.loads(Path(path).read_text())["rows"]:
        site = row.get("site") or row.get("arm")
        label = rename.partition(">")[2] if ">" in rename and rename.partition(">")[0] == site else \
            site if ">" in rename or not rename else rename
        groups.setdefault(label, []).append(row)
if not groups:
    raise SystemExit(__doc__)

print("| Site | Sessions | Grounded | Commands | Per session | Input | Output | Total tokens | Per session | Wall seconds | Per session |")
print("| --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: |")
for label, rows in groups.items():
    n = len(rows)
    commands = sum(len(r["tools"]) for r in rows)
    used = lambda key: sum(r["usage"].get(key, 0) for r in rows)
    tokens = used("input_tokens") + used("output_tokens")
    wall = sum(r["wallSeconds"] for r in rows)
    print(f"| {label} | {n} | {sum(bool(r['grounded']) for r in rows)}/{n} | {commands} | {commands / n:.2f} | "
          f"{used('input_tokens'):,} | {used('output_tokens'):,} | {tokens:,} | {tokens / n:,.0f} | {wall:.2f} | {wall / n:.2f} |")
