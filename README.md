# s3c

`s3c` is a small Clojure command-line client for working with S3-compatible
object storage. In its current form, it is configured for a local MinIO server
running on `http://localhost:9000` with the default `minioadmin` credentials.

It supports four basic operations:

- Upload a file with `put`
- Download an object with `get`
- List objects with `list`
- Delete an object with `delete`

## Current behavior

The CLI currently creates an S3 client with these built-in settings:

- Endpoint: `http://localhost:9000`
- Region: `us-east-1`
- Access key: `minioadmin`
- Secret key: `minioadmin`
- Default bucket: `my-bucket`

That makes the project convenient for local development and MinIO experiments,
but it also means endpoint and credentials are not configurable yet.

## Requirements

- Java
- Clojure CLI tools
- A running S3-compatible server such as MinIO
- A bucket to work with, unless your setup auto-creates one

Example MinIO container:

```bash
docker run \
  -p 9000:9000 \
  -p 9001:9001 \
  -e MINIO_ROOT_USER=minioadmin \
  -e MINIO_ROOT_PASSWORD=minioadmin \
  quay.io/minio/minio server /data --console-address ":9001"
```

## Running the CLI

Use the included launcher script for the shortest command:

```bash
./s3c --help
```

The script shells out to the `:run` alias in [`deps.edn`](/Users/pete/practice/clojure/s3c/deps.edn), so you can also run the program directly with the Clojure CLI if you prefer:

```bash
clojure -M:run -- --help
```

General command shape with the wrapper:

```bash
./s3c [--bucket BUCKET] <command> [options]
```

Equivalent direct invocation:

```bash
clojure -M:run -- [--bucket BUCKET] <command> [options]
```

## Commands

### `put`

Upload a local file. If `--key` is omitted, the filename is used as the object
key.

```bash
./s3c put ./notes.txt
./s3c put ./notes.txt --key docs/notes.txt
./s3c --bucket demo put ./notes.txt --key docs/notes.txt
```

### `get`

Download an object. If `--output` is omitted, the key name is used as the local
destination path.

```bash
./s3c get docs/notes.txt
./s3c get docs/notes.txt --output ./downloads/notes.txt
```

### `list`

List objects in a bucket. You can optionally filter by prefix.

```bash
./s3c list
./s3c list --prefix docs/
```

### `delete`

Delete an object by key.

```bash
./s3c delete docs/notes.txt
```

## Output and errors

Successful commands print a short status message, for example:

- `Uploaded './notes.txt' -> s3://my-bucket/notes.txt`
- `Downloaded s3://my-bucket/docs/notes.txt -> './downloads/notes.txt'`
- `Deleted s3://my-bucket/docs/notes.txt`

If the AWS client returns an anomaly, the command prints the error message and
exits with status code `1`.

## Building a jar

This repo includes a depstar alias for building an uberjar:

```bash
clojure -X:uberjar
```

That produces `s3c.jar` in the project root. You can then run:

```bash
java -jar s3c.jar --help
```

This project now uses the Clojure CLI and [`deps.edn`](/Users/pete/practice/clojure/s3c/deps.edn) as its single source of dependency and build configuration.

## Notes

- The CLI does not create buckets.
- Credentials, region, and endpoint are hard-coded in [`src/s3c/core.clj`](/Users/pete/practice/clojure/s3c/src/s3c/core.clj).
- The tool is aimed at local S3-compatible development rather than production AWS usage in its current state.

## License

Copyright © 2026 Pete Richardson

Distributed under the MIT License. See [`LICENSE`](/Users/pete/practice/clojure/s3c/LICENSE) for the full text.
