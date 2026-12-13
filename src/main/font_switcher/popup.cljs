;; SPDX-License-Identifier: GPL-3.0-or-later
(ns font-switcher.popup
  "Toolbar popup (extension/popup/popup.html).

  Flow on open:
    1. No host permission?          -> show #no-access with a Grant button.
    2. Ask the active tab's content script for its status (font-switcher.messages).
       No answer?                   -> show #unavailable (restricted page, or the
                                       page was open before the extension was).
    3. Otherwise                    -> show #font-form for that site.

  Applying or resetting only writes storage. The content script(s) see the
  change and restyle the page; the popup then re-asks for status to show
  whether the font was detected."
  (:require [font-switcher.bundled :as bundled]
            [font-switcher.css :as css]
            [font-switcher.messages :as messages]
            [font-switcher.site :as site]
            [font-switcher.storage :as storage]
            [shadow.cljs.modern :refer [js-await]]))

(def ^:private host-access
  "The permission the content script needs. Must match host_permissions in
  manifest.json."
  #js {:origins #js ["<all_urls>"]})

(defonce ^:private state
  ;; :tab-id the tab the popup was opened on
  ;; :key    that tab's storage key (font-switcher.site/site-key)
  (atom {:tab-id nil :key nil}))

;; ---------------------------------------------------------------------------
;; DOM helpers

(defn- by-id ^js [id] (.getElementById js/document id))

(def ^:private sections ["no-access" "unavailable" "font-form"])

(defn- show-section! [id]
  (doseq [section sections]
    (set! (.-hidden (by-id section)) (not= section id))))

(defn- show-font!
  "Shows `font` (or nothing) in the text field, and selects it in the bundled
  fonts dropdown when it is one of them."
  [font]
  (set! (.-value (by-id "font")) (or font ""))
  (set! (.-value (by-id "bundled")) (or (:family (bundled/find-font font)) "")))

(defn- fill-bundled-options!
  "Adds one <option> per bundled font to the dropdown."
  []
  (let [select (by-id "bundled")]
    (doseq [{:keys [family]} bundled/fonts]
      (let [option (.createElement js/document "option")]
        (set! (.-value option) family)
        (set! (.-textContent option) family)
        (.appendChild select option)))))

(defn- show-status!
  "Sets the status line. `kind` is :ok, :warn or nil (neutral)."
  [kind text]
  (let [el (by-id "status")]
    (set! (.-textContent el) text)
    (set! (.-className el) (if kind (name kind) ""))))

;; ---------------------------------------------------------------------------
;; Browser API calls

(defn- has-access? [] (.contains (.-permissions js/browser) host-access))

(defn- active-tab
  "Promise of the active tab in the current window."
  []
  (-> (.query (.-tabs js/browser) #js {:active true :currentWindow true})
      (.then first)))

(defn- tab-status
  "Promise of the content script's get-status response for `tab-id`. Rejects
  when no content script is listening."
  [tab-id]
  (.sendMessage (.-tabs js/browser) tab-id (messages/get-status-request)))

;; ---------------------------------------------------------------------------
;; Rendering

(defn- render-detection! [^js status]
  (let [font (.-font status)]
    (cond
      (nil? font)        (show-status! nil "")
      (.-detected status) (show-status! :ok (str "✓ Showing this site in " font "."))
      :else              (show-status! :warn
                                       (str "⚠ “" font "” wasn't found on this page. "
                                            "Check the exact name in Font Book (macOS) "
                                            "or Settings → Fonts (Windows), or pick an included "
                                            "font from the list.")))))

(defn- render-site! [^js status]
  (swap! state assoc :key (site/site-key (.-hostname status)))
  (set! (.-textContent (by-id "site")) (site/display-host (.-hostname status)))
  (show-font! (.-font status))
  (render-detection! status)
  (show-section! "font-form"))

(defn- render-unavailable! [^js tab]
  (set! (.-textContent (by-id "unavailable-message"))
        (if (re-find #"^https?:" (or (.-url tab) ""))
          (str "Reading Font Switcher isn't running on this page yet. Reload the page "
               "and try again. (Some pages, like Firefox's add-on store, "
               "can't be changed.)")
          "Fonts can't be changed on this page."))
  (show-section! "unavailable"))

;; ---------------------------------------------------------------------------
;; Actions

(defn- load! []
  (js-await [granted? (has-access?)]
    (if-not granted?
      (show-section! "no-access")
      (js-await [^js tab (active-tab)]
        (swap! state assoc :tab-id (.-id tab))
        (js-await [status (tab-status (.-id tab))]
          (do (render-site! status)
              (.focus (by-id "font")))
          (catch _ (render-unavailable! tab)))))))

(defn- refresh-detection! []
  (js-await [status (tab-status (:tab-id @state))]
    (render-detection! status)))

(defn- reset-site! []
  (js-await [_ (storage/remove-site! (:key @state))]
    (show-font! nil)
    (show-status! nil "Showing the site's own font.")))

(defn- save-font!
  "Stores `text` (as typed or picked) as this site's font, or resets the site
  when it is blank."
  [text]
  (if-let [font (css/normalize-font-name text)]
    (js-await [_ (storage/set-font! (:key @state) font)]
      (show-font! font)
      (refresh-detection!))
    (reset-site!)))

(defn- on-submit! [^js event]
  (.preventDefault event)
  (save-font! (.-value (by-id "font"))))

(defn- on-pick-bundled!
  "Picking a bundled font applies it straight away."
  []
  (let [family (.-value (by-id "bundled"))]
    (when (seq family)
      (save-font! family))))

(defn- grant-access! []
  ;; permissions.request must run directly inside the click handler.
  (js-await [granted? (.request (.-permissions js/browser) host-access)]
    (when granted? (load!))))

(defn init []
  (fill-bundled-options!)
  (.addEventListener (by-id "font-form") "submit" on-submit!)
  (.addEventListener (by-id "bundled") "change" on-pick-bundled!)
  (.addEventListener (by-id "reset") "click" reset-site!)
  (.addEventListener (by-id "grant") "click" grant-access!)
  (load!))
