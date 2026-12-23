---
title: "Parallel GC beat ZGC and Shenandoah in a JDK 25 GAMA benchmark"
edition: "2026-12-22-pacific"
publisher: "arthurbrugiere.fr"
published: "2026-12-21T20:07:54.000Z"
url: "https://arthurbrugiere.fr/blog/2026/12/benchmarking-jdk-25-garbage-collectors-on-gama/"
kind: "hn"
tags:
- "Java"
fingerprint:
  url: "jOJL1c5sAdlEU3Ci"
  id: "kr8hUKx4Hfn6Z8TX"
  title: "YSZ1PlUeI4SfgBKo"
  numbers: "t6Voc813HyxEbTab"
  terms:
  - "PRGfeUKSRxDDmWTz"
  - "ZqQkqalYsVLBw7pl"
  - "qB4C4RnORCKtDWaS"
  - "eVtpBOVPgkEd9LDi"
  - "Bzb9W3zHq33-gh06"
  - "qjOZbWDokxG00akg"
  - "H-KJIFk2w_22EVgi"
  anchors: []
  published: 1797883674000
---

Parallel beat ZGC and Shenandoah in a JDK 25 benchmark on GAMA simulations, according to the developer who ran it. The runs covered six models in single and batch modes. ZGC and Shenandoah also fell behind on memory. The author also found GAMA's old G1 tuning slower than untuned G1, and the 2026-12 GAMA release now ships Parallel. The author calls the numbers measured and the explanations educated guesses.
