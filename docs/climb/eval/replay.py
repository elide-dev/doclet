"""Replay recorded agent commands against site builds. No model calls. Run from the repo root.

A live trial archive lists every shell command a cold agent ran. Replaying those commands against a
new build of the same library shows what the agent would have received: how many bytes, whether the
harness would have clipped them, and at which step the exact anchor and the supporting clause were
both on screen. Commands recorded on stock Javadoc replay against stock Javadoc; commands recorded
on a generated site replay against every generated build named on the command line.

    python3 docs/climb/eval/replay.py javadoc=.dev/eval-codec/javadoc shipped=.dev/search-053/published/codec candidate=out/
"""
import argparse
from html import unescape
import json
from pathlib import Path
import re
import shutil
import subprocess
import tempfile
from urllib.parse import unquote

ALLOWED = {"rg", "sed", "head", "tail", "ls", "cat", "cut", "sort", "pwd", "wc", "grep", "uniq", "tr"}
REQUEST_TOKENS = 17_500   # Fixed harness context resent on every request, fitted to run 054.
BYTES_PER_TOKEN = 4
CLIP_TOKENS = 8_000       # Fitted ceiling on one tool result as the model sees it.

parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
parser.add_argument("sites", nargs="+", help="label=path; the label 'javadoc' receives the stock-Javadoc commands")
parser.add_argument("--trace", type=Path, action="append",
                    help="trial archive with recorded commands; repeatable (default: run 054). Archives written by "
                         "live.py work too: their 'javadoc' site is the stock arm, every other site a generated arm")
parser.add_argument("--fixture", type=Path, default=Path("samples/evals/codec/questions.json"))
parser.add_argument("--arms", default="javadoc,generated", help="recorded arms to replay")
parser.add_argument("--window", type=int, default=10_000, help="bytes of one result assumed visible (half head, half tail)")
parser.add_argument("--json", type=Path, help="write per-session rows here")
parser.add_argument("--sessions", action="store_true", help="print one line per session")
args = parser.parse_args()
questions = json.loads(args.fixture.read_text())
rows = []
for trace in args.trace or [Path("docs/climb/runs/054-codec-cold-matrix.json")]:
    archive = json.loads(trace.read_text())
    for r in archive["rows"]:
        r.setdefault("arm", "javadoc" if r.get("site") == "javadoc" else "generated")
        r.setdefault("model", archive["protocol"].get("model", ""))
        if r["arm"] in args.arms.split(","):
            rows.append(r)


def runnable(script):
    """Only read-only text tools; anything else (an interpreter, a write) is skipped and counted."""
    if re.search(r"[`>]|\$\(", re.sub(r"'[^']*'|\"[^\"]*\"", "", script)):
        return False
    words = re.findall(r"(?:^|[|;&\n])\s*([A-Za-z0-9_./-]+)", re.sub(r"'[^']*'|\"(?:\\.|[^\"])*\"", "Q", script))
    return bool(words) and all(w in ALLOWED for w in words)


def plain(text):
    text = unescape(unquote(re.sub(r"<[^>]+>", "", text)))
    return re.sub(r"[`*\\]|\[([^\]]*)\]\([^)]*\)", r"\1", text)


def visible(output):
    half = args.window // 2
    return output if len(output) <= args.window else output[:half] + output[-half:]


report = []
for label, path in (s.split("=", 1) for s in args.sites):
    with tempfile.TemporaryDirectory(prefix="doclet-replay-") as temp:
        site = Path(temp) / "reference"
        shutil.copytree(path, site)
        for row in rows:
            if (row["arm"] == "javadoc") != (label == "javadoc"):
                continue
            case = questions[row["case"] - 1]
            anchors = [unescape(a) for a in case["anchors"]]
            steps, seen_anchor, seen_evidence, answerable, skipped = [], False, False, None, 0
            for number, tool in enumerate(row["tools"], 1):
                script = re.fullmatch(r"/bin/zsh -lc (.+)", tool["command"], re.S).group(1)
                script = subprocess.run(["/bin/zsh", "-fc", "print -r -- " + script], capture_output=True, text=True).stdout[:-1]
                if not runnable(script):
                    skipped += 1
                    steps.append(dict(bytes=tool["outputBytes"], visible=min(tool["outputBytes"], args.window), longest=0, skipped=True))
                    continue
                done = subprocess.run(["/bin/zsh", "-fc", script], cwd=site, capture_output=True, timeout=60,
                                      stdin=subprocess.DEVNULL)
                output = (done.stdout + done.stderr).decode("utf-8", "replace")
                shown = visible(output)
                raw = unescape(unquote(shown))
                seen_anchor |= any("#" + a in raw or f'id="{a}"' in raw for a in anchors)
                seen_evidence |= bool(re.search(case["evidence"], plain(shown).replace("\n", " "), re.I | re.S))
                if answerable is None and seen_anchor and seen_evidence:
                    answerable = number
                steps.append(dict(bytes=len(output.encode()), visible=len(shown.encode()),
                                  longest=max(map(len, output.split("\n")), default=0)))
            n = len(steps)
            carried = sum(min(s["visible"] / BYTES_PER_TOKEN, CLIP_TOKENS) * (n - i) for i, s in enumerate(steps))
            report.append(dict(site=label, recorded=row["arm"], case=row["case"], model=row["model"], steps=n,
                               bytes=sum(s["bytes"] for s in steps), visible=sum(s["visible"] for s in steps),
                               clipped=sum(s["bytes"] > args.window for s in steps),
                               longest=max(s["longest"] for s in steps), answerableAt=answerable, skipped=skipped,
                               estimatedInput=round(REQUEST_TOKENS * (n + 1) + carried)))

if args.json:
    args.json.write_text(json.dumps(report, indent=2) + "\n")
if args.sessions:
    for r in report:
        print(f"{r['site']:>10} q{r['case']} {r['model']:<14} steps {r['steps']} bytes {r['bytes']:>8} "
              f"longest {r['longest']:>7} answerable at {r['answerableAt']}")
print("| Site | Sessions | Recorded steps | Tool output bytes | Bytes visible | Clipped results | Longest line | "
      "Anchor and evidence on screen | Mean step when both visible | Site-attributable input tokens (est.) |")
print("| --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: |")
for label in dict.fromkeys(r["site"] for r in report):
    part = [r for r in report if r["site"] == label]
    hit = [r["answerableAt"] for r in part if r["answerableAt"]]
    steps = sum(r["steps"] for r in part)
    overhead = sum(r["estimatedInput"] for r in part) - REQUEST_TOKENS * (steps + len(part))
    print(f"| {label} | {len(part)} | {steps} | {sum(r['bytes'] for r in part):,} | {sum(r['visible'] for r in part):,} | "
          f"{sum(r['clipped'] for r in part)} | {max(r['longest'] for r in part):,} | {len(hit)}/{len(part)} | "
          f"{sum(hit) / len(hit) if hit else float('nan'):.2f} | {overhead:,} |")
skipped = sum(r["skipped"] for r in report)
if skipped:
    print(f"\n{skipped} recorded command(s) used a tool outside {sorted(ALLOWED)} and kept their recorded size.")
