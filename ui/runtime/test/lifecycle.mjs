import assert from 'node:assert/strict'

// 실제 배포 번들에서 동일 출처의 관리자 두 탭을 분리해 검증한다. 서버 경계만 시험 응답으로 대체한다.
export async function lifecycle(server, browser) {
  const context = await browser.newContext({ locale: 'ko-KR' })
  context.setDefaultTimeout(3500)
  const origin = server.resolvedUrls.local[0]
  const html = await (await fetch(origin)).text()
  const peerOrigin = origin.replace('127.0.0.1','localhost')
  assert.notEqual(origin,peerOrigin)
  await context.route(peerOrigin+'**', async route=>{
    const asset=await fetch(route.request().url().replace(peerOrigin,origin))
    await route.fulfill({body:Buffer.from(await asset.arrayBuffer()),contentType:asset.headers.get('content-type')})
  })
  await context.addInitScript(()=>{
    window.sent=[]
    const publish=BroadcastChannel.prototype.postMessage
    BroadcastChannel.prototype.postMessage=function(value) {
      if(this.name.startsWith('now:session')) window.sent.push(value)
      return publish.call(this,value)
    }
  })
  let saves = 0
  let company = 'dept'
  const overrides = new Map()
  let profileAvailable = true
  const profile = { editable:['userAlias','userEmail'], required:['userEmail'], verification:false,
    userAlias:'운영 담당', userEmail:'ops@example.org', userName:'관리자' }
  await context.route('**/adm/api/profile', route => {
    if (!profileAvailable) return route.fulfill({ status:404 })
    if (route.request().method() === 'PUT') {
      assert.deepEqual(route.request().postDataJSON(), {userAlias: '운영자'})
      profile.userAlias = '운영자'
      profile.aliasApproval = true
      return route.fulfill({status:204})
    }
    return route.fulfill({json:profile})
  })
  const secret = 'SENSITIVE_' + 'x'.repeat(2000)
  const stateRequests = []
  let saved
  await context.route('**/adm/api/state**', (route) => {
    const body = route.request().postDataJSON()
    assert.equal(body.page, 'share-code')
    stateRequests.push(body)
    if (body.reference) {
      assert.equal(body.reference, '00000000-0000-4000-8000-000000000001')
      const value = saved
      saved = undefined
      return route.fulfill({json: { value }})
    }
    assert.deepEqual(JSON.parse(body.value), { code: secret })
    saved = body.value
    return route.fulfill({json: { reference: '00000000-0000-4000-8000-000000000001' }})
  })
  await context.route('**/adm/api/messages/ko', (route) => {
    if (route.request().method() === 'PUT') {
      const input = route.request().postDataJSON()
      assert.equal(input.key, 'action.create')
      assert.equal('company' in input, false)
      if (input.value) overrides.set(company, input.value)
      else overrides.delete(company)
      return route.fulfill({ status: 204 })
    }
    return route.fulfill({ json: {
      company, canManage: true,
      messages: { 'action.create': overrides.get(company) ?? '등록' },
    } })
  })
  let proof = { owner: 'operator:company:42', generation: 'AAAA', expiresInSeconds:120 }
  let allowed = true
  await context.route('**/adm/api/session*', (r) => {
    assert.equal(new URL(r.request().url()).searchParams.get('page'),'share-code')
    return allowed ? r.fulfill({ json: proof }) : r.fulfill({ status:403 })
  })
  await context.route('**/adm/share-code*', (r) =>
    r.fulfill({
      contentType: 'text/html',
      body: html.replace('<head>', '<head><base href="/">').replace('<div id="app"></div>', `
        <nav id="allowed" hidden>
          <a href="/adm/share-code">코드</a>
          <a href="https://unrelated.invalid/adm/hr-user">외부</a>
        </nav>
        <div id="server-val-id" data-company="${company}" data-user="테스트" data-logout-url="/adm/logout"></div>
        <div class="now-a2ui" data-view="admin/adminShareCode" data-admin="/adm"></div>`),
    }),
  )
  await context.route('**/graphql', (r) => {
    const req = r.request().postDataJSON()
    if (req.operationName === 'addShareCode') {
      saves++
      if (saves === 1) return r.fulfill({ status: 409, json: { message: '중복 코드' } })
      return r.fulfill({ json: { data: { result: { item: { oid: 'abc' } } } } })
    }
    return r.fulfill({ json: { data: { records: { result: { list: [{oid:'first',code:'A',codeName:'기본'}], totalCount: 65 } } } } })
  })
  await context.route('**/adm/logout', r => r.fulfill({ contentType: 'text/html',body:'logged out' }))
  try {
    const page = await context.newPage()
    const other = await context.newPage()
    await page.clock.install()
    await Promise.all([page, other].map(async tab => {
      await tab.goto(origin + 'adm/share-code')
      await tab.locator('[data-widget][aria-busy=false]').first().waitFor()
    }))
    await page.clock.fastForward(91_000)
    for (const tab of [page,other]) {
      await tab.getByRole('button',{name:'로그인 연장'}).waitFor()
    }
    const renewed = other.waitForResponse(r => r.url().includes('/adm/api/session'))
    await page.getByRole('button',{name:'로그인 연장'}).click()
    await renewed
    for (const tab of [page,other]) {
      await tab.getByRole('button',{name:'로그인 연장'}).waitFor({state:'hidden'})

    }
    assert.deepEqual(await page.evaluate(()=>window.sent),['changed','renewed'])
    const peer=await context.newPage()
    await peer.goto(peerOrigin+'adm/share-code')
    await peer.locator('[data-widget][aria-busy=false]').first().waitFor()
    assert.notEqual(new URL(page.url()).origin,new URL(peer.url()).origin)
    const dialog = page.getByRole('dialog')
    const focusWithTab = async (target) => {
      await target.waitFor()
      for (let n = 0; n < 75; n++) {
        if (await target.evaluate(element => element === document.activeElement)) return
        await page.keyboard.press('Tab')
      }
      assert.fail('Tab으로 접근할 수 없는 항목 ' + target)
    }
    const themeValues = async () => {
      await page.locator('.panel').first().waitFor()
      return page.evaluate(() => {
        const root = getComputedStyle(document.documentElement)
        const panel = getComputedStyle(document.querySelector('.panel'))
        const current = getComputedStyle(document.querySelector('aside a[aria-current="page"]'))
        const count = getComputedStyle(document.querySelector('.panel .count'))
        return {
          selection: [current.backgroundColor, current.color],
          count: [count.backgroundColor, count.color],
          tokens: ['--card', '--bg', '--line', '--ink', '--muted', '--accent'].map(key => root.getPropertyValue(key)),
          card: panel.backgroundColor, ink: panel.color, scheme: root.colorScheme,
        }
      })
    }
    const originalTheme = await themeValues()
    assert.deepEqual(originalTheme.selection, originalTheme.count)
    await page.getByRole('button',{name:'환경설정'}).click()
    const personal = dialog.locator('details').filter({hasText:'내 프로필'})
    await personal.locator('summary').click()
    assert.ok(await personal.getByLabel(/업무 이메일/).isDisabled())
    assert.equal(await personal.getByLabel(/^이름/).count(),0)
    await personal.getByLabel(/별칭/).fill('운영자')
    await personal.getByRole('button',{ name:'저장', exact:true }).click()
    await personal.getByText('프로필을 변경했습니다.').waitFor()
    assert.equal(profile.userAlias, '운영자')
    let submitted
    await context.route('**/adm/api/hr/profile/alias-approvals', route => {
      submitted = route.request().postDataJSON()
      return route.fulfill({json:{oid:'alias-request',status:'PENDING',version:0}})
    })
    await personal.getByLabel(/별칭/).fill('변경 신청')
    await personal.getByRole('button',{name:'결재 신청',exact:true}).click()
    await personal.getByText('별칭 변경을 신청했습니다. 결재함에서 진행 상태를 확인하세요.').waitFor()
    assert.deepEqual(Object.keys(submitted).sort(), ['alias','key'])
    assert.equal(submitted.alias, '변경 신청')
    assert.match(submitted.key,/^[0-9-]{1,64}$/)
    assert.equal(profile.userAlias, '운영자')
    profileAvailable = false
    await personal.locator('summary').click()
    await dialog.locator('summary').filter({ hasText: '회사 문구 관리' }).click()
    await dialog.getByLabel('메시지 키').selectOption('action.create')
    await dialog.getByLabel('회사 문구').fill('항목 생성')
    await dialog.getByRole('button',{name:'문구 저장'}).click()
    await page.getByRole('button',{name:'항목 생성',exact:true}).waitFor()
    company = 'second'
    await page.reload()
    await page.getByRole('button',{name:'등록',exact:true}).waitFor()
    assert.equal(await page.getByText('항목 생성').count(), 0)
    company = 'dept'
    await page.reload()
    await page.getByRole('button',{name:'항목 생성',exact:true}).waitFor()
    await page.getByRole('button',{name:'환경설정'}).click()
    await dialog.locator('summary').filter({ hasText: '회사 문구 관리' }).click()
    await dialog.getByLabel('메시지 키').selectOption('action.create')
    await dialog.getByRole('button',{name:'원문 복원'}).click()
    await page.getByRole('button',{name:'등록',exact:true}).waitFor()
    assert.equal(overrides.size, 0)
    const ready = page.locator('[data-widget][aria-busy=false]').first()
    const sort = page.locator('.records th:not([aria-sort]) button:enabled').first()
    await sort.click()
    await ready.waitFor()
    const order = await page.locator('th[aria-sort]').evaluateAll(nodes =>
      nodes.map(node => [node.textContent, node.getAttribute('aria-sort')]))
    assert.ok(order.length > 0)
    await page.getByLabel('페이지 크기').selectOption('20')
    await ready.waitFor()
    await page.locator('.filters [name=code]').fill(secret)
    const destination = page.waitForRequest(req => req.isNavigationRequest() && req.url().includes('nowPage=1'))
    await page.getByRole('button',{name:'검색 상태로 다시 열기'}).click()
    const target = new URL((await destination).url())
    assert.equal(target.search, '?nowPage=1')
    await page.locator('[data-widget][aria-busy=false]').first().waitFor()
    assert.equal(await page.locator('.filters [name=code]').inputValue(), secret)
    assert.equal(await page.getByLabel('페이지 크기').inputValue(), '20')
    assert.deepEqual(await page.locator('th[aria-sort]').evaluateAll(nodes =>
      nodes.map(node => [node.textContent, node.getAttribute('aria-sort')])), order)
    assert.equal(await other.locator('.filters [name=code]').inputValue(), '')
    assert.equal(await page.evaluate(() => [location.href,JSON.stringify(history.state),JSON.stringify(sessionStorage)].join('').includes('SENSITIVE_')), false)
    assert.equal(stateRequests.length, 2)
    assert.equal(saved, undefined)
    const repeated = page.waitForRequest(req => req.url().endsWith('/graphql') &&
      req.postData().includes(secret))
    await page.locator('.filters [type=submit]').click()
    await repeated
    await ready.waitFor()
    const missing = page.waitForResponse(response => response.url().endsWith('/adm/api/profile'))
    await page.getByRole('button',{name:'환경설정'}).click()
    assert.equal((await missing).status(),404)
    assert.equal(await personal.count(),0)
    assert.equal(await dialog.locator('a').count(),0)
    await dialog.getByLabel('시간대').selectOption('Asia/Seoul')
    await dialog.getByLabel('화면 테마').selectOption('dark')
    await dialog.getByRole('button',{name:'적용'}).click()
    await page.locator('html.dark').waitFor()
    const darkTheme = await themeValues()
    assert.deepEqual(darkTheme.selection, darkTheme.count)
    assert.notEqual(darkTheme.card, originalTheme.card)
    assert.notEqual(darkTheme.ink, originalTheme.ink)
    assert.ok(darkTheme.tokens.every((entry, index) => entry !== originalTheme.tokens[index]))
    await page.getByRole('button',{name:'환경설정'}).click()
    assert.equal(await dialog.getByLabel('시간대').inputValue(),'Asia/Seoul')
    await dialog.getByRole('button',{name:'개인 설정 초기화'}).click()
    await page.locator('html:not(.dark)').waitFor()
    assert.deepEqual(await themeValues(), originalTheme)
    await page.getByRole('button',{name:'환경설정'}).click()
    assert.equal(await dialog.getByLabel('시간대').inputValue(),'')
    await page.keyboard.press('Escape')
    await dialog.waitFor({state:'hidden'})
    await page.keyboard.press('Control+k')
    const search = dialog.locator('input')
    await search.waitFor()
    assert.equal(await dialog.locator('[href="/adm/hr-user"]').count(), 0)
    assert.equal(await dialog.locator('[href="/adm/share-code"]').count(), 1)
    await focusWithTab(search)
    await page.keyboard.type('hr-user')
    assert.match(await dialog.innerText(), /검색 결과가 없습니다/)
    await search.press('ControlOrMeta+a')
    await page.keyboard.type('share-code')
    const loaded = page.waitForRequest(r => r.url()===origin+'adm/share-code')
    await search.press('Enter')
    await loaded
    await page.locator('.pager').getByRole('button',{name:'2',exact:true}).click()
    await page.locator('.pager [aria-current=page]').getByText('2',{exact:true}).waitFor()
    const create = page.getByRole('button',{name:'등록',exact:true})
    await focusWithTab(create)
    await page.keyboard.press('Enter')
    await page.getByRole('dialog',{ name: /등록/ }).waitFor()
    const code = dialog.locator('#edit-code')
    await focusWithTab(code)
    await page.keyboard.type('TEST')
    await page.keyboard.press('Tab')
    await page.keyboard.insertText('초기값')
    page.once('dialog', d => d.dismiss())
    await page.keyboard.press('Escape')
    assert.equal(await code.inputValue(), 'TEST')
    const guarded = () => page.evaluate(() => !window.dispatchEvent(new Event('beforeunload',{cancelable:true})))
    assert.equal(await guarded(), true)
    await focusWithTab(dialog.getByRole('button',{name:'원래대로'}))
    await page.keyboard.press('Enter')
    assert.equal(await code.inputValue(),'')
    assert.equal(await guarded(), false)
    await focusWithTab(dialog.locator('[type=submit]'))
    await page.keyboard.press('Enter')
    assert.ok(await dialog.getByRole('alert').count()>=2)
    assert.equal(saves,0)
    // 폼 검증의 즉시 초점과 다음 이벤트 루프에 예약한 초점 이동을 모두 마친 뒤 입력한다.
    await page.clock.runFor(32)
    await page.locator('#edit-code:focus').waitFor()
    if (process.env.NOW_VIRTUAL_READER === 'true') {
      const { readInvalidForm } = await import('./reader.mjs')
      await readInvalidForm(page)
    }
    assert.match(await code.ariaSnapshot(), /textbox "코드/)
    assert.equal(await code.getAttribute('aria-invalid'), 'true')
    assert.match(await code.evaluate(element => document.getElementById(element.getAttribute('aria-describedby'))?.innerText ?? ''), /필수 입력/)
    await page.keyboard.type('TEST')
    await page.locator('#edit-code:focus[aria-invalid=false]').waitFor()
    await page.keyboard.press('Tab')
    await page.locator('#edit-codeName:focus').waitFor()
    await page.keyboard.type('Name')
    const submit = dialog.getByRole('button',{ name:'저장' })
    await focusWithTab(submit)
    await page.keyboard.press('Enter')
    await dialog.getByText('중복 코드').waitFor()
    assert.equal(await guarded(),true)
    assert.equal(await code.inputValue(),'TEST')
    await focusWithTab(submit)
    await page.keyboard.press('Enter')
    await dialog.waitFor({state:'hidden'})
    await page.waitForFunction(() => document.activeElement?.textContent.trim() === '등록')
    assert.equal(await guarded(),false)
    assert.equal(saves,2)
    await page.locator('.pager [aria-current=page]').getByText('1',{exact:true}).waitFor()
    await page.getByRole('button',{name:'등록',exact:true}).click()
    await code.fill('OTHER')
    const logout = other.waitForRequest(r => r.url()===origin+'adm/logout')
    await other.getByLabel('로그아웃').click()
    await logout
    await page.getByRole('alert').filter({hasText:'다시 로그인'}).waitFor()
    assert.equal(await page.locator('form,aside').count(),0)
    assert.equal(await guarded(),false)
    assert.equal(saves,2)
    assert.equal(await peer.locator('aside').count(),1)
    allowed=false
    await peer.evaluate(()=>window.dispatchEvent(new Event('focus')))
    await peer.getByRole('alert').filter({hasText:'다시 로그인'}).waitFor()
    assert.equal(await peer.locator('aside').count(),0)
    await peer.close()
    allowed=true
    for (const reason of ['generation','permission']) {
      const checked = page.waitForResponse(r => r.url().includes('/adm/api/session'))
      await page.goto(origin + 'adm/share-code')
      await checked
      await page.getByRole('button',{name:'등록',exact:true}).click()
      await code.fill('NEVER_REPLAY')
      if (reason === 'generation') proof = { ...proof, generation: 'BBBB' }
      else allowed = false
      await page.evaluate(() => window.dispatchEvent(new Event('focus')))
      await page.getByRole('alert').filter({hasText:'다시 로그인'}).waitFor()
      assert.equal(await page.locator('form,aside').count(),0)
      assert.equal(await guarded(),false)
      assert.equal(saves,2)
    }
    console.log('PASS menu permissions, discard, failed save, reset, session invalidation')
  } finally {
    await context.close()
  }
  await sessionChanges(server,browser)
}

// 두 번째 탭은 시간이 충분히 남아 있다. 탭을 전환하지 않고도 첫 탭에서 감지한 상태를 반영해야 한다.
async function sessionChanges(server,browser) {
  const origin=server.resolvedUrls.local[0]
  const html=await (await fetch(origin)).text()
  for (const change of ['generation','timeout','unauthorized','revoked','one-page','sign-in','storage']) {
    const context=await browser.newContext({locale:'ko-KR'})
    context.setDefaultTimeout(4000)
    try {
      await context.clock.install()
      await context.addInitScript(fallback=>{
        window.messages=[]
        window.focusCount=0
        window.addEventListener('focus',()=>window.focusCount++)
        if(fallback) {
          Object.defineProperty(window,'BroadcastChannel',{value:undefined})
          const set=Storage.prototype.setItem
          Storage.prototype.setItem=function(key,item) {
            if(key.startsWith('now:session')) window.messages.push(item)
            return set.call(this,key,item)
          }
        } else {
          const post=BroadcastChannel.prototype.postMessage
          BroadcastChannel.prototype.postMessage=function(item) {
            if(this.name.startsWith('now:session')) window.messages.push(item)
            return post.call(this,item)
          }
        }
      },change==='storage')
      let changed=false
      let writes=0
      let peerChecks=0
      const paths={'hr-dept':'admin/adminHrDept','share-code':'admin/adminShareCode'}
      for(const [path,view] of Object.entries(paths)) {
        await context.route('**/adm/'+path,r=>r.fulfill({
          contentType:'text/html',
          body:html.replace('<head>','<head><base href="/">').replace('<div id="app"></div>',`
            <nav hidden id="allowed"><a href="/adm/share-code">코드</a><a href="/adm/hr-dept">부서</a></nav>
            <div class="now-a2ui" data-view="${view}" data-admin="/adm"></div>`),
        }))
      }
      await context.route('**/graphql',r=>{
        if (r.request().postDataJSON().query.startsWith('mutation')) writes++
        return r.fulfill({json:{data:{records:{result:{list:[],totalCount:0}}}}})
      })
      await context.route('**/adm/api/session*',r=>{
        const name=new URL(r.request().url()).searchParams.get('page')
        assert.ok(Object.hasOwn(paths,name))
        const peer=name==='share-code'
        if (changed) {
          if(peer) peerChecks++
          if (['timeout','unauthorized'].includes(change)) return r.fulfill({status:401})
          if (change==='revoked'||change==='storage'||(change==='one-page'&&!peer)) return r.fulfill({status:403})
        }
        const replacement=changed&&['generation','sign-in'].includes(change)
        return r.fulfill({json:{
          generation:replacement?'new':'previous',owner:'operator:company:42',csrfToken:'hidden',
          expiresInSeconds:peer?1200:120,
        }})
      })
      const primary=await context.newPage()
      const peer=await context.newPage()
      const open=async(tab,route)=>{
        const checked=tab.waitForResponse(r=>r.url().includes('/adm/api/session'))
        await tab.goto(origin+'adm/'+route)
        await checked
        await tab.locator('[data-widget][aria-busy=false]').first().waitFor()
      }
      await open(primary,'hr-dept')
      await open(peer,'share-code')
      await peer.getByRole('button',{name:'등록',exact:true}).click()
      await peer.locator('#edit-code').fill('INPUT_ONLY_IN_THIS_TAB')
      const baseline=await peer.evaluate(()=>{window.messages=[];return window.focusCount})
      await primary.evaluate(()=>window.messages=[])
      changed=true
      const check=peer.waitForResponse(response=>response.url().includes('/adm/api/session?page=share-code'))
      if(change==='timeout') await context.clock.fastForward(121000)
      else if(change==='sign-in') await open(primary,'hr-dept')
      else await primary.evaluate(()=>window.dispatchEvent(new Event('focus')))
      await check
      if (change!=='sign-in') await primary.getByRole('alert').filter({hasText:'다시 로그인'}).waitFor()
      if (change==='one-page') {
        assert.equal(await peer.locator('#edit-code').inputValue(),'INPUT_ONLY_IN_THIS_TAB')
      } else {
        await peer.getByRole('alert').filter({hasText:'다시 로그인'}).waitFor()
        assert.equal(await peer.locator('aside,form').count(),0)
      }
      assert.equal(await peer.evaluate(()=>window.focusCount),baseline)
      assert.deepEqual(await peer.evaluate(()=>window.messages),[])
      assert.deepEqual(await primary.evaluate(()=>window.messages),['changed'])
      assert.equal(peerChecks,1)
      assert.equal(writes,0)
      console.log('PASS session change without peer focus',change)
    } finally {
      await context.close()
    }
  }
}
