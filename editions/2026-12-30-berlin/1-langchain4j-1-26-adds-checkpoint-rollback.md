---
title: "LangChain4j 1.26 Adds Checkpoint Rollback and Tool Hints"
edition: "2026-12-30-berlin"
description: "LangChain4j 1.26 introduces agent state rollbacks, behavioral tool approval policies, and two new experimental decision models."
publisher: "LangChain4j Blog"
published: "2026-12-30T00:00:00.000Z"
url: "https://docs.langchain4j.dev/blog/langchain4j-1-26/"
kind: "feed"
tags:
- "LangChain4j"
sourceFeed: "https://docs.langchain4j.dev/blog/rss.xml"
fingerprint:
  url: "2pgG0za-mG3tgjA1"
  id: "wYALMrOMVxRBa_Er"
  title: "IjnE2vNFsz7CL8Qe"
  numbers: "fRqfuAJKtYcxZGQO"
  terms:
  - "-tcYU5J7fuGswTJD"
  - "i64J5xU00HsILTHS"
  anchors: []
  published: 1798588800000
---

LangChain4j 1.26 adds checkpoint rollback and branching for agent workflows, letting applications restore previous states without rerunning earlier steps. The release also introduces experimental `ToolHint` attributes, allowing `ToolCallPolicy.requireApprovalForSideEffects()` to gate actions by behavior instead of manual function name lists. Teams can adopt the update by bumping their `langchain4j-bom` dependency to version 1.26.0 while reviewing upgraded beta modules.
