---
title: "Java's AOT cache grows from Java 24 to 28, with a profile caveat"
edition: "2026-12-23-berlin"
publisher: "foojay.io - Friends Of OpenJDK"
published: "2026-12-23T00:00:00.000Z"
url: "https://foojay.io/today/java-aot-cache-java-24-to-28/"
kind: "feed"
tags:
- "Java"
sourceFeed: "https://foojay.io/index.xml"
fingerprint:
  url: "urCCxjHXVM_Bt7q9"
  id: "Ww0fld846on1aVg9"
  title: "x6NLhQ4i_MtWBi26"
  numbers: "vNvqbQ85z6sgSE0B"
  terms:
  - "OKCWOmNksJrYZ6qa"
  - "tbu45TkkrhYvWlA1"
  - "Xh7O4Gp_wG8wWuXB"
  - "vsFoeXHja-UaKY8X"
  - "XKTzhQzMMxqviiV9"
  - "jakUCN0aWn6-8Dtl"
  anchors: []
  published: 1797984000000
---

The Java AOT cache now spans five JEPs from Java 24 to Java 28, and the profile layer has a long-run cost. Since Java 25 a single command builds the cache, and JEP 515 stores method profiles. In the author's AotCompile benchmark, the first round on Java 25 was 6.8% faster. On Java 28, rounds 181 to 200 ran 5.1% slower with a cache and profiles than without. JEP 544, native code, is in early-access builds.
