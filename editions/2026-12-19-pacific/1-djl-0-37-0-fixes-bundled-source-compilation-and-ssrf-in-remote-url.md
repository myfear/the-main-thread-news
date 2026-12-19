---
title: "DJL 0.37.0 fixes bundled-source compilation and SSRF in remote URL loading"
edition: "2026-12-19-pacific"
publisher: "aws.amazon.com"
published: "2026-12-19T12:10:56.000Z"
url: "https://aws.amazon.com/security/security-bulletins/2026-233-aws/"
kind: "hn"
tags:
- "Java"
fingerprint:
  url: "EN30iXn9h-V4LExm"
  id: "l37RMAA2J-xFKQEm"
  title: "p3Z17QDsMIY5jFDj"
  numbers: "_SY_UdI5jyIZt_Mc"
  terms:
  - "y8YnlJEf8xsoZOzT"
  - "tBBq8ajiCRmmtDSe"
  - "k3LEcO6t1ezZw8dM"
  - "vEpxGAhw95RRVfuw"
  - "H2T_8I14fnMuBFWf"
  - "TEFktQOcNgYDZD3k"
  - "OKCWOmNksJrYZ6qa"
  - "VpTQii5T_8rgwxA-"
  - "DPZ_xys8hsekVPbY"
  - "GfqCYmF8hGyjS3jV"
  anchors: []
  published: 1797682256000
related:
  url: "https://www.the-main-thread.com/p/java-code-city-quarkus-spring"
  title: "Java Code as a City: Explore Quarkus and Spring Packages"
---

AWS bulletin 2026-233-AWS covers two Deep Java Library issues fixed in 0.37.0. CVE-2026-155221 involves model packages that bundle Java source files, which could let whoever controls a package run code in the loading process, and 0.37.0 no longer compiles them by default. CVE-2026-155222 is an SSRF in remote URL loading. AWS advises upgrading and never passing untrusted URLs, since file URLs are still accepted.
