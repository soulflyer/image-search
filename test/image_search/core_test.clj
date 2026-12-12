(ns image-search.core-test
  (:require [clojure.test       :refer [deftest is testing]]
            [image-lib.images   :as ilim]
            [image-lib.keywords :as ilk]
            [image-search.core  :as core]))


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


(deftest database-path-test
  (testing "an explicit path is used"
    (is (= "/tmp/photos.db" (core/database-path {:database-path "/tmp/photos.db"}))))

  (testing "a leading ~ is expanded"
    (is (= (str (System/getProperty "user.home") "/Pictures/photos.db")
           (core/database-path {:database-path "~/Pictures/photos.db"}))))

  (testing "the default lives under the home directory"
    (is (= (str (System/getProperty "user.home") "/Pictures/photos.db")
           core/default-database-path))))


(deftest datasource-test
  (testing "the database is opened read-only"
    (is (= "jdbc:sqlite:file:/tmp/photos.db?mode=ro&busy_timeout=5000"
           (str (core/datasource "/tmp/photos.db"))))))


(deftest make-context-test
  (let [ctx (core/make-context {} images preferences)]
    (is (= core/default-database-path (:database-path ctx)))
    (is (= "images" (:image-collection ctx)))
    (is (= "keywords" (:keyword-collection ctx)))
    (is (= "preferences" (:preferences-collection ctx)))
    (is (= images (:all-images ctx)))
    (is (= preferences (:preferences ctx)))
    (is (fn? (:open-fn ctx))))

  (testing "options override the defaults"
    (let [ctx (core/make-context {:database-path          "/tmp/test.db"
                                  :image-collection       "pics"
                                  :keyword-collection     "tags"
                                  :preferences-collection "prefs"}
                                 images preferences)]
      (is (= "/tmp/test.db" (:database-path ctx)))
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
    (with-redefs [core/datasource      (fn [path]
                                         (swap! lookups conj path)
                                         ::db)
                  core/load-preferences (fn [_ _] preferences)
                  ilim/all-images      (fn [db image-collection]
                                         (swap! lookups conj [db image-collection])
                                         images)
                  ilk/keyword-index    (fn [db keyword-collection]
                                         (swap! lookups conj [db keyword-collection])
                                         (core/index-keywords keyword-docs))]
      (let [ctx (core/connect {:database-path      "/tmp/test.db"
                               :image-collection   "pics"
                               :keyword-collection "tags"})]
        (is (= "/tmp/test.db" (:database-path ctx)))
        (is (= "pics" (:image-collection ctx)))
        (is (= "tags" (:keyword-collection ctx)))
        (is (= #{"Eukaryotes" "Nudibranch"} (set (keys (:keywords ctx)))))
        (is (= images (:all-images ctx)))
        (is (= preferences (:preferences ctx)))
        (is (= ::db (:db ctx)))
        (is (some #{"/tmp/test.db"} @lookups))
        (is (some #{[::db "pics"]} @lookups))
        (is (some #{[::db "tags"]} @lookups))))))
