(ns task-c2.core-test
  (:require [clojure.test :refer [deftest is]]
            [task-c2.core :refer [primes]]))

(deftest first-primes-test
  (is (= [2 3 5 7 11 13 17 19 23 29]
         (take 10 primes))))

(deftest composite-marking-test
  (is (= [41 43 47 53 59 61 67 71]
         (take 8 (drop-while #(< % 41) primes)))))

(deftest ten-thousandth-prime-test
  (is (= 104729 (nth primes 9999))))
