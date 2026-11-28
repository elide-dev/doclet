"""Counterbalanced cold starts over immutable local site snapshots. Run from the repo root."""
import argparse
from hashlib import sha256
import json
from pathlib import Path
import shutil
import subprocess
import sys

parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument("generated", type=Path)
parser.add_argument("javadoc", type=Path)
parser.add_argument("work", type=Path)
args = parser.parse_args()
work = args.work.resolve()
work.mkdir(parents=True, exist_ok=True)
driver = Path(__file__).with_name("cold-start.py")
fixture = Path("samples/evals/codec/questions.json")
questions = json.loads(fixture.read_bytes())
models = ["gpt-6-luna", "gpt-6.2-sol", "gpt-6.2-astra"]
cases = [1, 3, 4, 7, 8]
arms = ["javadoc", "generated", "search"]
def digest(root):
    h = sha256()
    for file in sorted(root.rglob("*")):
        if file.is_file():
            h.update(file.relative_to(root).as_posix().encode() + b"\0" + sha256(file.read_bytes()).digest())
    return h.hexdigest()

sites = {}
for label, src in [("generated", args.generated), ("javadoc", args.javadoc)]:
    dest = work / label
    if not dest.exists():
        shutil.copytree(src, dest)
    sites[label] = digest(dest)
    if sites[label] != digest(src):
        raise ValueError("Snapshot differs from " + str(src))
schedule = []
for case_pos, case in enumerate(cases):
    # Rotate model and arm positions for each question. One timed process at a time.
    for slot in range(3):
        for step in range(3):
            m = (case_pos + step) % 3
            arm = arms[(case_pos + m + slot) % 3]
            schedule.append([case, models[m], arm])
plan = dict(cli=subprocess.check_output(["codex", "--version"], text=True).strip(),
            fixture=sha256(fixture.read_bytes()).hexdigest(), sites=sites, schedule=schedule,
            driver=sha256(driver.read_bytes()).hexdigest(), effort="low", entry="index.html")
plan_file = work / "plan.json"
if plan_file.exists() and json.loads(plan_file.read_text()) != plan:
    raise ValueError("Plan or inputs changed")
plan_file.write_text(json.dumps(plan, indent=2) + "\n")
for sequence, (case, model, arm) in enumerate(schedule, 1):
    key = f"{case}-{model}-{arm}"
    output, trace = work / (key+".json"), work / (key+".jsonl")
    if output.exists():
        if json.loads(output.read_text())["exit"]:
            raise RuntimeError("Failed trial on disk: " + key)
        continue
    question = questions[case-1]["question"] + " Include a short supporting quotation from the declaration."
    if arm == "search":
        question += (" First use this reference's published whole-question full-text and embedding search "
                     "with the original question, then verify the answer at the source.")
    subprocess.run([sys.executable, str(driver), "codex", str(work / ("javadoc" if arm=="javadoc" else "generated")),
                    "index.html", question, str(output), "--model", model, "--transcript", str(trace)], check=True)
    row = json.loads(output.read_text())
    print(f"{sequence}/{len(schedule)} {key}: {row['wallSeconds']:.2f}s, "
          f"{row['usage'].get('input_tokens')} in, {row['usage'].get('output_tokens')} out", flush=True)
