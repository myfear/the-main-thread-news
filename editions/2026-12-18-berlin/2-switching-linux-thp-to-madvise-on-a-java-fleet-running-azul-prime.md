---
title: "Switching Linux THP to madvise on a Java fleet running Azul Prime"
edition: "2026-12-18-berlin"
publisher: "foojay.io - Friends Of OpenJDK"
published: "2026-12-18T00:00:00.000Z"
url: "https://foojay.io/today/how-one-large-java-fleet-enabled-transparent-huge-pages-without-the-memory-bloat/"
kind: "feed"
tags:
- "Java"
fingerprint:
  url: "YtnPLugbD2kLElAa"
  id: "d75U46_npM3wt7g4"
  title: "-g099jGFnVKssSVc"
  terms:
  - "dpLDrTVAu4A8Ags6"
  - "01xBaoW4B-m1OEkV"
  - "OKCWOmNksJrYZ6qa"
  - "XrLOKRx9In3WhOyD"
  - "-5z3Vga0Bw3WqXBY"
  - "EOn1YC0kkrOGtNx1"
  - "XlgO7ho5hR72Nhcq"
  - "v6Bi3gQPVaFc6RCA"
  - "EhayqIl1-dPAul4E"
  - "wGT7yp2d6N2bsGJJ"
  - "WdWJHhJy08E8Bz0m"
  anchors: []
  published: 1797552000000
---

A foojay write-up describes a customer that changed Linux transparent huge pages from `always` to `madvise` with `defrag=defer` on hosts running Azul Prime. Only mappings that call `madvise(MADV_HUGEPAGE)` get 2 MB pages, and Azul Prime opts in on its own. The author expects 2 to 5% more resident memory for those services, while a JVM that never opted in reportedly fell about 5%.
