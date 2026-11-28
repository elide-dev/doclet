"""Package the Codec experiment with the round 051 offline Markdown edition."""
import argparse
from pathlib import Path
from zipfile import ZIP_DEFLATED, ZipFile

parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument("markdown", type=Path)
parser.add_argument("workspace", type=Path)
parser.add_argument("output", type=Path)
args = parser.parse_args()

guide = (args.markdown / "llms.txt").read_text()
heading = "## Overview\n\n"
if guide.count(heading) != 1:
    raise ValueError("Missing unique Overview heading in the Markdown edition")
guide = guide.replace(heading, heading + (
    '- For a local query, run `node assets/search-semantic.mjs lexical "your question"`. '
    'Open the returned Markdown declaration to verify its conditions.\n'
    '- Use `dense` for embedding search or `hybrid` to combine rankings. '
    'With a file reader, use the term index below.\n'
))
model = "https://huggingface.co/minishlab/potion-base-2M/tree/389b9f64be5aa4ae7a6bc6fe95ef20ce485ae5da"
notice = ("# Offline semantic search prototype\n\n"
          f"The site-specific vectors derive from [MinishLab’s potion-base-2M]({model}).\n\n"
          + (args.workspace / "model/LICENSE").read_text())

with ZipFile(args.output, "w", ZIP_DEFLATED, compresslevel=9) as bundle:
    for path in sorted(args.markdown.rglob("*")):
        if path.is_file() and path != args.markdown / "llms.txt":
            bundle.write(path, path.relative_to(args.markdown))
    bundle.writestr("llms.txt", guide)
    bundle.writestr("SEMANTIC-MODEL.md", notice)
    for name in ["LICENSE", "NOTICE"]:
        bundle.write(Path("samples/evals/codec") / (name + ".txt"), name + ".md")
    for asset in ["search-index.js", "full-text.js", "search-semantic.mjs", "lexical.mjs", "encoder.mjs"]:
        bundle.write(args.workspace / "codec" / asset, "assets/" + asset)
    bundle.write(args.workspace / "codec/32.bin", "assets/semantic.bin")
