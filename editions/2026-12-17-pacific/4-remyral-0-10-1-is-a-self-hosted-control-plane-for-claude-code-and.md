---
title: "Remyral 0.10.1 is a self-hosted control plane for Claude Code and Codex workers"
edition: "2026-12-17-pacific"
publisher: "github.com"
published: "2026-12-17T13:46:23.000Z"
url: "https://github.com/dotKa/remyral"
kind: "hn"
tags:
- "Agents"
fingerprint:
  url: "GR4l8x7FaB0NQPH9"
  id: "Ax8HLoSlLF22wPu4"
  title: "GHCkgX6KTIsj2PRp"
  terms:
  - "lp2xYu5IZe-MW3ds"
  - "BsYEszKzhrbM6DVc"
  - "TKXH5BXRP-41AQpB"
  - "D81Wily5vbRne2k1"
  - "-tkAKAzlSgTaO2mP"
  - "yFfQnbI-aCLjYAvA"
  - "VpTQii5T_8rgwxA-"
  - "V95M9AFEvffQABDy"
  - "jHCyXLu-jnk1u8cF"
  anchors: []
  published: 1797515183000
related:
  url: "https://www.the-main-thread.com/p/quarkus-mcp-code-mode-quickjs"
  title: "Quarkus MCP code mode: Putting tool composition under application control"
---

Remyral is an Apache-2.0 self-hosted control plane that schedules jobs for Claude Code, Codex, Pi and OpenCode on worker machines. The server uses Fastify, a React console, PostgreSQL and Redis on one Linux host with Docker, while workers need Node.js 24 and connect outbound over WSS to run each job in a sandboxed workspace. The current release is 0.10.1, before 1.0, and the README says sensitive actions wait for human approval.
