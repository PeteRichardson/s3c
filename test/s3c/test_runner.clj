(ns s3c.test-runner
  (:require [clojure.test :as test]
            [s3c.core-test]))

(defn -main [& _args]
  (let [{:keys [fail error]} (test/run-tests 's3c.core-test)]
    (System/exit (if (zero? (+ fail error)) 0 1))))
