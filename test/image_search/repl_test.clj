(ns image-search.repl-test
  (:require [clojure.test      :refer [deftest is]]
            [image-search.core :as core]
            [image-search.repl :as repl]))


(def images
  [{:Year 2015 :Project "10-Road" :Version "v1"}
   {:Year 2016 :Project "phone"   :Version "v2"}])


(def preferences
  {:thumbnail       "/thumb"
   :medium          "/medium"
   :large           "/large"
   :fullsize        "/full"
   :external-viewer "/viewer"})


(deftest init-test
  (let [ctx (core/make-context {:database-path "/tmp/test.db"} images preferences)]
    (with-redefs [core/connect (fn [_] ctx)]
      (is (= ctx (repl/init! {})))
      (is (= ctx repl/context))
      (is (= images repl/all-images))
      (is (= "/medium" repl/medium))
      (is (= "/viewer" repl/external-viewer))
      (is (= "/tmp/test.db" (:database-path repl/context))))))


(deftest images-macro-test
  (with-redefs [repl/all-images images]
    (is (= [(first images)]
           (eval '(image-search.repl/images
                    (image-lib.search/eq :Year 2015)))))
    (is (= [(nth images 1)]
           (eval '(image-search.repl/images->
                    (image-lib.search/eq :Year 2016)))))))
