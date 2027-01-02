import assert from 'node:assert/strict'
import {readFileSync} from 'node:fs'

export async function dashboard(server,chrome){
  const page=await chrome.newPage({locale:'ko-KR'})
  page.setDefaultTimeout(10000)
  const sources=JSON.parse(readFileSync('src/data/sources.json','utf8'))
  let company='one',grants=['users','codes'],count=1234
  const calls=[]
  let failing=false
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
    count=2345
    const refresh=card('people').getByRole('button',{name:'새로고침'})
    await refresh.click()
    await refresh.click()
    await card('people').getByText('2,345',{exact:true}).waitFor()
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
    await btn('위젯 편집').click()
    company='two'
    await btn('배치 저장').click()
    await page.locator('[data-dashboard] [role=alert]').waitFor()
    assert.equal(await card('people').count(),0)
    assert.deepEqual(errors,[])
    console.log('PASS 대시보드 편집·재방문·회사 변경 거절')
  }finally{await page.close()}
}
