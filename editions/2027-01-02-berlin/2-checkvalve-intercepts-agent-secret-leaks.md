---
title: "Checkvalve Intercepts Agent Secret Leaks and MCP Schema Mutations"
edition: "2027-01-02-berlin"
searchTitle: "Checkvalve Adds Local Security Proxy for Coding Agents"
description: "The Rust proxy blocks credential leaks, pins MCP tool schema hashes, and sets token spending limits between local agents and external APIs."
publisher: "github.com"
published: "2027-01-02T04:29:27.000Z"
url: "https://github.com/GautamSharma-coder/checkvalve"
kind: "hn"
tags:
- "Agents"
- "MCP"
fingerprint:
  url: "47zkruck2IHUFMye"
  id: "Lg5MFWm8bXv8eS4M"
  title: "-tdek4tillCX-Fkd"
  terms:
  - "c-IG6DXWJglaVzwe"
  - "Jb-OGiOT8RCNNwKb"
  - "p5N7ZLjKpY8Dchu2"
  - "Uh_lyezhqh-LZiKB"
  - "XS0863q-VSNEJ21H"
  - "EkGTbU3TqtaP57-9"
  - "EBgquFX_dydTwFsv"
  - "t61WdHfIN1aquaVC"
  anchors: []
  published: 1798864167000
---

Local coding agents can expose credentials or run modified tool definitions unless egress traffic is inspected in real time. Checkvalve operates as a local Rust proxy between coding tools and external endpoints to block sensitive keys using linear-time regex and entropy scanning. The proxy monitors stdio and SSE streams, hashing tool schemas to halt unexpected redefinitions while enforcing token budgets with local price calculations under an Apache 2.0 license.
