---
title: "JDK 25 serializes CompletableFuture tasks in 2-CPU containers"
edition: "2026-12-22-berlin"
publisher: "foojay.io - Friends Of OpenJDK"
published: "2026-12-22T00:00:00.000Z"
url: "https://foojay.io/today/java-kubernetes-jvm-memory-cpu-containers/"
kind: "feed"
tags:
- "Java"
sourceFeed: "https://foojay.io/index.xml"
fingerprint:
  url: "T_qTu3sGEmlDFWg_"
  id: "JhpKileqOXDRXN6G"
  title: "btSv6yMGCfyJPtnQ"
  numbers: "WYZg7l5S-5cA3iuh"
  terms:
  - "OKCWOmNksJrYZ6qa"
  - "lKvLLSdz32XNoHCK"
  - "cp1440p8gpFh0jWo"
  - "wGT7yp2d6N2bsGJJ"
  - "aKuE98bQ9XgVhesb"
  - "3GQzai0YH7wEnT89"
  - "wppLQgcyGbpi7_-X"
  - "qB4C4RnORCKtDWaS"
  anchors: []
  published: 1797897600000
---

JDK 25 runs CompletableFuture tasks given no executor on the common pool even at two CPUs, according to a Temurin container test. Four blocking one-second tasks took about 4 seconds on 25 and about 1 second on 17 and 21, which start a thread per task. The authors measured with Docker on one laptop, so timings are indicative. They advise passing your own executor for blocking work.
