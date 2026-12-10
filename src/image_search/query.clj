(ns image-search.query
  (:refer-clojure :exclude [or and])
  (:require [image-lib.helper :refer [clean-number-string]]
            [image-lib.search :refer [contains eq in]]))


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


(defn- keyword-descendants
  "Return keyword and all of its descendants from the keyword index.

  When the keyword is not in the index, only the keyword itself is returned."
  [keyword-index keyword]
  (if-let [entry (get keyword-index keyword)]
    (distinct
      (cons keyword
            (mapcat #(keyword-descendants keyword-index %) (:sub entry))))
    [keyword]))


(defn- in-any-keyword
  [images keywords]
  (filter (fn [image]
            (boolean (some #(contains (:Keywords image) %) keywords)))
          images))


(defn filter-images
  "Apply the command-line option filters to a collection of images.

  Options whose value is nil are ignored. keyword-index maps keyword ids to
  keyword documents; it is used to include sub-keywords in keyword searches."
  ([images options]
   (filter-images images options nil))
  ([images {:keys [iso year month project aperture shutter keyword model]} keyword-index]
   (let [keywords (when keyword
                    (keyword-descendants keyword-index keyword))]
     (-> images
         (eq :ISO-Speed-Ratings iso)
         (eq :Year             year)
         (eq :Month            month)
         (in :Project          project)
         (eq :F-Number         aperture)
         (eq :Exposure-Time    (number-value shutter))
         (cond-> keyword (in-any-keyword keywords))
         (in :Model            model)))))
