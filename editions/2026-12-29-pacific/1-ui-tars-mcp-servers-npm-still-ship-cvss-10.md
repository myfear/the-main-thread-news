---
title: "UI-TARS MCP servers on npm still ship a CVSS 10 default, Pluto says"
edition: "2026-12-29-pacific"
searchTitle: "UI-TARS MCP servers on npm still listen on all interfaces"
description: "Pluto reports the GitHub fix never reached npm, and the command server runs shell input for any client that can connect."
publisher: "pluto.security"
published: "2026-12-29T08:08:36.000Z"
url: "https://pluto.security/blog/cvss-10-in-bytedance/"
kind: "hn"
tags:
- "Agents"
- "MCP"
fingerprint:
  url: "0OffcEIwz0_oz-Ed"
  id: "HuLiNlkPHTVvESFa"
  title: "dmtosotsOCgOpc9L"
  numbers: "SkTcFTZCBKgP6A6Q"
  terms:
  - "GfqCYmF8hGyjS3jV"
  - "U4i8EHNqDv8Jviq5"
  - "ybxYhP6GpiVdl2M8"
  - "EBgquFX_dydTwFsv"
  - "jj3Br7w-xVa7ixN0"
  - "12d0imA3mchTGdug"
  - "_KMGeWNb47vOHKfY"
  - "15Z3GIaH57MrQ96d"
  - "lOhWbd_BI-3xFfy7"
  - "7FpeCGu8V4WYBMIz"
  anchors: []
  published: 1798531716000
---

The UI-TARS-desktop MCP servers installed from npm still listen on every network interface by default, according to Pluto's researchers. They rate the flaw CVSS 10, since the command server runs `run_command` input for any client that can reach it. A fix exists in the GitHub source but not in the npm packages, which have not been updated since 2025, and the repository is now archived.
