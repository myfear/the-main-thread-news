---
title: "LangChain4j 1.25.1 caps MCP lists and turns off HTTP redirects"
edition: "2026-12-29-berlin"
searchTitle: "LangChain4j 1.25.1 caps MCP lists and redirects"
description: "DefaultMcpClient rejects over 1,000 pages or 50,000,000 characters under one timeout, while StreamableHttpMcpTransport blocks redirects."
publisher: "LangChain4j"
published: "2026-12-28T15:34:08.000Z"
url: "https://github.com/langchain4j/langchain4j/releases/tag/1.25.1"
kind: "feed"
tags:
- "Quarkus"
- "LangChain4j"
- "Agents"
- "MCP"
sourceFeed: "https://github.com/langchain4j/langchain4j/releases.atom"
fingerprint:
  url: "z6XjQ2M0UTy8wuCk"
  id: "9QD5sG4AtgKo7w85"
  title: "Fj78Zk3Ryk29bUul"
  numbers: "bABiz1HvqK3HnMZY"
  terms:
  - "-tcYU5J7fuGswTJD"
  - "pNRR7CNGNyb3LEPW"
  - "WULBQqJNPLLXtUBh"
  anchors: []
  published: 1798472048000
---

LangChain4j 1.25.1 adds breaking limits across MCP clients and parsers alongside `TokenStream.cancel()`. `DefaultMcpClient` rejects duplicate cursors, over 1,000 pages, or 50,000,000 characters with `IllegalResponseException` under one timeout. `StreamableHttpMcpTransport` blocks redirects on OkHttp and Apache, and `DefaultMcpRegistryClient` defaults to the JDK HTTP client with redirects off. `YamlDocumentParser` and `ApachePoiDocumentParser` cap text at 10,000,000 characters, while MariaDB and Hibernate embedding stores treat metadata filter keys as exact names.
