(ns image-search.output
  (:require [image-lib.helper :refer [image-path]]))


(defn format-count
  "Return the number of images as a string."
  [images]
  (str (count images)))


(defn format-paths
  "Return the path of each image."
  [images]
  (map image-path images))


(defn emit-count!
  "Print the image count using print-fn and return the count."
  [images print-fn]
  (print-fn (format-count images))
  (count images))


(defn emit-paths!
  "Print each image path using print-fn and return the images."
  [images print-fn]
  (doseq [path (format-paths images)]
    (print-fn path))
  images)


(defn emit-open!
  "Open the images using open-fn and return the images."
  [ctx images open-fn]
  (open-fn ctx images :medium)
  images)
