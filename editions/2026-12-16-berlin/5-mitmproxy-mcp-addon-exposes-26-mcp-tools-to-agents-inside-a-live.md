---
title: mitmproxy-mcp-addon exposes 26 MCP tools to agents inside a live mitmproxy session
searchTitle: "mitmproxy add-on gives agents 26 MCP tools"
description: "The mitmproxy-mcp-addon server lets agents inspect, intercept and replay flows in the same live session a developer sees."
edition: 2026-12-16-berlin
publisher: github.com
published: 2026-12-15T07:59:17.000Z
url: https://github.com/lups2000/mitmproxy-MCP
kind: hn
tags:
  - Agents
  - MCP
fingerprint:
  url: 2HGH5dUrZNoj2TwW
  id: BCkLOsynM4UGxd2t
  title: HuYcOeEyULqMbp7x
  terms:
    - WGqGb5kKtV423s__
    - EBgquFX_dydTwFsv
    - s-rNM0M7MbUlI1ED
    - zp9nHgYTcZ0co8Ok
    - VlTUEG1wJcJXiFj0
    - jHCyXLu-jnk1u8cF
    - FKYGN3WMsCav0v5E
    - 4GA8SZquR-uJNDrQ
    - B19KuFTiozyKwRwH
  anchors: []
  published: 1797321557000
---

`mitmproxy-mcp-addon` embeds an MCP server in a mitmproxy, mitmweb or mitmdump process, so agents can inspect, mark, comment on, intercept, replay and delete real flows in the same session a human sees. It lists 26 tools, including `get_flow_body`, `set_intercept` and `replay_flow`, and accepts mitmproxy filter expressions. Transport is streamable HTTP at `/mcp` by default, with SSE optional and no standalone stdio mode.
