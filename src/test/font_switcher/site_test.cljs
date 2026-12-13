;; SPDX-License-Identifier: GPL-3.0-or-later
(ns font-switcher.site-test
  (:require [cljs.test :refer [deftest is]]
            [font-switcher.site :as site]))

(deftest display-host-test
  (is (= "medium.com" (site/display-host "www.Medium.com")))
  (is (= "example.substack.com" (site/display-host "example.substack.com")))
  (is (= "example.com" (site/display-host "example.com.")))
  (is (= "wwwexample.com" (site/display-host "wwwexample.com")))
  (is (nil? (site/display-host "")))
  (is (nil? (site/display-host nil))))

(deftest site-key-test
  (is (= "site:medium.com" (site/site-key "www.medium.com")))
  (is (= (site/site-key "medium.com") (site/site-key "WWW.MEDIUM.COM")))
  (is (nil? (site/site-key ""))))
