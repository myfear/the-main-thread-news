---
title: "Spring's @TransactionalEventListener runs after commit but does not guarantee delivery"
edition: "2026-12-19-berlin"
publisher: "Engineering With Java"
published: "2026-12-17T14:00:46.000Z"
url: "https://javabulletin.substack.com/p/spring-boot-quiz-does-transactionaleventlistener"
kind: "substack"
tags:
- "Java"
fingerprint:
  url: "hdOZP-mffECFQv9T"
  id: "Fh_YinIVWQcyiP6V"
  title: "RqeDqBJmLmVwgW8G"
  terms:
  - "YipJTT6ox7ov7U83"
  - "RQm-sKtAHXH6SlzZ"
  - "nZjOIh3VLszyfK1q"
  - "lh60NplzF1n9DQTx"
  - "5mnhA0wB2Ss_5hCb"
  - "RwMmIuILdBspO9H-"
  - "uOH4C9cK4HhMeFWk"
  - "tK851bZaFISeiFqd"
  anchors: []
  published: 1797516046000
---

A Spring Boot quiz from Engineering With Java walks through what `@TransactionalEventListener` guarantees. With the AFTER_COMMIT phase and synchronous execution, the listener runs only after a successful commit and is skipped on rollback. If indexing then fails, the committed order stays committed and nothing retries the event. The write-up points to a transactional outbox, with idempotent consumers because redelivery can happen.
