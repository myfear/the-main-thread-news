---
title: "Packing MCP tool results into a 40,000-character budget"
edition: "2026-12-25-pacific"
publisher: "serhiisoldatov.dev"
published: "2026-12-25T10:29:57.000Z"
url: "https://serhiisoldatov.dev/blog/mcp-tool-response-too-large/"
kind: "hn"
tags:
- "Agents"
- "MCP"
fingerprint:
  url: "Sg2F9di39w8KIaTh"
  id: "YXuMigTuuxQa6qWX"
  title: "0CzuYIgTlkloueXa"
  terms:
  - "-GsfYqhVQjK5QPT9"
  - "EBgquFX_dydTwFsv"
  - "fJu-Xsmz-3dOj6D1"
  - "FeqnUkCu1iW-PhQi"
  - "DbUvQHbAglGEEq_T"
  - "lMBfHEWh0akT4EF0"
  - "KiH-bVkqGbfeiYtQ"
  anchors: []
  published: 1798194597000
related:
  url: "https://www.the-main-thread.com/p/quarkus-mcp-code-mode-quickjs"
  title: "Quarkus MCP code mode: Putting tool composition under application control"
---

An MCP tool result above the client limit gets saved to a file, shortened or rejected, so the server has to decide what to omit. The author of a workflow-reading tool cites a Claude Code default of 25,000 tokens and a median of 25,000 entered characters per run. Their design fills a 40,000-character budget with blocked steps first, then recent completed ones, and lists omitted steps by id.
