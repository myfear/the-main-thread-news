---
title: "Trading-system lessons for measuring Java tail latency"
edition: "2026-12-22-pacific"
publisher: "foojay.io - Friends Of OpenJDK"
published: "2026-12-22T00:00:00.000Z"
url: "https://foojay.io/today/what-high-frequency-trading-can-teach-your-java-app-about-latency/"
kind: "feed"
tags:
- "Java"
sourceFeed: "https://foojay.io/index.xml"
fingerprint:
  url: "KSnHezANbj7Mx6DJ"
  id: "gYwdvzPLymx419m-"
  title: "YRJaiyuP829a_dUq"
  terms:
  - "bvfJsV7N1pCDckuE"
  - "LpCJ_vx6qlxForuX"
  - "ADXjvtOhDr6BvIW7"
  - "n1hBluf-behdOJi8"
  - "6wtCcO2zbB6ojMme"
  - "TQQNP2RmAYxWiq32"
  - "OKCWOmNksJrYZ6qa"
  - "oXLO3K5HR0thXFTV"
  - "P9t-hz2xKET9HBBk"
  anchors: []
  published: 1797897600000
related:
  url: "https://www.the-main-thread.com/p/flux-3-apple-silicon-java-mflux"
  title: "FLUX 3 on Apple Silicon: Build a Java App That Generates Images"
---

An engineer with a decade of trading-system Java tuning says to judge service latency by P99.9 and max taken from full histograms. In the article's example, a 500 ms stall at 1,000 transactions per second delays 500 transactions and still hides inside a healthy P99. The author also suggests running jHiccup as a `-javaagent` in one service to see whether the platform itself stalls.
