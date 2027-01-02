import assert from 'node:assert/strict'
import {readFileSync} from 'node:fs'

export async function dashboard(server,chrome){
  const page=await chrome.newPage({locale:'ko-KR'})
  page.setDefaultTimeout(10000)
  const sources=JSON.parse(readFileSync('src/data/sources.json','utf8'))
  let company='one',grants=['users','codes'],count=1234
  const calls=[]
  let failing=false,denied=false
  await page.route('**/api/notices',r=>r.fulfill({json:[{title:'내 알림'}]}))
  await page.route('**/api/approval/list',r=>denied?r.fulfill({status:403}):r.fulfill({json:{enabled:true,items:[{action:'권한 신청'}]}}))
  const errors=[]
  page.on('pageerror',e=>errors.push(e.message))
  await page.route('**/api/session',r=>r.fulfill({json:{owner:'me:'+company+':1',clientOid:'web',generation:'g'}}))
  await page.route('**/api/a2ui/catalog',r=>r.fulfill({json:{dataSources:Object.fromEntries(grants.map(k=>[k,sources[k]]))}}))
  await page.route('**/api/a2ui/commands',r=>r.fulfill({json:grants.map(k=>sources[k].access)}))
  await page.route('**/graphql',r=>{
    const {operationName:name,variables}=r.request().postDataJSON()
    calls.push({name,columns:variables?.searchParam?.columnList})
    if(failing&&name===sources.users.operation)return r.fulfill({status:503})
    const list=name===sources.departments.operation?[{oid:'d1',groupName:'개발팀'}]:
      name===sources.members.operation?[{oid:'m1',userName:'김직원'}]:[]
    return r.fulfill({json:{data:{records:{result:{list,totalCount:count}}}}})
  })
  const btn=name=>page.getByRole('button',{name,exact:true})
  const card=id=>page.locator('[data-widget="'+id+'"]')
  const open=async()=>{
    await page.evaluate(()=>{
      document.documentElement.dataset.languageOwner='me'
      document.documentElement.dataset.clientOid='web'
      let el=document.getElementById('server-val-id')
      if(!el){el=document.createElement('div');el.id='server-val-id';document.body.append(el)}
      el.dataset.company='one'
    })
    await btn('대시보드').click()
  }
  try{
    await page.goto(server.resolvedUrls.local[0]+'?screen=share-code')
    await open()
    await card('people').getByText('1,234',{exact:true}).waitFor()
    await card('people').locator('time').waitFor()
    const initial=await card('people').elementHandle()
    await btn('업무 현황').click()
    assert.ok(await initial.evaluate(el=>el.isConnected))
    await card('codes').locator('time').waitFor()
    count=2000
    await page.evaluate(()=>{
      window.requestActivity=0
      window.addEventListener('now:session-active',()=>window.requestActivity++)
      window.dispatchEvent(new CustomEvent('now:widget-refresh',{detail:'people'}))
    })
    await card('people').getByText('2,000',{exact:true}).waitFor()
    assert.equal(await page.evaluate(()=>window.requestActivity),0)
    count=2345
    const refresh=card('people').getByRole('button',{name:'새로고침'})
    await refresh.click()
    await refresh.click()
    await card('people').getByText('2,345',{exact:true}).waitFor()
    assert.ok(await page.evaluate(()=>window.requestActivity>0),'대기 후 수동 갱신 활동')
    failing=true
    await refresh.click()
    await card('people').getByText(/이전 결과/).waitFor()
    assert.match(await card('people').innerText(),/2,345/)
    await card('codes').getByRole('button',{name:'새로고침'}).click()
    await card('people').getByText(/자동 갱신 중단/).waitFor({timeout:25000})
    assert.equal(await card('codes').getByRole('alert').count(),0)
    failing=false
    count=3456
    await refresh.click()
    await card('people').getByText('3,456',{exact:true}).waitFor()
    grants=['codes']
    await refresh.click()
    await card('people').getByText(/자동 갱신 중단/).waitFor()
    assert.doesNotMatch(await card('people').innerText(),/3,456/)
    grants=['codes','users']
    count=1234
    assert.equal(await card('members').count(),0)
    await btn('위젯 편집').click()
    await page.getByLabel('공통 코드',{exact:true}).uncheck()
    await btn('배치 저장').click()
    await card('codes').waitFor({state:'detached'})
    await page.reload()
    await open()
    await card('people').getByText('1,234',{exact:true}).waitFor()
    assert.equal(await card('codes').count(),0)
    await btn('위젯 편집').click()
    assert.ok(await page.getByLabel('사용자 수',{exact:true}).isDisabled())
    await btn('공통 코드 복원').click()
    await btn('배치 저장').click()
    await card('codes').waitFor()
    await btn('위젯 편집').click()
    await page.getByLabel('공통 코드 위치').fill('1')
    await btn('배치 저장').click()
    await btn('위젯 편집').waitFor()
    assert.notEqual(await card('codes').locator('..').getAttribute('data-position'),await card('people').locator('..').getAttribute('data-position'))
    await btn('위젯 편집').click()
    await btn('전체 복원').click()
    await btn('배치 저장').click()
    await btn('위젯 편집').waitFor()
    grants=['users','departments','members','codes']
    await page.evaluate(()=>{for(const k of Object.keys(sessionStorage))if(k.startsWith('now.widgets.'))sessionStorage.removeItem(k)})
    await page.reload()
    await open()
    const department=card('departments').getByText(/개발팀/)
    await department.click()
    await card('members').getByText(/김직원/).waitFor()
    calls.length=0
    await page.locator('[data-dashboard] input[name=name]').fill('김직원')
    await btn('조건 적용').click()
    await card('members').getByText(/김직원/).waitFor()
    await card('people').locator('time').waitFor()
    await btn('조건 적용').click()
    assert.equal(calls.filter(c=>c.name===sources.departments.operation).length,0)
    const links=calls.filter(c=>c.name===sources.members.operation)
    assert.equal(links.length,1)
    assert.deepEqual(links[0].columns.map(c=>c.keyword),['d1','김직원'])
    assert.equal(await department.getAttribute('aria-pressed'),'true')
    grants=['users','members','codes']
    calls.length=0
    await page.locator('[data-dashboard] input[name=name]').fill('새이름')
    await btn('조건 적용').click()
    await department.waitFor({state:'detached'})
    assert.equal(calls.filter(c=>c.name===sources.members.operation).length,0)
    assert.equal(await card('members').count(),0)
    await card('codes').locator('time').waitFor()
    company='two'
    await card('people').getByRole('button',{name:'새로고침'}).click()
    await page.locator('[data-dashboard] > [role=alert]').waitFor()
    assert.equal(await page.locator('[data-dashboard] [data-widget]').count(),0)
    company='one'
    grants=['users','departments','members','codes']
    await page.keyboard.press('Escape')
    await open()
    await btn('나의 업무').click()
    await card('links').getByRole('link').first().waitFor()
    assert.equal(await card('approval').count()+await card('notices').count(),0)
    await page.keyboard.press('Escape')
    await page.evaluate(()=>{
      const allowed=document.createElement('div')
      allowed.id='allowed'
      allowed.hidden=true
      const anchor=document.createElement('a')
      anchor.href='/adm/approval-inbox'
      allowed.append(anchor)
      document.body.append(allowed)
      Object.assign(document.documentElement.dataset,{
        notices:'true',companyViews:JSON.stringify({announcements:['새 공지'],agenda:[{date:'2027-01-02',title:'정기 점검'}]}),
        roleViews:JSON.stringify({dashboards:[{id:'work',title:'역할별 업무'}]})
      })
    })
    await open()
    await btn('역할별 업무').click()
    await card('approval').getByText('권한 신청').waitFor()
    await card('notices').getByText('내 알림').waitFor()
    await card('announcements').getByText('새 공지').waitFor()
    await card('agenda').getByText(/정기 점검/).waitFor()
    for(const [width,columns] of [[1280,3],[768,2],[390,1],[320,1]]){
      await page.setViewportSize({width,height:800})
      const grid=page.locator('.widget-grid')
      assert.equal(await grid.evaluate(e=>getComputedStyle(e).gridTemplateColumns.split(' ').length),columns)
      assert.ok(await grid.evaluate(e=>e.scrollWidth<=e.clientWidth+1))
    }
    await page.setViewportSize({width:1280,height:800})
    await btn('위젯 편집').click()
    await page.getByLabel('결재 대기 너비').selectOption('2')
    await btn('배치 저장').click()
    await btn('위젯 편집').waitFor()
    const saved=()=>page.evaluate(()=>Object.entries(sessionStorage).filter(([k])=>k.startsWith('now.widgets.')))
    const snapshot=await saved()
    assert.ok(snapshot.some(([,v])=>JSON.parse(v).approval?.width===2))
    denied=true
    await card('approval').getByRole('button',{name:'새로고침'}).click()
    await card('approval').getByRole('alert').waitFor()
    assert.doesNotMatch(await card('approval').innerText(),/권한 신청/)
    await btn('위젯 편집').click()
    await page.getByLabel('결재 대기 너비').selectOption('3')
    await btn('배치 저장').click()
    await page.locator('[data-dashboard] > [role=alert]').waitFor()
    assert.deepEqual(await saved(),snapshot)
    await page.keyboard.press('Escape')
    await open()
    await btn('업무 현황').click()
    await btn('위젯 편집').click()
    company='two'
    await btn('배치 저장').click()
    await page.locator('[data-dashboard] [role=alert]').waitFor()
    assert.equal(await card('people').count(),0)
    assert.deepEqual(errors,[])
    console.log('PASS 대시보드 편집·재방문·회사 변경 거절')
  }finally{await page.close()}
}
