(ns image-search.repl
  (:refer-clojure :exclude [or and])
  (:require [image-search.core :as core]))


;; These vars are populated by calling (init!). They mirror the old
;; image-search.core globals so that the REPL examples keep working.
(def context nil)
(def db nil)
(def image-collection nil)
(def keyword-collection nil)
(def preferences-collection nil)
(def all-images nil)
(def thumbnail nil)
(def medium nil)
(def large nil)
(def fullsize nil)
(def external-viewer nil)


(defn init!
  "Connect to the SQLite database and populate the REPL vars."
  ([] (init! {}))
  ([options]
   (let [ctx (core/connect options)]
     (alter-var-root #'context                (constantly ctx))
     (alter-var-root #'db                     (constantly (:db ctx)))
     (alter-var-root #'image-collection       (constantly (:image-collection ctx)))
     (alter-var-root #'keyword-collection     (constantly (:keyword-collection ctx)))
     (alter-var-root #'preferences-collection (constantly (:preferences-collection ctx)))
     (alter-var-root #'all-images             (constantly (:all-images ctx)))
     (alter-var-root #'thumbnail              (constantly (get-in ctx [:preferences :thumbnail])))
     (alter-var-root #'medium                 (constantly (get-in ctx [:preferences :medium])))
     (alter-var-root #'large                  (constantly (get-in ctx [:preferences :large])))
     (alter-var-root #'fullsize               (constantly (get-in ctx [:preferences :fullsize])))
     (alter-var-root #'external-viewer        (constantly (get-in ctx [:preferences :external-viewer])))
     ctx)))


(defn open
  ([pics]
   (open pics :medium))
  ([pics size]
   (core/open context pics size)))


(defmacro images
  [& forms]
  `(-> all-images ~@forms))


(defmacro images->
  [& forms]
  `(-> all-images ~@forms))
