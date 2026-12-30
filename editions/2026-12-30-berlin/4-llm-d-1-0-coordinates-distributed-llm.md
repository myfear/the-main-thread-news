---
title: "llm-d 1.0 Coordinates Distributed LLM Inference for Agents"
edition: "2026-12-30-berlin"
description: "llm-d 1.0 provides Kubernetes-native cache-aware routing and tiered KV offloading to optimize agent loops across mixed TPU and GPU clusters."
publisher: "cloud.google.com"
published: "2026-12-30T04:22:57.000Z"
url: "https://cloud.google.com/blog/topics/ai-infrastructure/llm-d-1-0-an-open-source-stack-for-distributed-inference"
kind: "hn"
tags:
- "Agents"
fingerprint:
  url: "3GXoghNCiJrGJ12b"
  id: "Cw96iYBvptbgBMxM"
  title: "ezLkvI4mDTXi35tE"
  terms:
  - "SHuRBCx88noZ4j6o"
  - "I0j5mHRCElddhZWW"
  - "N65ZHrzmJ9aD8LhV"
  - "klcz2v10Npn6F0CT"
  - "jHCyXLu-jnk1u8cF"
  - "u976KVD0mILylbEo"
  - "VmgQELdT4avlLESd"
  - "_lGXUMiqGAwv3t--"
  - "xr22eK642EV0C4nk"
  anchors: []
  published: 1798604577000
---

The CNCF launched llm-d 1.0 as a Kubernetes-native distributed inference framework optimized for multi-turn agent workloads on accelerator clusters. The architecture pairs Gateway API Inference routing with tiered KV cache offloading across host memory and storage, preserving shared conversational prefixes across turns. Teams can coordinate heterogeneous TPU and GPU fleets under one endpoint while preventing cache-eviction storms during bursty tool loops.
