---
title: "Compromised Adoptium Bots Leak Temurin Metadata Signing Key"
edition: "2026-12-25-berlin"
publisher: "safedep.io"
published: "2026-12-24T16:02:29.000Z"
url: "https://safedep.io/blog/adoptium-ci-secrets"
kind: "hn"
tags:
- "Java"
fingerprint:
  url: "VqpLHNiGF0uw-dVF"
  id: "3AWicIghs1xn6sy9"
  title: "hOM4knk0-0ZmshFM"
  terms:
  - "gLFQnqN2QyUNpgHy"
  - "K53nbc25anlHdCJG"
  - "qB4C4RnORCKtDWaS"
  - "RUR7evvV5UT30PHf"
  - "ve_CWUJr0IbREmEI"
  - "LHDhK3oGRvkiefQn"
  - "n-wI5FdLy5bVNclh"
  - "IOjNtbQJPhjrVl8K"
  - "YMsCZPBnuCCGvzc2"
  anchors: []
  published: 1798128149000
---

Compromised Adoptium bot accounts exposed release metadata signing keys and continuous integration credentials in public workflow logs. The incident briefly redirected a Temurin 17 download URL in `marketplace-data` with a valid signature before automation reverted the commit. Downstream Java builds remain secure because underlying JDK archives retain independent signatures, and audits of official repositories confirmed no binaries were altered.
