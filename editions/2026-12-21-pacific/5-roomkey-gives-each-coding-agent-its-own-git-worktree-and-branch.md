---
title: "Roomkey gives each coding agent its own Git worktree and branch"
edition: "2026-12-21-pacific"
publisher: "github.com"
published: "2026-12-21T15:10:07.000Z"
url: "https://github.com/rehearsal-labs/roomkey"
kind: "hn"
tags:
- "Agents"
fingerprint:
  url: "1aCMI2zUubS9_btB"
  id: "xH4c30o_n-3vs9bN"
  title: "-LcMPMvobCtkIlHE"
  terms:
  - "EPiS_QT8eMJE4sFh"
  - "U-D_NIyb6ToU0FdX"
  - "mogbm58jhJR1KWqM"
  - "1jUWvJiYMjDML23_"
  - "KIllofLIg8cb_4pL"
  - "liPB7OXPnqyMCHAw"
  - "jHCyXLu-jnk1u8cF"
  anchors: []
  published: 1797865807000
---

Roomkey is an open-source command-line tool that gives each coding agent task its own Git worktree and branch, so parallel agents do not overwrite each other. Before removing a workspace it checks for edits, untracked files and unmerged commits, and `npx roomkey clean` retries cleanup. It has launchers for Claude Code and Codex, runs on macOS and Linux, and needs Node.js 20 or newer for the `npx` commands. Agents still share ports, services and databases.
