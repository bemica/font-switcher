# CLAUDE.md

**Reading Font Switcher** (repo `bemica/reading-font-switcher`, extension ID `reading-font-switcher@bemica.github.io`, which must never change): a Firefox-only WebExtension (Manifest V3, desktop + Android) that changes a site's body-text `font-family` to a user-typed font, remembered per hostname. Written in ClojureScript (shadow-cljs). Licensed GPL-3.0-or-later (the AMO listing deliberately uses AMO's built-in `GPL-3.0-only`, which this permits; see `dev/amo-metadata.mjs`). Human-facing docs: README.md (users), CONTRIBUTING.md (developers; full architecture and source map).

## Commands

The JDK is Homebrew keg-only. Prefix commands with `export PATH="/opt/homebrew/opt/openjdk/bin:$PATH";` if `java` isn't found.

- `npm test`: cljs.test unit tests (`:test` build, Node).
- `npm run check:css`: renders `dev/css-fixture.html` with the real stylesheet in headless Firefox (via geckodriver). Exits non-zero unless every case passes, and saves `out/css-fixture.png`. Needs to run outside the command sandbox, because Firefox can't start inside it.
- `npm run lint`: clj-kondo + `web-ext lint`. Must report 0 errors and 0 warnings.
- `npm run build`: release builds into `extension/js/` (gitignored). The output must report `0 warnings`.
- `npm run dev` / `npm run dev:android`: interactive. Launch them only when the user asks.
- `actionlint`: validates `.github/workflows/*.yml` after editing them.

## Architecture (where things live)

- `extension/`: the unpacked extension root: `manifest.json`, `popup/` (HTML and CSS only), `icons/`.
- `src/main/font_switcher/`:
  - `css.cljs`, `site.cljs`: **pure**, unit-tested.
  - `storage.cljs`: the only `browser.storage` access.
  - `messages.cljs`: the popup ↔ content-script protocol. There is one message, `get-status`.
  - `detect.cljs`: canvas width-comparison font detection.
  - `bundled.cljs`: **pure**, the catalog of fonts shipped in `extension/fonts/`.
  - `webfonts.cljs`: registers bundled fonts with a page (`FontFace` from bytes + `document.fonts.add`).
  - `content.cljs`, `popup.cljs`: entry points (`init`).
- Data flow: the popup writes `storage.local["site:<host>"] = {font}`. Content scripts listen to `storage.onChanged` and add, update or remove `<style id="font-switcher-style">`. There is no background script.
- Bundled fonts: if the stored name matches `bundled/find-font`, the stylesheet falls back to `"Reading Font Switcher <Family>"`, and the content script registers those files first. Font files come from pinned `@fontsource/*` devDependencies via `dev/copy-fonts.mjs` (gitignored output; run automatically by `build`, `build:debug` and `test`).

CI and releases (details in CONTRIBUTING.md, "CI" and "Releasing"):
- `.github/workflows/ci.yml` runs tests, build, lint, `check:css` and packaging on every push and PR. `.github/actions/setup/` is the shared toolchain setup.
- `.github/workflows/release.yml`: release-please keeps a release PR open on `main`; merging it tags `vX.Y.Z`. The `publish` job then submits that tag to addons.mozilla.org (listed channel) via `web-ext sign`, with `amo/listing.json` as store metadata (built by `dev/amo-metadata.mjs`).

## Invariants (don't break these)

1. The injected CSS sets **only `font-family`**. Never touch size, weight, spacing, colour or layout.
2. Every user string interpolated into CSS goes through `font-switcher.css/css-string`. Keep `css-string-injection-test` passing.
3. The content script inserts exactly one element, the `<style>`, using `textContent`, never `innerHTML`.
4. No background script, and no new permissions beyond `storage` + `<all_urls>` (plus `web_accessible_resources` for `fonts/*`), without discussing it with the user. AMO reviews permissions.
5. Font detection runs in the content script (the page context), not the popup. Firefox's font-visibility rules differ per page.
6. Storage keys come from `font-switcher.site/site-key` in both scripts. Values are objects (`{font: …}`), so future settings can be added.
7. The content script loads on every page. Keep it small, and add no runtime dependencies. Bundled font files are fetched only on sites where that font is chosen.
8. Bundled fonts are registered from bytes, never by giving the page a `moz-extension://` URL. Page CSP (`font-src`) blocks URLs but not bytes; verified on github.com.
9. Every bundled font must have an open license, with its LICENSE copied next to its files and a credit in README.md. `bundled_test.cljs` checks the files and the license.
10. **Commit messages follow Conventional Commits** (`feat:`, `fix:`, `docs:`, `chore:`, …), every commit, not just the first in a branch. release-please derives versions and the changelog from them. Never bump `version` in `package.json` or `manifest.json` by hand.
11. **Every commit must be signed**; `main` rejects unsigned commits. The user's git config signs automatically (`commit.gpgsign`). Never pass `--no-gpg-sign` or change signing config. If signing fails, stop and tell the user. PRs are merged with merge commits, not rebase.
12. Releases come only from `main` through the release PR. Never push tags or run `web-ext sign` yourself unless the user asks.
13. GitHub Actions are pinned to full commit SHAs, with the tag in a comment. Use releases at least two weeks old, the same rule as npm dependencies (exact versions).
14. The AMO store listing lives in `amo/listing.json`. Change it there, not on AMO.

## Gotchas

- **No `shadow-cljs watch` or `compile` for the extension.** Dev builds load code with `eval`, which the MV3 CSP blocks. Always use `release` (`--debug` for readable output). `compile` is fine for the `:test` build only.
- **Advanced compilation renames properties.** Hint JS values with `^js` (and write `#js {...}` literals) so `:infer-externs :auto` keeps property names like `.-font` and `.-detected`. A build with warnings usually means a missing hint.
- **Pages can declare web fonts with the same name as system fonts** (Medium ships `OpenDyslexic`). Until such a font loads, canvas measures the fallback. That's why `detect/check-available` awaits `document.fonts.load` before measuring. Don't make detection synchronous again.
- `js-await` (from `shadow.cljs.modern`) is used for promises. clj-kondo understands it via `.clj-kondo/hooks/js_await.clj`.
- `gecko_android.strict_min_version` must stay ≥ 142, because that's when Android started supporting `data_collection_permissions`. Desktop's minimum is 140 (ESR).
- zsh `noclobber` may be on. Use `>|` to overwrite files from the shell, or use the Write tool.

## Verifying a change

1. `npm test && npm run lint && npm run build` all pass with 0 warnings.
2. For CSS or selector changes, also run `npm run check:css`. Add a fixture case for new behaviour.
3. Anything that needs a real page (popup, storage, detection) isn't automated in the repo yet. Tell the user which items from the manual checklist in CONTRIBUTING.md to run.

## Conventions

- Every file starts with an SPDX header: `;; SPDX-License-Identifier: GPL-3.0-or-later`.
- Every namespace has a docstring stating its responsibility; public fns have docstrings.
- New pure logic goes in a pure namespace with tests under `src/test/font_switcher/*_test.cljs`.
- Update README.md, CONTRIBUTING.md and this file whenever behaviour, commands or architecture change.
