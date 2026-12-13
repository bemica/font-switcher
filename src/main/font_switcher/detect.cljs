;; SPDX-License-Identifier: GPL-3.0-or-later
(ns font-switcher.detect
  "Checks whether a font is usable on the current page.

  Firefox has no API that lists installed fonts, so we measure: render a test
  string on a canvas in each generic family, then in `\"Font\", <generic>`. If
  the font exists, at least one width changes.

  This runs in the content script on purpose. Firefox's anti-fingerprinting
  font visibility rules (private windows, Strict tracking protection) can hide
  user-installed fonts from web pages, and measuring inside the page tells the
  user what the page will actually render.

  Web fonts with the same name: a page's own @font-face rules shadow system
  fonts of the same family name. For example, Medium declares its own
  `OpenDyslexic`. Such a face stays unloaded until something uses it, and canvas
  measures the fallback until it has downloaded. So we ask the page to load the
  family first (see `load-page-font`)."
  (:require [font-switcher.css :as css]))

(def ^:private sample-text
  "Mixed wide/narrow glyphs make width differences between fonts likely."
  "mmmmmmmmmmlliiWW@#&%0123456789 Rgyjq")

(def ^:private generic-families ["monospace" "serif" "sans-serif"])

(defn- text-width [^js ctx font-shorthand]
  (set! (.-font ctx) font-shorthand)
  (.-width (.measureText ctx sample-text)))

(def ^:private page-font-timeout-ms
  "How long to wait for a page's web font of the same name to download."
  3000)

(defn- load-page-font
  "Promise that resolves once any @font-face the page declares for `families`
  (a CSS family list, see font-switcher.css/family-list) has loaded, or after a
  timeout. It never rejects. For system-only fonts it resolves immediately."
  [families]
  (js/Promise.
   (fn [resolve _reject]
     (js/setTimeout resolve page-font-timeout-ms)
     (try
       (-> (.load (.-fonts js/document) (str "72px " families))
           (.then resolve resolve))
       (catch :default _ (resolve))))))

(defn- measurably-different?
  "True when `families` renders at a different width from at least one generic
  family, i.e. the page has at least one of those fonts."
  [families]
  (let [^js canvas (.createElement js/document "canvas")
        ^js ctx    (.getContext canvas "2d")]
    (boolean
     (when ctx
       (some (fn [generic]
               (not= (text-width ctx (str "72px " generic))
                     (text-width ctx (str "72px " families ", " generic))))
             generic-families)))))

(defn check-available
  "Promise of true when the page can render `font-name`: as an installed font,
  as the page's own web font of that name, or as Reading Font Switcher's bundled copy.
  Measures exactly the family list the stylesheet uses. Bundled fonts must
  already be registered (font-switcher.webfonts/ensure-registered!)."
  [font-name]
  (let [families (css/family-list font-name)]
    (-> (load-page-font families)
        (.then #(measurably-different? families)))))
