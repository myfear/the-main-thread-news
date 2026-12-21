---
title: "Removing Allocation from a Version Comparison Sped Up merge 2.7x"
edition: "2026-12-21-berlin"
publisher: "foojay.io - Friends Of OpenJDK"
published: "2026-12-21T00:00:00.000Z"
url: "https://foojay.io/today/garbage-costs-when-you-create-it/"
kind: "feed"
tags:
- "Java"
sourceFeed: "https://foojay.io/index.xml"
fingerprint:
  url: "XjJnTVkENCLA5_II"
  id: "9-S0T_ItGTwXD-fE"
  title: "ttkekVLDLybKE00B"
  terms:
  - "eVtpBOVPgkEd9LDi"
  - "vN5pKOU4xjwsuLJg"
  - "FeqnUkCu1iW-PhQi"
  - "uwNHpGjZfpipwA43"
  - "-ohHsMMxgyc_WUVQ"
  anchors: []
  published: 1797811200000
---

The author's TickSnick profiler traced about 78% of the allocation in a Maven Central classpath resolver to one version comparison. Rewriting it to track start and end offsets instead of creating substrings cut allocation by 78% and `merge` time per call from 240 to 88.8 ns, while a control without objects put their cost near 120 ns per compare. GC pauses fell only 1.6x.
