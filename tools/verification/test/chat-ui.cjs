'use strict'
const assert = require('node:assert/strict')
const fs = require('node:fs')

module.exports = ({login, ok, api, send, selectCompany, delay}) => async (browser, {url}) => {
  const stage = Number(process.argv[2].slice(1))
  const p = await login(browser, url, 'a')
  const errors = []
  p.on('pageerror', e => errors.push(e.message))
  let sent = 0, sockets = 0
  p.on('request', r => { if (r.url().endsWith('/api/send')) sent++ })
  p.on('websocket', () => sockets++)
  await p.click('[data-peer=b]')
  await p.fill('#body', '한 번만')
  await p.click('#send')
  await p.getByText('한 번만', {exact:true}).waitFor()
  assert.equal(sent, 1)
  assert.equal(sockets, 1)
  assert.equal(await p.locator('article').count(), 1)
  const room = await p.locator('[data-room]').first().getAttribute('data-room')
  // 화면을 분리해도 세션과 구독은 한 곳에서만 만든다.
  for (const part of ['ConversationList','ConversationHeader','Timeline','Composer','MessageRow','Card']) {
    const file = 'ui/runtime/chat/' + part + '.tsx'
    assert.ok(fs.existsSync(file), file)
    assert.doesNotMatch(fs.readFileSync(file,'utf8'), /new (ChatSession|WebSocket)\(/)
  }
  await p.fill('#body', '전환 전 입력')
  await selectCompany(p,'ZETA')
  assert.equal(await p.locator('article, #body').count(), 0)
  assert.deepEqual(errors, [])
  console.log('PASS', stage, url)
}
