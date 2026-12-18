import assert from "node:assert/strict";
import { chromium } from "playwright-core";

const browser = await chromium.launch({ channel: "chrome" });
try {
  const page = await browser.newPage();
  page.setDefaultTimeout(5000);
  const errors = [];
  page.on("pageerror", error => errors.push(error.message));
  await page.goto(new URL("preview.html", process.argv[2]).href);
  const docs = page.frameLocator("#reference");
  const selectTheme = async theme => {
    await page.selectOption("#theme", theme);
    await page.waitForFunction(theme => {
      const documentInFrame = document.querySelector("#reference").contentDocument;
      return documentInFrame?.readyState === "complete" &&
        new URL(documentInFrame.URL).pathname.includes("/" + theme + "/");
    }, theme);
  };
  for (const theme of await page.locator("#theme option").evaluateAll(options => options.map(o => o.value))) {
    await selectTheme(theme);
    const target = docs.locator('main a[href="Target.html"]').first();
    await target.hover();
    const card = docs.locator("#apidocs-card:popover-open");
    await card.waitFor();
    assert.match(await card.innerText(), /Selects the runtime/);
    await target.press("Escape");
    await card.waitFor({ state: "hidden" });
  }
  await selectTheme("elide");
  // A fallback can look correct even when the JAR omitted a bundled font.
  for (const font of ['16px "Inter Variable"', 'italic 16px "Inter Variable"', '16px "Instrument Sans Variable"']) {
    const loaded = await docs.locator("body").evaluate(async (body, font) => {
      const faces = await body.ownerDocument.fonts.load(font, "Elide");
      return faces.some(face => face.status === "loaded");
    }, font);
    assert.ok(loaded, font);
  }
  const search = docs.locator("[data-search] input");
  await search.fill("BuildStep");
  await docs.locator("#apidocs-result-0").waitFor();
  await search.press("Enter");
  await docs.locator("h1").filter({ hasText: "BuildStep" }).waitFor();
  const filter = docs.locator("[data-nav-filter] input");
  await filter.fill("Planner");
  await docs.locator("[data-filtered-out]").first().waitFor({ state: "attached" });
  await filter.fill("");
  await docs.locator("[data-theme-switch]").click();
  await docs.locator('html[data-theme="light"]').waitFor();
  // An outlined page offers the shortcuts in its page menu.
  await docs.locator("details.formats-menu > summary").click();
  await docs.locator("[data-keys-open]").click();
  await docs.locator("dialog[open]").waitFor();
  await page.keyboard.press("Escape");
  // Re-selecting the active controls must not reset a page reached through the reference itself.
  assert.equal(await page.evaluate(() => {
    const observer = new MutationObserver(() => {});
    observer.observe(document.querySelector("#reference"), { attributeFilter: ["src"] });
    document.querySelector("#theme").dispatchEvent(new Event("change"));
    const changes = observer.takeRecords().length;
    observer.disconnect();
    return changes;
  }), 0);
  await page.selectOption("#page", "example/runtime/PlanCatalog.html");
  await docs.getByText("safe for concurrent use", { exact: true }).waitFor();
  await page.selectOption("#page", "build-info/native-image.html");
  await docs.locator("details[data-report-preview] summary").click();
  const report = docs.frameLocator("iframe.build-report-frame").frameLocator("iframe");
  await report.getByText("Build Report - runtime-kit-1.0", { exact: true }).waitFor({ timeout: 20000 });
  assert.deepEqual(errors, []);
} finally {
  await browser.close();
}
