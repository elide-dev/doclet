"""Paired cold starts: the same questions, prompt, tools and model against each site. Run from the repo root.

Every session is a fresh read-only Codex process started in a private copy of one site. Sites alternate
within each question and the starting site rotates, one process at a time. Grading is automatic: the
answer must match the fixture or quote its deciding clause, and cite the exact declaration (HTML or
Markdown page, exact fragment). The grader agrees with all 45 reviewed answers of run 054; misses are printed.
Each session costs about 60,000 provider tokens, so five questions on two sites cost about 0.6M.
A session in which the agent runs no command is a refusal by the model: its transcript is kept, it is run
again, and the table counts it. Its 16,600 tokens and 3.5 s are not in the totals.

    python3 docs/climb/eval/live.py .dev/trial-055 javadoc=.dev/eval-codec/javadoc candidate=out/
"""
import argparse
from hashlib import sha256
from html import unescape
import json
import os
from pathlib import Path
import re
import shutil
import subprocess
import tempfile
from time import monotonic
from urllib.parse import unquote

parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
parser.add_argument("work", type=Path, help="directory for transcripts and results; finished sessions are reused")
parser.add_argument("sites", nargs="+", help="label=path")
parser.add_argument("--fixture", type=Path, default=Path("samples/evals/codec/questions.json"))
parser.add_argument("--cases", default="1,3,4,7,8", help="one-based question numbers")
parser.add_argument("--model", default="gpt-6-luna")
parser.add_argument("--effort", default="low")
parser.add_argument("--repeats", type=int, default=1)
parser.add_argument("--entry", default="index.html")
parser.add_argument("--report", action="store_true", help="grade and print what is on disk without starting sessions")
args = parser.parse_args()
sites = dict(s.split("=", 1) for s in args.sites)
questions = json.loads(args.fixture.read_text())
cases = [int(c) for c in args.cases.split(",")]
args.work.mkdir(parents=True, exist_ok=True)


def digest(root):
    h = sha256()
    for file in sorted(Path(root).rglob("*")):
        if file.is_file():
            h.update(file.relative_to(root).as_posix().encode() + b"\0" + sha256(file.read_bytes()).digest())
    return h.hexdigest()


def prompt(case):
    return (f"Start at {args.entry}. Using only this local API reference, {questions[case - 1]['question']} "
            "Include a short supporting quotation from the declaration. "
            "Cite the exact declaration with its relative URL and briefly identify how you found it.")


def run(site, case, transcript):
    env = {k: v for k, v in os.environ.items() if k not in {
        "ANTHROPIC_API_KEY", "ANTHROPIC_AUTH_TOKEN", "CODEX_API_KEY", "OPENAI_API_KEY",
        "CODEX_THREAD_ID", "CODEX_SESSION_ID", "CODEX_TOOL_CALL_ID"}}
    command = ["codex", "-a", "never", "exec", "--ephemeral", "--ignore-user-config", "--ignore-rules",
               "--skip-git-repo-check", "-s", "read-only", "-m", args.model, "-c",
               f'model_reasoning_effort="{args.effort}"', "--json", "-"]
    with tempfile.TemporaryDirectory(prefix="doclet-cold-") as temp:
        copy = Path(temp) / "reference"
        shutil.copytree(site, copy)
        start = monotonic()
        done = subprocess.run(command, cwd=copy, env=env, input=prompt(case), capture_output=True, text=True, timeout=300)
        seconds = round(monotonic() - start, 2)
    transcript.write_text(done.stdout)
    return dict(exit=done.returncode, wallSeconds=seconds)


def grade(case, answer):
    q = questions[case - 1]
    text = unescape(unquote(answer))
    cited = next((f"{page}#{a}" for a in map(unescape, q["anchors"])
                  for page in re.findall(r"[\w./$-]*" + re.escape(q["page"]) + r"\.(?:html|md)(?=#" + re.escape(a) + r"(?![\w(,.\[]))", text)), None)
    flat = re.sub(r"[`*]|\\(?=[\[\]_])", "", answer).replace("’", "'")
    found = lambda pattern: bool(re.search(pattern, flat, re.I | re.S))
    # The fixture's answer pattern, or a quotation of the clause that decides the question.
    correct = (found(q["answer"]) or found(q["evidence"])) and all(found(p) for p in q.get("answer_all", []))
    return correct, cited


def read(transcript):
    tools, answer, usage = [], "", {}
    for line in transcript.read_text().splitlines():
        try:
            event = json.loads(line)
        except ValueError:
            continue
        item = event.get("item", {})
        if event.get("type") == "item.completed" and item.get("type") == "command_execution":
            tools.append(dict(command=item["command"], exit=item.get("exit_code"),
                              outputBytes=len(item.get("aggregated_output", "").encode())))
        elif event.get("type") == "item.completed" and item.get("type") == "agent_message":
            answer = item["text"]
        elif event.get("type") == "turn.completed":
            usage = event["usage"]
    return tools, answer, usage


plan = dict(model=args.model, effort=args.effort, entry=args.entry, cases=cases, repeats=args.repeats,
            fixture=sha256(args.fixture.read_bytes()).hexdigest(), sites={k: digest(v) for k, v in sites.items()},
            cli=subprocess.check_output(["codex", "--version"], text=True).strip())
plan_file = args.work / "plan.json"
if plan_file.exists() and json.loads(plan_file.read_text()) != plan:
    raise SystemExit("Plan or site contents changed; choose a new work directory")
plan_file.write_text(json.dumps(plan, indent=2) + "\n")

labels, rows = list(sites), []
for repeat in range(args.repeats):
    for position, case in enumerate(cases):
        for step in range(len(labels)):
            label = labels[(position + repeat + step) % len(labels)]
            transcript = args.work / f"{case}-{label}-{repeat + 1}.jsonl"
            meta = transcript.with_suffix(".json")
            # A session that runs no command never saw the site. Keep its transcript and run it again, twice at most.
            refused = lambda: sorted(args.work.glob(f"{case}-{label}-{repeat + 1}.refused*.jsonl"))
            while not args.report:
                if meta.exists():
                    if read(transcript)[0] or len(refused()) >= 2:
                        break
                    transcript.rename(args.work / f"{case}-{label}-{repeat + 1}.refused{len(refused()) + 1}.jsonl")
                    meta.unlink()
                meta.write_text(json.dumps(run(sites[label], case, transcript)) + "\n")
            if not meta.exists():
                continue
            tools, answer, usage = read(transcript)
            correct, cited = grade(case, answer)
            row = dict(site=label, case=case, repeat=repeat + 1, **json.loads(meta.read_text()), tools=tools, usage=usage,
                       refusals=[read(t)[2] for t in refused()],
                       answer=answer, correct=correct, cited=cited, grounded=bool(correct and cited))
            rows.append(row)
            if not args.report:
                print(f"q{case} {label:<10} {'grounded' if row['grounded'] else 'MISS    '} {len(tools)} commands "
                      f"{usage.get('input_tokens', 0) + usage.get('output_tokens', 0):>7} tokens {row['wallSeconds']:>6.2f}s", flush=True)

(args.work / "results.json").write_text(json.dumps(dict(protocol=plan, rows=rows), indent=2) + "\n")
print("\n| Site | Grounded | Commands | Requests | Input | Cached subset | Output | Total tokens | Tool output bytes | Wall seconds | Refused and rerun |")
print("| --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: |")
for label in labels:
    part = [r for r in rows if r["site"] == label]
    if not part:
        continue
    total = lambda key: sum(r["usage"].get(key, 0) for r in part)
    commands = sum(len(r["tools"]) for r in part)
    print(f"| {label} | {sum(r['grounded'] for r in part)}/{len(part)} | {commands} | {commands + len(part)} | {total('input_tokens'):,} | "
          f"{total('cached_input_tokens'):,} | {total('output_tokens'):,} | {total('input_tokens') + total('output_tokens'):,} | "
          f"{sum(t['outputBytes'] for r in part for t in r['tools']):,} | {sum(r['wallSeconds'] for r in part):.2f} | "
          f"{sum(len(r['refusals']) for r in part)} |")
for r in rows:
    if not r["grounded"]:
        print(f"\nMISS q{r['case']} {r['site']} run {r['repeat']}: correct={r['correct']} cited={r['cited']}\n{r['answer']}")
