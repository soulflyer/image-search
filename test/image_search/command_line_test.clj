(ns image-search.command-line-test
  (:require [clojure.test            :refer [deftest is testing]]
            [image-search.command-line :as cli]
            [image-search.core         :as core]))


(def images
  [{:Year 2015 :Month 3 :Project "10-Road" :Version "v1"
    :Exposure-Time "1/160" :Keywords ["Eukaryotes"]}
   {:Year 2016 :Month 4 :Project "phone"   :Version "v2"
    :Exposure-Time "1/60"  :Keywords ["Nudibranch"]}])

(def keyword-index
  {"Eukaryotes" {:_id "Eukaryotes" :sub ["Nudibranch"]}
   "Nudibranch" {:_id "Nudibranch" :sub []}})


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
    (let [options (:options (cli/parse-args ["-c" "-y" "2015" "-M" "Nikon" "-K" "tags"]))]
      (is (true? (:count options)))
      (is (= "2015" (:year options)))
      (is (= "Nikon" (:model options)))
      (is (= "tags" (:keyword-collection options)))))

  (testing "help"
    (is (true? (:help (:options (cli/parse-args ["-h"]))))))

  (testing "invalid options produce errors"
    (is (seq (:errors (cli/parse-args ["--not-an-option"])))))

  (testing "a numeric shutter is accepted"
    (is (empty? (:errors (cli/parse-args ["-s" "160"]))))
    (is (empty? (:errors (cli/parse-args ["-s" "1/160"])))))

  (testing "a non-numeric shutter is an error"
    (let [{:keys [errors]} (cli/parse-args ["-s" "abc"])]
      (is (= 1 (count errors)))
      (is (re-find #"--shutter" (first errors))))))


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

  (testing "shutter is applied to the exposure time"
    (let [printed (atom [])
          options (:options (cli/parse-args ["-s" "160"]))
          result  (cli/run ctx options
                           {:print-fn #(swap! printed conj %)
                            :open-fn  (fn [& _])})]
      (is (= [(first images)] result))
      (is (= ["2015/3/10-Road/v1.jpg"] @printed))))

  (testing "keyword search includes sub-keywords from the context"
    (let [printed (atom [])
          options (:options (cli/parse-args ["-k" "Eukaryotes"]))
          result  (cli/run (assoc ctx :keywords keyword-index)
                           options
                           {:print-fn #(swap! printed conj %)
                            :open-fn  (fn [& _])})]
      (is (= images result))
      (is (= ["2015/3/10-Road/v1.jpg"
              "2016/4/phone/v2.jpg"]
             @printed))))

  (testing "open output"
    (let [calls  (atom [])
          result (cli/run ctx {:open true}
                          {:print-fn (fn [& _])
                           :open-fn  (fn [ctx images size]
                                       (swap! calls conj [ctx images size]))})]
      (is (= images result))
      (is (= [[ctx images :medium]] @calls)))))


(deftest run-main-test
  (testing "help prints to stdout and returns 0"
    (let [printed (atom [])]
      (is (= 0 (cli/run-main
                 {:options {:help true} :summary "SUMMARY" :errors nil}
                 {:print-fn #(swap! printed conj %)})))
      (is (= 1 (count @printed)))
      (is (.contains (first @printed) "Usage:"))))

  (testing "help takes precedence over errors"
    (let [printed (atom [])
          errored (atom [])]
      (is (= 0 (cli/run-main
                 {:options {:help true} :summary "SUMMARY" :errors ["bad option"]}
                 {:print-fn #(swap! printed conj %)
                  :error-fn #(swap! errored conj %)})))
      (is (empty? @errored))
      (is (= 1 (count @printed)))))

  (testing "parse errors go to stderr and return 1"
    (let [printed (atom [])
          errored (atom [])]
      (is (= 1 (cli/run-main
                 {:options {} :summary "SUMMARY" :errors ["Unknown option: \"--nope\""]}
                 {:print-fn #(swap! printed conj %)
                  :error-fn #(swap! errored conj %)})))
      (is (empty? @printed))
      (is (= "Unknown option: \"--nope\"" (first @errored)))
      (is (.contains (last @errored) "Usage:"))))

  (testing "an invalid shutter exits 1 without connecting"
    (let [printed   (atom [])
          errored   (atom [])
          connected (atom false)]
      (is (= 1 (cli/run-main
                 (cli/parse-args ["-s" "abc"])
                 {:print-fn   #(swap! printed conj %)
                  :error-fn   #(swap! errored conj %)
                  :connect-fn (fn [_] (reset! connected true))})))
      (is (false? @connected))
      (is (empty? @printed))
      (is (some #(.contains % "--shutter") @errored))))

  (testing "valid options connect and run"
    (let [printed   (atom [])
          connected (atom nil)]
      (is (= 0 (cli/run-main
                 (cli/parse-args ["-c" "-K" "tags"])
                 {:print-fn   #(swap! printed conj %)
                  :connect-fn (fn [options]
                                (reset! connected options)
                                ctx)
                  :open-fn    (fn [& _])})))
      (is (= "tags" (:keyword-collection @connected)))
      (is (true? (:count @connected)))
      (is (= ["2"] @printed)))))
