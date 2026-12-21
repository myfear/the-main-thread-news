---
title: AppRook 0.1.0 runs distributed cache queries on the node that holds the data
searchTitle: "AppRook runs cache queries where the data lives"
description: "In the AppRook 0.1.0 Java example, a remote node queries a distributed cache without storing any of its entries locally."
edition: 2026-12-16-berlin
publisher: foojay.io - Friends Of OpenJDK
published: 2026-12-16T00:00:00.000Z
url: https://foojay.io/today/discovery-messaging-and-caching-in-one-java-runtime/
kind: feed
tags:
  - Java
fingerprint:
  url: u6NMUKu45if0bTPX
  id: xJvkLl92ZQdLWLNE
  title: aKG7evMDCkqaTMiA
  terms:
    - K-I8WF8V5f0yedBm
    - WGqGb5kKtV423s__
    - -kQTKyOOZ5WPsX0z
    - 4tzDTUUTg4HmagDE
    - b-eN6yIng7xPVHAH
    - a4R6DtCyxITHPydJ
    - dpLDrTVAu4A8Ags6
    - OKCWOmNksJrYZ6qa
    - 2SxqgbL_UAlrzagI
  anchors: []
  published: 1797379200000
---

AppRook, a Java backend framework, builds its cache and messaging on one cluster membership. In the author's example, a reporting node finds the cache `stock` by name and sends the query expression over cluster TCP as `TCP_COM_CACHE_QUERY`. The inventory node evaluates it locally and returns one matching item while the reporting node holds zero entries. The launchers were tested on Temurin 25.0.4.1 with Maven 3.10.0 from the v0.1.0 tag.
