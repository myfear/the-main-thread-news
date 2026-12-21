---
title: "JPersist 1.10.0 Adds GraalVM Metadata and JPQL Linting to Gradle"
edition: "2026-12-21-berlin"
publisher: "foojay.io - Friends Of OpenJDK"
published: "2026-12-21T00:00:00.000Z"
url: "https://foojay.io/today/graalvm-metadata-jpql-linting-jpa-gradle/"
kind: "feed"
tags:
- "Java"
sourceFeed: "https://foojay.io/index.xml"
fingerprint:
  url: "SSPo5Io-uL1VB37A"
  id: "y8T34YFaswB3x0N3"
  title: "TBZp6LbnRlW1kPPp"
  terms:
  - "-RlOc_npRZ40UOoQ"
  - "t5YG-zr-pb0WCe1A"
  - "MJ2QKs28h9OOTZt_"
  - "8wQJxRp47WkG325T"
  - "RUR7evvV5UT30PHf"
  - "66jc1ga9ABS4meNi"
  - "M2B0gF_IU5h6vm9_"
  - "ryohqKMsKn7VbbTJ"
  - "7C5aWFoMLpmQ9aw-"
  - "M5fxXn0oV0kFDHyW"
  - "Dmh6qiiwNVLBHco0"
  anchors: []
  published: 1797811200000
---

JPersist 1.10.0, a Gradle plugin set for JPA projects, can now generate GraalVM native image metadata during the build. Its `generateJPAGraalVMMetadata` task scans entities, embeddables, mapped superclasses and converters and writes `reflect-config.json` and `resource-config.json`. Two further tasks, `lintEntityModel` and `lintNamedQueries`, check entity mappings and parse `@NamedQuery` statements without a database, failing the build on syntax errors or invalid attribute paths.
