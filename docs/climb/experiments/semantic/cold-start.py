"""Observe whether a fresh client actually uses a generated site's public search."""
import argparse
import json
import os
from pathlib import Path
import shutil
import subprocess
import tempfile
from time import monotonic

parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument("provider", choices=("codex", "claude"))
parser.add_argument("site", type=Path)
parser.add_argument("entry")
parser.add_argument("question")
parser.add_argument("output", type=Path)
parser.add_argument("--model", help="Override the provider's default model")
parser.add_argument("--transcript", type=Path, help="Save the raw CLI events locally for citation review")
args = parser.parse_args()
if args.transcript and args.transcript.exists():
    parser.error("Choose a new transcript path")
if args.output.exists():
    parser.error("Choose a new report path")
env = {k: v for k, v in os.environ.items() if k not in {
    "ANTHROPIC_API_KEY", "ANTHROPIC_AUTH_TOKEN", "CODEX_API_KEY", "OPENAI_API_KEY",
    "CODEX_THREAD_ID", "CODEX_SESSION_ID", "CODEX_TOOL_CALL_ID",
}}
prompt = (f"Start at {args.entry}. Using only this local API reference, {args.question} "
          "Cite the exact declaration with its relative URL and briefly identify how you found it.")
if args.provider == "codex":
    command = ["codex", "-a", "never", "exec", "--ephemeral", "--ignore-user-config", "--ignore-rules",
               "--skip-git-repo-check", "-s", "read-only", "-m", args.model or "gpt-6-luna", "-c",
               'model_reasoning_effort="low"', "--json", "-"]
else:
    command = ["claude", "-p", "--model", args.model or "sonnet", "--effort", "low", "--restricted",
               "--tools", "Read,Grep,Glob", "--strict-mcp-config", "--no-session-persistence",
               "--output-format", "stream-json", "--verbose"]
with tempfile.TemporaryDirectory(prefix="doclet-cold-") as temp:
    site = Path(temp) / "reference"
    shutil.copytree(args.site, site)
    start = monotonic()
    process = subprocess.run(command, cwd=site, env=env, input=prompt, capture_output=True,
                             text=True, timeout=180)
    seconds = round(monotonic() - start, 2)

report = {"provider": args.provider, "prompt": prompt, "exit": process.returncode, "wallSeconds": seconds,
          "tools": [], "usage": {}, "answer": ""}
if args.transcript:
    with args.transcript.open("x") as transcript:
        transcript.write(process.stdout)
report["model"] = args.model or ("gpt-6-luna" if args.provider == "codex" else "sonnet")
for line in process.stdout.splitlines():
    event = json.loads(line)
    if event.get("type") == "item.completed":
        item = event["item"]
        if item["type"] == "command_execution":
            report["tools"].append({"command": item["command"], "exit": item.get("exit_code")})
        elif item["type"] == "agent_message":
            report["answer"] = item["text"]
    elif event.get("type") == "turn.completed":
        report["usage"] = event["usage"]
    elif event.get("type") == "assistant":
        for block in event["message"]["content"]:
            if block["type"] == "tool_use":
                report["tools"].append({"tool": block["name"], "input": block["input"]})
    elif event.get("type") == "result":
        report.update(answer=event["result"], usage=event.get("usage", {}), error=event.get("is_error", False))
with args.output.open("x") as destination:
    json.dump(report, destination, indent=2)
    destination.write("\n")
if process.returncode or report.get("error"):
    raise SystemExit("Client failed; see the recorded result")
