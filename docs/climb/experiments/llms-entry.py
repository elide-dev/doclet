"""Paired offline-document trials starting at llms.txt in text-only editions."""
import argparse
from hashlib import sha256
import json
from pathlib import Path
from runpy import run_path
import subprocess


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    for key in ("parent", "questions", "control", "candidate", "output"):
        parser.add_argument(key, type=Path)
    parser.add_argument("--candidate-only", action="store_true", help="Run the revised candidate once per case")
    args = parser.parse_args()
    if args.output.exists():
        parser.error("Choose a new output file")
    reader = run_path(str(Path(__file__).with_name("type-entry.py")))
    browse = run_path(str(reader["SCRIPTS"] / "eval-browse.py"))
    parent = json.loads(args.parent.read_text())
    if (sha256(args.questions.read_bytes()).hexdigest() != parent["fixture_sha256"]
            or any(sha256((reader["SCRIPTS"] / k).read_bytes()).hexdigest() != v for k, v in parent["source_sha256"].items())
            or subprocess.check_output(["codex", "--version"], text=True).strip() != parent["cli"]):
        parser.error("Reader, fixture or CLI differs from parent")
    sites = {"control": args.control, "terms": args.candidate}
    if args.candidate_only:
        sites = {"spellings": args.candidate}
    for site in sites.values():
        if any(p.is_file() and p.suffix != ".md" and p.relative_to(site).as_posix() != "llms.txt" for p in site.rglob("*")):
            parser.error("Only llms.txt and Markdown are allowed")
    report = dict(parent, protocol="llms.txt entry with Markdown files only", order=list(sites), offset=0,
                  results=[], metrics={}, sites={k: browse["document_digest"](p) for k, p in sites.items()},
                  parent_sha256=sha256(args.parent.read_bytes()).hexdigest())
    cases = json.loads(args.questions.read_text())
    encoding = reader["tiktoken"].get_encoding(report["tokenizer"])
    for i, number in enumerate(report["cases"]):
        for name in list(sites)[::1 if i % 2 == 0 else -1]:
            nav = reader["TypeEntryNavigator"](sites[name], report["window_chars"], "llms.txt")
            row = browse["run_question"](cases[number-1], nav, lambda instructions: reader["LunaSession"](instructions, model=report["model"]),
                                         lambda text: len(encoding.encode_ordinary(text)), report["max_steps"])
            row.update(case=number, site=name)
            report["results"].append(row)
            report["metrics"][name] = browse["summarize"]([r for r in report["results"] if r["site"] == name])
            temp = args.output.with_suffix(".tmp")
            temp.write_text(json.dumps(report, ensure_ascii=False, indent=2) + "\n")
            temp.replace(args.output)
            print(f"{name} {number}: {row['stop']}, grounded={row['correct']}", flush=True)


if __name__ == "__main__":
    main()
