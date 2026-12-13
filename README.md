# Font Switcher

A Firefox extension for reading any website in any font installed on your computer or phone.

It works best on reading-focused sites like Substack, Medium and personal blogs. Font Switcher changes only the **typeface** of the body text: paragraphs, lists, quotes, captions and tables. Everything else stays as the site designed it, including layout, sizes, colours, headings, code blocks and icons.

Works in Firefox on desktop (Windows, macOS, Linux) and Android.

## Using it

1. Open a site, e.g. a Substack post.
2. Open Font Switcher:
   - **Desktop:** click the toolbar button.
   - **Android:** tap ⋮ → **Extensions** → **Font Switcher**.
3. Type the name of a font you have installed, e.g. `Iowan Old Style`, and press **Apply**.

The page changes immediately. Font Switcher remembers your choice for that site (`medium.com`, `example.substack.com`, …) and applies it on every visit. Other sites are left alone until you pick a font for them.

**Reset site** returns the site to its own font.

### Finding the exact font name

Firefox can't list your installed fonts, so you type the name yourself. Use the font's *family* name:

| System  | Where to look |
|---------|---------------|
| macOS   | **Font Book**: the name in the sidebar, e.g. `Iowan Old Style`, not `Iowan Old Style Roman`. |
| Windows | **Settings → Personalization → Fonts**: the name above each preview. |
| Linux   | Run `fc-list : family` in a terminal. |
| Android | Only the fonts that ship with the phone are available, usually `Roboto`, `Noto Serif`, `Noto Sans` and `Droid Serif`. Android doesn't let apps use fonts you download. |

After you press **Apply**, the popup tells you whether it found the font:

- **✓ Showing this site in …**: the font is applied.
- **⚠ … wasn't found on this page**: check the spelling against the table above. Also see *Troubleshooting* below.

Some sites ship their own copy of a popular font, e.g. Medium includes OpenDyslexic. On those sites you'll see the site's copy, which may look slightly different from the version you installed.

## Installing

Font Switcher isn't on addons.mozilla.org yet. Until it is, you can build it and load it yourself; see [CONTRIBUTING.md](CONTRIBUTING.md). A temporary add-on stays loaded until Firefox restarts.

## Troubleshooting

**"Font Switcher isn't running on this page yet."**
Reload the page. Pages that were open before you installed the extension, or before you granted access, don't have it yet.

**The popup asks me to grant access.**
Font Switcher needs permission to run on websites. Press **Grant access**, or go to `about:addons` → Font Switcher → **Permissions** and allow access to all websites.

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

If ordinary body text on a site stays unchanged, please open an issue with the link.

## Privacy

Font Switcher collects nothing and sends nothing anywhere. Your font choices are stored only in Firefox's local extension storage on your device.

## License

Font Switcher is free software, licensed under the [GNU General Public License v3.0 or later](LICENSE). Contributions are welcome; see [CONTRIBUTING.md](CONTRIBUTING.md).
