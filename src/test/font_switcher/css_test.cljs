;; SPDX-License-Identifier: GPL-3.0-or-later
(ns font-switcher.css-test
  (:require [cljs.test :refer [deftest is testing]]
            [clojure.string :as str]
            [font-switcher.css :as css]))

(deftest normalize-font-name-test
  (is (= "Iowan Old Style" (css/normalize-font-name "  Iowan   Old Style ")))
  (is (= "Georgia" (css/normalize-font-name "\"Georgia\"")))
  (is (= "Georgia" (css/normalize-font-name "'Georgia'")))
  (testing "mismatched quotes are kept"
    (is (= "\"Georgia'" (css/normalize-font-name "\"Georgia'"))))
  (is (nil? (css/normalize-font-name "   ")))
  (is (nil? (css/normalize-font-name "\"\"")))
  (is (nil? (css/normalize-font-name nil))))

(deftest css-string-test
  (is (= "\"Georgia\"" (css/css-string "Georgia")))
  (is (= "\"Noto Serif 日本語\"" (css/css-string "Noto Serif 日本語"))
      "non-ASCII is passed through")
  (is (= "\"a\\\"b\"" (css/css-string "a\"b")) "double quote is escaped")
  (is (= "\"a\\\\b\"" (css/css-string "a\\b")) "backslash is escaped")
  (is (= "\"a'b\"" (css/css-string "a'b")) "single quote needs no escape")
  (is (= "\"a\\a b\"" (css/css-string "a\nb")) "newline becomes a hex escape")
  (is (= "\"a\\0 b\"" (css/css-string "a\u0000b")))
  (is (= "\"a\\7f b\"" (css/css-string "a\u007fb"))))

(deftest css-string-injection-test
  (testing "nothing a user types can close the string"
    (doseq [evil ["x\" } body { display: none } p { x: \""
                  "x\\\" } body{display:none"
                  "x\n} body{display:none"
                  "</style><script>alert(1)</script>"]]
      (let [quoted (css/css-string evil)
            inner  (subs quoted 1 (dec (count quoted)))]
        (is (str/starts-with? quoted "\""))
        (is (str/ends-with? quoted "\""))
        (is (not (re-find #"(^|[^\\])(\\\\)*\"" inner))
            (str "unescaped quote inside: " quoted))
        (is (not (re-find #"[\n\r]" inner)))))))

(deftest font-css-test
  (let [sheet (css/font-css "Iowan Old Style")]
    (is (str/includes? sheet "font-family: \"Iowan Old Style\", sans-serif !important;"))
    (testing "only font-family is set"
      (is (= ["font-family"] (map second (re-seq #"\n\s+([a-z-]+):" sheet)))))
    (testing "text elements and exclusions are present"
      (doseq [el css/text-elements]
        (is (str/includes? sheet el)))
      (is (str/includes? sheet "pre, pre *"))
      (is (str/includes? sheet "code, code *")))
    (is (str/includes? sheet css/specificity-boost))))

(deftest bundled-font-fallback-test
  (testing "bundled fonts get our copy as a fallback after the real name"
    (is (= ["OpenDyslexic" "Reading Font Switcher OpenDyslexic"] (css/font-families "OpenDyslexic")))
    (is (= "\"literata\", \"Reading Font Switcher Literata\", sans-serif"
           (css/font-family-value "literata"))))
  (testing "other fonts are left alone"
    (is (= ["Georgia"] (css/font-families "Georgia")))
    (is (= "\"Georgia\", sans-serif" (css/font-family-value "Georgia")))))
