;; SPDX-License-Identifier: GPL-3.0-or-later
(ns font-switcher.messages
  "The message protocol between the popup and a tab's content script, sent
  with browser.tabs.sendMessage / browser.runtime.onMessage.

  Only one message exists:

    request:  {type: \"get-status\"}
    response: {hostname: string,        ; location.hostname of the tab
               font:     string|null,   ; font stored for this site
               detected: boolean|null}  ; is `font` available on this page?
                                        ; null when no font is stored")

(def get-status "get-status")

(defn get-status-request [] #js {:type get-status})
