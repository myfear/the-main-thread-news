---
title: "AppRook example swaps v1 and v2 routes on a live HTTPS listener"
edition: "2026-12-21-pacific"
publisher: "foojay.io - Friends Of OpenJDK"
published: "2026-12-21T00:00:00.000Z"
url: "https://foojay.io/today/serving-https-and-changing-routes-at-runtime-with-approok/"
kind: "feed"
tags:
- "Java"
sourceFeed: "https://foojay.io/index.xml"
fingerprint:
  url: "LVdS8POPexsij6hF"
  id: "Uve37XFFDQCynA8d"
  title: "_Eya_q2MoLN5WT9p"
  terms:
  - "TcafrkU1qkJjWKDd"
  - "PhlDUiUX6BMo4_P3"
  - "2nKfJORuiyhj3mXC"
  - "4ivJZtk1KVfxlMr0"
  - "2SxqgbL_UAlrzagI"
  - "iO2CCBHCGoLkB34S"
  anchors: []
  published: 1797811200000
---

An AppRook example registers a v2 orders route on a running Java HTTPS listener and then withdraws v1 without rebinding the port. The maintainers ran six HTTPS requests on Temurin JDK 25.0.4.1 and Maven 3.10.0, using an ephemeral port and a generated test certificate. At the tested revision, an unmatched request got 403 by default, so the demo adds its own 404 handler on `/`. In-flight requests were not covered.
