---
title: "HOpt finds prompt cache breaks in four agent harnesses"
edition: "2026-12-27-pacific"
description: "The authors estimate fixes for 11 issues cut API costs by 5.8% to 80.3%, while the agents kept working normally."
publisher: "ut-infraai.github.io"
published: "2026-12-27T10:15:53.000Z"
url: "https://ut-infraai.github.io/2026/12/22/hopt/"
kind: "hn"
tags:
- "Agents"
fingerprint:
  url: "c-25TkyGc4-VNCyN"
  id: "G9Djetdp4_pc5dEh"
  title: "lUuhIyS2tveoXvYX"
  numbers: "7y0SfeN7lCuq0GFF"
  terms:
  - "CWcRXygTo1Qervd9"
  - "AOE-169VsnYi8dbq"
  - "n4L3s3X0qhvX1Qq-"
  - "1PC8WineBrUQ-apC"
  - "lcaQf7rlqGDculZo"
  - "arbB-a9-S8SbDBni"
  - "FOvlalAI58JREB6e"
  - "zwcZTuIy61MeFfaQ"
  - "b-eN6yIng7xPVHAH"
  anchors: []
  published: 1798366553000
---

Nanobot, Qwen Code, OpenCode and pi each had a bug that silently broke prompt-cache reuse, according to the authors of a write-up on their HOpt tool. One cleanup removed a cache marker after tool calls without text, and another path skipped the marker when a message ended with an image or PDF. The authors estimate that fixing 11 issues across four harnesses cut API costs by 5.8% to 80.3%.
