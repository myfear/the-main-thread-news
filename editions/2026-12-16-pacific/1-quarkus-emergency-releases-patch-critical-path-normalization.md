---
title: "Quarkus Emergency Releases Patch Critical Path Normalization Bypasses"
searchTitle: "Quarkus patches two path authorization bypasses"
description: "Quarkus 4.0.2.1, 3.40.2.1 and 3.33.5.1 address two path authorization bypasses. The release notes explain how ambiguous paths are handled."
edition: "2026-12-16-pacific"
publisher: "Quarkus - Supersonic Subatomic Java"
published: "2026-12-16T00:00:00.000Z"
url: "https://quarkus.io/blog/quarkus-4-0-2-1-released/"
kind: "feed"
tags:
- "Quarkus"
fingerprint:
  url: "c_Js9PBdA9cNAE62"
  id: "ohY8RXWUdlPSnAv5"
  title: "yzEq9OC51kd3n90_"
  numbers: "ipEt-EhoDj0pdZeR"
  terms:
  - "zVM0mHr9B2yWy2s6"
  - "0p6uE3LDliR9r2J0"
  - "uVXmzQgIdEz1y6Jg"
  - "pNRR7CNGNyb3LEPW"
  anchors:
  - "QKkWJd_omO_hNkfB"
  published: 1797379200000
---

Quarkus 4.0.2.1, 3.40.2.1, and 3.33.5.1 patch two critical path-based authorization bypasses tracked under CVE-2026-121844 and CVE-2026-121840. When security extensions are present, Quarkus now returns an HTTP 400 status for ambiguous paths containing encoded slashes, matrix parameters, backslashes, or dot segments before running authorization. Applications securing endpoints through annotations like `@RolesAllowed` are unaffected, but teams handling backslashes in path parameters must migrate those values to query parameters.
