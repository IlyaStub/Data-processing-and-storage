(ns task-c3-test
  (:require [clojure.test :refer [deftest is]]
            [task-c3 :refer [p-filter]]))

(deftest finite-input-test
  (is (= [2 4 2 6] (p-filter even? [1 2 4 3 2 5 6] 2)))
  (is (empty? (p-filter even? [] 2)))
  (is (empty? (p-filter even? [1 3 5] 2))))

(deftest infinite-input-test
  (let [reads (atom 0)
        input (map (fn [x] (swap! reads inc) x) (iterate inc 0))
        result (p-filter even? input 2)]
    (is (zero? @reads))
    (is (= 0 (first result)))
    (is (<= 1 @reads 4))
    (is (= [0 2 4 6 8] (take 5 result)))))

(deftest parallel-blocks-test
  (let [first-started (promise)
        second-started (promise)
        pred (fn [x]
               (case x
                 0 (do (deliver first-started true) (deref second-started 5000 false))
                 2 (do (deliver second-started true) (deref first-started 5000 false))
                 true))]
    (is (= [0 1 2 3] (p-filter pred (range 4) 2)))))

(deftest invalid-size-test
  (is (thrown? IllegalArgumentException (p-filter even? [] 0))))
