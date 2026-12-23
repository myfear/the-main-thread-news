---
title: "Mole stores agent OTLP traces in SQLite and serves them over MCP"
edition: "2026-12-23-berlin"
publisher: "github.com"
published: "2026-12-22T13:16:44.000Z"
url: "https://github.com/percius47/mole"
kind: "hn"
tags:
- "Agents"
- "MCP"
fingerprint:
  url: "5P9N5vhgcjf7xF-w"
  id: "LAVxTEy7H6gsg3Wg"
  title: "_t6Cxgy5gY2lTq80"
  terms:
  - "4Y66q7ny-6D5rLz4"
  - "Jb-OGiOT8RCNNwKb"
  - "6B-nwIg_u0BkUhBo"
  - "HmJDorFwJvize9qm"
  - "DNhmaEi_KG2VHD0j"
  - "EBgquFX_dydTwFsv"
  - "s-rNM0M7MbUlI1ED"
  - "jHCyXLu-jnk1u8cF"
  anchors: []
  published: 1797945404000
---

Mole is an MIT-licensed local tool that collects OpenTelemetry traces from AI agents and exposes them to Cursor or Claude Code through an MCP server started with `mole mcp`. It accepts OTLP over HTTP on port 4318 and stores traces in SQLite, redacting secrets and PII before storage. The MCP tools include `list_traces`, `get_trace` and `get_errors`.
