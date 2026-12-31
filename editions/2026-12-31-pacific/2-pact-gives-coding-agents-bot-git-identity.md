---
title: "Pact gives coding agents a bot Git identity via a host broker"
edition: "2026-12-31-pacific"
searchTitle: "Pact gives containerized coding agents a bot Git identity"
description: "The SSH key stays on the host, and branch protection still depends on the Git server rather than the broker."
publisher: "alexghr.me"
published: "2026-12-31T14:46:00.000Z"
url: "https://www.alexghr.me/blog/coding-agent-identity/"
kind: "hn"
tags:
- "Agents"
fingerprint:
  url: "xD66HYfmp4bwuULf"
  id: "eVxGTE_bdcYx3fFR"
  title: "5COFOfWZtZv9MCs4"
  terms:
  - "gyLofSRYKVLlyZba"
  - "SBOswnQIJwI0rAz0"
  - "liPB7OXPnqyMCHAw"
  - "jHCyXLu-jnk1u8cF"
  - "DGMhdRdZhn6X6oTM"
  anchors: []
  published: 1798728360000
---

Pact, an agent harness, keeps a bot account's SSH key on the host so containerized coding agents can push without holding credentials. Git's `gpg.ssh.program` and `core.sshCommand` settings route signing and transport to a host broker over HTTP. The broker permits only `git-upload-pack` and `git-receive-pack` against `git.allowedRemotes`. Commits then carry the bot's signature instead of the developer's. Branch protection still belongs to the Git server.
