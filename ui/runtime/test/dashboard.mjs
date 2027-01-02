import assert from 'node:assert/strict'
import {readFileSync} from 'node:fs'

export async function dashboard(server,chrome){
  const page=await chrome.newPage({locale:'ko-KR'})
  page.setDefaultTimeout(10000)
  const sources=JSON.parse(readFileSync('src/data/sources.json','utf8'))
  let company='one',grants=['users','codes'],count=1234
  let failing=false
  const errors=[]
  page.on('pageerror',e=>errors.push(e.message))
  await page.route('**/api/session',r=>r.fulfill({json:{owner:'me:'+company+':1',clientOid:'web',generation:'g'}}))
  await page.route('**/api/a2ui/catalog',r=>r.fulfill({json:{dataSources:Object.fromEntries(grants.map(k=>[k,sources[k]]))}}))
  await page.route('**/api/a2ui/commands',r=>r.fulfill({json:grants.map(k=>sources[k].access)}))
  await page.route('**/graphql',r=>failing&&r.request().postDataJSON().operationName===sources.users.operation?
    r.fulfill({status:503}):r.fulfill({json:{data:{records:{result:{list:[],totalCount:count}}}}}))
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
    company='two'
    await btn('배치 저장').click()
    await page.locator('[data-dashboard] [role=alert]').waitFor()
    assert.equal(await card('people').count(),0)
    assert.deepEqual(errors,[])
    console.log('PASS 대시보드 편집·재방문·회사 변경 거절')
  }finally{await page.close()}
}
