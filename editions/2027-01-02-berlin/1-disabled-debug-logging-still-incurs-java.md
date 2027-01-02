---
title: "Disabled Debug Logging Still Incurs Java Argument Serialization Costs"
edition: "2027-01-02-berlin"
searchTitle: "Avoid Costly Argument Evaluation in Disabled Java Logs"
description: "Serializing objects inside logger arguments consumes CPU cycles even when debug levels are disabled unless guarded or lazily evaluated."
publisher: "Engineering With Java"
published: "2026-12-31T14:02:10.000Z"
url: "https://javabulletin.substack.com/p/java-code-review-why-is-this-endpoint"
kind: "substack"
tags:
- "Java"
sourceFeed: "https://javabulletin.substack.com/feed"
fingerprint:
  url: "_o_PxnkBmIgD5SW6"
  id: "AXfyBiuvfaKvZVbZ"
  title: "ezDpZmqgn_xJco79"
  terms:
  - "OKCWOmNksJrYZ6qa"
  - "VpTQii5T_8rgwxA-"
  - "yXrOTI_vLO6PoPPJ"
  - "K-I8WF8V5f0yedBm"
  - "tr97yNlvPqnRMsg7"
  - "Xgz3vR36ODF4iwz2"
  - "C46emV2Nd_Hkdw8P"
  - "ChSYRKfJ9M_5SL85"
  - "mHk5exiLHdAqI3cn"
  - "tNxm3egGJhvdqGB9"
  anchors: []
  published: 1798725730000
related:
  url: "https://www.the-main-thread.com/p/family-password-totp-java-quarkus"
  title: "Get the Same TOTP Code on Two Phones With Java"
---

Disabled debug log statements can degrade Java performance when method arguments contain expensive calculations. Because the runtime resolves parameters prior to calling a logging framework, serialization utilities like `toJson()` run regardless of logger thresholds. Standard parameterized logging defers string formatting rather than expression evaluation. Developers must wrap heavy operations in logging level checks or supply lazy lambdas under SLF4J 2.x to eliminate wasted CPU cycles in production.
