---
title: "Google's SpannerCG serves a Spanner-backed code graph to coding agents over MCP"
edition: "2026-12-20-berlin"
publisher: "cloud.google.com"
published: "2026-12-19T16:58:16.000Z"
url: "https://cloud.google.com/blog/products/databases/cut-ai-coding-agent-token-costs-with-code-graphs-on-spanner"
kind: "hn"
tags:
- "Agents"
fingerprint:
  url: "VMATChFxOu43UNx7"
  id: "SgAtAxnMqO5m3j93"
  title: "nZ0TdJkVizFLxCx9"
  terms:
  - "u976KVD0mILylbEo"
  - "IBlVQdxd6lYDdzFJ"
  - "I0j5mHRCElddhZWW"
  - "Qc9nlLpCALg5xTUx"
  - "fJu-Xsmz-3dOj6D1"
  - "kFgbCi7m1D8sH4l6"
  - "liPB7OXPnqyMCHAw"
  - "1PC8WineBrUQ-apC"
  - "PEaenWxYddN6Q_NT"
  - "Ck5MKUMuywG5X4fY"
  anchors: []
  published: 1797699496000
---

Google released SpannerCG, an open-source indexer that stores repository symbols, call paths and cross-repo dependencies as a graph in Spanner and serves it to agents over MCP. Tools like Claude Code and OpenAI Codex can query it for caller chains and impact paths instead of scanning files. Google reports up to 50% fewer tokens and 65% fewer tool calls in its own A/B tests, varying by language and harness.
