---
title: "Java review exercise flags a repeated findActiveOrders() call"
edition: "2026-12-26-pacific"
publisher: "Engineering With Java"
published: "2026-12-24T17:19:23.000Z"
url: "https://javabulletin.substack.com/p/java-code-review-would-you-approve"
kind: "substack"
tags:
- "Java"
sourceFeed: "https://javabulletin.substack.com/feed"
fingerprint:
  url: "mEjWjGkIeS8lk7lH"
  id: "v57TjzUpyaZ_MpKQ"
  title: "gSzAiAjUwJP6QQR6"
  terms:
  - "OKCWOmNksJrYZ6qa"
  - "VpTQii5T_8rgwxA-"
  - "yXrOTI_vLO6PoPPJ"
  - "xjI6IRcBPtaETWQR"
  - "uwNHpGjZfpipwA43"
  - "dOIWgOrHOFykCMsB"
  anchors: []
  published: 1798132763000
related:
  url: "https://www.the-main-thread.com/p/family-password-totp-java-quarkus"
  title: "Get the Same TOTP Code on Two Phones With Java"
---

A Java review exercise from Engineering With Java flags `findActiveOrders()` being invoked twice in one operation. If that method hits a database, the application runs the same query two times. The suggested fix is to call it once, keep the returned value in a local variable and reuse it, which also guarantees the condition and the log statement work from the same result.
