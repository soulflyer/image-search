(ns image-search.output-test
  (:require [clojure.test        :refer [deftest is testing]]
            [image-search.output :as output]))


(def images
  [{:Year 2015 :Month 3  :Project "10-Road" :Version "v1"}
   {:Year 2016 :Month 4  :Project "phone"   :Version "v2"}
   {:Year 2015 :Month 11 :Project "10-Road" :Version "v3"}])


(deftest format-count-test
  (is (= "3" (output/format-count images)))
  (is (= "0" (output/format-count []))))


(deftest format-paths-test
  (is (= ["2015/3/10-Road/v1.jpg"
          "2016/4/phone/v2.jpg"
          "2015/11/10-Road/v3.jpg"]
         (output/format-paths images))))


(deftest emit-count-test
  (let [printed (atom [])
        result  (output/emit-count! images #(swap! printed conj %))]
    (is (= 3 result))
    (is (= ["3"] @printed))))


(deftest emit-paths-test
  (let [printed (atom [])
        result  (output/emit-paths! images #(swap! printed conj %))]
    (is (= images result))
    (is (= ["2015/3/10-Road/v1.jpg"
            "2016/4/phone/v2.jpg"
            "2015/11/10-Road/v3.jpg"]
           @printed))))


(deftest emit-open-test
  (let [calls  (atom [])
        ctx    {:any "context"}
        open-fn (fn [ctx images size] (swap! calls conj [ctx images size]))
        result (output/emit-open! ctx images open-fn)]
    (is (= images result))
    (is (= [[ctx images :medium]] @calls))))
