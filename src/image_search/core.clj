(ns image-search.core
  (:require [image-lib.images      :refer [open-images]]
            [image-lib.preferences :refer [preference]]
            [monger.collection     :as mc]
            [monger.core           :as mg])
  (:gen-class))


(def defaults
  {:database               "photos"
   :image-collection       "images"
   :keyword-collection     "keywords"
   :preferences-collection "preferences"})


(defn load-preferences
  "Read the image directories and viewer from the preferences collection."
  [db preferences-collection]
  {:thumbnail       (preference db preferences-collection "thumbnail-directory")
   :medium          (preference db preferences-collection "medium-directory")
   :large           (preference db preferences-collection "large-directory")
   :fullsize        (preference db preferences-collection "fullsize-directory")
   :external-viewer (preference db preferences-collection "external-viewer")})


(defn index-keywords
  "Index keyword documents by their :_id."
  [keywords]
  (into {} (map (juxt :_id identity)) keywords))


(defn make-context
  "Build an application context from already-loaded data. Pure.

  keywords is an index of keyword documents by :_id."
  ([options images preferences]
   (make-context options images preferences nil))
  ([options images preferences keywords]
   (let [{:keys [database image-collection keyword-collection preferences-collection]}
         (merge defaults options)]
     {:database               database
      :image-collection       image-collection
      :keyword-collection     keyword-collection
      :preferences-collection preferences-collection
      :all-images             images
      :keywords               keywords
      :preferences            preferences
      :open-fn                open-images})))


(defn connect
  "Connect to Mongo and load the application context.

  This is the only function in the namespace that talks to the database."
  ([] (connect {}))
  ([options]
   (let [{:keys [database image-collection keyword-collection preferences-collection]}
         (merge defaults options)
         connection (mg/connect)
         db         (mg/get-db connection database)]
     (assoc (make-context options
                          (mc/find-maps db image-collection)
                          (load-preferences db preferences-collection)
                          (index-keywords (mc/find-maps db keyword-collection)))
            :db         db
            :connection connection))))


(defn open
  ([ctx pics]
   (open ctx pics :medium))
  ([ctx pics size]
   (let [{:keys [preferences open-fn]} ctx]
     (open-fn pics (get preferences size) (:external-viewer preferences)))))
