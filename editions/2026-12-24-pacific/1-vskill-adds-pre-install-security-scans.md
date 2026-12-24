---
title: "Vskill Adds Pre-Install Security Scans and Consent Checks for Agent Skills"
edition: "2026-12-24-pacific"
publisher: "github.com"
published: "2026-12-24T14:24:45.000Z"
url: "https://github.com/anton-abyzov/vskill"
kind: "hn"
tags:
- "Agents"
- "Skills"
fingerprint:
  url: "8VwLbNiHSo-6N9hX"
  id: "uJFq91fF470M7_Ct"
  title: "BdDDOXbuhOXn6cqL"
  terms:
  - "hUddwvj_AMv-CDHq"
  - "1PC8WineBrUQ-apC"
  - "nFPAdNesaicotjis"
  - "nA0pTAX8HYjWmANG"
  - "yT44liYf-Go6jBYr"
  - "bbfYA-dPH_p9j1rc"
  - "Qnq31n-az5yIvMDL"
  - "jFln_YSG80STcQzD"
  anchors: []
  published: 1798122285000
---

Developers deploying AI agent skills across 53 agent platforms can restrict automated script execution using `vskill`. The tool runs static pattern matching and intent analysis across all bundled files, pausing for terminal confirmation whenever an archive contains executable assets. Unattended CI pipelines stop with exit code 3 on unapproved scripts, while local locks store full bundle hashes to catch subsequent unauthorized file modifications.
