(ns task-c3)

(defn p-filter
  "Lazily filters coll in input order, running up to n blocks of n elements in parallel."
  [pred coll n]
  (when-not (pos-int? n)
    (throw (IllegalArgumentException. "n must be a positive integer")))
  (letfn [(run-batches [batches]
            (lazy-seq
              (when-let [batch (first batches)]
                (let [jobs (mapv #(future (filterv pred %)) batch)]
                  (concat (mapcat deref jobs)
                          (run-batches (rest batches)))))))]
    (->> coll
         (partition-all n)
         (partition-all n)
         (run-batches)
    )
  )
)

(defn demo []
  (let [input (range 100)
        heavy-pred (fn [x] (Thread/sleep 10) (odd? x))]
    (println "sequential")
    (time (doall (filter heavy-pred input)))
    (println "parallel")
    (time (doall (p-filter heavy-pred input 10)))))

(defn -main [& _]
  (try
    (demo)
    (finally (shutdown-agents))))
