# Contributing to Reading Font Switcher

Thanks for helping. This guide covers setup, the dev loop, how the code fits together, testing and releasing. No browser-extension experience needed.

## Pull request checklist

Two rules are enforced on `main`, so set them up before your first commit:

- [ ] **Every commit message follows [Conventional Commits](#commit-messages)**, e.g. `fix: keep icon fonts on Medium`. Version numbers and the changelog are generated from them.
- [ ] **Every commit is [signed](#signed-commits)** and shows as "Verified" on GitHub. Unsigned commits can't be merged.

Also:

- [ ] `npm test`, `npm run lint` and `npm run check:css` pass. CI runs them too.
- [ ] Docs are updated if behaviour or commands changed: README.md for users, this file for developers, CLAUDE.md for AI agents.

## Prerequisites

| Tool | Why | macOS (Homebrew) |
|------|-----|------------------|
| Node.js 20+ | runs shadow-cljs, web-ext and the tests | `brew install node` |
| A JDK 21+ | the ClojureScript compiler runs on the JVM | `brew install openjdk` |
| Firefox | to run the extension | — |
| clj-kondo | linter (`npm run lint`) | `brew install borkdude/brew/clj-kondo` |
| geckodriver | drives headless Firefox for `npm run check:css` | `brew install geckodriver` |

Homebrew's `openjdk` is "keg-only", so it isn't on your `PATH` by default. Either follow the symlink instructions `brew info openjdk` prints, or add this to your shell profile:

```sh
export PATH="/opt/homebrew/opt/openjdk/bin:$PATH"
```

Then:

```sh
npm install
```

## Everyday commands

| Command | What it does |
|---------|--------------|
| `npm run dev` | Rebuilds on every save and opens a fresh Firefox with the extension loaded. Firefox reloads the extension automatically. |
| `npm run dev:android` | The same, on an Android phone (see below). |
| `npm test` | Unit tests for the pure namespaces, run under Node. |
| `npm run check:css` | Renders a fixture page in headless Firefox with the real stylesheet and fails unless every case passes. Also saves `out/css-fixture.png`. |
| `npm run lint` | `clj-kondo` (ClojureScript) and `web-ext lint` (manifest/extension rules). |
| `npm run build` | Release build into `extension/js/` (also runs `npm run fonts`). |
| `npm run fonts` | Copies the bundled fonts into `extension/fonts/`. It runs automatically before builds and tests. |
| `npm run package` | Build, then zip `extension/` into `web-ext-artifacts/`. |

**Faster rebuilds:** run `npx shadow-cljs server` in a second terminal. The build commands then reuse that warm JVM, and a rebuild takes a few seconds instead of about 20.

### Debugging

- **Popup:** open `about:debugging#/runtime/this-firefox` → Reading Font Switcher → **Inspect**. To stop the popup closing while you inspect it, use the ⋯ menu in the devtools and enable **Disable Popup Auto-Hide**.
- **Content script:** open the page's normal devtools console. Content-script logs appear there.
- `npm run dev` builds with `--debug`, which keeps readable names in the compiled JS.

### Running on Android

1. On the phone, enable **Developer options → USB debugging**.
2. In Firefox for Android, enable **Settings → Remote debugging via USB**.
3. Install `adb` (`brew install android-platform-tools`), connect the phone and run `adb devices` to get its ID.
4. Run:
   ```sh
   WEB_EXT_ADB_DEVICE=<id> WEB_EXT_FIREFOX_APK=org.mozilla.firefox npm run dev:android
   ```
   The variable must be `WEB_EXT_ADB_DEVICE`. `--android-device` is only an alias, and web-ext silently ignores `WEB_EXT_*` variables named after aliases.
   For Firefox Nightly, use `org.mozilla.fenix` as the APK.
5. Open the popup from **⋮ → Extensions → Reading Font Switcher**.

Things that differ from desktop:

- **No throwaway profile.** web-ext asks Firefox to start with a temporary profile, but Firefox for Android (release) ignores the request. The extension is installed temporarily into **your normal profile, alongside your tabs and other add-ons**, and is removed when Firefox restarts.
  - To keep your everyday browser out of it, install **Firefox Nightly** from the Play Store, enable remote debugging there, and use `WEB_EXT_FIREFOX_APK=org.mozilla.fenix`. Nightly is a separate app with its own data.
- **Check that the install happened.** web-ext can stall after `You can connect to this Android device on TCP port …` without installing anything. If Reading Font Switcher isn't listed under **⋮ → Extensions**, look in web-ext's output for an error.

## How it works

The extension is a folder (`extension/`) that Firefox loads directly. It has two scripts, both written in ClojureScript and compiled by shadow-cljs:

```
popup (popup.cljs)                         content script (content.cljs), one per tab
  ├─ asks content script for status ─────▶ replies {hostname, font, detected}
  ├─ writes storage.local "site:<host>" ──┐
  └─ "Reset" removes the key              └▶ storage.onChanged → add/update/remove <style>
```

- **storage.local is the single source of truth.** The popup only writes settings. Every content script listens for changes, so all open tabs of a site update together. There is no background script.
- **The content script** runs on every page at `document_start`. If the site has a stored font, it inserts one `<style id="font-switcher-style">` element. That is the only thing it ever adds to a page.
- **The stylesheet** (built by `font-switcher.css/font-css`) sets only `font-family`:
  - It applies to `p, li, blockquote, figcaption, dt, dd, td, th` and their descendants.
  - It skips code and icon elements.
  - An `:not(#…)` trick raises its specificity so it beats most site styles.
- **Bundled fonts.** Four open-licensed fonts ship in `extension/fonts/` because Android can't install fonts.
  - The stylesheet asks for the typed name first, then our copy under a private name (`"Literata", "Reading Font Switcher Literata", sans-serif`). An installed copy wins.
  - `font-switcher.webfonts` fetches the files and registers them as raw bytes with `new FontFace(…)` + `document.fonts.add`. The page's Content-Security-Policy can't block bytes, only URLs.
  - Content scripts can only read the files because `manifest.json` lists them under `web_accessible_resources`.
- **Font detection.** Firefox has no API that lists installed fonts. Instead, `font-switcher.detect` measures text on a canvas with and without the font. It runs inside the page, so it respects Firefox's font-visibility rules for that page.
  - A page's own `@font-face` of the same name (Medium ships `OpenDyslexic`) shadows the system font. It also measures as the fallback until it has downloaded.
  - So detection first calls `document.fonts.load(...)`, with a 3 s timeout, and only then measures.

### Source map

| Path | Responsibility |
|------|----------------|
| `extension/manifest.json` | What Firefox needs to know: permissions, scripts, popup, IDs. |
| `extension/popup/` | Popup HTML and CSS (no logic). |
| `src/main/font_switcher/css.cljs` | **Pure.** Font name → stylesheet; escaping; which elements are affected. |
| `src/main/font_switcher/site.cljs` | **Pure.** Hostname → storage key. |
| `src/main/font_switcher/messages.cljs` | The popup ↔ content-script message format. |
| `src/main/font_switcher/storage.cljs` | All `browser.storage` access. |
| `src/main/font_switcher/detect.cljs` | Canvas-based font detection. |
| `src/main/font_switcher/bundled.cljs` | **Pure.** Catalog of bundled fonts (names, files, weights, character ranges). |
| `src/main/font_switcher/webfonts.cljs` | Registers bundled fonts with a page. |
| `dev/copy-fonts.mjs` | Copies bundled fonts from the `@fontsource/*` devDependencies into `extension/fonts/` (gitignored). |
| `src/main/font_switcher/content.cljs` | Content-script entry point. |
| `src/main/font_switcher/popup.cljs` | Popup entry point. |
| `src/test/` | `cljs.test` unit tests (files end in `_test.cljs`). |
| `dev/check-css.mjs`, `dev/css-fixture.html` | The `check:css` test and its fixture page. |
| `dev/amo-metadata.mjs` | Builds the metadata sent to addons.mozilla.org on release. |
| `amo/listing.json` | The addons.mozilla.org store listing: name, summary, description, categories. |
| `.github/workflows/ci.yml` | CI: runs on every push and pull request. |
| `.github/workflows/release.yml` | Release automation (release-please + store submission). |
| `.github/actions/setup/` | Toolchain setup shared by both workflows. |
| `release-please-config.json`, `.release-please-manifest.json` | release-please settings and the last released version. |

### Why not `shadow-cljs watch`?

shadow-cljs development builds load code with `eval`. Firefox forbids `eval` in Manifest V3 extensions. So every build, even in `npm run dev`, is a `release` build. In development we add `--debug` so the output stays readable. You lose the REPL and hot reload, but `web-ext` reloads the extension on every rebuild, which is good enough for a project this small.

## Making changes

### Changing which elements are affected

1. Edit `text-elements` or `excluded-elements` in `css.cljs`.
2. Add a case to `dev/css-fixture.html`: an element with an `id`, and its expected font in the `expect` table.
3. Run `npm run check:css` and confirm every row says PASS.

### Adding a bundled font

Bundled fonts must be under an open license that allows redistribution, e.g. the SIL OFL.

1. `npm install --save-dev --save-exact @fontsource/<id>@<version>`. Pick a version at least two weeks old.
2. Add an entry to `fonts` in `src/main/font_switcher/bundled.cljs`. Check the package's `files/` folder for which subsets, weights and styles exist, and its `unicode.json` for the character ranges.
3. Credit the font in README.md.
4. Run `npm test`. `bundled_test.cljs` fails if the catalog and the copied files don't match exactly.

`dev/copy-fonts.mjs` copies weights 400 and 700, normal and italic, in the `latin` and `latin-ext` subsets. To ship anything else, change both the script and the catalog.

### Code style

- Every source file starts with `;; SPDX-License-Identifier: GPL-3.0-or-later` (or the HTML/CSS/JS comment equivalent).
- Every namespace has a docstring saying what it owns; public functions have docstrings.
- Pure logic goes in `css.cljs` or `site.cljs` (or a new pure namespace) and gets unit tests. Only `storage.cljs`, `content.cljs`, `popup.cljs`, `detect.cljs` and `webfonts.cljs` touch browser APIs.
- Hint JS objects with `^js` so advanced compilation doesn't rename their properties. Check that the build reports `0 warnings`.
- Any user input that ends up in CSS goes through `font-switcher.css/css-string`.
- Keep the content script small, because it loads on every page. Avoid adding dependencies.
- `npm test`, `npm run check:css` and `npm run lint` must all pass. CI runs them on every push and pull request.

### Manual test checklist

Run `npm run dev` and check:

- [ ] On a Substack post and a Medium article, applying an installed font switches body text without a reload. Headings and code keep their font, and the popup shows ✓.
- [ ] After a reload, the font is still applied, with no flash of the original font.
- [ ] A made-up font name shows ⚠.
- [ ] Entering `x" } body{display:none` leaves the page intact.
- [ ] **Reset site** restores the original font. Other sites are unaffected.
- [ ] On `about:addons`, the popup says fonts can't be changed there.
- [ ] Picking an included font from the dropdown applies it, including on Android.
- [ ] On Android, the popup is usable at phone width.

## Commit messages

This project uses [Conventional Commits](https://www.conventionalcommits.org/). Release automation reads commit messages on `main` to choose the next version and write the changelog:

| Message starts with | Means | Version bump |
|---------------------|-------|--------------|
| `feat: …` | a new user-facing feature | minor (1.2.0 → 1.3.0) |
| `fix: …` | a user-facing bug fix | patch (1.2.0 → 1.2.1) |
| `feat!: …`, or a `BREAKING CHANGE:` footer | a change that breaks existing behaviour | major (1.2.0 → 2.0.0) |
| `docs:`, `chore:`, `ci:`, `test:`, `refactor:`, `build:` | everything else | none |

Pull requests are merged with a merge commit, which keeps every commit's message, so make **each** commit conventional, not just the first one. Give the pull request a conventional title too; if it's ever squash-merged, the title becomes the commit message.

## Signed commits

Every commit on `main` must be signed with a GPG or SSH key, so GitHub can show that it really came from you ("Verified"). The repository enforces this; a pull request with unsigned commits can't be merged.

The quickest setup uses the SSH key you probably already use for GitHub:

```sh
git config --global gpg.format ssh
git config --global user.signingkey ~/.ssh/id_ed25519.pub   # your public key
git config --global commit.gpgsign true                     # sign every commit
```

Then add the **same public key** to GitHub a second time, as a *signing* key: go to **Settings → SSH and GPG keys → New SSH key** and set **Key type: Signing Key**. To use GPG instead, see GitHub's guide, [Signing commits](https://docs.github.com/en/authentication/managing-commit-signature-verification/signing-commits).

Check it worked: `git log --show-signature -1` locally, or look for the **Verified** badge next to your commits on GitHub.

Already made unsigned commits on your branch? Re-sign them all, then force-push your branch:

```sh
git rebase --exec 'git commit --amend --no-edit -S' main
git push --force-with-lease
```

## CI

`.github/workflows/ci.yml` runs on every push and pull request, on every branch: unit tests, build, lint, `check:css` and packaging. The packaged extension and the CSS screenshot are attached to each run as artifacts.

## Releasing

Releases are automated, and they only ever come from `main`:

1. Every push to `main` makes [release-please](https://github.com/googleapis/release-please) open or update a pull request titled **chore(main): release X.Y.Z**. It bumps the version in `package.json` and `extension/manifest.json` and adds the new commits to `CHANGELOG.md`. Don't bump versions by hand.
2. When you're ready to release, **merge that pull request**. release-please then tags the merge commit (`vX.Y.Z`) and creates a GitHub Release.
3. The `publish` job then runs on that exact tagged commit:
   - It checks that the version matches the tag.
   - It runs the tests, lint and `check:css`.
   - It submits the build, the source code and the listing to addons.mozilla.org (AMO) on the public, **listed** channel.
   - It attaches the packaged extension and source code to the GitHub Release.
4. AMO reviews the submission. That can take from minutes to days. The new version goes live, and reaches users through Firefox's automatic updates, once approved.

The AMO store page (name, summary, description, categories) is defined in `amo/listing.json` and sent with every release. Edit it there, not on the AMO website, or the next release will overwrite your edits.

AMO requires the source code of compiled extensions. The release uploads a `git archive` of the tagged commit; reviewers rebuild it with `npm ci && npm run build` (Node 20+ and a JDK 21+), whose output is `extension/js/` and `extension/fonts/`.

### One-time setup

1. **AMO account:** sign in at [addons.mozilla.org/developers](https://addons.mozilla.org/developers/) with a Mozilla account and accept the developer agreement. Your profile's **display name** is shown publicly as the author, and it can be a pseudonym.
2. **API credentials:** generate them at [Manage API Keys](https://addons.mozilla.org/developers/addon/api/key/).
3. **GitHub secrets:** in the repository, go to **Settings → Secrets and variables → Actions** and add:
   - `AMO_JWT_ISSUER`, the "JWT issuer"
   - `AMO_JWT_SECRET`, the "JWT secret"
4. **Let release-please open pull requests:** under **Settings → Actions → General → Workflow permissions**, enable **Allow GitHub Actions to create and approve pull requests**.
5. **Protect `main`:** under **Settings → Rules → Rulesets → New branch ruleset**, target the default branch and enable at least:
   - **Require signed commits**. See [Signed commits](#signed-commits).
   - **Require a pull request before merging**, so changes arrive through reviewed pull requests.
   - **Block force pushes**.

   Pull requests opened by GitHub Actions (release-please's) don't trigger CI. So don't make CI a *required* status check, or the release PR can't be merged without an override. The `publish` job re-runs every check before submitting anyway.
6. **Merge pull requests with "Create a merge commit".** GitHub signs the merge commits it creates, and the contributors' own signed commits are kept as they are. "Rebase and merge" re-creates the commits, so they no longer carry their authors' signatures.

The first release creates the add-on on AMO from `amo/listing.json`. After that, each release adds a new version.

### If the store submission fails

The GitHub Release and tag still exist. Fix the problem on `main` with a `fix:` commit; the next release will carry it. To resubmit the same version by hand, check out the tag and run:

```sh
npm ci && npm run package
git archive --format=zip --output=web-ext-artifacts/source-code.zip HEAD
node dev/amo-metadata.mjs > amo-metadata.json
WEB_EXT_API_KEY=… WEB_EXT_API_SECRET=… npx web-ext sign --channel listed \
  --amo-metadata amo-metadata.json --upload-source-code web-ext-artifacts/source-code.zip --approval-timeout 0
```

## License

By contributing, you agree that your contributions are licensed under the [GPL-3.0-or-later](LICENSE).
