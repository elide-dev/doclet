"""Repeat one case from a named type page using the archived reader and sites."""
import argparse
from hashlib import sha256
import json
from pathlib import Path
from runpy import run_path
import subprocess
import sys

import tiktoken

SCRIPTS = Path(__file__).resolve().parents[3] / "scripts"
sys.path.insert(0, str(SCRIPTS))
from eval_navigation import Navigator
from eval_navigation_luna import LunaSession


class TypeEntryNavigator(Navigator):
    def __init__(self, root, window_chars, first_page):
        super().__init__(root, window_chars)
        self.first_page = first_page

    def start(self):
        # Keep the module root for subsequent Javadoc search-index lookups.
        return self._open(self.first_page)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("archive", type=Path)
    parser.add_argument("questions", type=Path)
    parser.add_argument("case", type=int)
    parser.add_argument("output", type=Path)
    parser.add_argument("--site", nargs=3, action="append", required=True, metavar=("ARM", "SITE_ROOT", "ENTRY"))
    args = parser.parse_args()
    if args.output.exists():
        parser.error("Choose a new output file")
    reader = run_path(str(SCRIPTS / "eval-browse.py"))
    source = json.loads(args.archive.read_text())
    for name, digest in source["source_sha256"].items():
        if sha256((SCRIPTS / name).read_bytes()).hexdigest() != digest:
            parser.error(f"Reader differs from archive in {name}")
    if sha256(args.questions.read_bytes()).hexdigest() != source["fixture_sha256"]:
        parser.error("Questions differ from archive")
    if subprocess.check_output(["codex", "--version"], text=True).strip() != source["cli"]:
        parser.error("Codex version differs from archive")
    if args.case not in source["cases"]:
        parser.error("Choose a case from the archive")
    order = [name for name, _, _ in args.site]
    if len(order) != len(set(order)):
        parser.error("Each arm must appear once")
    for name, root, entry in args.site:
        if reader["document_digest"](Path(root)) != source["sites"].get(name):
            parser.error(f"Site differs from archive for {name}")
        if not (Path(root) / entry).is_file():
            parser.error(f"Missing entry for {name}")

    report = dict(source, cases=[args.case], order=order, offset=0, results=[], metrics={},
                  sites={name: source["sites"][name] for name in order},
                  protocol="model-directed type-page navigation", entries={n: e for n, _, e in args.site},
                  parent_sha256=sha256(args.archive.read_bytes()).hexdigest(),
                  entry_driver_sha256=sha256(Path(__file__).read_bytes()).hexdigest())
    case = json.loads(args.questions.read_text())[args.case - 1]
    encoding = tiktoken.get_encoding(report["tokenizer"])
    for name, root, entry in args.site:
        navigator = TypeEntryNavigator(root, report["window_chars"], entry)
        row = reader["run_question"](case, navigator,
                                    lambda instructions: LunaSession(instructions, model=report["model"]),
                                    lambda text: len(encoding.encode_ordinary(text)), report["max_steps"])
        row.update(case=args.case, site=name)
        report["results"].append(row)
        report["metrics"][name] = reader["summarize"]([row])
        temp = args.output.with_suffix(".tmp")
        temp.write_text(json.dumps(report, ensure_ascii=False, indent=2) + "\n")
        temp.replace(args.output)
        print(f"{name}: {row['stop']}, grounded={row['correct']}", flush=True)


if __name__ == "__main__":
    main()
