---
title: "Scan of 10,096 packages finds 702 bundling agent prompt files"
edition: "2026-12-28-berlin"
searchTitle: "Agent SKILL.md files found in 702 of 10,096 packages"
description: "The author's sandbox runs found no malware, but three of four installers fetched binaries without checksums outside lockfiles."
publisher: "njannasch.dev"
published: "2026-12-27T19:21:12.000Z"
url: "https://njannasch.dev/blog/packages-shipping-skill-md-agent-instructions/"
kind: "hn"
tags:
- "Skills"
fingerprint:
  url: "86Vj2MjSJPjfwKQE"
  id: "M-Bdo99fKaI1vP6Y"
  title: "xOx0K4bT7K0pqIRF"
  terms:
  - "sose2YIfOMZFJOoT"
  - "dABiZ2oxNPNvDw_J"
  - "nFPAdNesaicotjis"
  - "jHCyXLu-jnk1u8cF"
  - "PX2zfQj5FA_QnxK5"
  - "3rU4tQy2MYsAjOZZ"
  - "zYim-xQjfBZeiwcT"
  - "15Z3GIaH57MrQ96d"
  - "Uh_lyezhqh-LZiKB"
  anchors: []
  published: 1798399272000
---

A homelab scan of 10,096 PyPI, npm, Go and Crates.io packages found that 702, or 7.0%, bundled agent prompt files such as `SKILL.md` and `AGENTS.md`. The author reports no malware, and a local LLM audit judged 65 of 76 regex-flagged files benign. Eleven tools instructed privileged host steps. In sandbox runs, three of four `curl | sh` installers fetched binaries without checksum checks outside lockfiles.
