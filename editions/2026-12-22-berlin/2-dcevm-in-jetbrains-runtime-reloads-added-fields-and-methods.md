---
title: "DCEVM in JetBrains Runtime reloads added fields and methods"
edition: "2026-12-22-berlin"
publisher: "IntelliJ IDEA Blog"
published: "2026-12-21T15:29:30.000Z"
url: "https://blog.jetbrains.com/idea/2026/12/dcevm-change-the-class-keep-the-process/"
kind: "feed"
tags:
- "Java"
- "Agents"
sourceFeed: "https://blog.jetbrains.com/idea/feed/"
fingerprint:
  url: "B6AkqZIU4lBYBCMW"
  id: "qxNSOqOs-UmF6xEl"
  title: "W-s-GxvaqYLlgldw"
  terms:
  - "XJspiubxxr7jZdy6"
  - "EuoS6s59ZV9HHOVe"
  - "CIkRPgTTID8MQBwX"
  - "bKfqL-78iOy17WNW"
  - "Ge1Av2LDmbhJLv2l"
  anchors: []
  published: 1797866970000
---

JetBrains Runtime can reload structural class edits, such as a new field, into a running JVM through DCEVM. A JBR build with DCEVM support must be the project JDK, and `-XX:+AllowEnhancedClassRedefinition` goes in the VM options for a debug run. Then Compile and Reload Modified Files sends the class. Existing objects get a default value for the new field. Support varies by garbage collector and JDK version.
