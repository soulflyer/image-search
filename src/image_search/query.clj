(ns image-search.query
  (:refer-clojure :exclude [or and])
  (:require [image-lib.search :refer [eq in]]))


(defn filter-images
  "Apply the command-line option filters to a collection of images.

  Options whose value is nil are ignored."
  [images {:keys [iso year month project aperture keyword model]}]
  (-> images
      (eq :ISO-Speed-Ratings iso)
      (eq :Year             year)
      (eq :Month            month)
      (in :Project          project)
      (eq :F-Number         aperture)
      (in :Keywords         keyword)
      (in :Model            model)))
