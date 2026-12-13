(ns hooks.js-await
  "Teaches clj-kondo the shape of shadow.cljs.modern/js-await:
    (js-await [binding promise] body... (catch err handler...))")

(defmacro js-await [[binding promise] & body]
  (let [catch-form? #(and (seq? %) (= 'catch (first %)))
        catches     (filter catch-form? body)
        body        (remove catch-form? body)]
    `(let [~binding ~promise]
       ~@body
       ~@(for [[_ err & handler] catches]
           `(fn [~err] ~@handler)))))
