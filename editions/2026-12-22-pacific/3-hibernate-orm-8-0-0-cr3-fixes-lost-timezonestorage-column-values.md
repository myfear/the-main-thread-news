---
title: "Hibernate ORM 8.0.0.CR3 fixes lost TimeZoneStorage COLUMN values"
edition: "2026-12-22-pacific"
publisher: "Engineering With Java"
published: "2026-12-20T14:01:59.000Z"
url: "https://javabulletin.substack.com/p/digest-116-hibernate-80-is-almost"
kind: "substack"
tags:
- "Java"
sourceFeed: "https://javabulletin.substack.com/feed"
fingerprint:
  url: "bZeU063jBfkT9N1J"
  id: "MmQBKKQmmkAyOkAO"
  title: "XrL9f0uyqV0Q05Cy"
  numbers: "smbGTNsYa_3E4VZV"
  terms:
  - "C_R0iWNjUF5epeXW"
  - "5bhhptipZt_KfnNB"
  - "7DShASxMf3rf_Q4n"
  - "lgLuyMoaA7sIYDNn"
  - "JENjC0YgFlyLFz5y"
  - "n4bQgYhMfWWaL-qg"
  anchors: []
  published: 1797775319000
---

Hibernate ORM 8.0.0.CR3 fixes a bug that silently lost OffsetDateTime, ZonedDateTime and OffsetTime values mapped with `@TimeZoneStorage(COLUMN)`. It is the third release candidate for 8.0, which brings Jakarta Persistence 4.0, and shipped on Dec 11. If your entities use that mapping, the source digest suggests a round-trip test that persists, clears the session, reloads and asserts the offset before upgrading. Final has not shipped yet.
