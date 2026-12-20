---
title: "Routing MCP details 11 red-team rounds on its Workers OAuth 2.1 server"
edition: "2026-12-20-pacific"
publisher: "enaxia.com"
published: "2026-12-20T08:00:33.000Z"
url: "https://enaxia.com/blog/oauth-2-1-routing-mcp-hardening/"
kind: "hn"
tags:
- "MCP"
fingerprint:
  url: "3yPl3jKzTtKV-Ar2"
  id: "9fPcECwXVdJWxhhr"
  title: "WHEPWjlMZpdyKMXs"
  numbers: "Wygrlif7Y91m8sDk"
  terms:
  - "HeLeMfQVZZLzzt1f"
  - "bjBsUVF3yloZaP6W"
  - "EBgquFX_dydTwFsv"
  - "s-rNM0M7MbUlI1ED"
  - "7VdKpx64fWzv_1g3"
  - "3rU4tQy2MYsAjOZZ"
  - "sfUaUR8doM00i4-F"
  - "yosi0NuDoi2xY7Vg"
  - "IGzV7gBWCzO_7ymd"
  anchors: []
  published: 1797753633000
---

Routing MCP's team put its OAuth 2.1 authorization server through 11 white-box red-team rounds in local Miniflare on Workers. The 10 active rounds fixed 27 findings, each backed by a failing test first. Since Workers KV is eventually consistent, one-time codes and refresh tokens are claimed in a per-account Durable Object after client and PKCE S256 checks pass. The review was internal and limited to cases the red team found.
