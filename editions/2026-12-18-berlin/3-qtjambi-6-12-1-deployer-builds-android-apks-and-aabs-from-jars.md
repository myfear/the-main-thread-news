---
title: "QtJambi 6.12.1 Deployer Builds Android APKs and AABs from Jars"
edition: "2026-12-18-berlin"
publisher: "foojay.io - Friends Of OpenJDK"
published: "2026-12-18T00:00:00.000Z"
url: "https://foojay.io/today/qtjambi-android-apps-without-gradle/"
kind: "feed"
tags:
- "Java"
fingerprint:
  url: "ZpNC1J2lq2hy2m2U"
  id: "-mHVL5fae3DI4MG8"
  title: "NCCxTuqHsoyf-gK4"
  terms:
  - "UWfpZ34fvFAOyxdR"
  - "9g7VapyCdYlAIv5a"
  - "1W9jWdJA9p5BZEJb"
  - "oRbJ7UbWIHc0pDMX"
  - "1nEUltdGrDaIx95O"
  - "OKCWOmNksJrYZ6qa"
  - "EhayqIl1-dPAul4E"
  - "Dmh6qiiwNVLBHco0"
  anchors: []
  published: 1797552000000
---

QtJambi 6.12.1 adds a deployer that turns plain jars into a signed Android APK or an AAB for Google Play, with no Gradle, Android Studio or NDK. The Android SDK is still required. The deployer generates the manifest, compiles resources with `aapt2`, converts bytecode with `d8` and signs with `apksigner`. Dynamically loaded Qt modules need `--qt-modules` because it packs only what it can trace.
