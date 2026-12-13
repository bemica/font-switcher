;; SPDX-License-Identifier: GPL-3.0-or-later
(ns font-switcher.storage
  "Thin wrappers around browser.storage.local, the single source of truth for
  per-site settings. All storage access goes through this namespace.

  Layout: one key per site (see font-switcher.site/site-key), e.g.
    \"site:medium.com\" -> {font: \"Iowan Old Style\"}
  Values are objects, not bare strings, so later settings (headings, size, …)
  can be added without migrating.")

(defn- local ^js [] (.. js/browser -storage -local))

(defn- settings->font [^js settings]
  (some-> settings .-font))

(defn get-font
  "Promise of the font name stored under `key`, or nil."
  [key]
  (-> (.get (local) key)
      (.then (fn [^js items] (settings->font (unchecked-get items key))))))

(defn set-font!
  "Stores `font` for the site `key`. Returns a promise."
  [key font]
  (.set (local) (js-obj key #js {:font font})))

(defn remove-site!
  "Forgets all settings for the site `key`. Returns a promise."
  [key]
  (.remove (local) key))

(defn on-font-change
  "Calls `(f font-or-nil)` whenever the stored font for `key` changes in
  storage.local, from any tab or the popup."
  [key f]
  (.addListener (.. js/browser -storage -onChanged)
                (fn [^js changes area]
                  (when (= area "local")
                    (when-let [^js change (unchecked-get changes key)]
                      (f (settings->font (.-newValue change))))))))
