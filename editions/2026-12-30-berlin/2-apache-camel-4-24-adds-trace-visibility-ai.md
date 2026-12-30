---
title: "Apache Camel 4.24 Adds Trace Visibility for AI Agent Runs"
edition: "2026-12-30-berlin"
description: "Apache Camel 4.24 introduces detailed telemetry spans for agent tool loops, capturing prompts, parameters, and tool call outputs."
publisher: "Apache Camel"
published: "2026-12-30T00:00:00.000Z"
url: "https://camel.apache.org/blog/2026/12/taming-camel-agents/"
kind: "feed"
tags:
- "Agents"
sourceFeed: "https://camel.apache.org/blog/index.xml"
fingerprint:
  url: "UIknrsjmmq_uE0pH"
  id: "mZ3EEZFnySYeOGdF"
  title: "psX5XdxDpbgi2i1j"
  terms:
  - "kQJsY88HfQm7WdOa"
  - "SBJYXpRJlMuRyui0"
  - "jHCyXLu-jnk1u8cF"
  - "qp6bXJB9UP60EPKo"
  - "TQQNP2RmAYxWiq32"
  - "1PC8WineBrUQ-apC"
  - "24_74c0ZcIuP--wd"
  - "dco8ouziQ1VfDs2D"
  anchors: []
  published: 1798588800000
---

Apache Camel 4.24 introduces agent run tracing to help developers inspect tool execution loops and diagnose unfulfilled model promises. Configuring the `camel.aiObservability.level` property to detailed or full records span hierarchies containing prompts, tool arguments, and returned payloads in memory. Engineers can inspect these interactions locally using the Camel CLI or forward traces to external observability platforms.
