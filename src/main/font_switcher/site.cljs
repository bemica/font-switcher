;; SPDX-License-Identifier: GPL-3.0-or-later
(ns font-switcher.site
  "Pure functions mapping a page's hostname to the per-site storage key.
  Popup and content script both use these, so they always agree on keys."
  (:require [clojure.string :as str]))

(defn display-host
  "Hostname as we show it and store it: lower-case, without a leading `www.`
  or trailing dot. Returns nil for pages without a hostname (file:, about:, …)."
  [hostname]
  (let [host (-> (or hostname "")
                 str/trim
                 str/lower-case
                 (str/replace #"\.$" "")
                 (str/replace #"^www\." ""))]
    (when-not (str/blank? host)
      host)))

(defn site-key
  "storage.local key holding the settings for `hostname`, or nil if the page
  has no hostname. Example: \"www.Medium.com\" -> \"site:medium.com\"."
  [hostname]
  (some->> (display-host hostname) (str "site:")))
