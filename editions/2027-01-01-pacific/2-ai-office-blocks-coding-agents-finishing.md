---
title: "AI-OFFICE blocks coding agents from finishing until a gate passes"
edition: "2027-01-01-pacific"
searchTitle: "AI-OFFICE hooks gate coding agent completion on tests"
description: "Only the Claude Code setup was run end to end, and the gate defaults to npm test unless you set your own command."
publisher: "github.com"
published: "2026-12-31T18:58:33.000Z"
url: "https://github.com/SOCRAMbt/AI-OFFICE"
kind: "hn"
tags:
- "Agents"
fingerprint:
  url: "4lt8HSlwKg6EmN-U"
  id: "FPmsRKh-NpXkJ0BU"
  title: "chQ6t2zAtf9qnbSa"
  terms:
  - "XMP4KDi6cmAgPkWQ"
  - "tIERwQxl_BGTaO2v"
  - "liPB7OXPnqyMCHAw"
  - "1PC8WineBrUQ-apC"
  - "Jm0ccKTL5821V7YJ"
  - "5ZaJnxFLUWJAIyXf"
  - "VpTQii5T_8rgwxA-"
  - "oLln_GATbS75b6Kk"
  - "pMPtBKlaPaFKnSNc"
  anchors: []
  published: 1798743513000
---

AI-OFFICE adds hooks that keep a coding agent from declaring work finished until a test command exits 0. In Claude Code, the plugin's default gate runs `npm test`, times out after 9 minutes, and reports NOT VERIFIED after three failed gates. The README says only Claude Code ran end to end with real models, OpenCode closed one card, and Codex and Antigravity were tested against a simulated host.
