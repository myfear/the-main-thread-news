---
title: "Omnara runs MCP code mode through a CLI in the agent sandbox"
edition: "2026-12-24-berlin"
publisher: "omnara.com"
published: "2026-12-23T21:05:37.000Z"
url: "https://www.omnara.com/blog/building-a-better-code-mode"
kind: "hn"
tags:
- "Agents"
fingerprint:
  url: "_Moumq0JuDfy-uTh"
  id: "rHNeP3p5G9OXzjIE"
  title: "KwsiK3Ty4VGxcSGh"
  numbers: "ZwZxzZdAQVYiblB5"
  terms:
  - "K-I8WF8V5f0yedBm"
  - "7wwzcIyf2zHkdV8B"
  - "t61WdHfIN1aquaVC"
  - "VpTQii5T_8rgwxA-"
  - "5kKxKQGm7lFFb2VM"
  - "N4v85c2iWZps2jmf"
  - "1PC8WineBrUQ-apC"
  - "vN5pKOU4xjwsuLJg"
  anchors: []
  published: 1798059937000
related:
  url: "https://www.the-main-thread.com/p/quarkus-mcp-code-mode-quickjs"
  title: "Quarkus MCP code mode: Putting tool composition under application control"
---

Omnara now lets agents call MCP tools from scripts in their existing sandbox with `omnarad call`, instead of a separate JavaScript runtime. Credentials stay in the control plane, and a tool set to always_ask pauses the script until a human approves. Omnara reports 16% lower cost on scheduled tasks and 27% on ad hoc tasks for its internal prodbot, which has access to more than 82 internal tools. This is one team's internal measurement.
