(ns image-search.command-line-test
  (:require [clojure.test            :refer [deftest is testing]]
            [image-search.command-line :as cli]
            [image-search.core         :as core]))


(def images
  [{:Year 2015 :Month 3 :Project "10-Road" :Version "v1"}
   {:Year 2016 :Month 4 :Project "phone"   :Version "v2"}])


(def preferences
  {:medium "/medium" :external-viewer "/viewer"})


(def ctx (core/make-context {} images preferences))


(deftest parse-args-test
  (testing "defaults"
    (let [options (:options (cli/parse-args []))]
      (is (= "photos" (:database options)))
      (is (= "images" (:image-collection options)))
      (is (= "keywords" (:keyword-collection options)))
      (is (nil? (:help options)))
      (is (nil? (:count options)))))

  (testing "flags and values"
    (let [options (:options (cli/parse-args ["-c" "-y" "2015" "-M" "Nikon"]))]
      (is (true? (:count options)))
      (is (= "2015" (:year options)))
      (is (= "Nikon" (:model options)))))

  (testing "help"
    (is (true? (:help (:options (cli/parse-args ["-h"]))))))

  (testing "invalid options produce errors"
    (is (seq (:errors (cli/parse-args ["--not-an-option"]))))))


(deftest help-text-test
  (let [text (cli/help-text "SUMMARY")]
    (is (.contains text "Usage:"))
    (is (.contains text "SUMMARY"))))


(deftest run-test
  (testing "count output"
    (let [printed (atom [])
          result  (cli/run ctx {:count true}
                           {:print-fn #(swap! printed conj %)
                            :open-fn  (fn [& _])})]
      (is (= 2 result))
      (is (= ["2"] @printed))))

  (testing "paths output, using the options as filters"
    (let [printed (atom [])
          result  (cli/run ctx {:year "2015"}
                           {:print-fn #(swap! printed conj %)
                            :open-fn  (fn [& _])})]
      (is (= [(first images)] result))
      (is (= ["2015/3/10-Road/v1.jpg"] @printed))))

  (testing "open output"
    (let [calls  (atom [])
          result (cli/run ctx {:open true}
                          {:print-fn (fn [& _])
                           :open-fn  (fn [ctx images size]
                                       (swap! calls conj [ctx images size]))})]
      (is (= images result))
      (is (= [[ctx images :medium]] @calls)))))
