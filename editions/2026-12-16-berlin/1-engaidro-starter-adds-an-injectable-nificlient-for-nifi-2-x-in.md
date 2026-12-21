---
title: EngAidro starter adds an injectable NifiClient for NiFi 2.x in Spring Boot
searchTitle: "EngAidro adds a Spring Boot client for NiFi 2.x"
description: "EngAidro v0.1 configures a NifiClient for Spring Boot. Enable connection checks to catch an unreachable NiFi server at startup."
edition: 2026-12-16-berlin
publisher: foojay.io - Friends Of OpenJDK
published: 2026-12-16T00:00:00.000Z
url: https://foojay.io/today/engaidro-spring-boot-starter-for-apache-nifi/
kind: feed
tags:
  - Java
fingerprint:
  url: rQOg2Lyh04QkGmqu
  id: qbykyAenLweyn5a8
  title: q0uN_1qQhQ309yjP
  terms:
    - rsYqGR8LK3r1YXQn
    - 67cyeaVyW29nD-Qz
    - 1-BMumqLoUjJZoYG
    - dAh7XY5y89PYtI28
    - YipJTT6ox7ov7U83
    - RQm-sKtAHXH6SlzZ
    - EhayqIl1-dPAul4E
    - 7ocRBeh1895uDaBC
    - LgnVIQ24QXdXsPh1
    - lI_mA_YdwDa1xZbc
  anchors: []
  published: 1797379200000
---

EngAidro v0.1 is a Spring Boot starter that auto-configures an injectable `NifiClient` for the NiFi 2.x REST API. It covers system status, process group start and stop, and controller service enable and disable, with exceptions such as `NifiConflictException` for concurrent changes. With `engaidro.startup.verify-connection=true`, startup fails with a readable explanation when NiFi is unreachable or misconfigured. It targets Java 21+, Spring Boot 4.1.x and NiFi 2.x, tested against 2.13.0, and is published to GitHub Packages.
