---
title: "Traceway benchmark puts a Java 25 port within 2% of Rust on DuckDB"
edition: "2026-12-29-pacific"
searchTitle: "Traceway Java 25 port nearly matches Rust on DuckDB"
description: "The maintainer's benchmark showed Rust ahead by 6.1% with PostgreSQL and ClickHouse and by 21.2% with SQLite."
publisher: "tracewayapp.com"
published: "2026-12-29T07:26:01.000Z"
url: "https://tracewayapp.com/blog/rewrite-everything-in-java"
kind: "hn"
tags:
- "Java"
fingerprint:
  url: "y-KBrICpU4TZ850-"
  id: "RmXPvv3yuH-KfKlY"
  title: "ZhpwVSPweitMYCPp"
  terms:
  - "rJLBzni8l6fOznh8"
  - "oKRO2M_DK35hvv65"
  - "OKCWOmNksJrYZ6qa"
  anchors: []
  published: 1798529161000
---

An LLM-written Java 25 port of the Traceway backend scored 1.16× Go on DuckDB against 1.18× for Rust, in the maintainer's own Hetzner benchmark with one vCPU and 2 GiB of RAM. With PostgreSQL and ClickHouse Rust led Java by 6.1%, and with SQLite by 21.2%. The author says repeat runs of the same code swung by more than the 1.8% DuckDB gap, and Java needed warm-up first.
