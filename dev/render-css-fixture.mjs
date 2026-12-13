// SPDX-License-Identifier: GPL-3.0-or-later
//
// Renders dev/css-fixture.html with the real generated stylesheet in headless
// Firefox and saves a screenshot to out/css-fixture.png. Run via
// `npm run check:css`, then open the PNG: every row must say PASS.
//
// Set FIREFOX=/path/to/firefox if Firefox isn't at the macOS default location.
import { execFileSync } from "node:child_process";
import { mkdtempSync, readFileSync, writeFileSync } from "node:fs";
import { createRequire } from "node:module";
import { resolve } from "node:path";
import { pathToFileURL } from "node:url";

const require = createRequire(import.meta.url);
const realExit = process.exit;
process.exit = () => {}; // the :node-test bundle exits after running its tests
require("../out/test.js");
process.exit = realExit;

const css = globalThis.font_switcher.css.font_css("Courier New");
const html = readFileSync("dev/css-fixture.html", "utf8").replace("/*FONT_SWITCHER_CSS*/", css);
const page = resolve("out/css-fixture.html");
const png = resolve("out/css-fixture.png");
writeFileSync(page, html);

const firefox = process.env.FIREFOX ?? "/Applications/Firefox.app/Contents/MacOS/firefox";
const profile = mkdtempSync(resolve("out/ff-profile-"));
execFileSync(firefox, [
  "--headless", "--no-remote", "--profile", profile,
  "--window-size=900,700", "--screenshot", png, pathToFileURL(page).href,
], { stdio: "ignore" });
console.log(`Screenshot written to ${png}; every row must say PASS.`);
