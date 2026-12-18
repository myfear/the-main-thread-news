---
title: "Author's benchmarks show newer compilers speed up snappy-java's native Snappy decompression"
edition: "2026-12-18-pacific"
publisher: "morling.dev"
published: "2026-12-18T14:24:25.000Z"
url: "https://www.morling.dev/notes/making-snappy-java-faster-with-a-current-compiler/"
kind: "hn"
tags:
- "Java"
fingerprint:
  url: "7JOJ7Y507LkMUCkw"
  id: "5qwRfX3HWjSOjwns"
  title: "PeSrichMTuiHB569"
  numbers: "jgN1rfwfRWMnJHuR"
  terms:
  - "_rufMslOI45fNquy"
  - "pIpwfrU_ByLcL_i6"
  - "OKCWOmNksJrYZ6qa"
  - "y3pXQjRuHIVgRD0N"
  - "l7BWAoDtYKWh6qG8"
  - "6Za7DqRl-ucNPjxm"
  anchors: []
  published: 1797603865000
---

The author reports that snappy-java's Linux x86-64 native library is built with GCC 4.8.3, and rebuilding it with newer compilers speeds up decompression in his single-threaded JMH runs on Java 25. GCC 16 gave 1.6x to 2.1x and clang 23 gave 2.4x to 3.2x. Invoking the library through FFM instead of JNI made no noticeable difference. A pull request, xerial/snappy-java#789, proposes GCC 10 as a first step.
