---
title: "LangChain4j 1.19.9 caps MCP list pages and parser output"
edition: "2026-12-28-pacific"
description: "Breaking changes hit MCP list calls and YAML or Apache POI parsing, with builder options to raise the limits for trusted input."
publisher: "LangChain4j"
published: "2026-12-28T11:39:48.000Z"
url: "https://github.com/langchain4j/langchain4j/releases/tag/1.19.9"
kind: "feed"
tags:
- "LangChain4j"
- "MCP"
sourceFeed: "https://github.com/langchain4j/langchain4j/releases.atom"
fingerprint:
  url: "PB9KvYT5klwbBP27"
  id: "LRes2fv-pvNKOCqb"
  title: "uGxpWKP9EBDdchNW"
  numbers: "rXXQYMS3xmZnkCMT"
  terms:
  - "-tcYU5J7fuGswTJD"
  - "pNRR7CNGNyb3LEPW"
  - "ZnVkvhaheaUZRvs8"
  anchors: []
  published: 1798457988000
---

LangChain4j 1.19.9 makes `DefaultMcpClient` fail runaway MCP list operations on repeated cursors, over 1,000 pages or over 50,000,000 characters. Timeouts now cover the whole list operation, and trusted servers that need more can raise `maxListPages` and `maxListSize`. The release also caps `YamlDocumentParser` and `ApachePoiDocumentParser` output at 10,000,000 characters, and MariaDB and Hibernate filters now read metadata keys as exact names.
