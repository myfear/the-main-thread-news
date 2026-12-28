---
title: "fit 0.9.0 adds per-agent workspaces on top of git, still early"
edition: "2026-12-28-pacific"
searchTitle: "fit 0.9.0 early git-based workspaces for coding agents"
description: "The early tool lands each agent's work as one tested git commit, and its commands and JSON output may change before 1.0."
publisher: "github.com"
published: "2026-12-28T00:59:26.000Z"
url: "https://github.com/akacolf/fit"
kind: "hn"
tags:
- "Agents"
fingerprint:
  url: "RxC8XPMKToL6rLyj"
  id: "KwgImUwOSmWb4N3C"
  title: "Id9oKneDf2v-RxEk"
  terms:
  - "2kJw43NaNBjJ1GKv"
  - "mogbm58jhJR1KWqM"
  - "oWE76ePfbpotnwVi"
  - "XKTzhQzMMxqviiV9"
  - "D81Wily5vbRne2k1"
  - "liPB7OXPnqyMCHAw"
  - "jHCyXLu-jnk1u8cF"
  anchors: []
  published: 1798419566000
---

fit 0.9.0 gives each coding agent its own workspace on top of a git repository. Finished work lands as one git commit, tested against what landed before it. It is early software, and commands and JSON output may change before 1.0. In the project's own benchmark with a one-second test suite, 20 agents landing with `fit land --verify` took 2.3 s, against 20.8 s for a git rebase and retry loop.
