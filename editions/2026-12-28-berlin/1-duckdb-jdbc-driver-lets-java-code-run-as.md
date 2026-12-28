---
title: "DuckDB JDBC driver lets Java code run as SQL functions"
edition: "2026-12-28-berlin"
description: "Java scalar and table functions register at runtime per connection, so they are absent from the DuckDB CLI and Python clients."
publisher: "foojay.io - Friends Of OpenJDK"
published: "2026-12-28T00:00:00.000Z"
url: "https://foojay.io/today/complete-guide-to-extending-duckdb-in-java/"
kind: "feed"
tags:
- "Java"
sourceFeed: "https://foojay.io/index.xml"
fingerprint:
  url: "lTeOgWmBkmu0M3Eo"
  id: "zBWyDVmrHfEWkf0W"
  title: "q0WDjIijziboZ34B"
  terms:
  - "7rv2RX5Gp_Y6zfm5"
  - "MYtuURDoX4iqqP2X"
  - "8-vDUMiMBeHZ0EWD"
  - "OKCWOmNksJrYZ6qa"
  anchors: []
  published: 1798416000000
---

Recent DuckDB JDBC driver versions let you write scalar and table functions in Java, so SQL can call classpath code in the middle of a query. The guide uses `org.duckdb:duckdb_jdbc` 2.0.0.0. These functions live only in the running instance, so each start must register them again, and other clients such as the CLI or Python will not see them.
