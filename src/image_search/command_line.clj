(ns image-search.command-line
  (:require [clojure.tools.cli   :refer [parse-opts]]
            [image-lib.helper    :refer [clean-number-string]]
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
   ["-k" "--keyword KEYWORD" "search for KEYWORD or its sub-keywords"]
   ["-o" "--open"]])


(defn- numeric-value?
  [value]
  (boolean (seq (clean-number-string value))))


(defn- validate-options
  "Add semantic validation errors to the result of parse-opts."
  [{:keys [options] :as parsed}]
  (let [shutter-error (when (and (some? (:shutter options))
                                 (not (numeric-value? (:shutter options))))
                        (str "Invalid value for --shutter: "
                             (pr-str (:shutter options))
                             " (expected a number)"))]
    (cond-> parsed
      shutter-error (update :errors (fnil conj []) shutter-error))))


(defn parse-args
  "Parse and validate command-line arguments. Pure."
  [args]
  (-> (parse-opts args cli-options)
      validate-options))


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
  [{:keys [all-images keywords] :as ctx} options {:keys [print-fn open-fn]}]
  (let [images (query/filter-images all-images options keywords)]
    (cond
      (:count options) (output/emit-count! images print-fn)
      (:open options)  (output/emit-open! ctx images open-fn)
      :else            (output/emit-paths! images print-fn))))


(defn run-main
  "Handle the parsed command line and return an exit code.

  IO and the database connection are injected so this can be tested without
  exiting the process or touching Mongo."
  [{:keys [options summary errors]}
   {:keys [print-fn error-fn open-fn connect-fn]
    :or   {print-fn   println
           error-fn   (fn [line] (binding [*out* *err*] (println line)))
           open-fn    core/open
           connect-fn core/connect}}]
  (cond
    (:help options)
    (do
      (print-fn (help-text summary))
      0)

    (seq errors)
    (do
      (doseq [error errors]
        (error-fn error))
      (error-fn (help-text summary))
      1)

    :else
    (let [ctx (connect-fn options)]
      (run ctx options
           {:print-fn print-fn
            :open-fn  open-fn})
      (when (:open options)
        (shutdown-agents))
      0)))


(defn -main
  "Searches for image details from a mongo database"
  [& args]
  (let [exit-code (run-main (parse-args args) {})]
    (when-not (zero? exit-code)
      (System/exit exit-code))))
