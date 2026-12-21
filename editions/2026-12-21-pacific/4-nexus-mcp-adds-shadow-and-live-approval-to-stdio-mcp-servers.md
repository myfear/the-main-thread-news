---
title: "Nexus MCP adds shadow and live approval to stdio MCP servers"
edition: "2026-12-21-pacific"
publisher: "github.com"
published: "2026-12-21T15:13:03.000Z"
url: "https://github.com/Hardalion/nexus-mcp"
kind: "hn"
tags:
- "MCP"
fingerprint:
  url: "rmx2vAuQrNR9gy-M"
  id: "Hy2VkS1NOWD7HU3U"
  title: "o92_86YXjKkX1R1l"
  terms:
  - "kO_ibyLy-t27_SNY"
  - "9c_LVwt-2sLtFuGg"
  - "EBgquFX_dydTwFsv"
  - "C7CdgGAO7D6513k6"
  - "JHYQ9N7dSrckfQfb"
  - "5kKxKQGm7lFFb2VM"
  - "BwjaE9v5FHgyrWns"
  - "jj3Br7w-xVa7ixN0"
  anchors: []
  published: 1797865983000
related:
  url: "https://www.the-main-thread.com/p/quarkus-mcp-code-mode-quickjs"
  title: "Quarkus MCP code mode: Putting tool composition under application control"
---

A Node wrapper, `@hardalion/nexus-mcp`, sits in front of an existing stdio MCP server and checks each `tools/call` against a local policy file. Shadow mode, the default, records a `WOULD_HOLD` and still forwards the call, while live mode pauses it until a person approves. Live holds expire after 55 seconds by default, and a policy reject returns a JSON-RPC error `-32003`.
