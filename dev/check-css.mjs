// SPDX-License-Identifier: GPL-3.0-or-later
//
// `npm run check:css`: renders dev/css-fixture.html with the real generated
// stylesheet in headless Firefox (driven by geckodriver over WebDriver), reads
// the PASS/FAIL table the page computes, and exits non-zero on any FAIL.
// Also saves out/css-fixture.png for a visual check.
//
// Needs Firefox and geckodriver (`brew install geckodriver`; preinstalled on
// GitHub's Ubuntu runners). Overrides: GECKODRIVER=/path/to/geckodriver,
// FIREFOX=/path/to/firefox.
import { spawn } from "node:child_process";
import { readFileSync, writeFileSync } from "node:fs";
import { createRequire } from "node:module";
import { createServer } from "node:net";
import { resolve } from "node:path";
import { pathToFileURL } from "node:url";

// 1. Get the real stylesheet from the compiled test bundle.
const require = createRequire(import.meta.url);
const realExit = process.exit;
process.exit = () => {}; // the :node-test bundle exits after running its tests
require("../out/test.js");
process.exit = realExit;
const css = globalThis.font_switcher.css.font_css("Courier New");

const page = resolve("out/css-fixture.html");
writeFileSync(page, readFileSync("dev/css-fixture.html", "utf8").replace("/*FONT_SWITCHER_CSS*/", css));

// 2. Start geckodriver on a free port.
const port = await new Promise(done => {
  const server = createServer().listen(0, () => { const { port } = server.address(); server.close(() => done(port)); });
});
const driver = spawn(process.env.GECKODRIVER ?? "geckodriver", ["--port", String(port)], { stdio: "ignore" });
const base = `http://127.0.0.1:${port}`;
const call = async (method, path, body) => {
  const response = await fetch(base + path, {
    method, headers: { "content-type": "application/json" }, body: body && JSON.stringify(body),
  });
  const { value } = await response.json();
  if (value?.error) throw new Error(`${value.error}: ${value.message}`);
  return value;
};
for (let i = 0; ; i++) {
  try { if ((await call("GET", "/status")).ready) break; } catch { /* not up yet */ }
  if (i > 50) throw new Error("geckodriver did not start; is it installed?");
  await new Promise(done => setTimeout(done, 100));
}

// 3. Render the fixture and read the results table.
let failed = true;
const firefoxOptions = { args: ["-headless"], ...(process.env.FIREFOX && { binary: process.env.FIREFOX }) };
const { sessionId } = await call("POST", "/session", { capabilities: { alwaysMatch: { "moz:firefoxOptions": firefoxOptions } } });
try {
  await call("POST", `/session/${sessionId}/url`, { url: pathToFileURL(page).href });
  const rows = await call("POST", `/session/${sessionId}/execute/sync`, {
    args: [], script: `return [...document.querySelectorAll("#results tr")].map(tr => [...tr.cells].map(td => td.textContent));`,
  });
  const png = await call("GET", `/session/${sessionId}/screenshot`);
  writeFileSync("out/css-fixture.png", Buffer.from(png, "base64"));
  for (const [result, id, fontFamily] of rows) console.log(`${result}  ${id.padEnd(8)} ${fontFamily}`);
  failed = rows.length === 0 || rows.some(([result]) => result !== "PASS");
  console.log(failed ? "\ncheck:css FAILED" : `\ncheck:css passed (${rows.length} cases). Screenshot: out/css-fixture.png`);
} finally {
  await call("DELETE", `/session/${sessionId}`).catch(() => {});
  driver.kill();
}
process.exit(failed ? 1 : 0);
