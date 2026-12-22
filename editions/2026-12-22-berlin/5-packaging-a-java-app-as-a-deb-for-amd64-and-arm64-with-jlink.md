---
title: "Packaging a Java app as a .deb for AMD64 and ARM64 with jlink"
edition: "2026-12-22-berlin"
publisher: "foojay.io - Friends Of OpenJDK"
published: "2026-12-22T00:00:00.000Z"
url: "https://foojay.io/today/jlink-jpackage-amd64-arm64-deb/"
kind: "feed"
tags:
- "Java"
sourceFeed: "https://foojay.io/index.xml"
fingerprint:
  url: "DSX44pgjKPXK3oQe"
  id: "UuhZIzu4rV2RtIxV"
  title: "v9irmcKmnSThqf07"
  numbers: "8NNcuxdShx1ZmmEW"
  terms:
  - "dABiZ2oxNPNvDw_J"
  - "OKCWOmNksJrYZ6qa"
  - "oXLO3K5HR0thXFTV"
  - "nPoUaMk_wYZS40oA"
  - "WGExTX_Ms5whkhcy"
  - "9pFilQ8jXjzbutM_"
  - "6XQHc15JApyW5XCM"
  - "lH8YdQb3YpyByBh5"
  - "RFdc9bKFEtdWRL9U"
  anchors: []
  published: 1797897600000
related:
  url: "https://www.the-main-thread.com/p/flux-3-apple-silicon-java-mflux"
  title: "FLUX 3 on Apple Silicon: Build a Java App That Generates Images"
---

A Java side project ships as a self-contained `.deb` with a systemd service, built with `jlink` and `jpackage`. Running `jdeps` over the fat jar produced the module list, and the linked runtime came to 56 MB against 301 MB for the `eclipse-temurin:25-jdk` image. One `mvn package` on an AMD64 laptop yields packages for both AMD64 and ARM64, which covers a Raspberry Pi target.
