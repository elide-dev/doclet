"""Summarize a six-model run (run.py): per model and site, grounded answers, tokens, estimated cost and wall time.

Grounded: the answer matches the question's expected answer and cites the expected declaration, as
<page>.html#<anchor>. Cost is at API list prices per million tokens; Claude cache writes are assumed at 1.25x input.

    python3 docs/climb/experiments/six-model/report.py .dev/six-model [--markdown]
"""
import argparse
import json
from pathlib import Path
import re
from urllib.parse import unquote

parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument("work", type=Path)
parser.add_argument("--markdown", action="store_true")
parser.add_argument("--compare", action="store_true", help="Stock → ours per model, each cell marked 🟢 / 🔴 / ⚪")
args = parser.parse_args()

# USD per million tokens: input, cache write, cache read, output.
PRICES = {
    "gpt-6-luna": (0.10, 0.10, 0.01, 0.50),
    "gpt-6.2-sol": (2.00, 2.00, 0.10, 10.00),
    "gpt-6.2-astra": (8.00, 8.00, 0.40, 40.00),
    "claude-sonnet-5-5": (2.00, 2.50, 0.10, 10.00),
    "claude-opus-5-5": (4.00, 5.00, 0.20, 20.00),
    "claude-fable-5-2": (8.00, 10.00, 0.20, 40.00),
}
LABEL = {"gpt-6-luna": "GPT-6 Luna", "gpt-6.2-sol": "GPT-6.2 Sol", "gpt-6.2-astra": "GPT-6.2 Astra",
         "claude-sonnet-5-5": "Claude Sonnet 5.5", "claude-opus-5-5": "Claude Opus 5.5", "claude-fable-5-2": "Claude Fable 5.2"}
# Within this fraction of stock, a token, cost or time cell is parity: one trial's noise is about this size.
PARITY = 0.05
questions = json.loads(Path("samples/evals/codec/questions.json").read_text())


def tokens(row):
    """Uncached input, cache writes, cache reads and output, from either CLI's usage."""
    u = row.get("usage") or {}
    if row.get("provider") == "codex":
        cached = u.get("cached_input_tokens", 0)
        return u.get("input_tokens", 0) - cached, 0, cached, u.get("output_tokens", 0)
    return (u.get("input_tokens", 0), u.get("cache_creation_input_tokens", 0),
            u.get("cache_read_input_tokens", 0), u.get("output_tokens", 0))


def grounded(row, case):
    q = questions[case - 1]
    answer = unquote(row.get("answer") or "")
    # The expected answer is matched across lines, without Markdown emphasis (**not**).
    if not re.search(q["answer"], answer.replace("*", ""), re.I | re.S):
        return False
    # The address as one link, or the page and its #anchor named apart ("on Soundex.html, anchor #setMaxLength(int)").
    return any(f"{q['page']}.html#{anchor}" in answer or (f"{q['page']}.html" in answer and f"#{anchor}" in answer)
               for anchor in q["anchors"])


table = {}
for path in sorted(args.work.glob("*.json")):
    case, rest = path.stem.split("-", 1)
    model, arm = rest.rsplit("-", 1)
    row = json.loads(path.read_text())
    t = tokens(row)
    price = PRICES[model]
    cell = table.setdefault((model, arm), {"n": 0, "grounded": 0, "input": 0, "cached": 0, "output": 0, "cost": 0.0,
                                           "seconds": 0.0, "timeouts": 0})
    cell["n"] += 1
    cell["grounded"] += grounded(row, int(case.split(".")[0]))
    cell["input"] += t[0] + t[1] + t[2]
    cell["cached"] += t[2]
    cell["output"] += t[3]
    cell["cost"] += (t[0] * price[0] + t[1] * price[1] + t[2] * price[2] + t[3] * price[3]) / 1e6
    cell["seconds"] += row.get("wallSeconds", 0)
    cell["timeouts"] += row.get("exit") == 124

rows = []
for model in PRICES:
    for arm, name in (("javadoc", "Stock Javadoc"), ("generated", "Elide doclet")):
        c = table.get((model, arm))
        if c:
            rows.append((LABEL[model], name, c))
if args.compare:
    pass
elif args.markdown:
    print("| Model | Docs | Grounded | Input tokens | Cached input | Output tokens | Est. cost | Wall time |")
    print("| --- | --- | ---: | ---: | ---: | ---: | ---: | ---: |")
    for label, name, c in rows:
        timeouts = f" ({c['timeouts']} timed out)" if c["timeouts"] else ""
        print(f"| {label} | {name} | {c['grounded']}/{c['n']}{timeouts} | {c['input']:,} | {c['cached']:,} | "
              f"{c['output']:,} | ${c['cost']:.2f} | {c['seconds']:.0f} s |")
else:
    for label, name, c in rows:
        print(f"{label:18} {name:14} grounded {c['grounded']}/{c['n']} timeouts {c['timeouts']} in {c['input']:>10,} "
              f"cached {c['cached']:>10,} out {c['output']:>8,} ${c['cost']:.3f} {c['seconds']:.1f}s")


def compare(cells):
    """Stock → ours for each model and in total, each cell marked 🟢 (ours is better, by any margin), ⚪ (equal, or
    worse by at most PARITY: a pass) or 🔴 (worse by more). Grounded answers are counts: any fewer is a loss."""
    def mark(stock, ours, higher_wins=False):
        gain = ours - stock if higher_wins else stock - ours
        if gain > 1e-9:
            return "🟢"
        band = 0 if higher_wins else PARITY * abs(stock)
        return "⚪" if -gain <= band + 1e-9 else "🔴"

    def k(n):
        return f"{n / 1e6:.2f}M" if n >= 1e6 else f"{n / 1e3:.0f}K" if n >= 1e5 else f"{n:,}"

    lines = ["| Model | Grounded | Input tokens | Output tokens | Est. cost | Wall time |",
             "| --- | --- | --- | --- | --- | --- |"]
    total = {arm: {"grounded": 0, "n": 0, "input": 0, "output": 0, "cost": 0.0, "seconds": 0.0} for arm in ("javadoc", "generated")}
    for model in PRICES:
        s, o = cells.get((model, "javadoc")), cells.get((model, "generated"))
        if not s or not o:
            continue
        for arm, c in (("javadoc", s), ("generated", o)):
            for key in total[arm]:
                total[arm][key] += c[key]
        lines.append(row(LABEL[model], s, o, mark, k))
    lines.append(row("**Total**", total["javadoc"], total["generated"], mark, k))
    lines.append(f"\n🟢 ours better · ⚪ equal or at most {PARITY:.0%} worse (a pass) · 🔴 ours worse by more")
    return "\n".join(lines)


def row(label, s, o, mark, k):
    cost = (lambda v: f"${v:.3f}" if v < 0.1 else f"${v:.2f}")
    return (f"| {label} | {mark(s['grounded'], o['grounded'], True)} {s['grounded']}/{s['n']} → {o['grounded']}/{o['n']} "
            f"| {mark(s['input'], o['input'])} {k(s['input'])} → {k(o['input'])} "
            f"| {mark(s['output'], o['output'])} {k(s['output'])} → {k(o['output'])} "
            f"| {mark(s['cost'], o['cost'])} {cost(s['cost'])} → {cost(o['cost'])} "
            f"| {mark(s['seconds'], o['seconds'])} {s['seconds']:.0f} s → {o['seconds']:.0f} s |")


if args.compare:
    print(compare(table))
