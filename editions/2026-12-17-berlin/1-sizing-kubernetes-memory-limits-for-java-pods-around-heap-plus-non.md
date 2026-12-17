---
title: "Sizing Kubernetes memory limits for Java pods around heap plus non-heap memory"
edition: "2026-12-17-berlin"
publisher: "foojay.io - Friends Of OpenJDK"
published: "2026-12-17T00:00:00.000Z"
url: "https://foojay.io/today/java-pod-oomkilled-kubernetes-half-empty-heap/"
kind: "feed"
tags:
- "Java"
fingerprint:
  url: "02kk2X6F6t824hXy"
  id: "hxG0tnH_9fjdCyDY"
  title: "R5-LcVVTJ2nMkhOb"
  terms:
  - "K-I8WF8V5f0yedBm"
  - "OKCWOmNksJrYZ6qa"
  - "QlyJ7Vu3inYj-uYP"
  - "0_txaMvvQg4pgzGB"
  - "tNiK7LGyw80EECLZ"
  - "lKvLLSdz32XNoHCK"
  - "oRrgZGnGN0DXsOz4"
  - "Lhz6grA1wmy7va5j"
  - "EDo2DyhRUb_aP7QA"
  anchors: []
  published: 1797465600000
---

A Java pod can exit with code 137 while its heap sits near half full, according to a foojay write-up. The container limit also covers Metaspace, thread stacks, the code cache and direct buffers, which `-Xmx` does not bound. The author recommends sizing the limit as heap plus non-heap and setting `MaxRAMPercentage`. A kind cluster run by the author went from OOMKilled at 512Mi with `-Xmx450m` to no restarts at 832Mi.
