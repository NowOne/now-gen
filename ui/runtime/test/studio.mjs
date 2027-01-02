import assert from 'node:assert/strict'

export async function studio(server,browser) {
  const page = await browser.newPage({locale:'ko-KR'})
  page.setDefaultTimeout(4500)
  const origin=server.resolvedUrls.local[0]
  const html=await (await fetch(origin)).text()
  let client='a'
  let revision=0
  let published
  let draft
  const template = { title:'공통 코드',layout:{ layout:'A2GridLayout',primary:'Grid_ShareCode',dialogs:[] },
    widgets:[{ id:'Grid_ShareCode',component:'A2GridUI',kind:'Grid',entity:'ShareCode'}] }
  await page.route('**/adm/share-code',route=>route.fulfill({
    contentType:'text/html',
    body:html.replace('<head>', '<head><base href="/">').replace('<html ', '<html data-studio-ai="true" data-client-oid="'+client+'" ')
      .replace('<div id="app"></div>',`<nav hidden id="allowed"><a href="/adm/share-code">코드</a></nav>
      <div class="now-a2ui" data-view="admin/adminShareCode" data-admin="/adm"></div>`),
  }))
  await page.route('**/adm/api/session*',route=>route.fulfill({json:{
    owner:'user:company:1',generation:'session',clientOid:client,theme:client==='a'?'dark':'light',layout:client==='a'?'compact':'expanded',
  }}))
  await page.route('**/graphql',route=>route.fulfill({json:{data:{records:{result:{list:[],totalCount:0}}}}}))
  await page.route('**/adm/api/a2ui/**',route=>{
    const path = new URL(route.request().url())
    if(path.pathname.endsWith('/favorites'))return route.fulfill({json:{favorites:[],recent:[],recording:false}})
    if (path.pathname.endsWith('/manage')) return route.fulfill({json:[]})
    const {spec} = route.request().postDataJSON()
    if (!spec.title || spec.widgets[0].entity!=='ShareCode') return route.fulfill({status:400,json:{message:'허용되지 않은 화면'}})
    if (path.pathname.endsWith('/validate')) return route.fulfill({status:204})
    if (path.searchParams.get('draft')==='true') draft=spec
    else published=spec
    return route.fulfill({json:{revision:++revision}})
  })
  try {
    await page.goto(origin+'adm/share-code')
    await page.locator('html.dark .shell.toggle').waitFor()
    await page.getByRole('button',{name:'화면 테마'}).click()
    await page.reload()
    await page.locator('html:not(.dark) .shell.toggle').waitFor()
    client='b'
    await page.reload()
    await page.locator('html:not(.dark) .shell:not(.toggle)').waitFor()
    await page.locator('[data-view-settings] summary').click()
    const mode = page.getByLabel('현재 보기')
    await page.getByLabel('개인 보기 이름').fill('내 코드')
    await page.getByRole('button',{name:'개인 보기 저장'}).click()
    await page.getByRole('heading',{name:'내 코드'}).first().waitFor()
    for(const value of ['standard','shared','role']) {
      await mode.selectOption(value)
      await page.getByRole('heading',{name:'공통 코드'}).first().waitFor()
      assert.equal(await page.getByRole('button',{name:'개인 보기 저장'}).count(),0)
    }
    await mode.selectOption('personal')
    await page.getByRole('heading',{name:'내 코드'}).first().waitFor()
    await page.getByRole('button',{name:'개인 보기 초기화'}).click()
    await page.locator('[data-view-settings] summary').click()
    await page.getByRole('button',{name:'화면 관리'}).click()
    await page.getByLabel('Page URL').fill('demo')
    await page.getByLabel('화면 제목').fill('검토용')
    const json=page.getByLabel('Page JSON')
    const button = name=>page.getByRole('button',{name,exact:true})
    const saved = async name=>{
      const response=page.waitForResponse(r=>r.url().includes('/a2ui/pages/demo'))
      await button(name).click()
      await response
    }
    await button('적용').click()
    await page.locator('h1').filter({hasText:'검토용'}).waitFor()
    await saved('임시 저장')
    assert.equal(draft.title,'검토용')
    assert.equal(published,undefined)
    await saved('게시')
    assert.deepEqual(published,draft)
    const visual=published
    for(const mode of ['JSON','AI']) {
      await page.getByLabel('입력 방식').selectOption(mode)
      await json.fill(JSON.stringify({...template,title:'검토용'}))
      await saved('게시')
      assert.deepEqual(published,visual)
      await json.fill(JSON.stringify({...template,widgets:[{...template.widgets[0],entity:'HrUser'}]}))
      await button('게시').click()
      await page.getByRole('alert').first().waitFor()
      assert.deepEqual(published,visual)
    }
    await page.getByLabel('입력 방식').selectOption('Express')
    await json.fill('root = Column(children=[title,body])\ntitle = Text(text=$/title)\nbody = Column(children=[Grid_ShareCode])\nGrid_ShareCode = A2GridUI(kind="Grid", entity="ShareCode")')
    await saved('게시')
    const express=published
    assert.equal(express.surface.version,'1.0')
    await page.getByLabel('입력 방식').selectOption('JSON')
    await json.fill(JSON.stringify(express.surface))
    await saved('게시')
    assert.deepEqual(published,express)
    console.log('PASS client defaults, visual, JSON, AI and official Express studio')
  } finally { await page.close() }
}
