---
title: "Java exception wrapping by message alone loses the cause chain"
edition: "2026-12-31-pacific"
searchTitle: "Java exception wrapping loses the cause chain"
description: "Passing the original exception as the cause keeps its type and stack trace, according to the newsletter's interview walkthrough."
publisher: "Engineering With Java"
published: "2026-12-29T14:04:41.000Z"
url: "https://javabulletin.substack.com/p/java-interview-question-why-is-this"
kind: "substack"
tags:
- "Java"
sourceFeed: "https://javabulletin.substack.com/feed"
fingerprint:
  url: "ShbUtqWhPQwc3WX3"
  id: "JUVVr1gXZs2tlNQq"
  title: "MjLmObqTTyimkEnT"
  terms:
  - "OKCWOmNksJrYZ6qa"
  - "AlQJQjRv378hqU-L"
  - "H1CH25Gc7VwSPH9Q"
  - "K-I8WF8V5f0yedBm"
  - "buCObrO8b0W8mfzT"
  - "6v6JXrgRnm5dBkY1"
  - "FqQdnOEU25Z7TkT1"
  anchors: []
  published: 1798553081000
---

Wrapping an exception with `new RuntimeException(e.getMessage())` drops the original type, stack trace and cause chain, so production logs point at the catch block instead of the real failure. Passing the exception itself as the cause keeps all three and leaves `getCause()` usable. The newsletter also advises catching the specific exception, such as Jackson's parsing failure, rather than `Exception`, except at deliberate application boundaries.
