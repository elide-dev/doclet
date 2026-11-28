# Post-render shaping pass (replaced)

`grep.mjs` shaped the renderer's output after the fact in runs 055 to 064: it broke HTML lines, rewrote each Markdown member section as one line, compacted the landing page and wrote `.ignore`. The runner called it on the rendered files. Run 065 moved all of it into the renderer source, where the Markdown writer emits the lines directly and the HTML serializer breaks them, so this module is no longer shipped. It is kept as the record of what runs 055 to 064 measured. [Run 065](../../discovery.md#run-065--the-shaping-moved-into-the-renderer)
