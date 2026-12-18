// Release gates over the built catalog, served through its public HTTP entry point.
import assert from "node:assert/strict";
import fs from "node:fs";
import path from "node:path";
import { spawn, execFile } from "node:child_process";
import { promisify } from "node:util";
import { once } from "node:events";
import { fileURLToPath } from "node:url";
import stylelint from "stylelint";
import { chromium } from "playwright-core";
import lighthouse from "lighthouse";
import { launch } from "chrome-launcher";
import { checkBundleLinks } from "./bundle-links.mjs";

const root = path.resolve(".dev/pages");
const reports = path.resolve(".dev/quality");
fs.mkdirSync(reports, { recursive: true });
const local = (file) => fileURLToPath(new URL(file, import.meta.url));
const configFile = local("./good-css.json");
checkBundleLinks(path.join(root, "catalog/latest"));
async function css(code, codeFilename) {
  const result = await stylelint.lint({ code, codeFilename, configFile });
  assert.ok(!result.errored, result.report);
}
await css(fs.readFileSync(root + "/gallery.css", "utf8"), "gallery.css");
for (const theme of fs.readdirSync(root + "/themes")) {
  const rules = JSON.parse(fs.readFileSync(root + "/themes/" + theme)).css;
  if (rules) await css(rules, theme + ".css");
}
for (const file of ["preview.html", "catalog/latest/index.html"]) {
  for (const match of fs
    .readFileSync(path.join(root, file), "utf8")
    .matchAll(/<style>([\s\S]*?)<\/style>/g))
    await css(match[1], file + ".css");
}

const server = spawn(process.execPath, [
  "doclet/src/main/resources/dev/elide/apidocs/catalog/catalog.mjs",
  "serve",
  root,
  "0",
]);
let browser, chrome;
try {
  const [line] = await once(server.stdout, "data");
  const origin = line.toString().trim().split(" ").at(-1);
  const base = origin + "/catalog/latest/";
  await promisify(execFile)(process.execPath, [local("./agent-gate.mjs"), base]);
  await promisify(execFile)(process.execPath, [local("./check.mjs"), origin + "/"]);
  const guide = "guides/handbook/guides/runtime-greetings.html";
  const java = "api/java/example/runtime/BuildPlan.html";
  const kotlin = "api/kotlin/example/Greeter.html";
  browser = await chromium.launch({ channel: "chrome" });
  const page = await browser.newPage();
  for (const resource of [guide, java, kotlin]) {
    await page.goto(base + resource);
    const memberAnchors = [];
    if (resource !== guide) {
      const module = new URL(resource.split("/").slice(0, 2).join("/") + "/", base);
      const response = await fetch(new URL("contracts.ndjson", module));
      assert.equal(response.status, 200);
      assert.match(response.headers.get("content-type"), /ndjson/);
      const contracts = await response.text();
      const records = contracts.trim().split("\n").map(JSON.parse);
      // index-all.md is a directory of one file per first letter; each file's lines name a declaration, its summary
      // and the address to cite.
      const directory = await (await fetch(new URL("index-all.md", module))).text();
      const parts = [...directory.matchAll(/^- \[[^\]]+\]\((index-all\/[^)]+\.md)\): \d+ declarations?$/gm)].map(m => m[1]);
      assert.ok(parts.length > 1, resource);
      const index = (await Promise.all(parts.map(async part => (await fetch(new URL(part, module))).text()))).join("\n");
      assert.ok(Buffer.byteLength(directory) < Buffer.byteLength(contracts), resource);
      const lookups = resource === java
        ? [
            ["example.runtime.BuildPlan.defaults(String)", "example/runtime/BuildPlan.html#defaults(java.lang.String)"],
            ["example.runtime.Planner.Options.Detail", "example/runtime/Planner.Options.Detail.html"],
            ["example.runtime.Planner.Local(Target)", "example/runtime/Planner.Local.html#<init>(example.runtime.Target)"],
          ]
        : [
            ["example.Greeter(String)", "example/Greeter.html#<init>(kotlin.String)"],
            ["example.Greeter.greet()", "example/Greeter.html#greet()"],
            ["example.Greeter.name", "example/Greeter.html#name"],
          ];
      for (const [symbol, target] of lookups) {
        assert.ok(records.some(record => record.symbol === symbol &&
          decodeURIComponent(record.href) === target), symbol);
        const label = symbol.slice((resource === java ? "example.runtime." : "example.").length);
        const row = index.split("\n").find(line => line.startsWith("- `" + label + "`"));
        assert.ok(row, symbol);
        assert.equal(decodeURIComponent(row.split(" — ").pop()), target, symbol);
      }
      const advertised = await page.locator('head link:is([rel=alternate], [rel=help], [rel=describedby], [rel=index])')
        .evaluateAll(links => links.map(link => new URL(link.href).pathname.split("/").pop()));
      assert.deepEqual(advertised, [resource.split("/").pop().replace(/\.html$/, ".md"),
        "index-all.md", "llms.txt", "llms-full.txt", "contracts.ndjson"]);
      assert.match(await page.locator('link[rel="index"]').getAttribute("title"), /first letter's file: index-all\/[A-Z]\.md has \w+/);
      const llms = await (await fetch(new URL("llms.txt", module))).text();
      assert.match(llms, /\[Alphabetical index\]\(index-all\.md\): one file per first letter.*address to cite.*declaring type and overload/);
      assert.match(llms, /\[Declaration contracts\]\(contracts\.ndjson\).*known `Type\.member`/);
      const anchors = await page.locator("[id]").evaluateAll(nodes => nodes.map(node => node.id));
      const members = records.filter(record => new URL(record.href, module).pathname === new URL(page.url()).pathname);
      assert.ok(members.some(record => !new URL(record.href, module).hash));
      assert.ok(members.some(record => new URL(record.href, module).hash));
      for (const member of members) {
        assert.ok(member.name && member.signature && member.kind);
        const fragment = new URL(member.href, module).hash;
        if (fragment) {
          const anchor = decodeURIComponent(fragment.slice(1));
          assert.ok(anchors.includes(anchor), member.href);
          memberAnchors.push(anchor);
        }
      }
    }
    const twin = await page
      .locator('link[rel=alternate][type="text/markdown"]')
      .first()
      .getAttribute("href");
    const response = await fetch(base + resource, {
      headers: { Accept: "text/markdown" },
    });
    assert.equal(response.status, 200);
    assert.match(response.headers.get("content-type"), /text\/markdown/);
    assert.match(response.headers.get("vary"), /Accept/i);
    const direct = await fetch(new URL(twin, page.url()));
    const markdown = await direct.text();
    assert.equal(markdown, await response.text());
    if (memberAnchors.length) {
      const markdownAnchors = await page.evaluate(source =>
        [...source.matchAll(/^### [^\n]+\n(<a id="[^"\n]+"><\/a>)/gm)].map(match =>
          new DOMParser().parseFromString(match[1], "text/html").querySelector("a").id),
      markdown);
      assert.deepEqual(markdownAnchors.sort(), memberAnchors.sort(), resource);
      // Each member is one line: its anchor, signature and documentation, then the address of its HTML declaration.
      const root = new URL(resource.split("/").slice(0, 2).join("/") + "/", base);
      const lines = markdown.split("\n").filter(line => line.startsWith("<a id="));
      assert.equal(lines.length, markdownAnchors.length, resource);
      for (const line of lines) {
        assert.match(line, /^<a id="[^"]+"><\/a>`[^`]+`\. /, resource);
        const cited = line.match(/ Cite: `([^`]+)`$/)?.[1];
        assert.ok(cited, line);
        assert.equal(new URL(cited, root).pathname, new URL(resource, base).pathname, line);
        assert.ok(memberAnchors.includes(cited.slice(cited.indexOf("#") + 1)), cited);
      }
      const expected = resource === java
        ? ["<init>(java.lang.String,java.util.List)", "defaults(java.lang.String)"]
        : ["greet()"];
      for (const anchor of expected) assert.ok(lines.some(line => line.endsWith("#" + anchor + "`")), anchor);
      assert.ok(!markdown.includes("## API at a glance"), resource);
    }
    // Structured data needs absolute URLs: pages carry it only when the theme sets baseUrl, and then it must parse.
    const graphs = page.locator('script[type="application/ld+json"]');
    if (await graphs.count()) assert.ok(JSON.parse(await graphs.first().textContent())["@context"]);
    const target =
      resource === guide
        ? "BuildPlan.defaults"
        : "Prepare a Kotlin greeting for a Java runtime";
    const dest = await page
      .locator("main")
      .getByRole("link", { name: target, exact: true })
      .first()
      .getAttribute("href");
    assert.equal(
      new URL(dest, page.url()).pathname,
      new URL(base + (resource === guide ? java : guide)).pathname,
    );
  }
  await page.goto(base + guide);
  await page
    .locator("main")
    .getByRole("link", { name: "BuildPlan.defaults", exact: true })
    .click();
  await page.context().grantPermissions(["clipboard-read", "clipboard-write"], { origin });
  const member = page.locator("details.member", {
    has: page.locator('[id="defaults(java.lang.String)"]'),
  });
  if (!(await member.evaluate(details => details.open))) {
    await member.locator("summary").click();
  }
  await member.locator("header button[data-copy-link]").click();
  await member.locator("button[data-copy-link][data-copied]").waitFor();
  const { text, html } = await page.evaluate(async () => {
    const [item] = await navigator.clipboard.read();
    return {
      text: await (await item.getType("text/plain")).text(),
      html: await (await item.getType("text/html")).text(),
    };
  });
  assert.ok(text.endsWith("/example/runtime/BuildPlan.html#defaults(java.lang.String)"), text);
  assert.ok(html.includes('data-apidocs-symbol="apidocs-symbol/1"'));
  assert.ok(html.includes('data-name="example.runtime.BuildPlan#defaults(java.lang.String)"'));
  await page.locator(".page-name button[data-copy-link]").click();
  await page.locator(".page-name button[data-copy-link][data-copied]").waitFor();
  assert.match(await page.evaluate(() => navigator.clipboard.readText()), /\/example\/runtime\/BuildPlan\.html$/);
  await page.locator("[data-search] input").fill("Greeter");
  await page
    .locator("[data-search] a")
    .filter({ hasText: "Greeter" })
    .first()
    .click();
  assert.ok(page.url().includes("/api/kotlin/"), page.url());
  const handbook = base + "guides/handbook/";
  assert.match(
    await (await fetch(handbook + "llms.txt")).text(),
    /runtime-greetings\.md/,
  );
  assert.equal(
    (await fetch(handbook + "guides/drafts/preview.html")).status,
    404,
  );
  const model = await (await fetch(handbook + "api.json")).json();
  assert.equal(model.schema, "apidocs/1");
  assert.ok(
    (await (await fetch(handbook + "llms-full.txt")).text()).includes(
      "Choose an entry point",
    ),
  );
  await browser.close();
  browser = null;
  chrome = await launch({ chromeFlags: ["--headless", "--no-sandbox"] });
  for (const resource of [guide, java, kotlin]) {
    const { lhr } = await lighthouse(base + resource, {
      port: chrome.port,
      logLevel: "error",
      onlyCategories: ["performance", "accessibility", "best-practices", "seo"],
    });
    fs.writeFileSync(
      path.join(reports, path.basename(resource) + ".json"),
      JSON.stringify(lhr),
    );
    for (const [category, min] of Object.entries({
      performance: 0.9,
      accessibility: 1,
      "best-practices": 0.95,
      seo: 0.95,
    })) {
      assert.ok(
        lhr.categories[category].score >= min,
        resource + " " + category + " " + lhr.categories[category].score,
      );
    }
    assert.ok(
      lhr.audits["cumulative-layout-shift"].numericValue <= 0.05,
      "layout shift: " + resource,
    );
    console.log(
      resource,
      Object.fromEntries(
        Object.entries(lhr.categories).map(([key, c]) => [key, c.score]),
      ),
    );
  }
} finally {
  await browser?.close();
  await chrome?.kill();
  server.kill();
}
