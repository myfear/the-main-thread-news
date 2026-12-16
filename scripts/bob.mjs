import { sourceId } from './validate.mjs'
import { spawnSync } from 'node:child_process'
import { mkdtempSync, readFileSync, rmSync } from 'node:fs'
import { tmpdir } from 'node:os'
import { join } from 'node:path'

const instructions = readFileSync(new URL('../prompts/bob-news-editor.md', import.meta.url), 'utf8')

export function parseResult(proc, key) {
  if (proc.error) throw Error('Bob did not complete (' + proc.error.code + ')')
  let result
  try { result = JSON.parse(proc.stdout) } catch { /* never echo raw output */ }
  if (proc.status !== 0 || result?.type !== 'result' || result.status !== 'success') {
    const diagnostic = (proc.stderr + proc.stdout).toLowerCase()
    const hint = ['unauthorized', 'invalid api key', 'forbidden', 'authentication', 'rate limit',
      'insufficient', 'max_cost', 'max_turns', 'team id', 'unknown option', 'connection', 'timeout']
      .find(s => diagnostic.includes(s))
    throw Error('Bob failed, exit ' + proc.status + ', ' + (hint || 'no successful result'))
  }
  const cost = Number(result.stats?.session_costs)
  if (Number(result.stats?.tool_calls) !== 0 || !Number.isFinite(cost) || cost < 0 || cost > 1)
    throw Error('Unexpected tool call or cost')
  const raw = result.last_message?.trim().replace(/^```(?:json)?\s*\n([\s\S]*?)\n```$/i, '$1')
  let json
  try { json = JSON.parse(raw) } catch { throw Error('Invalid editor JSON') }
  if (!json || JSON.stringify(json).includes(key)) throw Error('Unsafe or missing output')
  return { json, cost }
}

export function edit(items, key) {
  if (!key) throw Error('Supply BOB_API_KEY or a local --key-file')
  const input = instructions + JSON.stringify(items.map(({url, title, text, publisher, kind, published}) =>
    ({ id: sourceId({url}), title, publisher, kind, published, evidence: text.slice(0, 5500) })))
  const work = mkdtempSync(join(tmpdir(), 'main-thread-'))
  try {
    const args = ['run', '--accept-license', '--trust', '--format', 'json', '--mode', 'ask',
      '--max-cost', '1', '--max-turns', '8', '--disable-subagents', '--disable-mcp',
      '--disable-tool-groups', 'read,execute,edit,browser,skill', '--command-security']
    const proc = spawnSync('bob', args, {
      cwd: work, input, encoding: 'utf8', timeout: 240_000, maxBuffer: 8 * 1024 * 1024,
      env: { HOME: work, PATH: process.env.PATH, CI: 'true', LANG: 'C.UTF-8', BOB_API_KEY: key }
    })
    return parseResult(proc, key)
  } finally { rmSync(work, {recursive: true, force: true}) }
}
