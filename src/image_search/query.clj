(ns image-search.query
  (:refer-clojure :exclude [or and])
  (:require [image-lib.helper :refer [clean-number-string]]
            [image-lib.search :refer [eq in]]))


(defn- number-value
  "Normalise a numeric option for eq.

  Command-line values arrive as strings, while Exposure-Time is often stored
  as a fraction such as \"1/160\". Converting the option to a number makes eq
  use its numeric comparison instead of an exact string comparison."
  [value]
  (when (some? value)
    (let [cleaned (clean-number-string value)]
      (when (seq cleaned)
        (bigdec cleaned)))))


(defn filter-images
  "Apply the command-line option filters to a collection of images.

  Options whose value is nil are ignored."
  [images {:keys [iso year month project aperture shutter keyword model]}]
  (-> images
      (eq :ISO-Speed-Ratings iso)
      (eq :Year             year)
      (eq :Month            month)
      (in :Project          project)
      (eq :F-Number         aperture)
      (eq :Exposure-Time    (number-value shutter))
      (in :Keywords         keyword)
      (in :Model            model)))
