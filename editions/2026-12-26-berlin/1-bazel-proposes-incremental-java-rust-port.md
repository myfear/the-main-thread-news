---
title: "Bazel proposes incremental Java-to-Rust port to drop the JVM"
edition: "2026-12-26-berlin"
publisher: "github.com"
published: "2026-12-25T19:02:26.000Z"
url: "https://github.com/bazelbuild/bazel/issues/32824"
kind: "hn"
tags:
- "Java"
fingerprint:
  url: "9AoeruCe6JN_rHpB"
  id: "z7fIRVOIzSuzOQNd"
  title: "Jov4RaedDIdNogNV"
  terms:
  - "JEIQ5IQ3tlVpgKcC"
  - "-wX0cwvNcb4ybZ3K"
  - "khOpradw-AdQsrGg"
  - "kUb3nx-t1v1Qvrud"
  - "qg4JxAbdDbGjuyUC"
  - "OKCWOmNksJrYZ6qa"
  - "Uh_lyezhqh-LZiKB"
  anchors: []
  published: 1798225346000
---

A Bazel issue proposes porting the build tool from Java to Rust one subsystem at a time, with the JVM removed in the end. Project Skymetal, tracked as #32824, would keep the Build API and Starlark semantics and store shared types such as `PathFragment` in off-heap Rust memory that Java reads in place. From early prototyping, the issue author targets 50%+ lower peak RSS and 25%+ lower CPU and wall time on mostly remote-cached builds.
