---
title: "BTrace 3.0 adds operator rate limits and a ClassFile API backend on JDK 24+"
edition: "2026-12-17-pacific"
publisher: "foojay.io - Friends Of OpenJDK"
published: "2026-12-17T00:00:00.000Z"
url: "https://foojay.io/today/btrace-3-rebuilt-with-coding-agents/"
kind: "feed"
tags:
- "Java"
- "Agents"
fingerprint:
  url: "30lAet8gkmzQ1eAh"
  id: "KviP_TPNuCmvbcyO"
  title: "WQDNUZpRlTA7fXZb"
  numbers: "RTdEtOUNOvcQRSxk"
  terms:
  - "VUSJXMpeIpJq9JJc"
  - "TLTqJVg8JWRyR66W"
  - "y6BrVzb69n5UsHtW"
  - "cp1440p8gpFh0jWo"
  - "HmJDorFwJvize9qm"
  - "mugyhE1w3VoGuMcP"
  - "liPB7OXPnqyMCHAw"
  - "jHCyXLu-jnk1u8cF"
  - "NPUpCtwTjrv7w-wr"
  - "yajcM2lk23_Wx2Tx"
  anchors: []
  published: 1797465600000
---

BTrace 3.0 arrived on December 17, 2026 with one-line probes, so a pattern like `com.myapp.**::*` can report slow methods in a running JVM without a script file. Operators can cap handler firing with `-Dio.btrace.probeMaxRate` and probe lifetime with `-Dio.btrace.probeTtl`, and later clients cannot raise either. On JDK 24+ a ClassFile API backend takes class files newer than Java 27, while ASM stays validated through Java 27.
