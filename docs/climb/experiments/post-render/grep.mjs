// Build-only module. Shapes the published text so an ordinary `rg` or `grep` hit is short, complete and
// citable.
//
// A cold agent does not browse: it lists the directory, then searches pages for words from the question.
// What it reads is the matching line. So an HTML page breaks into short lines, a Markdown member is one
// line that holds its whole declaration and address, and a recursive search meets each declaration once.
import { posix } from "node:path";

const BLOCKS = new Set(("body main nav header footer section aside search details summary div p ul ol li dl table tr " +
  "h1 h2 h3 h4 fieldset label meta link script style svg").split(" "));
// One whole tag at a time, attribute values included, so a "<" quoted inside a value is never taken for a
// tag. A script or style element is matched with its body, which stays as written.
const TAG = /<(script|style)\b[^>]*>[\s\S]*?<\/\1>|<([a-zA-Z][^\s>\/]*)((?:\s+[^\s"'=<>\/]+(?:=(?:"[^"]*"|'[^']*'|[^\s"'=<>`]+))?)*)\s*\/?>/g;
const BROKEN = /<([a-zA-Z][^\s>\/]*)\n(>?)/g;

/**
 * Ends the line inside the opening tag of each block element. White space between a tag name and its
 * attributes is never content, so layout, scripts and `<pre>` text are untouched. A classed `<code>` holds
 * a highlighted signature; on a line of its own, a match on the row's link stays short. Returns the page
 * unchanged if the breaks would not strip back to the original bytes.
 */
export function lineOriented(html) {
  if (html.search(BROKEN) >= 0) return html;
  const shaped = html.replace(TAG, (tag, raw, name = raw, attributes = "") => {
    if (!BLOCKS.has(name) && !(name === "code" && attributes.startsWith(" class="))) return tag;
    const rest = tag.slice(name.length + 1);
    if (raw && !rest.startsWith(" ")) return tag;
    return "<" + name + "\n" + (rest.startsWith(" ") ? rest.slice(1) : rest);
  });
  const restored = shaped.replace(BROKEN, (_, name, close) => "<" + name + (close ? ">" : " "));
  return restored === html ? shaped : html;
}

const ENTRY_TYPES = 32;

/**
 * On the landing page of a module with more than {@link ENTRY_TYPES} types, lists each package's types as
 * links by name. Signatures and summaries stay on the package pages. A search of the entry for a type
 * name still finds its page, and a reader that opens the entry whole receives a third of the bytes. The
 * name is the link's own text, as in stock Javadoc, so a pattern such as `href="[^"]+">Hex<` matches.
 */
export function compactEntry(html) {
  const links = /<a class="decl" href="([^"]+)"/g;
  if ((html.match(links) ?? []).length <= ENTRY_TYPES) return html;
  const open = '<ul class="decls">';
  let out = "", at = 0;
  for (let start; (start = html.indexOf(open, at)) >= 0;) {
    const tag = /<ul\b|<\/ul>/g;
    tag.lastIndex = start;
    let depth = 0, end = -1;
    for (let m; (m = tag.exec(html));) {
      depth += m[0] === "</ul>" ? -1 : 1;
      if (!depth) { end = tag.lastIndex; break; }
    }
    if (end < 0) return html;
    const hrefs = [...html.slice(start, end).matchAll(links)].map(([, href]) => href);
    // A list that also holds package-level functions or properties keeps its full rows.
    const items = hrefs.every(href => href.endsWith(".html"))
      ? '<ul class="index-list" style="columns:16rem">' + hrefs.map(href =>
        '<li><a href="' + href + '">' + posix.basename(href, ".html") + "</a></li>").join("") + "</ul>"
      : html.slice(start, end);
    out += html.slice(at, start) + items;
    at = end;
  }
  return out + html.slice(at);
}

/**
 * The Markdown landing page of a large module: each package keeps its summary and names its types on one
 * line. Type summaries stay on the package pages and in llms.txt.
 */
export function compactEntryMarkdown(markdown) {
  const section = /^(## Types in [^\n]+\n\n)((?:- \[`[^\n]+\n)+)/gm;
  const rows = [...markdown.matchAll(section)].flatMap(([, , list]) => list.trimEnd().split("\n"));
  if (rows.length <= ENTRY_TYPES) return markdown;
  return markdown.replace(section, (_, heading, list) =>
    heading + list.trimEnd().split("\n").map(row => row.match(/^- \[(`[^`\n]+`)\]/)?.[1] ?? row.slice(2)).join(", ") + "\n");
}

const squash = text => text.replace(/\s+/g, " ").trim();
const entities = text => text.replace(/&lt;/g, "<").replace(/&gt;/g, ">").replace(/&quot;/g, '"').replace(/&amp;/g, "&");

// Prose for a declaration line. A link to another page of this reference becomes its label: the label
// already names the declaration, and a search then matches the name without a path around it. Outside
// code spans, escapes that only guard intraword underscores and array brackets are dropped, so
// `US_ENGLISH` and `byte[]` match as written.
function plain(text) {
  const label = "((?:`[^`\\n]*`|[^\\]\\n`])*)";
  const unlinked = text.replace(new RegExp("\\[" + label + "\\]\\(<?(?![a-z][a-z0-9+.-]*:)[^)\\s>]*>?\\)", "g"), "$1");
  return unlinked.split(/(`+[^`\n]*`+)/).map((part, i) => i % 2 ? part
    : part.replace(/(?<=[\p{L}\p{N}])\\_(?=[\p{L}\p{N}])/gu, "_").replace(/\\\[\\\]/g, "[]")).join("");
}

const LABELS = /^\*\*[^\p{L}*]*([\p{L}][^*]*?)\*\*$/u;

/**
 * Rewrites one member section as a single line: anchor, signature, every documented sentence, parameters,
 * result, exceptions, and the address to cite. A text search that matches any word of the declaration
 * returns all of it. Blocks that cannot share a line, such as example code and tables, follow it unchanged.
 * Returns undefined when the section does not start with a signature.
 */
function memberLine(id, body, page) {
  const blocks = [];
  let block = [], fenced = false;
  for (const line of body) {
    if (line.startsWith("```")) fenced = !fenced;
    else if (!fenced && line === "") {
      if (block.length) blocks.push(block);
      block = [];
      continue;
    }
    block.push(line);
  }
  if (block.length) blocks.push(block);
  if (!blocks.length || !blocks[0][0].startsWith("```")) return undefined;
  const signature = squash(blocks[0].slice(1, -1).join(" "));
  const parts = [(signature.includes("`") ? "`` " + signature + " ``" : "`" + signature + "`") + "."];
  const kept = [];
  const items = lines => lines.join("\n").split(/\n(?=- )/).map(item => plain(squash(item.replace(/^- /, ""))));
  for (let i = 1; i < blocks.length; i++) {
    const lines = blocks[i], first = lines[0];
    const label = lines.length === 1 && LABELS.exec(first)?.[1];
    if (label && blocks[i + 1]?.[0].startsWith("- ")) {
      parts.push(label + ": " + items(blocks[++i]).join(label === "See also" ? ", " : " "));
    } else if (first.startsWith("```") || /^(\||<|#| {4}|\t)/.test(first)) {
      kept.push(lines.join("\n"));
    } else if (first.startsWith(">")) {
      parts.push(plain(squash(lines.map(line => line.replace(/^> ?/, "")).join(" ")).replace(LABELS_INLINE, "$1")));
    } else if (first.startsWith("- ")) {
      parts.push(items(lines).join("; "));
    } else {
      parts.push(plain(squash(lines.join(" "))).replace(LABELS_INLINE, "$1"));
    }
  }
  const line = '<a id="' + id + '"></a>' + parts.join(" ") + " Cite: `" + page + "#" + entities(id) + "`";
  return [line, ...kept.flatMap(text => ["", text])];
}
// "**→ Returns** `T`: text" and "**⊘ Deprecated.** text" lead a paragraph; the symbol and bold are dropped.
const LABELS_INLINE = /^\*\*[^\p{L}*]*([\p{L}][^*]*?)\*\*/u;

/**
 * Collapses every member of a Markdown page to one line and drops "API at a glance", which would repeat
 * them. Anchors under other headings, such as guide sections, get a line stating the address to cite.
 */
export function declarationLines(path, markdown, files) {
  const html = path.replace(/\.md$/, ".html");
  const page = files[html] !== undefined ? html : path;
  const lines = markdown.split("\n"), out = [];
  let members = 0, fenced = false;
  for (let i = 0; i < lines.length; i++) {
    const anchor = !fenced && /^<a id="([^"\n]+)"><\/a>$/.exec(lines[i]);
    if (lines[i].startsWith("```")) fenced = !fenced;
    if (!anchor) { out.push(lines[i]); continue; }
    let end = i + 1, inside = false;
    for (; end < lines.length; end++) {
      if (lines[end].startsWith("```")) inside = !inside;
      else if (!inside && /^#{1,3} /.test(lines[end])) break;
    }
    const section = /^### /.test(lines[i - 1] ?? "") ? memberLine(anchor[1], lines.slice(i + 1, end), page) : undefined;
    if (!section) {
      out.push(lines[i], "Cite: `" + page + "#" + entities(anchor[1]) + "`");
      continue;
    }
    out[out.length - 1] = plain(out[out.length - 1]);
    out.push(...section, "");
    members++;
    i = end - 1;
  }
  const text = out.join("\n");
  return members ? text.replace(/\n## API at a glance\n\n(?:- [^\n]*\n)+\n/, "\n") : text;
}

// Copies of the pages that a recursive search should not answer from. ripgrep, ag and fd skip them; a named
// path still opens them. With Markdown twins present the HTML pages are copies too: a search then lists and
// matches each declaration once, in the lighter format, and each match states the HTML address to cite.
const BUNDLES = ["api.json", "llms-full.txt", "contracts.ndjson", "assets/"];

export function shapeForGrep(files) {
  let twins = false;
  for (const [path, content] of Object.entries(files)) {
    if (typeof content !== "string") continue;
    if (path.endsWith(".html")) {
      files[path] = lineOriented(path === "index.html" ? compactEntry(content) : content);
      twins ||= files[path.replace(/\.html$/, ".md")] !== undefined;
    } else if (path.endsWith(".md")) {
      files[path] = declarationLines(path, path === "index.md" ? compactEntryMarkdown(content) : content, files);
    }
  }
  const listed = BUNDLES.filter(name => name.endsWith("/")
    ? Object.keys(files).some(path => path.startsWith(name)) : files[name] !== undefined);
  if (twins) listed.push("*.html");
  if (listed.length) {
    files[".ignore"] = "# Copies of the pages. Recursive search tools skip them; a named path still opens them.\n" +
      listed.map(name => (/^[!*]/.test(name) ? "" : "/") + name + "\n").join("");
  }
}
