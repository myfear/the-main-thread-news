---
title: "Checkstyle, JSpecify and NullAway as guardrails for AI-written JVM code"
edition: "2026-12-19-berlin"
publisher: "foojay.io - Friends Of OpenJDK"
published: "2026-12-19T00:00:00.000Z"
url: "https://foojay.io/today/ai-guardrails-jvm-projects/"
kind: "feed"
tags:
- "Java"
fingerprint:
  url: "LyFn-4-T0k9zJCDY"
  id: "x6JnMkYi3c1h_UyA"
  title: "AUwpLI8xohEJKXwD"
  terms:
  - "XciX-BMh0rr8LccP"
  - "cp1440p8gpFh0jWo"
  - "JXfA9Vey5LWR6Vhz"
  anchors: []
  published: 1797638400000
---

A Foojay post lists the guardrails its author uses to keep AI-generated code in line on JVM projects. Checkstyle rules mirror the team's IntelliJ IDEA formatting and run from a Git pre-commit hook that a Gradle task installs. JSpecify annotations, with `@NullMarked` at package level, feed NullAway so mismatches fail compilation. The author would pick a formatter over a linter next time.
