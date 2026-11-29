"""Observe whether a fresh client actually uses a generated site's public search."""
import argparse
import json
import os
from pathlib import Path
import shutil
import subprocess
import socket
import tempfile
from time import monotonic, sleep

parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument("provider", choices=("codex", "claude"))
parser.add_argument("site", type=Path)
parser.add_argument("entry")
parser.add_argument("question")
parser.add_argument("output", type=Path)
parser.add_argument("--model", help="Override the provider's default model")
parser.add_argument("--transcript", type=Path, help="Save the raw CLI events locally for citation review")
parser.add_argument("--timeout", type=float, default=180, help="Seconds before the client is stopped")
parser.add_argument("--jar", help="Package the site as this -javadoc.jar file name; the client starts beside the jar alone")
parser.add_argument("--http", action="store_true",
                    help="Serve the site on a local HTTP server; the client starts in an empty directory and can only fetch")
args = parser.parse_args()
if args.transcript and args.transcript.exists():
    parser.error("Choose a new transcript path")
if args.output.exists():
    parser.error("Choose a new report path")
env = {k: v for k, v in os.environ.items() if k not in {
    "ANTHROPIC_API_KEY", "ANTHROPIC_AUTH_TOKEN", "CODEX_API_KEY", "OPENAI_API_KEY",
    "CODEX_THREAD_ID", "CODEX_SESSION_ID", "CODEX_TOOL_CALL_ID",
}}
def free_port():
    with socket.socket() as s:
        s.bind(("127.0.0.1", 0))
        return s.getsockname()[1]


port = free_port() if args.http else None
where = (f"http://127.0.0.1:{port}/{args.entry}" if args.http
         else f"{args.entry} inside {args.jar}" if args.jar else args.entry)
scope = ("this API reference, served over HTTP," if args.http
         else "this javadoc jar," if args.jar else "this local API reference,")
prompt = (f"Start at {where}. Using only {scope} {args.question} "
          "Cite the exact declaration with its relative URL and briefly identify how you found it.")
if args.provider == "codex":
    command = ["codex", "-a", "never", "exec", "--ephemeral", "--ignore-user-config", "--ignore-rules",
               "--skip-git-repo-check", *(["-s", "workspace-write", "-c", "sandbox_workspace_write.network_access=true"]
                                          if args.http else ["-s", "read-only"]),
               "-m", args.model or "gpt-6-luna", "-c", 'model_reasoning_effort="low"', "--json", "-"]
else:
    command = ["claude", "-p", "--model", args.model or "sonnet", "--effort", "low", "--restricted",
               *(["--tools", "Bash", "--allowedTools", "Bash(curl:*)"] if args.http
                 else ["--tools", "Bash", "--allowedTools", "Bash(unzip:*)"] if args.jar else ["--tools", "Read,Grep,Glob"]),
               "--strict-mcp-config", "--no-session-persistence",
               "--output-format", "stream-json", "--verbose"]
with tempfile.TemporaryDirectory(prefix="doclet-cold-") as temp:
    site = Path(temp) / "reference"
    shutil.copytree(args.site, site)
    server = None
    cwd = site
    if args.http:
        # The site is only reachable over HTTP; the client works in an empty directory beside it.
        server = subprocess.Popen(["python3", "-m", "http.server", str(port), "--bind", "127.0.0.1", "--directory", str(site)],
                                  stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
        cwd = Path(temp) / "work"
        cwd.mkdir()
        for _ in range(50):
            try:
                socket.create_connection(("127.0.0.1", port), 0.1).close()
                break
            except OSError:
                sleep(0.1)
    if args.jar:
        # The site as a javadoc jar, the way a build publishes it: the client starts beside the jar alone.
        cwd = Path(temp) / "work"
        cwd.mkdir()
        shutil.make_archive(str(cwd / "site"), "zip", site)
        (cwd / "site.zip").rename(cwd / args.jar)
        shutil.rmtree(site)
    start = monotonic()
    try:
        process = subprocess.run(command, cwd=cwd, env=env, input=prompt, capture_output=True,
                                 text=True, timeout=args.timeout)
    except subprocess.TimeoutExpired as expired:
        # A client stopped at its budget: what it printed so far, and no answer.
        out = expired.stdout.decode() if isinstance(expired.stdout, bytes) else (expired.stdout or "")
        process = subprocess.CompletedProcess(command, 124, out, "timeout")
    seconds = round(monotonic() - start, 2)
    if server:
        server.terminate()
        server.wait()

report = {"provider": args.provider, "prompt": prompt, "exit": process.returncode, "wallSeconds": seconds,
          "tools": [], "usage": {}, "answer": ""}
if args.transcript:
    with args.transcript.open("x") as transcript:
        transcript.write(process.stdout)
report["model"] = args.model or ("gpt-6-luna" if args.provider == "codex" else "sonnet")
for line in process.stdout.splitlines():
    try:
        event = json.loads(line)
    except json.JSONDecodeError:
        continue  # the last line of a stopped client may be cut off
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
