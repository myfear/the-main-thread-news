---
title: "mcp-gate CLI checks MCP servers for stdout pollution and schema errors"
edition: "2026-12-23-pacific"
publisher: "github.com"
published: "2026-12-23T08:40:42.000Z"
url: "https://github.com/onlineopti/mcp-gate"
kind: "hn"
tags:
- "MCP"
fingerprint:
  url: "GFjgkt8ardunwqUJ"
  id: "XrSaovahjPkwadXz"
  title: "uL5SEcvKX3zuOoCi"
  terms:
  - "EBgquFX_dydTwFsv"
  - "yXThe45zIc6MEpg9"
  - "-RlOc_npRZ40UOoQ"
  - "jOPnHvhjXSvyeRO7"
  - "mbuIQBdChI4DL9b1"
  - "_XDqHemP3LIpe0rL"
  - "BwjaE9v5FHgyrWns"
  - "Ucxt_k08Zfb0YREh"
  - "r_poQTFNJIGAM7dv"
  - "WdWJHhJy08E8Bz0m"
  anchors: []
  published: 1798015242000
---

`mcp-gate` is a Node.js 20 or newer command line check that audits an MCP server before it reaches a host. It flags non-JSON-RPC output on stdout for stdio servers, tool JSON Schema problems, token budgets, and suspicious tool descriptions, and it can emit SARIF v2.1.0 for CI. The README lists 25 built-in rules, and its defaults warn at 8000 total tool tokens. Exit code 1 means a gate violation.
