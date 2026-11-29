"""Cold starts on stock Javadoc and the generated reference, across six models, with a fixed budget per answer.

Each answer is a fresh CLI process with a copy of one site, the same prompt and a time limit (cold-start.py). Models run
in parallel; each runs its questions in order, alternating which site comes first. Run from the repo root:

    python3 docs/climb/experiments/six-model/run.py .dev/eval-codec/markdown .dev/eval-codec/javadoc .dev/six-model

Then summarize with report.py. A run already on disk is kept, so an interrupted matrix resumes.
"""
import argparse
from concurrent.futures import ThreadPoolExecutor
import json
from pathlib import Path
import subprocess
import sys

parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument("generated", type=Path)
parser.add_argument("javadoc", type=Path)
parser.add_argument("work", type=Path)
parser.add_argument("--timeout", type=float, default=60)
parser.add_argument("--questions", default="1,2,3,4,5,6,7,8,9,10")
parser.add_argument("--http", action="store_true", help="Serve each site over HTTP; clients can only fetch (cold-start.py --http)")
parser.add_argument("--trials", type=int, default=1, help="Runs of each question per model and site")
parser.add_argument("--models", help="Comma-separated model ids to run, for extra trials of close cells (default: all six)")
parser.add_argument("--jar", action="store_true", help="Give each client the site as a javadoc jar alone (cold-start.py --jar)")
args = parser.parse_args()

MODELS = [
    ("codex", "gpt-6-luna"), ("codex", "gpt-6.2-sol"), ("codex", "gpt-6.2-astra"),
    ("claude", "claude-sonnet-5-5"), ("claude", "claude-opus-5-5"), ("claude", "claude-fable-5-2"),
]
driver = Path(__file__).parent.parent / "semantic" / "cold-start.py"
questions = json.loads(Path("samples/evals/codec/questions.json").read_text())
cases = [int(c) for c in args.questions.split(",")]
work = args.work.resolve()
work.mkdir(parents=True, exist_ok=True)
sites = {"generated": args.generated.resolve(), "javadoc": args.javadoc.resolve()}


def run(provider: str, model: str) -> None:
    runs = [(trial, case) for trial in range(1, args.trials + 1) for case in cases]
    for position, (trial, case) in enumerate(runs):
        arms = ["generated", "javadoc"] if position % 2 == 0 else ["javadoc", "generated"]
        for arm in arms:
            # A trial after the first is named <case>.<trial>.
            key = f"{case}{'' if trial == 1 else f'.{trial}'}-{model}-{arm}"
            output = work / f"{key}.json"
            if output.exists():
                continue
            question = questions[case - 1]["question"] + " Include a short supporting quotation from the declaration."
            subprocess.run([sys.executable, str(driver), provider, str(sites[arm]), "index.html", question, str(output),
                            "--model", model, "--transcript", str(work / f"{key}.jsonl"), "--timeout", str(args.timeout),
                            *(["--http"] if args.http else []),
                            *(["--jar", "commons-codec-1.23.0-javadoc.jar"] if args.jar else [])],
                           capture_output=True, text=True)
            row = json.loads(output.read_text()) if output.exists() else {"exit": "missing"}
            print(f"{key}: exit {row.get('exit')}, {row.get('wallSeconds')}s", flush=True)


chosen = [(p, m) for p, m in MODELS if not args.models or m in args.models.split(",")]
with ThreadPoolExecutor(len(chosen)) as pool:
    for future in [pool.submit(run, provider, model) for provider, model in chosen]:
        future.result()
