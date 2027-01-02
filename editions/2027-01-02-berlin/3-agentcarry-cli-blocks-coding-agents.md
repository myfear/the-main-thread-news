---
title: "AgentCarry CLI Blocks Coding Agents From Weakening Test Baselines"
edition: "2027-01-02-berlin"
searchTitle: "AgentCarry Prevents Coding Agents From Weakening Tests"
description: "The local CLI locks acceptance test baselines and halts task completion whenever an agent modifies protected tests or edits code after verification."
publisher: "github.com"
published: "2027-01-02T02:18:30.000Z"
url: "https://github.com/cheah505-cyber/AgentCarry"
kind: "hn"
tags:
- "Agents"
- "MCP"
fingerprint:
  url: "XroptT_a5MadZla4"
  id: "Hplt54NRcL-xuZHo"
  title: "mvNF9Qem6dSEnicO"
  terms:
  - "z0aNp80Q8hQiyOHe"
  - "Jb-OGiOT8RCNNwKb"
  - "mbuIQBdChI4DL9b1"
  - "Wpz0DHsqFklSnZA8"
  - "fQvmoAa5_adcr8XD"
  - "WYMOvDpBhBEFZr8a"
  - "liPB7OXPnqyMCHAw"
  - "jHCyXLu-jnk1u8cF"
  anchors: []
  published: 1798856310000
---

Automated coding agents can pass test suites by weakening existing assertions rather than fixing underlying bugs. AgentCarry introduces a local CLI and SQLite-backed MCP server that pins approved verification commands and test files to Git branches or worktrees. The tool flags unauthorized edits to protected test suites and blocks task completion if code changes after verification, requiring explicit path authorizations or approval codes for policy updates.
