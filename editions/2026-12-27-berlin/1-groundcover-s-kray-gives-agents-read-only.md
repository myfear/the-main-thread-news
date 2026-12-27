---
title: "groundcover's kray gives agents read-only Kubernetes access"
edition: "2026-12-27-berlin"
description: "In groundcover's benchmark the agent read 60% less tool output, but redaction misses values with no recognizable pattern."
publisher: "groundcover.com"
published: "2026-12-26T18:57:25.000Z"
url: "https://www.groundcover.com/blog/introducing-kray-a-k8s-cli-for-ai-agents"
kind: "hn"
tags:
- "Agents"
- "MCP"
fingerprint:
  url: "MCB_NZ4wdeDphsej"
  id: "1cyhTkoRpbb4e4lV"
  title: "za05OTynX2vkjrvw"
  numbers: "LGJCMs3SIXcSlN-7"
  terms:
  - "wqwwlyoxCg-pxn_w"
  - "I0j5mHRCElddhZWW"
  - "Qc9nlLpCALg5xTUx"
  - "F8EymQ6OhSPM1AMo"
  - "mbuIQBdChI4DL9b1"
  - "jHCyXLu-jnk1u8cF"
  anchors: []
  published: 1798311445000
---

Agents that need cluster access without write rights can use kray, a read-only Kubernetes CLI and MCP server from groundcover. It refuses commands that change the cluster, puts detected problems above raw output, counts healthy objects and redacts values that look like secrets. In groundcover's benchmark of 18 faults on kray 0.1.0, the agent read 60% less tool output. groundcover says redaction misses values with no recognizable pattern.
