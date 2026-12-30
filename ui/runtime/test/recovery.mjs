import assert from 'node:assert/strict'

// 재로그인은 다른 탭에서 완료한 것으로 가정한다. 세션·HTML·원본 응답은 독립적으로 바꾼다.
export async function recovery(server,browser) {
  const page=await browser.newPage({locale:'ko-KR'})
  page.setDefaultTimeout(3500)
  await page.clock.install()
  const origin=server.resolvedUrls.local[0]
  const url=origin+'adm/share-code'
  const html=await (await fetch(origin)).text()
  const row={oid:'c',code:'JOB',codeType:'JOB',codeName:'원본',codeNote:'유지',updateTime:10}
  let mode='MEMORY',generation=1,user='u',company='co',client='one',allowed=true,writes=0
  await page.route(url, route=>{
    const config=JSON.stringify({'share-code':{model:'ShareCode',schema:'1',fields:['codeName','codeNote'],resume:mode,restoreFields:['codeName']}})
    return route.fulfill({contentType:'text/html',body:html.replace('<head>', `<head><base href="/"><meta name="_csrf" content="csrf${generation}"><meta name="_csrf_header" content="X-CSRF">`)
      .replace('<html ',`<html data-language-owner="${user}" data-client-oid="${client}" data-draft-policy='${config}' `)
      .replace('<div id="app"></div>',`<nav hidden id="allowed"><a href="/adm/share-code">코드</a></nav>
        <div id="server-val-id" data-company="${company}"></div>
        <div class="now-a2ui" data-view="admin/adminShareCode" data-admin="/adm"></div>`)})
  })
  await page.route('**/adm/api/session*',route=>{
    assert.equal(new URL(route.request().url()).searchParams.get('page'),'share-code')
    return allowed?route.fulfill({json:{owner:user+':'+company+':'+generation,clientOid:client,
      generation:String(generation),expiresInSeconds:120}}):route.fulfill({status:403})
  })
  await page.route('**/adm/api/messages/*',route=>route.fulfill({json:{company,messages:{}}}))
  await page.route('**/adm/api/drafts/list',route=>route.fulfill({json:[]}))
  await page.route('**/graphql',route=>{
    if(route.request().postDataJSON().operationName==='editShareCode') writes++
    return route.fulfill({json:{data:{records:{result:{list:[row],totalCount:1}}}}})
  })
  const name=page.locator('#edit-codeName')
  const note=page.locator('#edit-codeNote')
  const edit=()=>page.locator('.records tbody tr').first().getByRole('button',{name:'수정'}).click()
  const button=label=>page.getByRole('button',{name:label,exact:true})
  async function expire() {
    await page.goto(url)
    await edit()
    await name.fill('허용 입력')
    await note.fill('별도 입력')
    await page.clock.fastForward(121000)
    await page.getByRole('alert').filter({hasText:'다시 로그인'}).waitFor()
    assert.equal(await page.locator('form,aside').count(),0)
    assert.equal(await page.evaluate(()=>JSON.stringify([sessionStorage,localStorage,history.state]).includes('허용 입력')),false)
    generation++
  }
  try {
    for (const policy of ['MEMORY','AUTO','CUSTOM']) {
      mode=policy
      await expire()
      await button('재로그인 확인').click()
      await edit()
      assert.equal(await name.inputValue(),'원본')
      await button('만료 전 입력 복원').click()
      await page.waitForFunction(()=>document.querySelector('#edit-codeName').value==='허용 입력')
      assert.equal(await note.inputValue(),policy==='CUSTOM'?'유지':'별도 입력')
      assert.equal(await page.locator('meta[name="_csrf"]').getAttribute('content'),'csrf'+generation)
      assert.equal(await button('만료 전 입력 복원').count(),0)
      await button('원래대로').click()
    }
    for (const deny of ['user','company','client','permission','version']) {
      user='u';company='co';client='one';allowed=true
      await expire()
      if(deny==='user') user='other'
      if(deny==='company') company='other'
      if(deny==='client') client='other'
      if(deny==='permission') allowed=false
      if(deny==='version') row.updateTime++
      await button('재로그인 확인').click()
      if(deny==='version') {
        await edit()
        await page.getByText(/원본 버전이 변경/).waitFor()
        assert.equal(await name.inputValue(),'원본')
      } else {
        await page.getByText(/확인할 수 없습니다/).waitFor()
        assert.equal(await page.locator('form,aside').count(),0)
      }
      assert.equal(await button('만료 전 입력 복원').count(),0)
    }
    for(const policy of ['NONE','DRAFT']) {
      mode=policy
      await expire()
      assert.equal(await button('재로그인 확인').count(),0)
    }
    assert.equal(writes,0)
    console.log('PASS memory, custom, auto, none, draft, authorization and version checks')
  } finally {await page.close()}
}
