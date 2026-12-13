# Reading Font Switcher

A Firefox extension for reading any website in any font installed on your computer or phone.

It works best on reading-focused sites like Substack, Medium and personal blogs. Reading Font Switcher changes only the **typeface** of the body text: paragraphs, lists, quotes, captions and tables. Everything else stays as the site designed it, including layout, sizes, colours, headings, code blocks and icons.

Works in Firefox on desktop (Windows, macOS, Linux) and Android.

## Using it

1. Open a site, e.g. a Substack post.
2. Open Reading Font Switcher:
   - **Desktop:** click the toolbar button.
   - **Android:** tap ⋮ → **Extensions** → **Reading Font Switcher**.
3. Either type the name of a font you have installed, e.g. `Iowan Old Style`, and press **Apply**, or pick one of the fonts that come with Reading Font Switcher from the dropdown.

The page changes immediately. Reading Font Switcher remembers your choice for that site (`medium.com`, `example.substack.com`, …) and applies it on every visit. Other sites are left alone until you pick a font for them.

**Reset site** returns the site to its own font.

### Fonts included with Reading Font Switcher

These four fonts ship inside the extension, so they work everywhere, including on Android:

| Font | Good for |
|------|----------|
| **OpenDyslexic** | Some readers with dyslexia; letters are weighted at the bottom. |
| **Atkinson Hyperlegible** | Low vision; very distinct letter shapes (I l 1, O 0). |
| **Lexend** | Easy reading; wide letter spacing. |
| **Literata** | Long-form reading; a serif designed for screens. |

If you also have one of these installed, your installed copy is used. The included copies cover Latin-alphabet languages (English and most European languages). Text in other scripts keeps the site's font.

### Finding the exact font name

Firefox can't list your installed fonts, so you type the name yourself. Use the font's *family* name:

| System  | Where to look |
|---------|---------------|
| macOS   | **Font Book**: the name in the sidebar, e.g. `Iowan Old Style`, not `Iowan Old Style Roman`. |
| Windows | **Settings → Personalization → Fonts**: the name above each preview. |
| Linux   | Run `fc-list : family` in a terminal. |
| Android | Only the fonts built into the phone, e.g. `Roboto`, `Noto Serif`, `Source Sans Pro`, `Cutive Mono` and `Coming Soon` (it varies by phone). Android doesn't let apps use fonts you download, so for anything else use the fonts that come with Reading Font Switcher. |

After you press **Apply**, the popup tells you whether it found the font:

- **✓ Showing this site in …**: the font is applied.
- **⚠ … wasn't found on this page**: check the spelling against the table above. Also see *Troubleshooting* below.

Some sites ship their own copy of a popular font, e.g. Medium includes OpenDyslexic. On those sites you'll see the site's copy, which may look slightly different from the version you installed.

## Installing

Install it from Firefox Add-ons: **[addons.mozilla.org/firefox/addon/reading-font-switcher](https://addons.mozilla.org/firefox/addon/reading-font-switcher/)**

- **Desktop:** open the link and click **Add to Firefox**.
- **Android:** open the link in Firefox for Android and tap **Add to Firefox**, or find it under **⋮ → Extensions → Discover more extensions**.

Updates install automatically. To build it from source instead, see [CONTRIBUTING.md](CONTRIBUTING.md).

## Troubleshooting

**"Reading Font Switcher isn't running on this page yet."**
Reload the page. Pages that were open before you installed the extension, or before you granted access, don't have it yet.

**The popup asks me to grant access.**
Reading Font Switcher needs permission to run on websites. Press **Grant access**, or go to `about:addons` → Reading Font Switcher → **Permissions** and allow access to all websites.

**⚠ The font isn't found, but I'm sure it's installed.**
Firefox's fingerprinting protection hides some fonts from websites. Fingerprinting means using details like your installed fonts to track you. This mostly happens in **private windows** and with **Strict** Enhanced Tracking Protection, and the extension sees what the page sees. You can loosen it in `about:config`:

- Set `layout.css.font-visibility.private` (private windows) or `layout.css.font-visibility.trackingprotection` (Strict mode) to `3`, which allows all fonts.
- Doing this makes your browser somewhat easier to fingerprint.

**Some text didn't change.**
This is expected for:
- Headings (by design, for now).
- Code and icons (on purpose).
- Text inside embedded frames, and some web components (shadow DOM).
- Firefox's own pages and addons.mozilla.org: Firefox doesn't allow extensions there.

If ordinary body text on a site stays unchanged, please [open an issue](https://github.com/bemica/reading-font-switcher/issues) with the link.

## Privacy

Reading Font Switcher collects nothing and sends nothing anywhere. Your font choices are stored only in Firefox's local extension storage on your device. The included fonts load from the extension itself, never from the internet.

## License

Reading Font Switcher is free software, licensed under the [GNU General Public License v3.0 or later](LICENSE) (GPL-3.0-or-later). Contributions are welcome; see [CONTRIBUTING.md](CONTRIBUTING.md).

The included fonts are not part of the GPL code. Each is licensed under the [SIL Open Font License 1.1](https://openfontlicense.org/), and its license ships next to the font files in the extension (`fonts/<name>/LICENSE`):

- **OpenDyslexic** by Abbie Gonzalez
- **Atkinson Hyperlegible** by the Braille Institute of America, Inc.
- **Lexend** by The Lexend Project Authors
- **Literata** by The Literata Project Authors

They are packaged by [Fontsource](https://fontsource.org/).
