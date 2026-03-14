(ns s3c.core
  (:require [cognitect.aws.client.api :as aws]
            [cognitect.aws.credentials :as credentials]
            [clojure.tools.cli :refer [parse-opts]]
            ;;[clojure.string :as str]
            [clojure.java.io :as io])
  ;;(:import [java.io File])
  (:gen-class))

(defn exit! [status]
  (System/exit status))

;; ---------------------------------------------------------------------------
;; Client
;; ---------------------------------------------------------------------------

(defn make-client []
  (aws/client
   {:api                  :s3
    :region               "us-east-1"
    :credentials-provider (credentials/basic-credentials-provider
                           {:access-key-id     "minioadmin"
                            :secret-access-key "minioadmin"})
    :endpoint-override    {:protocol :http
                           :hostname "localhost"
                           :port     9000}}))

;; ---------------------------------------------------------------------------
;; Commands
;; ---------------------------------------------------------------------------

(defn cmd-put [client bucket file-path key]
  (let [file   (io/file file-path)
        key    (or key (.getName file))
        result (aws/invoke client
                           {:op      :PutObject
                            :request {:Bucket bucket
                                      :Key    key
                                      :Body   (io/input-stream file)}})]
    (if (:cognitect.anomalies/category result)
      (do (println "Error:" (:cognitect.anomalies/message result))
          (exit! 1))
      (println (format "Uploaded '%s' → s3://%s/%s" file-path bucket key)))))

(defn cmd-get [client bucket key output-path]
  (let [output (or output-path key)
        result (aws/invoke client
                           {:op      :GetObject
                            :request {:Bucket bucket
                                      :Key    key}})]
    (if (:cognitect.anomalies/category result)
      (do (println "Error:" (:cognitect.anomalies/message result))
          (exit! 1))
      (do (io/copy (:Body result) (io/file output))
          (println (format "Downloaded s3://%s/%s → '%s'" bucket key output))))))

(defn cmd-list [client bucket prefix]
  (let [request (cond-> {:Bucket bucket}
                  prefix (assoc :Prefix prefix))
        result  (aws/invoke client {:op :ListObjectsV2 :request request})]
    (if (:cognitect.anomalies/category result)
      (do (println "Error:" (:cognitect.anomalies/message result))
          (exit! 1))
      (let [objects (:Contents result)]
        (if (empty? objects)
          (println "(bucket is empty)")
          (doseq [{:keys [Key Size]} objects]
            (println (format "%10d bytes  %s" Size Key))))))))

(defn cmd-delete [client bucket key]
  (let [result (aws/invoke client
                           {:op      :DeleteObject
                            :request {:Bucket bucket
                                      :Key    key}})]
    (if (:cognitect.anomalies/category result)
      (do (println "Error:" (:cognitect.anomalies/message result))
          (exit! 1))
      (println (format "Deleted s3://%s/%s" bucket key)))))

;; ---------------------------------------------------------------------------
;; CLI parsing
;; ---------------------------------------------------------------------------

(def global-opts
  [["-b" "--bucket BUCKET" "S3 bucket name"
    :default "my-bucket"]
   ["-h" "--help"]])

(def subcommands
  {"put"    {:desc    "Upload a file"
             :usage   "put <file> [--key KEY]"
             :options [["-k" "--key KEY" "Object key (defaults to filename)"]]}
   "get"    {:desc    "Download a file"
             :usage   "get <key> [--output PATH]"
             :options [["-o" "--output PATH" "Local output path"]]}
   "list"   {:desc    "List objects in bucket"
             :usage   "list [--prefix PREFIX]"
             :options [["-p" "--prefix PREFIX" "Filter by prefix"]]}
   "delete" {:desc    "Delete an object"
             :usage   "delete <key>"
             :options []}})

(defn print-usage []
  (println "Usage: s3c [--bucket BUCKET] <command> [options]")
  (println)
  (println "Commands:")
  (doseq [[cmd {:keys [desc]}] subcommands]
    (println (format "  %-8s %s" cmd desc)))
  (println)
  (println "Global options:")
  (println "  -b, --bucket BUCKET   S3 bucket name (default: my-bucket)")
  (println "  -h, --help            Show this help"))

(defn print-cmd-usage [cmd]
  (when-let [{:keys [desc usage options]} (get subcommands cmd)]
    (println (str "Usage: s3c " usage))
    (println desc)
    (when (seq options)
      (println)
      (println "Options:")
      (doseq [[short long desc] options]
        (println (format "  %s, %-20s %s" short long desc))))))

;; ---------------------------------------------------------------------------
;; Entry point
;; ---------------------------------------------------------------------------

(defn -main [& args]
  (let [{:keys [options arguments errors]}
        (parse-opts args global-opts :in-order true)]

    (when errors
      (doseq [e errors] (println e))
      (exit! 1))

    (when (or (:help options) (empty? arguments))
      (print-usage)
      (exit! 0))

    (let [cmd       (first arguments)
          cmd-args  (rest arguments)
          cmd-spec  (get subcommands cmd)]

      (when-not cmd-spec
        (println (str "Unknown command: " cmd))
        (print-usage)
        (exit! 1))

      (let [{:keys [options arguments errors]}
            (parse-opts cmd-args (:options cmd-spec))]

        (when errors
          (doseq [e errors] (println e))
          (exit! 1))

        (let [client (make-client)
              bucket (:bucket (:options (parse-opts args global-opts :in-order true)))]

          (case cmd
            "put"
            (let [file (first arguments)]
              (when-not file
                (print-cmd-usage cmd)
                (exit! 1))
              (cmd-put client bucket file (:key options)))

            "get"
            (let [key (first arguments)]
              (when-not key
                (print-cmd-usage cmd)
                (exit! 1))
              (cmd-get client bucket key (:output options)))

            "list"
            (cmd-list client bucket (:prefix options))

            "delete"
            (let [key (first arguments)]
              (when-not key
                (print-cmd-usage cmd)
                (exit! 1))
              (cmd-delete client bucket key))))))))
