// SPDX-License-Identifier: GPL-3.0-or-later
//
// Prints the metadata JSON that `web-ext sign --amo-metadata` sends to
// addons.mozilla.org: the store listing from amo/listing.json, plus this
// version's license and release notes.
//
// Usage: RELEASE_NOTES="<markdown>" node dev/amo-metadata.mjs > amo-metadata.json
//
// The listing is sent with every release, so the AMO page always matches
// amo/listing.json. Edit the listing there, not on the AMO website.
import { readFileSync } from "node:fs";

/** AMO shows release notes as plain text, so strip the Markdown that
 *  release-please writes (headings, links, commit-hash references). */
function plainReleaseNotes(markdown) {
  return markdown
    .replace(/^#+\s*\[?([^\]\n]*)\]?(\([^)]*\))?.*$/gm, "$1")   // "## [1.2.0](url) (date)" -> "1.2.0"
    .replace(/\s*\(\[[0-9a-f]{7,}\]\([^)]*\)\)/g, "")             // " ([abc1234](url))"
    .replace(/\[([^\]]*)\]\([^)]*\)/g, "$1")                     // "[text](url)" -> "text"
    .replace(/\*\*([^*]*)\*\*/g, "$1")                            // "**bold**" -> "bold"
    .replace(/^\* /gm, "- ")
    .replace(/\n{3,}/g, "\n\n")
    .trim();
}

const listing = JSON.parse(readFileSync("amo/listing.json", "utf8"));
const notes = plainReleaseNotes(process.env.RELEASE_NOTES ?? "");

const metadata = {
  ...listing,
  version: {
    // AMO's built-in licenses have no "or later" variants, and a custom
    // license isn't wanted. GPL-3.0-or-later code may be distributed under
    // GPL v3, so AMO's built-in "GPL-3.0-only" is accurate for this release.
    license: "GPL-3.0-only",
    ...(notes && { release_notes: { "en-US": notes } }),
  },
};
process.stdout.write(JSON.stringify(metadata, null, 2) + "\n");
