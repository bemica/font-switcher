// SPDX-License-Identifier: GPL-3.0-or-later
//
// Copies the bundled fonts from the pinned @fontsource/* devDependencies into
// extension/fonts/<id>/ (gitignored), together with each font's license.
// Runs automatically before every build and test (see package.json).
//
// What gets copied must match the catalog in src/main/font_switcher/bundled.cljs;
// src/test/font_switcher/bundled_test.cljs checks both directions.
// To add a font: add its @fontsource package as an exact devDependency, add it
// to the catalog, run `npm test`.
import { copyFileSync, existsSync, mkdirSync, readFileSync, readdirSync, rmSync } from "node:fs";
import { join } from "node:path";

const SUBSETS = ["latin", "latin-ext"];
const WEIGHTS = ["400", "700"];
const STYLES = ["normal", "italic"];
const OUT = "extension/fonts";

const pkg = JSON.parse(readFileSync("package.json", "utf8"));
const ids = Object.keys(pkg.devDependencies)
  .filter(name => name.startsWith("@fontsource/"))
  .map(name => name.slice("@fontsource/".length));

rmSync(OUT, { recursive: true, force: true });
let count = 0;
for (const id of ids) {
  const src = join("node_modules", "@fontsource", id);
  const dest = join(OUT, id);
  mkdirSync(dest, { recursive: true });
  copyFileSync(join(src, "LICENSE"), join(dest, "LICENSE"));
  for (const subset of SUBSETS) for (const weight of WEIGHTS) for (const style of STYLES) {
    const file = `${id}-${subset}-${weight}-${style}.woff2`;
    if (existsSync(join(src, "files", file))) {
      copyFileSync(join(src, "files", file), join(dest, file));
      count++;
    }
  }
}
console.log(`copy-fonts: ${count} font files from ${ids.length} families -> ${OUT}/`);
