'use strict'
const assert = require('node:assert/strict')
const fs = require('node:fs')

module.exports = ({login, ok, api, send, selectCompany, delay}) => async (browser, {url}) => {
  const stage = Number(process.argv[2].slice(1))
  const p = await login(browser, url, 'a', {hasTouch:stage>=107})
  const errors = []
  p.on('pageerror', e => errors.push(e.message))
  let sent = 0, sockets = 0
  p.on('request', r => { if (r.url().endsWith('/api/send')) sent++ })
  p.on('websocket', () => sockets++)
  await p.focus('[data-peer=b]')
  await p.keyboard.press('Enter')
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
  if (stage >= 102) {
    const result = await p.evaluate(() => {
      const host = document.body.appendChild(document.createElement('form'))
      const button = host.appendChild(document.createElement('button'))
      const root = document.querySelector('#root')
      const color = () => getComputedStyle(document.querySelector('#send')).backgroundColor
      const fallback = color()
      root.style.setProperty('--accent', '#123456')
      const override = color()
      root.style.removeProperty('--accent')
      const isolated = getComputedStyle(host).display === 'block' && getComputedStyle(button).cursor !== 'pointer'
      host.remove()
      return {fallback, override, isolated}
    })
    assert.deepEqual(result, {fallback:'rgb(70, 72, 188)', override:'rgb(18, 52, 86)', isolated:true})
    await p.focus('#body')
    await p.keyboard.press('Tab')
    assert.equal(await p.locator(':focus').evaluate(el=>getComputedStyle(el).outlineStyle), 'solid')
  }
  if (stage === 102) {
    await p.screenshot({path:'build/before-' + new URL(url).pathname.split('/')[1] + '.png'})
  }
  if (stage >= 103) {
    assert.equal(await p.locator('article time[datetime]').count(), 1)
    await p.focus('#body')
    await p.fill('#body', '   ')
    await p.keyboard.press('Enter')
    await p.getByText('내용을 입력하세요.').waitFor()
    assert.equal(sent, 1)
    await p.fill('#body', '한글 조합')
    await p.dispatchEvent('#body', 'compositionstart')
    await p.keyboard.press('Enter')
    await p.dispatchEvent('#body', 'compositionend')
    assert.equal(sent, 1)
    assert.equal(await p.inputValue('#body'),'한글 조합')
    await p.keyboard.press('Enter')
    await p.getByText('한글 조합',{exact:true}).waitFor()
    assert.equal(sent,2)
    await p.locator('article[data-grouped]').first().waitFor()
    await p.fill('#body','https://example.org/'+'가'.repeat(350))
    await p.keyboard.press('Enter')
    await p.locator('article').nth(2).waitFor()
    assert.ok(await p.locator('#timeline').evaluate(e=>e.scrollWidth<=e.clientWidth))
    await p.screenshot({path:'build/after-' + new URL(url).pathname.split('/')[1] + '.png'})
  }
  if (stage >= 104) {
    for (const [width,height] of [[768,800],[390,760],[360,350],[780,360],[360,690]]) {
      await p.setViewportSize({width,height})
      await p.focus('#body')
      await p.waitForFunction(() => document.querySelector('#send').getBoundingClientRect().bottom <= innerHeight)
      assert.equal(await p.evaluate(() => document.documentElement.scrollWidth), width)
      if (width < 640) assert.equal(await p.isVisible('aside'), false)
    }
    await p.fill('#body','B 전용 초안')
    await p.click('#back')
    await p.locator('[aria-current=true]').waitFor()
    assert.equal(await p.isVisible('#body'),false)
    const b = await login(browser,url,'b')
    await ok(b,'send',send(room,'hidden','목록에서 읽지 않음'))
    await p.locator('[data-unread]').waitFor()
    await p.click('[data-peer=c]')
    assert.equal(await p.inputValue('#body'),'')
    await p.goBack()
    await p.locator('aside').waitFor()
    if (stage >= 106) {
      await p.evaluate(()=>Object.defineProperty(document,'hidden',{configurable:true,value:true}))
      await p.route('**/api/history?*',async r=>{
        const response=await r.fetch()
        const json=await response.json()
        const midnight=await p.evaluate(()=>new Date(2026,11,24).getTime())
        json.entries.forEach(({message},i)=>{message.sentAt=midnight+i-2})
        await r.fulfill({response,json})
      },{times:1})
    }
    await p.click('[data-room="'+room+'"]')
    await p.locator('#body').waitFor()
    if (stage >= 106) {
      assert.equal(await p.locator('[data-unread-start]').count(),1)
      assert.equal(await p.locator('[data-unread-start]').getAttribute('data-unread-start'),'4')
      await p.evaluate(()=>{delete document.hidden;document.dispatchEvent(new Event('visibilitychange'))})
    }
    await p.screenshot({path:'build/mobile-'+new URL(url).pathname.split('/')[1]+'.png'})
    await p.setViewportSize({width:1280,height:720})
  }
  if (stage >= 105) {
    assert.equal(await p.locator('#message-search').count(), 1)
    assert.equal(await p.locator('#peers').count(), 1)
    const timeline = p.locator('#timeline')
    assert.equal(await timeline.getAttribute('data-count'),'4')
    await timeline.focus()
    await p.keyboard.press('Home')
    await p.locator('article[data-seq="1"]').waitFor()
    await p.keyboard.press('End')
    await p.locator('article[data-seq="4"]').waitFor()
  }
  if (stage >= 106) {
    await p.waitForFunction(()=>!document.querySelector('[data-unread-start]'))
    assert.equal(await p.locator('[data-day]').count(), 2)
    assert.equal(await p.locator('#timeline').getAttribute('data-count'),'4')
    assert.equal((await ok(p,'home')).receipts.find(r=>r.roomId===room).readSeq,4)
  }
  if (stage >= 107) {
    const paste = () => p.locator('#body').evaluate(async el => {
      const canvas=document.createElement('canvas')
      canvas.width=80; canvas.height=60
      const blob=await new Promise(resolve=>canvas.toBlob(resolve))
      const clip=new DataTransfer()
      clip.items.add(new File([blob],'붙여넣기.png',{type:'image/png'}))
      return el.dispatchEvent(new ClipboardEvent('paste',{clipboardData:clip,bubbles:true,cancelable:true}))
    })
    assert.equal(await paste(),false)
    await p.click('#cancel-file')
    assert.equal((await ok(p,'history?roomId='+room)).entries.length,4)
    await paste()
    await p.click('#send-file')
    const trigger=p.locator('[data-zoom]')
    await trigger.focus()
    await p.keyboard.press('Enter')
    await p.locator('dialog[open]').waitFor()
    await p.click('[aria-label="확대"]')
    assert.equal(await p.locator('dialog output').innerText(),'125%')
    await p.keyboard.press('Escape')
    await p.locator('dialog[open]').waitFor({state:'hidden'})
    assert.equal(await trigger.evaluate(e=>e===document.activeElement),true)
    await trigger.click()
    await p.setViewportSize({width:360,height:500})
    await p.tap('dialog [aria-label="확대"]')
    await p.tap('dialog [aria-label="축소"]')
    await p.tap('dialog [aria-label="닫기"]')
    await trigger.tap()
    await p.tap('dialog [aria-label="닫기"]')
    await p.setViewportSize({width:1280,height:720})
    assert.equal((await ok(p,'history?roomId='+room)).entries.length,5)
  }
  await p.fill('#body', '전환 전 입력')
  await selectCompany(p,'ZETA')
  assert.equal(await p.locator('article, #body').count(), 0)
  assert.deepEqual(errors, [])
  console.log('PASS', stage, url)
}
