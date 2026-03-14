(ns s3c.core-test
  (:require [clojure.string :as str]
            [clojure.test :refer [deftest is testing]]
            [s3c.core :as core]))

(defn exit-exception [status]
  (ex-info "exit" {:status status}))

(defn exiting-with [status]
  (fn [actual-status]
    (throw (exit-exception actual-status))))

(deftest print-usage-shows-commands-and-global-options
  (let [output (with-out-str (core/print-usage))]
    (is (str/includes? output "Usage: s3c [--bucket BUCKET] <command> [options]"))
    (is (str/includes? output "put"))
    (is (str/includes? output "get"))
    (is (str/includes? output "list"))
    (is (str/includes? output "delete"))
    (is (str/includes? output "--bucket BUCKET"))
    (is (str/includes? output "--help"))))

(deftest print-cmd-usage-shows-command-options
  (let [output (with-out-str (core/print-cmd-usage "put"))]
    (is (str/includes? output "Usage: s3c put <file> [--key KEY]"))
    (is (str/includes? output "Upload a file"))
    (is (str/includes? output "--key KEY"))))

(deftest main-exits-with-help-for-unknown-command
  (with-redefs [core/exit! (exiting-with 1)]
    (let [output (with-out-str
                   (try
                     (core/-main "bogus")
                     (catch clojure.lang.ExceptionInfo ex
                       (is (= 1 (:status (ex-data ex)))))))]
      (is (str/includes? output "Unknown command: bogus"))
      (is (str/includes? output "Usage: s3c [--bucket BUCKET] <command> [options]")))))

(deftest main-exits-when-required-put-file-is-missing
  (with-redefs [core/make-client (fn [] ::client)
                core/exit! (exiting-with 1)]
    (let [output (with-out-str
                   (try
                     (core/-main "put")
                     (catch clojure.lang.ExceptionInfo ex
                       (is (= 1 (:status (ex-data ex)))))))]
      (is (str/includes? output "Usage: s3c put <file> [--key KEY]"))
      (is (str/includes? output "Upload a file")))))

(deftest main-dispatches-put-with-default-bucket
  (let [calls (atom [])]
    (with-redefs [core/make-client (fn [] ::client)
                  core/cmd-put (fn [client bucket file key]
                                 (swap! calls conj [client bucket file key]))]
      (core/-main "put" "notes.txt")
      (is (= [[::client "my-bucket" "notes.txt" nil]] @calls)))))

(deftest main-dispatches-list-with-explicit-bucket-and-prefix
  (let [calls (atom [])]
    (with-redefs [core/make-client (fn [] ::client)
                  core/cmd-list (fn [client bucket prefix]
                                  (swap! calls conj [client bucket prefix]))]
      (core/-main "--bucket" "demo" "list" "--prefix" "docs/")
      (is (= [[::client "demo" "docs/"]] @calls)))))
