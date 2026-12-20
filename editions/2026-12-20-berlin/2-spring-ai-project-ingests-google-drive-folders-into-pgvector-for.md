---
title: "Spring AI project ingests Google Drive folders into pgvector for semantic search"
edition: "2026-12-20-berlin"
publisher: "github.com"
published: "2026-12-20T00:17:45.000Z"
url: "https://github.com/kingofalldevs/Google-Drive-Semantic"
kind: "hn"
tags:
- "Java"
fingerprint:
  url: "tAsycZQPBGQ5p44S"
  id: "ULvxz_bHbJxCX6gR"
  title: "SOkKuocdrUuRED-6"
  terms:
  - "u976KVD0mILylbEo"
  - "cGJSDFoOqd6sglJ4"
  - "N4QHD-Pn495fDsCO"
  - "JBkykGeCPKtbTlrF"
  - "YipJTT6ox7ov7U83"
  - "RQm-sKtAHXH6SlzZ"
  - "RPPIqzu2Ra5clHEy"
  anchors: []
  published: 1797725865000
related:
  url: "https://www.the-main-thread.com/p/quarkus-spring-boot-java-framework-cpu"
  title: "Quarkus vs Spring Boot Benchmark With Hyperfoil and JFR"
---

A Spring Boot project extends an earlier Spring RAG example with a Google Drive ingestion pipeline. It authenticates with a service account, walks folders recursively, extracts text by MIME type, using PDFBox for PDFs, splits it into overlapping chunks of 800 characters by default, and writes them through Spring AI to pgvector. Chunk ids derive from file id and index, so re-ingesting overwrites. Chunks of files deleted from Drive are not removed yet.
