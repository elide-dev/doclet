import { mkdir } from "node:fs/promises";
import { fileURLToPath } from "node:url";
import { chromium } from "playwright-core";

const site = new URL("../../.dev/pages/", import.meta.url);
const output = new URL("../../docs/previews/", import.meta.url);
await mkdir(output, { recursive: true });
const browser = await chromium.launch({ channel: "chrome" });
try {
  const page = await browser.newPage({
    viewport: { width: 1280, height: 800 },
    colorScheme: "light",
    reducedMotion: "reduce",
  });
  async function open(path) {
    await page.goto(new URL(path, site).href);
    await page.evaluate(() => document.fonts.ready);
  }
  async function capture(name) {
    await page.screenshot({
      path: fileURLToPath(new URL(name + ".png", output)),
      animations: "disabled",
    });
  }
  await open("elide/example/runtime/BuildPlan.html");
  const target = page.locator('main a[href="Target.html"]').first();
  await target.hover();
  await page.locator("#apidocs-card:popover-open").getByText(/Selects the runtime/).waitFor();
  await capture("hovercard");

  await open("elide/example/runtime/PlanCatalog.html#find(java.lang.String)");
  const member = page.locator('details:has(> div > header[id="find(java.lang.String)"])');
  await member.getByText("the matching plan, or null on a miss").waitFor();
  await member.evaluate(el => el.scrollIntoView({ block: "start" }));
  await capture("nullness");

  await open("field-notes/build-info/jvm-artifacts.html");
  const jmod = page.locator("section.build-artifact").filter({ has: page.getByRole("heading", { name: "runtime-kit.jmod" }) });
  await jmod.locator("summary").click();
  await jmod.evaluate(el => el.scrollIntoView({ block: "center" }));
  await capture("jmod");

  await open("graalvm/build-info/native-image.html");
  await page.locator("details[data-report-preview] summary").click();
  const report = page.frameLocator("iframe.build-report-frame").frameLocator("iframe");
  await report.getByText("Build Report - runtime-kit-1.0", { exact: true }).waitFor();
  await capture("native-image");
} finally {
  await browser.close();
}
