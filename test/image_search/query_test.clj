(ns image-search.query-test
  (:require [clojure.test       :refer [deftest is testing]]
            [image-search.query :as query]))


(def images
  [{:Year 2015 :Month 3  :Project "10-Road"    :ISO-Speed-Ratings 640
    :F-Number 8   :Exposure-Time "1/160" :Model "Nikon D7200"
    :Keywords ["Eukaryotes" "Nudibranch"]      :Version "v1"}
   {:Year 2016 :Month 4  :Project "phone-pics" :ISO-Speed-Ratings 100
    :F-Number 2.2 :Exposure-Time "1/60"  :Model "phone"
    :Keywords ["Eukaryotes"]                   :Version "v2"}
   {:Year 2015 :Month 11 :Project "10-Road"    :ISO-Speed-Ratings 800
    :F-Number 5.6 :Exposure-Time "1/800" :Model "Canon"
    :Keywords ["Unidentified nudibranch"]      :Version "v3"}])


(deftest filter-images-test
  (testing "no options leaves the images alone"
    (is (= images (query/filter-images images {})))
    (is (= images (query/filter-images images {:iso nil}))))

  (testing "numeric equality"
    (is (= [(first images)] (query/filter-images images {:iso 640})))
    (is (= [(nth images 1)] (query/filter-images images {:aperture 2.2}))))

  (testing "year and month"
    (is (= [(first images) (nth images 2)]
           (query/filter-images images {:year 2015})))
    (is (= [(nth images 2)] (query/filter-images images {:month 11}))))

  (testing "project uses a case-insensitive substring match"
    (is (= [(first images) (nth images 2)]
           (query/filter-images images {:project "10-road"}))))

  (testing "shutter speed matches the Exposure-Time field"
    (is (= [(first images)] (query/filter-images images {:shutter 160})))
    (is (= [(first images)] (query/filter-images images {:shutter "160"})))
    (is (= [(first images)] (query/filter-images images {:shutter "1/160"})))
    (is (= [(nth images 1)] (query/filter-images images {:shutter "1/60"})))
    (is (= [(nth images 2)] (query/filter-images images {:shutter "800"})))
    (is (= images (query/filter-images images {:shutter nil}))))

  (testing "keywords match a member exactly when the field is a collection"
    (is (= (take 2 images)
           (query/filter-images images {:keyword "Eukaryotes"})))
    (is (= [(nth images 2)]
           (query/filter-images images {:keyword "Unidentified nudibranch"})))
    (is (empty? (query/filter-images images {:keyword "nudibranch"}))))

  (testing "keyword searches include sub-keywords when an index is supplied"
    (let [hierarchy  {"Parent"     {:_id "Parent"     :sub ["Child"]}
                      "Child"      {:_id "Child"      :sub ["Grandchild"]}
                      "Grandchild" {:_id "Grandchild" :sub []}}
          pics       [{:Keywords ["Parent"]}
                      {:Keywords ["Child"]}
                      {:Keywords ["Grandchild"]}
                      {:Keywords ["Other"]}]]
      (is (= [(first pics)]
             (query/filter-images pics {:keyword "Parent"})))
      (is (= (take 3 pics)
             (query/filter-images pics {:keyword "Parent"} hierarchy)))
      (is (= [(nth pics 1) (nth pics 2)]
             (query/filter-images pics {:keyword "Child"} hierarchy)))
      (is (empty? (query/filter-images pics {:keyword "Unknown"} hierarchy)))))

  (testing "model uses a case-insensitive substring match"
    (is (= [(first images)] (query/filter-images images {:model "nikon"})))
    (is (= [(nth images 1)] (query/filter-images images {:model "PHONE"}))))

  (testing "options are combined with AND"
    (is (= [(first images)]
           (query/filter-images images {:year 2015 :model "nikon"})))
    (is (empty? (query/filter-images images {:year 2016 :model "nikon"})))))
