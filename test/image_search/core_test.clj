(ns image-search.core-test
  (:require [clojure.test      :refer [deftest is testing]]
            [image-search.core :as core]
            [monger.collection :as mc]
            [monger.core       :as mg]))


(def images
  [{:Year 2015 :Month 3 :Project "10-Road" :Version "v1"}])

(def preferences
  {:thumbnail       "/thumb"
   :medium          "/medium"
   :large           "/large"
   :fullsize        "/full"
   :external-viewer "/viewer"})

(def keyword-docs
  [{:_id "Eukaryotes" :sub ["Nudibranch"]}
   {:_id "Nudibranch" :sub []}])


(deftest make-context-test
  (let [ctx (core/make-context {} images preferences)]
    (is (= "photos" (:database ctx)))
    (is (= "images" (:image-collection ctx)))
    (is (= "keywords" (:keyword-collection ctx)))
    (is (= "preferences" (:preferences-collection ctx)))
    (is (= images (:all-images ctx)))
    (is (= preferences (:preferences ctx)))
    (is (fn? (:open-fn ctx))))

  (testing "options override the defaults"
    (let [ctx (core/make-context {:database               "test-db"
                                  :image-collection       "pics"
                                  :keyword-collection     "tags"
                                  :preferences-collection "prefs"}
                                 images preferences)]
      (is (= "test-db" (:database ctx)))
      (is (= "pics" (:image-collection ctx)))
      (is (= "tags" (:keyword-collection ctx)))
      (is (= "prefs" (:preferences-collection ctx)))))

  (testing "keywords are indexed into the context"
    (let [ctx (core/make-context {} images preferences
                                 (core/index-keywords keyword-docs))]
      (is (= {"Eukaryotes" {:_id "Eukaryotes" :sub ["Nudibranch"]}
              "Nudibranch" {:_id "Nudibranch" :sub []}}
             (:keywords ctx))))))


(deftest open-test
  (let [calls (atom [])
        ctx   (assoc (core/make-context {} images preferences)
                     :open-fn (fn [pics directory viewer]
                                (swap! calls conj [pics directory viewer])))]
    (testing "defaults to the medium directory"
      (core/open ctx images)
      (is (= [[images "/medium" "/viewer"]] @calls)))

    (testing "a size selects the matching directory"
      (core/open ctx images :large)
      (is (= [images "/large" "/viewer"] (last @calls))))))


(deftest connect-test
  (let [lookups (atom [])]
    (with-redefs [mg/connect (fn [] ::connection)
                  mg/get-db (fn [connection database]
                              {:connection connection :database database})
                  mc/find-maps
                  (fn
                    ([db collection]
                     (swap! lookups conj [collection])
                     (cond
                       (= collection "prefs") [{:_id "medium-directory" :path "/medium"}]
                       (= collection "tags")  keyword-docs
                       :else                  images))
                    ([db collection query]
                     (let [id (:_id query)]
                       [{:_id id :path (str "/" id)}])))]
      (let [ctx (core/connect {:database               "test-db"
                               :image-collection       "pics"
                               :keyword-collection     "tags"
                               :preferences-collection "prefs"})]
        (is (= "test-db" (:database ctx)))
        (is (= "pics" (:image-collection ctx)))
        (is (= "tags" (:keyword-collection ctx)))
        (is (= #{"Eukaryotes" "Nudibranch"} (set (keys (:keywords ctx)))))
        (is (= images (:all-images ctx)))
        (is (= "/medium-directory" (get-in ctx [:preferences :medium])))
        (is (= "/external-viewer" (get-in ctx [:preferences :external-viewer])))
        (is (= {:connection ::connection :database "test-db"} (:db ctx)))
        (is (= ::connection (:connection ctx)))
        (is (some #{["pics"]} @lookups))
        (is (some #{["tags"]} @lookups))))))
