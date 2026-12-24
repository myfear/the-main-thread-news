---
title: "Idris JVM 0.8.8 generates Java bindings and ships a Maven plugin"
edition: "2026-12-24-berlin"
publisher: "mmhelloworld.github.io"
published: "2026-12-23T23:31:33.000Z"
url: "https://mmhelloworld.github.io/post/idris-jvm-0-8-8-release/"
kind: "hn"
tags:
- "Java"
fingerprint:
  url: "OpiL9l66bFFpjMYg"
  id: "1Bg625JO8LX7vFTE"
  title: "psNtsRpp2hOEq_rN"
  numbers: "iTBikIEIlI-MuPhD"
  terms:
  - "Cm5tlYIaMsaMmMZe"
  - "cp1440p8gpFh0jWo"
  - "P0ssnyumcilHyAr0"
  - "IlnpYVgsmuFyNdtl"
  - "pO8wS6QqIAuv14sE"
  - "EV3DYG-_hpH7afKu"
  - "I-ZX4OmdVFOZmuik"
  anchors: []
  published: 1798068693000
---

Idris JVM 0.8.8 generates Java bindings at build time, so calling a Java library no longer needs hand-written `%foreign` declarations. The release requires Java 21 or later and matches Idris 2 0.8.0 libraries. The maintainer reports that self-builds on GitHub runners take about 0.93 of Chez's time on Java 21, and `idris-maven-plugin` 0.1.0 is now on Maven Central. Typechecking can also run in parallel.
