---
title: "OxMCP v0.5.0 adds progressive start for mounted MCP tools on macOS"
edition: "2026-12-28-berlin"
description: "The project's own benchmark reports 1,043 discovery tokens versus 32,502 for 300 tools, and each call rechecks the tool definition."
publisher: "github.com"
published: "2026-12-27T20:38:07.000Z"
url: "https://github.com/anatolykoptev/oxmcp"
kind: "hn"
tags:
- "MCP"
fingerprint:
  url: "L68BBD1yuRjiEoI7"
  id: "gNrZm17LlVpKy3-o"
  title: "HAPaEHJY1vhWmgks"
  terms:
  - "ZmqxLjHqSh_XPBrh"
  - "EBgquFX_dydTwFsv"
  - "jj3Br7w-xVa7ixN0"
  - "A0oAYkiCVvFMixTQ"
  anchors: []
  published: 1798403887000
---

OxMCP v0.5.0 adds `--progressive-start` on macOS, letting a mounted MCP tool run once it is ready while the rest of the catalog loads. In the project's own December 24 benchmark with 300 tools across 100 simulated servers, discovery took 1,043 tokens against 32,502 when all servers start. Each call also rechecks the tool definition before it is sent.
