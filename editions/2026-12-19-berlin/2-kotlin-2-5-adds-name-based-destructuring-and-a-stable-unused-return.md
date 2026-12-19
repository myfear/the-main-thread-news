---
title: "Kotlin 2.5 adds name-based destructuring and a stable unused return value checker"
edition: "2026-12-19-berlin"
publisher: "foojay.io - Friends Of OpenJDK"
published: "2026-12-19T00:00:00.000Z"
url: "https://foojay.io/today/kotlin-2-5-jvm/"
kind: "feed"
tags:
- "Java"
fingerprint:
  url: "63jun1VOvpgtJapo"
  id: "nsmjh2t15BK0OeCJ"
  title: "mYM0lweUw7c5LM31"
  numbers: "uHNrmZkJBJZx0OoH"
  terms:
  - "GaZ8KlNpVmjkkW6e"
  - "nGcl3CaaSM5LW8eL"
  - "OKCWOmNksJrYZ6qa"
  - "2P4YP1uOcySWiRuY"
  - "d7wGxV0p7jz6KVtF"
  - "mvIRMpsvyC5e_pBg"
  - "dco8ouziQ1VfDs2D"
  - "ssZt_UXdB_WNIka2"
  - "UOFr3ZSAtcoYR8fy"
  anchors: []
  published: 1797638400000
related:
  url: "https://www.the-main-thread.com/p/java-gpu-programming-tornadovm-metal"
  title: "Why Did Our Java Renderer Finish the Spring Frames Twice as Fast?"
---

Kotlin 2.5 stabilizes name-based destructuring, where `val` inside the parentheses binds components by property name instead of constructor position. According to the author, the default compiler mode is only-syntax, so the existing positional form still compiles and an argument mix-up survives the upgrade. The unused return value checker is also stable and on by default in check mode, and it honors Java annotations such as Error Prone's `CheckReturnValue`.
