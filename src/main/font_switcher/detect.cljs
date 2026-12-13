;; SPDX-License-Identifier: GPL-3.0-or-later
(ns font-switcher.detect
  "Checks whether a font is usable on the current page.

  Firefox has no API that lists installed fonts, so we measure: render a test
  string on a canvas in each generic family, then in `\"Font\", <generic>`. If
  the font exists, at least one width changes.

  This runs in the content script on purpose. Firefox's anti-fingerprinting
  font visibility rules (private windows, Strict tracking protection) can hide
  user-installed fonts from web pages, and measuring inside the page tells the
  user what the page will actually render."
  (:require [font-switcher.css :as css]))

(def ^:private sample-text
  "Mixed wide/narrow glyphs make width differences between fonts likely."
  "mmmmmmmmmmlliiWW@#&%0123456789 Rgyjq")

(def ^:private generic-families ["monospace" "serif" "sans-serif"])

(defn- text-width [^js ctx font-shorthand]
  (set! (.-font ctx) font-shorthand)
  (.-width (.measureText ctx sample-text)))

(defn available?
  "True when `font-name` renders differently from every generic fallback in
  at least one comparison, i.e. the page can use it."
  [font-name]
  (let [^js canvas (.createElement js/document "canvas")
        ^js ctx    (.getContext canvas "2d")
        quoted     (css/css-string font-name)]
    (boolean
     (when ctx
       (some (fn [generic]
               (not= (text-width ctx (str "72px " generic))
                     (text-width ctx (str "72px " quoted ", " generic))))
             generic-families)))))
