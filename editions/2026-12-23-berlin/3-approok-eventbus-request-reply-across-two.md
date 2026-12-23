---
title: "AppRook EventBus request-reply across two nodes, tested on v0.1.0"
edition: "2026-12-23-berlin"
publisher: "foojay.io - Friends Of OpenJDK"
published: "2026-12-23T00:00:00.000Z"
url: "https://foojay.io/today/java-eventbus-request-reply-with-approok/"
kind: "feed"
tags:
- "Java"
sourceFeed: "https://foojay.io/index.xml"
fingerprint:
  url: "yWsch1R6KWjFlzxj"
  id: "AvN4cPfxQYffBMKz"
  title: "Si1jPOV7J1skvPme"
  terms:
  - "OKCWOmNksJrYZ6qa"
  - "rnobyICjVeE26Dpo"
  - "H1i5FFsk0QjXrDiI"
  - "V4Kxhofmz4pIL8Mt"
  - "iO2CCBHCGoLkB34S"
  anchors: []
  published: 1797984000000
---

When you test an AppRook EventBus request across two nodes, register the topic only on the consumer node, because the default request overload favors a matching local consumer and would skip the network path. The WiLabs walkthrough uses AppRook v0.1.0 with JDK 25 and Maven, run on Windows with Temurin 25.0.2. It also advises treating a consumer's rejection and a timed-out remote request as separate outcomes when mapping to HTTP responses.
