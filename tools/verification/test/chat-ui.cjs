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
    assert.deepEqual(result, {fallback:stage>=109 && url.endsWith('/desk/')?'rgb(0, 103, 94)':'rgb(70, 72, 188)', override:'rgb(18, 52, 86)', isolated:true})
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
  if (stage >= 108) {
    const base = (await ok(p, 'history?roomId='+room)).entries
    const messageId = base[0].message.messageId
    const source = {roomId:room, messageId}
    const inspect = (page,id,ids)=>ok(page,'interactions',{roomId:id, messageIds:ids})
    const peer = await login(browser,url,'b')
    const outsider = await login(browser,url,'c')
    const react = (page,active)=>ok(page,'reaction',{...source,active})
    await Promise.all([react(peer,true),react(peer,true),react(p,true)])
    assert.equal((await inspect(peer,room,[messageId]))[0].count,2)
    await react(peer,false)
    await react(peer,false)
    assert.equal((await inspect(peer,room,[messageId]))[0].count,1)
    const thumb = 'article[data-seq="1"] [data-react]'
    await p.locator(thumb+'[aria-pressed=true]').waitFor()
    await peer.reload()
    await peer.click('[data-room="'+room+'"]')
    await peer.locator(thumb).click()
    await p.waitForFunction(s=>document.querySelector(s)?.textContent==='2',thumb)
    await peer.locator(thumb+'[aria-pressed=true]').click()
    await p.waitForFunction(s=>document.querySelector(s)?.textContent==='1',thumb)
    assert.equal((await api(outsider,'reaction',{...source,active:true}))[0],403)
    const row=p.locator('article[data-seq="1"]')
    await row.locator('[data-reply]').click()
    await p.fill('#body','인용한 답장')
    await p.click('#send')
    await p.locator('[data-quote]').waitFor()
    assert.match(await p.textContent('[data-quote]'),/한 번만/)
    await p.click('[data-quote]')
    await p.waitForSelector('article[data-target][data-seq="1"]')
    await p.click('#latest')
    await p.locator('[data-quote]').waitFor()
    const target=(await ok(p,'open',{peer:'c'})).roomId
    const forward={...source,target,requestId:'forward-once'}
    assert.equal((await api(peer,'forward',forward))[0],403)
    assert.equal((await api(outsider,'forward',forward))[0],403)
    const file={...forward,messageId:base[4].message.messageId,requestId:'file-once'}
    const bc=(await ok(peer,'open',{peer:'c'})).roomId
    assert.equal((await api(peer,'forward',{...file,target:bc}))[0],403)
    const copied=await ok(p,'forward',file)
    assert.equal(copied.content.type,'FILE')
    assert.equal((await ok(p,'forward',file)).messageId,copied.messageId)
    const card=await ok(p,'send',send(room,'not-forwardable','확인','YES_NO'))
    assert.equal((await api(p,'forward',{...forward,messageId:card.messageId}))[0],403)
    const group=(await ok(p,'groups',{requestId:'reply-group',members:['b','c']})).roomId
    const secret=await ok(p,'send',send(group,'prior','이전 비밀'))
    await ok(p,'invite',{roomId:group,members:['d']})
    const reply=await ok(p,'send',{...send(group,'reply','답장'),replyTo:secret.messageId})
    await ok(peer,'leave',{roomId:group})
    assert.equal((await api(peer,'forward',{roomId:group,messageId:secret.messageId,target:room,requestId:'after-leave'}))[0],403)
    const d=await login(browser,url,'d')
    assert.equal((await inspect(d,group,[reply.messageId]))[0].quote,null)
    assert.equal((await api(d,'send',{...send(group,'hidden','불가'),replyTo:secret.messageId}))[0],403)
    assert.equal((await api(d,'forward',{roomId:group,messageId:secret.messageId,requestId:'bad',target:room}))[0],403)
    await p.reload()
    await p.click('[data-room="'+room+'"]')
    await row.locator('[data-react][aria-pressed=true]').waitFor()
    await row.locator('[data-forward]').click()
    await p.selectOption('#destination',target)
    await p.click('#cancel-forward')
    assert.equal((await ok(p,'history?roomId='+target)).entries.length,1)
    await row.locator('[data-forward]').click()
    await p.selectOption('#destination',target)
    await p.route('**/api/forward',async r=>{await r.fetch();await r.abort()},{times:1})
    await p.click('#confirm-forward')
    await p.getByText('다시 전달').click()
    await p.locator('#confirm-forward').waitFor({state:'hidden'})
    assert.equal((await ok(p,'history?roomId='+target)).entries.length,2)
    await selectCompany(p,'ZETA')
    assert.equal((await api(p,'forward',forward))[0],403)
    await selectCompany(p,'PUBLIC')
    await p.click('[data-room="'+room+'"]')
  }
  if (stage >= 109) {
    const theme = p.locator('#theme')
    assert.equal(await theme.count(),1)
    const color = mode=>p.locator('#root[data-theme="'+mode+'"]').waitFor()
    await p.fill('#body','테마 변경 전 입력')
    await p.locator('section').first().evaluate(e=>{e.scrollTop=20})
    const before=await p.locator('section').first().evaluate(e=>e.scrollTop)
    await theme.selectOption('dark')
    await color('dark')
    assert.equal(await p.inputValue('#body'),'테마 변경 전 입력')
    assert.equal(await p.locator('section').first().evaluate(e=>e.scrollTop),before)
    for (const mode of ['light','dark']) {
      await theme.selectOption(mode)
      await color(mode)
      await p.focus('#theme')
      await p.keyboard.press('Tab')
      assert.equal(await p.locator(':focus').evaluate(e=>getComputedStyle(e).outlineStyle),'solid')
      await p.locator('[data-forward]:enabled').last().click()
      await p.locator('dialog[open]').waitFor()
      const ratios=await p.evaluate(()=>{
        const lum=rgb=>rgb.match(/\d+/g).slice(0,3).reduce((sum,n,i)=>{
          const x=n/255
          return sum+[.2126,.7152,.0722][i]*(x<=.04045?x/12.92:((x+.055)/1.055)**2.4)
        },.05)
        const selected=document.querySelector('nav .active')
        const badge=selected.appendChild(document.createElement('span'))
        badge.dataset.unread='1'
        const result=['#root','aside','nav .active','[data-unread]','#send','#notice','dialog[open]','[data-surface]','#body','article time'].map(s=>{
          let e=document.querySelector(s)
          const fg=lum(getComputedStyle(e).color)
          while(getComputedStyle(e).backgroundColor==='rgba(0, 0, 0, 0)') e=e.parentElement
          const bg=lum(getComputedStyle(e).backgroundColor)
          return [s,Math.max(fg,bg)/Math.min(fg,bg)]
        })
        badge.remove()
        return result
      })
      for (const [s,ratio] of ratios) assert.ok(ratio>=4.5,mode+' '+s+' '+ratio)
      await p.click('#cancel-forward')
    }
    await p.reload()
    await color('dark')
    assert.equal(await theme.inputValue(),'dark')
    await selectCompany(p,'ZETA')
    assert.equal(await theme.inputValue(),'system')
    await selectCompany(p,'PUBLIC')
    assert.equal(await theme.inputValue(),'dark')
    await theme.selectOption('system')
    for(const colorScheme of ['light','dark','light']){
      await p.emulateMedia({colorScheme})
      await color(colorScheme)
    }
    await p.evaluate(()=>{const key=Object.keys(localStorage).find(k=>k.startsWith('chat.theme.'));localStorage.setItem(key,'bad')})
    await p.reload()
    await color('light')
    assert.equal(await theme.inputValue(),'system')
    await p.click('[data-room="'+room+'"]')
  }
  if (stage >= 110) {
    const respondent=await login(browser,url,'b')
    const open=async()=>{
      await respondent.reload()
      await respondent.click('[data-room="'+room+'"]')
      await respondent.locator('article[data-seq="7"]').waitFor()
    }
    await open()
    const card=respondent.locator('article[data-seq="7"]')
    await card.locator('[data-value=YES]').waitFor()
    const reject=async change=>{
      await respondent.route('**/api/home',async route=>{
        const response=await route.fetch()
        const home=await response.json()
        const view=home.cards.find(v=>v.type==='YES_NO')
        change(view,view.surface.createSurface.components,home)
        await route.fulfill({response,json:home})
      })
      await open()
      assert.equal(await card.locator('[data-surface]').count(),0)
      assert.equal(await respondent.locator('#kind option[value=YES_NO]').count(),0)
      await card.getByText('지원하지 않는 카드입니다.').waitFor()
      await respondent.unroute('**/api/home')
    }
    await reject((v,n)=>{n[2].action.url='/unexpected'})
    await reject((v,n)=>{n[2].action.name='decide'})
    await reject((v,n)=>{n[2].action.value='UNLISTED'})
    await reject((v,n)=>{n[1].component='Script'})
    await reject((v,n)=>{n[0].children.push(n[1].id)})
    await reject((v,n,h)=>h.cards.push(v))
    await reject(v=>{v.surface=null})
    await open()
    await respondent.route('**/api/respond',r=>r.abort(),{times:1})
    await card.locator('[data-value=YES]').click()
    await respondent.locator('#notice:not(:empty)').waitFor()
    await card.locator('[data-value=YES]').click()
    await card.locator('[data-answer=YES]').waitFor()
    await open()
    await card.locator('[data-answer=YES]').waitFor()
    await p.locator('[data-answer=YES]').waitFor()
  }
  await p.fill('#body', '전환 전 입력')
  await selectCompany(p,'ZETA')
  assert.equal(await p.locator('article, #body').count(), 0)
  assert.deepEqual(errors, [])
  console.log('PASS', stage, url)
}
