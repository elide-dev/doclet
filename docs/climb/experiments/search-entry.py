"""Measure reading public CLI search results when the question is submitted verbatim."""
import argparse
from hashlib import sha256
import json
from pathlib import Path
from runpy import run_path
import shutil
import subprocess
from tempfile import TemporaryDirectory
from time import perf_counter


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    for name in ("homepage_archive", "questions", "site", "output"):
        parser.add_argument(name, type=Path)
    args = parser.parse_args()
    if args.output.exists():
        parser.error("Choose a new output file")
    common = run_path(str(Path(__file__).with_name("type-entry.py")))
    reader = run_path(str(common["SCRIPTS"] / "eval-browse.py"))
    parent = json.loads(args.homepage_archive.read_text())
    if any(sha256((common["SCRIPTS"] / f).read_bytes()).hexdigest() != h for f, h in parent["source_sha256"].items()):
        parser.error("Reader differs from homepage archive")
    if sha256(args.questions.read_bytes()).hexdigest() != parent["fixture_sha256"]:
        parser.error("Questions differ from homepage archive")
    if subprocess.check_output(["codex", "--version"], text=True).strip() != parent["cli"]:
        parser.error("Codex version differs from homepage archive")
    fixtures = json.loads(args.questions.read_text())
    report = dict(parent, protocol="public CLI search with the complete question supplied", order=["cli"], offset=0,
                  results=[], metrics={}, sites={"cli": reader["document_digest"](args.site)},
                  parent_sha256=sha256(args.homepage_archive.read_bytes()).hexdigest())
    encoding = common["tiktoken"].get_encoding(report["tokenizer"])
    with TemporaryDirectory() as tmp:
        root = Path(tmp) / "site"
        shutil.copytree(args.site, root)
        result_file = root / "query-results.ndjson"
        if result_file.exists():
            raise ValueError("Reserved search result path collides with site content")
        for number in parent["cases"]:
            case = fixtures[number - 1]
            start = perf_counter()
            result_file.write_bytes(subprocess.check_output(["node", root / "assets/search.mjs", case["question"]]))
            search_ms = round((perf_counter() - start) * 1000, 2)
            nav = common["TypeEntryNavigator"](root, parent["window_chars"], result_file.name)
            row = reader["run_question"](case, nav, lambda instructions: common["LunaSession"](instructions, model=parent["model"]),
                                         lambda text: len(encoding.encode_ordinary(text)), parent["max_steps"])
            row.update(site="cli", case=number, search_ms=search_ms, wall_ms=round(row["wall_ms"] + search_ms, 2))
            report["results"].append(row)
            report["metrics"]["cli"] = reader["summarize"](report["results"])
            temp = args.output.with_suffix(".tmp")
            temp.write_text(json.dumps(report, ensure_ascii=False, indent=2) + "\n")
            temp.replace(args.output)
            print(f"{number}: {row['stop']}, grounded={row['correct']}", flush=True)


if __name__ == "__main__":
    main()
