;; SPDX-License-Identifier: GPL-3.0-or-later
(ns font-switcher.bundled-test
  "Checks the bundled-font catalog against extension/fonts/, which `npm test`
  fills via dev/copy-fonts.mjs before running."
  (:require [cljs.test :refer [deftest is testing]]
            [clojure.set :as set]
            [font-switcher.bundled :as bundled]))

(def ^:private fs (js/require "fs"))
(def ^:private fonts-dir "extension/fonts")

(defn- files-on-disk
  "Every woff2 under extension/fonts, as \"fonts/<id>/<file>\"."
  []
  (set (for [id   (.readdirSync fs fonts-dir)
             file (.readdirSync fs (str fonts-dir "/" id))
             :when (.endsWith file ".woff2")]
         (str "fonts/" id "/" file))))

(deftest catalog-matches-files-test
  (let [catalog (set (mapcat #(map :path (bundled/faces %)) bundled/fonts))
        on-disk (files-on-disk)]
    (is (empty? (set/difference catalog on-disk))
        "every catalog face has a file (did dev/copy-fonts.mjs run?)")
    (is (empty? (set/difference on-disk catalog))
        "every copied file is in the catalog (unused files would only add size)")))

(deftest every-font-ships-its-license-test
  (doseq [{:keys [id]} bundled/fonts]
    (is (.existsSync fs (str fonts-dir "/" id "/LICENSE")) id)))

(deftest find-font-test
  (is (= "OpenDyslexic" (:family (bundled/find-font "OpenDyslexic"))))
  (testing "family names are case-insensitive, like in CSS"
    (is (= "Literata" (:family (bundled/find-font "literata")))))
  (is (nil? (bundled/find-font "Georgia")))
  (is (nil? (bundled/find-font nil))))

(deftest faces-test
  (let [lexend (bundled/find-font "Lexend")]
    (is (= 4 (count (bundled/faces lexend))) "2 subsets × 2 weights × 1 style")
    (is (every? :unicode-range (bundled/faces lexend))))
  (testing "OpenDyslexic has a single unsubsetted file per style"
    (is (every? (comp nil? :unicode-range)
                (bundled/faces (bundled/find-font "OpenDyslexic"))))))

(deftest internal-family-test
  (is (= "Reading Font Switcher Literata" (bundled/internal-family (bundled/find-font "Literata")))))
