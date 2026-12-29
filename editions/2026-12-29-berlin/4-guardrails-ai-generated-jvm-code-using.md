---
title: "Guardrails for AI-generated JVM code using static checks"
edition: "2026-12-29-berlin"
description: "Pre-commit Checkstyle hooks catch import issues, Apache NullAway checks JSpecify annotations during compilation, and XML reports aid assistants."
publisher: "blog.frankel.ch"
published: "2026-12-28T17:22:30.000Z"
url: "https://blog.frankel.ch/ai-guardrails-jvm-projects/"
kind: "hn"
tags:
- "Java"
fingerprint:
  url: "kNNekq3y4TfI33pG"
  id: "bNB61r-p1fo1C2jg"
  title: "AUwpLI8xohEJKXwD"
  terms:
  - "XciX-BMh0rr8LccP"
  - "cp1440p8gpFh0jWo"
  - "JXfA9Vey5LWR6Vhz"
  anchors: []
  published: 1798478550000
---

A write-up on JVM projects outlines automated guardrails for AI-generated code using Checkstyle, `ktlint`, JSpecify, NullAway, and JaCoCo. To catch import ordering issues and fully qualified names, the author runs Checkstyle via a Git pre-commit hook and prefers formatters over linters. Package-level `@NullMarked` plus `@Nullable` lets Apache NullAway reject nullability bugs during compilation via Error Prone, and the author favors XML reports for assistants.
