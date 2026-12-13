;; SPDX-License-Identifier: GPL-3.0-or-later
(ns font-switcher.content
  "Content script entry point. Firefox injects it into every page at
  document_start (see extension/manifest.json).

  It owns exactly one thing on the page: a <style id=\"font-switcher-style\">
  element. The element is present when the site has a stored font and absent
  otherwise. It reacts to storage changes, so the popup never talks to the page
  directly to apply a font; it only writes storage.

  For bundled fonts it also registers the font's files with the page
  (font-switcher.webfonts). That adds fonts to document.fonts, not elements."
  (:require [font-switcher.bundled :as bundled]
            [font-switcher.css :as css]
            [font-switcher.detect :as detect]
            [font-switcher.messages :as messages]
            [font-switcher.site :as site]
            [font-switcher.storage :as storage]
            [font-switcher.webfonts :as webfonts]))

(defn- style-element []
  (.getElementById js/document css/style-element-id))

(defn- ensure-font-ready!
  "Promise that resolves when `font` can be measured and rendered: right away
  for ordinary fonts, after registering the files for bundled ones."
  [font]
  (if-let [bundled-font (bundled/find-font font)]
    (webfonts/ensure-registered! bundled-font)
    (js/Promise.resolve nil)))

(defn- apply-font!
  "Injects (or updates) our <style> for `font`; removes it when `font` is nil."
  [font]
  (if font
    (let [^js el (or (style-element)
                     (doto (.createElement js/document "style")
                       (set! -id css/style-element-id)))]
      (ensure-font-ready! font)
      ;; textContent, never innerHTML: the CSS is text, not markup.
      (set! (.-textContent el) (css/font-css font))
      (when-not (.-isConnected el)
        ;; At document_start <head> may not exist yet; <html> always does.
        (.appendChild (or (.-head js/document) (.-documentElement js/document)) el)))
    (some-> (style-element) .remove)))

(defn- status
  "Promise of the get-status response (see font-switcher.messages)."
  [key]
  (-> (storage/get-font key)
      (.then (fn [font]
               (-> (if font
                     (.then (ensure-font-ready! font) #(detect/check-available font))
                     (js/Promise.resolve nil))
                   (.then (fn [detected]
                            #js {:hostname (.-hostname js/location)
                                 :font     font
                                 :detected detected})))))))

(defn- handle-message
  "runtime.onMessage listener. Returning a promise sends its value back."
  [key ^js message _sender]
  (when (= (.-type message) messages/get-status)
    (status key)))

(defn- html-document? []
  (some-> (.-documentElement js/document) .-localName (= "html")))

(defn init []
  (when-let [key (site/site-key (.-hostname js/location))]
    (when (html-document?)
      (.addListener (.. js/browser -runtime -onMessage) (partial handle-message key))
      (storage/on-font-change key apply-font!)
      (.then (storage/get-font key) apply-font!))))
