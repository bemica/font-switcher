;; SPDX-License-Identifier: GPL-3.0-or-later
(ns font-switcher.webfonts
  "Registers bundled fonts (font-switcher.bundled) with the current page.

  Each file is fetched from the extension and handed to the page as raw bytes
  (`new FontFace(family, bytes)` + `document.fonts.add`). No URL reaches the
  page, so the page's Content-Security-Policy (`font-src`) can't block it.
  Verified on github.com, whose CSP only allows GitHub's own font host.

  Reading the files from a content script requires them to be listed under
  web_accessible_resources in manifest.json."
  (:require [font-switcher.bundled :as bundled]))

(defonce ^:private registrations
  ;; internal family name -> promise of its registration, so each font is
  ;; fetched at most once per page.
  (atom {}))

(defn- face-descriptors
  "FontFace descriptors. String keys, so advanced compilation can't rename them."
  [{:keys [weight style unicode-range]}]
  (let [descriptors (js-obj "weight" weight "style" style)]
    (when unicode-range
      (unchecked-set descriptors "unicodeRange" unicode-range))
    descriptors))

(defn- add-face!
  "Promise: fetch one bundled file, add it to the page's fonts, wait for it to
  be usable."
  [family face]
  (-> (js/fetch (.getURL (.-runtime js/browser) (:path face)))
      (.then (fn [^js response] (.arrayBuffer response)))
      (.then (fn [bytes]
               (let [^js font-face (js/FontFace. family bytes (face-descriptors face))]
                 (.add (.-fonts js/document) font-face)
                 (.load font-face))))))

(defn ensure-registered!
  "Promise that resolves once all of `font`'s files are registered with the
  page. Safe to call repeatedly. Never rejects: a failure is logged and the
  page simply falls back to the next font in the stack."
  [font]
  (let [family (bundled/internal-family font)]
    (or (get @registrations family)
        (let [registration
              (-> (js/Promise.all (into-array (map #(add-face! family %) (bundled/faces font))))
                  (.catch (fn [error]
                            (js/console.warn "Reading Font Switcher: couldn't load bundled font"
                                             family error))))]
          (swap! registrations assoc family registration)
          registration))))
