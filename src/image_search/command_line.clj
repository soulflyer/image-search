(ns image-search.command-line
  (:require [clojure.tools.cli   :refer [parse-opts]]
            [image-search.core   :as core]
            [image-search.output :as output]
            [image-search.query  :as query])
  (:gen-class))


(def cli-options
  [["-c" "--count" "Counts the results"]
   ["-D" "--database DATABASE" "specifies database to use"
    :default "photos"]
   ["-I" "--image-collection IMAGE-COLLECTION" "specifies the image collection"
    :default "images"]
   ["-K" "--keyword-collection KEYWORD-COLLECTION" "specifies the keyword collection"
    :default "keywords"]
   ["-h" "--help"]
   ["-i" "--iso ISO" "Search on ISO value"]
   ["-s" "--shutter SHUTTER-SPEED" "search on SHUTTER-SPEED"]
   ["-f" "--aperture APERTURE" "search on APERTURE"]
   ["-y" "--year YEAR" "search on YEAR"]
   ["-m" "--month MONTH" "search on MONTH"]
   ["-M" "--model MODEL" "search by camera model"]
   ["-p" "--project PROJECT" "search photos in PROJECT"]
   ["-k" "--keyword KEYWORD" "search for KEYWORD"]
   ["-o" "--open"]])


(defn parse-args
  "Parse command-line arguments. Pure."
  [args]
  (parse-opts args cli-options))


(defn help-text
  [summary]
  (str
    "Does simple searches for images using the most popular exif/iptc data\n"
    "and Year, Month. Project values.\n"
    "For more complex searches involving nested AND and OR or more esoteric\n"
    "exif/iptc data, start the repl and use the image-search.repl library.\n\n"
    "Usage:\nimage-search [options] keyword\n\nOptions:\n"
    summary))


(defn run
  "Filter the context's images and emit the requested output.

  All IO is performed through the injected print-fn and open-fn."
  [{:keys [all-images] :as ctx} options {:keys [print-fn open-fn]}]
  (let [images (query/filter-images all-images options)]
    (cond
      (:count options) (output/emit-count! images print-fn)
      (:open options)  (output/emit-open! ctx images open-fn)
      :else            (output/emit-paths! images print-fn))))


(defn -main
  "Searches for image details from a mongo database"
  [& args]
  (let [{:keys [options summary]} (parse-args args)]
    (if (:help options)
      (println (help-text summary))
      (let [ctx (core/connect options)]
        (run ctx options
             {:print-fn println
              :open-fn  core/open})
        (when (:open options)
          (shutdown-agents))))))
