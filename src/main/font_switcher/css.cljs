;; SPDX-License-Identifier: GPL-3.0-or-later
(ns font-switcher.css
  "Pure functions that turn a user-typed font name into the stylesheet the
  content script injects. No browser APIs live here, so everything in this
  namespace is unit-tested under Node (see test/font_switcher/css_test.cljs).

  Invariant: the injected CSS only ever sets `font-family`. Size, weight,
  spacing and colour stay exactly as the site styled them."
  (:require [clojure.string :as str]
            [font-switcher.bundled :as bundled]))

;; ---------------------------------------------------------------------------
;; Which elements we touch

(def text-elements
  "Elements whose text gets the chosen font, together with their descendants.
  Headings are deliberately left alone in the MVP."
  ["p" "li" "blockquote" "figcaption" "dt" "dd" "td" "th"])

(def excluded-elements
  "Elements that keep the site's own font even inside a text element: code
  (monospace matters) and icon fonts (replacing them turns icons into letters).
  Each entry also excludes everything nested inside it."
  ["code" "pre" "kbd" "samp" "tt" "var" "svg" "math"
   "[class*=\"icon\" i]"   ; Material Icons, Substack/Medium icon spans, …
   "[class*=\"fa-\"]"      ; Font Awesome
   "[aria-hidden=\"true\"]"])

(def specificity-boost
  "Appended to every selector. `:not(#id)` matching an id that never exists
  adds ID-level specificity without changing what matches, so our rules beat
  most site rules even when both use !important."
  ":not(#font-switcher-specificity-boost)")

(def style-element-id
  "The `id` of the <style> element the content script injects."
  "font-switcher-style")

;; ---------------------------------------------------------------------------
;; Font names

(defn normalize-font-name
  "Cleans up a font name as typed by a user: trims whitespace, strips one pair
  of surrounding quotes and collapses inner whitespace. Returns nil when
  nothing is left."
  [s]
  (let [trimmed  (str/trim (or s ""))
        unquoted (if-let [[_ _quote inner] (re-matches #"^([\"'])([\s\S]*)\1$" trimmed)]
                   inner
                   trimmed)
        cleaned  (-> unquoted str/trim (str/replace #"\s+" " "))]
    (when-not (str/blank? cleaned)
      cleaned)))

(defn- hex-escape
  "CSS hex escape for one character. The trailing space terminates the escape."
  [ch]
  (str "\\" (.toString (.charCodeAt ch 0) 16) " "))

(defn css-string
  "Quotes `s` as a CSS string literal, escaping everything that could end the
  string or the rule. SECURITY: every piece of user input that ends up in CSS
  must go through this function."
  [s]
  (str "\""
       (str/replace s #"[\\\"\x00-\x1f\x7f]"
                    (fn [ch]
                      (case ch
                        "\\" "\\\\"
                        "\"" "\\\""
                        (hex-escape ch))))
       "\""))

;; ---------------------------------------------------------------------------
;; The stylesheet

(defn- selector-list [xs] (str/join ", " xs))

(def ^:private text-selector
  (str ":is(" (selector-list text-elements) ")"))

(def ^:private excluded-selector
  ;; "code, code *, pre, pre *, …": an element is excluded when it, or any
  ;; ancestor, is an excluded element.
  (selector-list (mapcat (fn [sel] [sel (str sel " *")]) excluded-elements)))

(def rule-selector
  "Selector for the single rule we inject: text elements, plus their
  descendants that aren't excluded."
  (str text-selector specificity-boost ",\n"
       text-selector " :not(" excluded-selector ")" specificity-boost))

(defn font-families
  "Family names to try, in order, for the user's choice `font-name`: the name
  itself (an installed font, or the page's own web font of that name), then,
  if Reading Font Switcher bundles that font, our copy."
  [font-name]
  (if-let [font (bundled/find-font font-name)]
    [font-name (bundled/internal-family font)]
    [font-name]))

(defn family-list
  "`font-families` as CSS: quoted and comma-separated, without a generic."
  [font-name]
  (str/join ", " (map css-string (font-families font-name))))

(defn font-family-value
  "The `font-family` value for `font-name`, with a generic fallback."
  [font-name]
  (str (family-list font-name) ", sans-serif"))

(defn font-css
  "Complete stylesheet text that re-fonts a page's body text in `font-name`."
  [font-name]
  (str rule-selector " {\n"
       "  font-family: " (font-family-value font-name) " !important;\n"
       "}\n"))
