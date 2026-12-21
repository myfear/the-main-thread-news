---
title: "Tool Search pattern defers tool schemas until an agent needs them"
edition: "2026-12-21-pacific"
publisher: "The Generative Programmer"
published: "2026-12-21T09:54:47.000Z"
url: "https://generativeprogrammer.com/p/tool-search-pattern-explained"
kind: "substack"
tags:
- "Agents"
sourceFeed: "https://generativeprogrammer.com/feed"
fingerprint:
  url: "G5RXDcJj-f_MXI0s"
  id: "KmY54P5uhXPYggKq"
  title: "1W2tlGpqvDXEDl2h"
  terms:
  - "fJu-Xsmz-3dOj6D1"
  - "JBkykGeCPKtbTlrF"
  - "H9ONXL0qmXuR9yXL"
  - "xQBnY-na8OTnZbVQ"
  anchors: []
  published: 1797846887000
---

The Tool Search pattern keeps full tool schemas out of the model's context until the agent looks one up. The agent starts with a small discovery interface, and some setups expose just two meta tools, one to find a tool and one to call it, while others load the discovered tool for direct calls. The trade-off is an extra lookup step that can miss a matching tool.
