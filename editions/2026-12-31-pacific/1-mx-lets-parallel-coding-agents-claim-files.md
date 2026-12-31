---
title: "mx lets parallel coding agents claim files before editing"
edition: "2026-12-31-pacific"
description: "Claims sit in local SQLite shared by linked Git worktrees, and the maintainer has not measured whether warnings prevent duplicate work."
publisher: "github.com"
published: "2026-12-30T21:18:46.000Z"
url: "https://github.com/robinsadeghpour/mx-agents"
kind: "hn"
tags:
- "Agents"
fingerprint:
  url: "02MQzr2Yayuzz99e"
  id: "wilMxe-2H-nAzWCd"
  title: "orux_1uUsb1j2LFv"
  terms:
  - "y76zzC1IKi_9kAwj"
  - "2sHXz6lQIXZISf0Q"
  - "g6ADAK1qJQLD_Y8E"
  - "liPB7OXPnqyMCHAw"
  - "jHCyXLu-jnk1u8cF"
  anchors: []
  published: 1798665526000
---

The new `mx` CLI lets parallel coding agents declare which files they plan to edit, so overlapping edits surface before they turn into duplicate code. Claims live in a local SQLite database shared by linked Git worktrees on one machine and expire after two hours. In the maintainer's test with eight simulated sessions on mx 0.1.1, a shared file warned seven of them. Duplicate prevention was not measured.
