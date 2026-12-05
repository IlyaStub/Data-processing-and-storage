(ns task-c2.core)

(defn- sieve [candidate composites]
  (lazy-seq
    (loop [candidate candidate
           composites composites]
      (if-let [steps (get composites candidate)]
        (recur (inc' candidate)
               (reduce (fn [scheduled step]
                         (update scheduled (+' candidate step) (fnil conj []) step))
                       (dissoc composites candidate)
                       steps
               )
        )
        (cons candidate
              (sieve (inc' candidate)
                     (assoc composites (*' candidate candidate) [candidate])))))))

(def primes
  "An infinite lazy sequence of primes in ascending order."
  (sieve 2 {}))
