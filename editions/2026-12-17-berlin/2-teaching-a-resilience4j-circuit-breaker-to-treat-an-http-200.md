---
title: "Teaching a Resilience4j circuit breaker to treat an HTTP 200 maintenance body as a failure"
edition: "2026-12-17-berlin"
publisher: "foojay.io - Friends Of OpenJDK"
published: "2026-12-17T00:00:00.000Z"
url: "https://foojay.io/today/when-http-200-lies/"
kind: "feed"
tags:
- "Java"
fingerprint:
  url: "r5V3Qj5ogt0q70aQ"
  id: "ZhygE1vE4NTOMeVY"
  title: "TbkyPHA1Rd1blPmr"
  numbers: "q6gCrnx7cv99lR9_"
  terms:
  - "FeqnUkCu1iW-PhQi"
  - "4GA8SZquR-uJNDrQ"
  - "J7rcmD3xeAtgwrP6"
  - "9Dn3-A5MRg2lkIPU"
  - "N4QHD-Pn495fDsCO"
  - "Rmaj9mvGAK2fEfqH"
  - "ShrLP9_R_Pjz7hl6"
  - "OKCWOmNksJrYZ6qa"
  - "245AhlEkRrv-_OTc"
  anchors: []
  published: 1797465600000
---

A foojay article shows that a Resilience4j circuit breaker around a Spring WebClient call records a 200 response as a success even when the body says the provider is in maintenance. The author's MIT-licensed `jev-resilience` 0.2.0 starter screens emitted values and throws `SemanticFailureException` through an annotation, so the breaker can open. The demo needs JDK 17 or 21 and a call through the Spring proxy.
