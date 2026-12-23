---
title: "Hardwood 1.1 adds Parquet writing for local files and S3"
edition: "2026-12-23-berlin"
publisher: "Gunnar Morling"
published: "2026-12-22T16:00:00.000Z"
url: "https://www.morling.dev/blog/now-it-writes-too-hardwood-1-1/"
kind: "feed"
tags:
- "Java"
sourceFeed: "https://www.morling.dev/index.xml"
fingerprint:
  url: "jWWXEXvTUhBngDB8"
  id: "BIfZZecdbs0IKfmT"
  title: "OHReM0iE4zQnwM-h"
  numbers: "sF4kR2Kx5HK-iak4"
  terms:
  - "UxmV6LUttGLfWmsj"
  - "lMBfHEWh0akT4EF0"
  - "6QgMxYQL4kS41Sqr"
  - "diBpvAem4bXfEjpa"
  anchors: []
  published: 1797955200000
---

Hardwood 1.1 lets JVM code write Parquet files to local disk or S3, after starting life as a reader only. Gunnar Morling cites an 8.5× speedup for scanning a deeply nested file with the column reader, and the release skips more data when filtering. It also supports FINITE_VECTOR columns for embeddings and the ALP encoding.
