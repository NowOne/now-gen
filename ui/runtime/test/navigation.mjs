import assert from 'node:assert/strict'

export async function navigation(server,browser) {
  const context=await browser.newContext({locale:'ko-KR'})
  context.setDefaultTimeout(5000)
  const origin=server.resolvedUrls.local[0]
  const html=await (await fetch(origin)).text()
  const screens={'share-code':'admin/adminShareCode','hr-dept':'admin/adminHrDept'}
  const views={'share-code':{navigation:{previous:'hr-user',next:'hr-dept',tab:'hr-dept'}},
    'hr-dept':{navigation:{previous:'share-code'}}}
  for(const [route,view] of Object.entries(screens)) {
    await context.route('**/adm/'+route,req=>req.fulfill({contentType:'text/html',body:
      html.replace('<head>', '<head><base href="/">').replace('<html ',`<html data-solution-views='${JSON.stringify(views)}' `)
        .replace('<div id="app"></div>',`<nav hidden id="allowed"><a href="/adm/share-code">코드</a><a href="/adm/hr-dept">부서</a></nav>
        <div class="now-a2ui" data-view="${view}" data-admin="/adm"></div>`)}))
  }
  await context.route('**/adm/api/session*',req=>req.fulfill({json:{generation:'1',owner:'a:b:1'}}))
  const paths=[]
  await context.route('**/adm/api/a2ui/pageinfo*',req=>{
    const path=new URL(req.request().url()).searchParams.get('path')
    paths.push(path)
    return req.fulfill({json:{kind:'a2ui-page',version:1,view:screens[path.split('/').pop()]}})
  })
  const reads=[]
  await context.route('**/graphql',req=>{
    const {operationName,variables}=req.request().postDataJSON()
    reads.push({operationName,variables})
    const list=[{oid:'row1',groupName:'본사',groupType:'DEPT',code:'ONE',codeName:'테스트',unexpected:'NEVER'}]
    return req.fulfill({json:{data:{records:{result:{list,totalCount:1}}}}})
  })
  const page=await context.newPage()
  const go=label=>page.getByRole('link',{name:label})
  try {
    await page.goto(origin+'adm/share-code')
    await page.locator('[data-widget=Grid_ShareCode] tbody tr').first().waitFor()
    const steps=page.locator('nav[data-steps]')
    assert.equal(await steps.getByText(/이전 단계/).count(),0)
    const popup=page.waitForEvent('popup')
    await go(/새 탭/).click()
    const related=await popup
    await related.waitForURL(origin+'adm/hr-dept')
    assert.equal(await related.evaluate(()=>window.opener===null),true)
    await related.close()
    await go(/다음 단계/).evaluate(a=>a.href+='?unexpected=NEVER')
    await go(/다음 단계/).click()
    const tree=page.locator('.branch').first()
    await tree.waitFor()
    assert.deepEqual(paths,['/adm/hr-dept'])
    await tree.locator('.branch-title').click()
    assert.equal(await tree.getAttribute('data-selected'),'true')
    await tree.getByRole('button',{name:'작업'}).click()
    await page.getByRole('button',{name:'그룹 속성'}).click()
    await page.locator('[data-widget=InputGrid_HrGroupMeta][aria-busy=false]').waitFor()
    const meta=reads.find(entry=>entry.operationName==='listWithPageHrGroupMeta')
    assert.ok(JSON.stringify(meta.variables).includes('row1'))
    assert.equal(JSON.stringify(meta.variables).includes('NEVER'),false)
    await page.keyboard.press('Escape')
    await go(/이전 단계/).click()
    await page.locator('[data-widget=Grid_ShareCode] tbody tr').first().waitFor()
    assert.deepEqual(paths,['/adm/hr-dept','/adm/share-code'])
    await page.locator('aside a[href="/adm/hr-dept"]').evaluate(a=>a.click())
    await tree.waitFor()
    assert.equal(page.url(),origin+'adm/hr-dept')
    console.log('PASS registered menu, step, new tab, inline selection and bound panel')
  } finally { await context.close() }
}
