;; SPDX-License-Identifier: GPL-3.0-or-later
(ns font-switcher.bundled
  "Catalog of the fonts shipped inside the extension. Pure data and lookups.

  Why bundle at all: Android doesn't let users install fonts for other apps,
  so on a phone only the OS's own fonts exist. Bundled fonts work everywhere.

  The files live in extension/fonts/<id>/. dev/copy-fonts.mjs copies them from
  the pinned @fontsource/<id> devDependencies, along with each font's (SIL OFL)
  license. bundled_test.cljs checks that this catalog and the copied files
  match exactly.

  A bundled font is a *fallback*. The stylesheet asks for the user's typed name
  first (an installed copy, or the page's own web font) and then for our copy,
  registered under `internal-family` (see font-switcher.css/font-families)."
  (:require [clojure.string :as str]))

;; Unicode ranges of Fontsource's subsets (same in every package; see the
;; packages' unicode.json). They let the browser skip files a page doesn't need.
(def ^:private latin-range
  "U+0000-00FF,U+0131,U+0152-0153,U+02BB-02BC,U+02C6,U+02DA,U+02DC,U+0304,U+0308,U+0329,U+2000-206F,U+20AC,U+2122,U+2191,U+2193,U+2212,U+2215,U+FEFF,U+FFFD")

(def ^:private latin-ext-range
  "U+0100-02BA,U+02BD-02C5,U+02C7-02CC,U+02CE-02D7,U+02DD-02FF,U+0304,U+0308,U+0329,U+1D00-1DBF,U+1E00-1E9F,U+1EF2-1EFF,U+2020,U+20A0-20AB,U+20AD-20C0,U+2113,U+2C60-2C7F,U+A720-A7FF")

(def fonts
  "Bundled families, in the order the popup lists them.
    :id       Fontsource package id = folder name in extension/fonts/
    :family   the name users see, pick and type
    :subsets  {subset-name unicode-range}; nil range = the file has no subsetting
    :weights  CSS font-weights shipped
    :styles   CSS font-styles shipped"
  [{:id      "opendyslexic"
    :family  "OpenDyslexic"
    :subsets {"latin" nil}
    :weights [400 700]
    :styles  ["normal" "italic"]}
   {:id      "atkinson-hyperlegible"
    :family  "Atkinson Hyperlegible"
    :subsets {"latin" latin-range "latin-ext" latin-ext-range}
    :weights [400 700]
    :styles  ["normal" "italic"]}
   {:id      "lexend"
    :family  "Lexend"
    :subsets {"latin" latin-range "latin-ext" latin-ext-range}
    :weights [400 700]
    :styles  ["normal"]}
   {:id      "literata"
    :family  "Literata"
    :subsets {"latin" latin-range "latin-ext" latin-ext-range}
    :weights [400 700]
    :styles  ["normal" "italic"]}])

(defn find-font
  "The bundled font whose family is `font-name` (ignoring case, like CSS), or nil."
  [font-name]
  (let [wanted (str/lower-case (or font-name ""))]
    (some #(when (= wanted (str/lower-case (:family %))) %) fonts)))

(defn internal-family
  "Family name our copy is registered under. It is distinct from the real name,
  so it never merges with an installed font or the page's own web font."
  [font]
  (str "Reading Font Switcher " (:family font)))

(defn faces
  "One map per font file:
    {:path \"fonts/<id>/<file>.woff2\", :weight \"400\", :style \"normal\",
     :unicode-range \"U+…\" or nil}"
  [{:keys [id subsets weights styles]}]
  (for [[subset unicode-range] subsets
        weight weights
        style  styles]
    {:path          (str "fonts/" id "/" id "-" subset "-" weight "-" style ".woff2")
     :weight        (str weight)
     :style         style
     :unicode-range unicode-range}))
