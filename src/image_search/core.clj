(ns image-search.core
  (:require [clojure.string        :as str]
            [image-lib.images      :as ilim]
            [image-lib.keywords    :as ilk]
            [image-lib.preferences :refer [preference]]
            [next.jdbc             :as jdbc])
  (:gen-class))


(def default-database-path
  (str (System/getProperty "user.home") "/Pictures/photos.db"))


(def defaults
  {:database-path          default-database-path
   :image-collection       "images"
   :keyword-collection     "keywords"
   :preferences-collection "preferences"})


(defn expand-home
  "Expand a leading ~/ to the current user's home directory."
  [path]
  (if (and (string? path) (str/starts-with? path "~/"))
    (str (System/getProperty "user.home") (subs path 1))
    path))


(defn database-path
  "Path to the SQLite database, from the options, DATABASE_PATH or the default."
  [options]
  (expand-home (or (:database-path options)
                   (System/getenv "DATABASE_PATH")
                   default-database-path)))


(defn datasource
  "A read-only DataSource for the SQLite database.

  image-search never writes, so the database is opened with mode=ro. The file:
  prefix makes the SQLite driver treat the query string as URI parameters
  rather than part of the filename. The busy timeout lets a read wait for a
  short writer transaction instead of failing immediately."
  [path]
  (jdbc/get-datasource
    {:jdbcUrl (str "jdbc:sqlite:file:" path "?mode=ro&busy_timeout=5000")}))


(defn load-preferences
  "Read the image directories and viewer from the preferences table."
  [db preferences-collection]
  {:thumbnail       (preference db preferences-collection "thumbnail-directory")
   :medium          (preference db preferences-collection "medium-directory")
   :large           (preference db preferences-collection "large-directory")
   :fullsize        (preference db preferences-collection "fullsize-directory")
   :external-viewer (preference db preferences-collection "external-viewer")})


(defn index-keywords
  "Index keyword maps by their :_id."
  [keywords]
  (into {} (map (juxt :_id identity)) keywords))


(defn make-context
  "Build an application context from already-loaded data. Pure.

  keywords is an index of keyword maps by :_id."
  ([options images preferences]
   (make-context options images preferences nil))
  ([options images preferences keywords]
   (let [{:keys [database-path image-collection keyword-collection preferences-collection]}
         (merge defaults options)]
     {:database-path          database-path
      :image-collection       image-collection
      :keyword-collection     keyword-collection
      :preferences-collection preferences-collection
      :all-images             images
      :keywords               keywords
      :preferences            preferences
      :open-fn                ilim/open-images})))


(defn connect
  "Open the read-only SQLite database and load the application context.

  This is the only function in the namespace that talks to the database."
  ([] (connect {}))
  ([options]
   (let [{:keys [image-collection keyword-collection preferences-collection]}
         (merge defaults options)
         path (database-path options)
         db   (datasource path)]
     (assoc (make-context (assoc options :database-path path)
                          (ilim/all-images db image-collection)
                          (load-preferences db preferences-collection)
                          (ilk/keyword-index db keyword-collection))
            :db db))))


(defn open
  ([ctx pics]
   (open ctx pics :medium))
  ([ctx pics size]
   (let [{:keys [preferences open-fn]} ctx]
     (open-fn pics (get preferences size) (:external-viewer preferences)))))
