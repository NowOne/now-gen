import assert from 'node:assert/strict'

export async function drafts(server,browser) {
  const page=await browser.newPage({locale:'ko-KR'})
  page.setDefaultTimeout(4500)
  const origin=server.resolvedUrls.local[0]
  const url=origin+'?screen=cms-content'
  const row={oid:'content1',cntTitle:'현재 초안',cntType:'PAGE',cntBody:'원문',bodyFormat:'HTML',draftRevOid:'rev1',liveRevOid:'published'}
  const errors=[]
  let updates=0,autoSeconds=0
  let draft, contents=0, links=0
  page.on('pageerror',e=>errors.push(e.message))
  await page.route(url,async route=>{
    const html=await (await fetch(origin)).text()
    const config=JSON.stringify({'cms-content':{model:'CmsContent',schema:'1',fields:['cntTitle','cntBody'],autoSeconds}})
    return route.fulfill({contentType:'text/html',body:html.replace('<html ',"<html data-attachments='true' data-draft-policy='"+config+"' ")})
  })
  await page.route('**/graphql',route=>{
    const {operationName,variables}=route.request().postDataJSON()
    if(operationName==='addCmsContent') {
      contents++
      return route.fulfill({json:{data:{cmsContent:{item:{oid:'created',draftRevOid:'draft'}}}}})
    }
    if(operationName==='connectCmsContentTaxon') {
      assert.deepEqual(variables,{cntOid:'created',revOid:'draft',taxonOid:row.oid,sortOrder:0})
      if(++links===1) return route.fulfill({status:409,json:{message:'분류 충돌'}})
      return route.fulfill({json:{data:{cmsContentTaxon:{item:{oid:'link'}}}}})
    }
    if (!operationName.startsWith('get') && !operationName.startsWith('list')) updates++
    return route.fulfill({json:{data:{records:{result:{list:[row],totalCount:1,canGet:true,canAdd:true,canEdit:true}}}}})
  })
  const calls=[]
  await page.route('**/adm/api/drafts/*',route=>{
    const action=route.request().url().split('/').pop()
    const input=route.request().postDataJSON()
    assert.equal(input.target.oid,row.oid)
    assert.equal(input.target.model,'CmsContent')
    if(action!=='save') {
      assert.equal(input.automatic,false)
      assert.equal(input.revision,action==='list' ? 0 : draft.revision)
    }
    if(action==='list') return route.fulfill({json:draft ? [{id:draft.id,revision:draft.revision,target:draft.target}] : []})
    if(action==='restore') return route.fulfill({json:draft})
    assert.deepEqual(Object.keys(input.values).sort(),['cntBody','cntTitle'])
    calls.push(input)
    draft={id:'draft1',revision:(draft?.revision??0)+1,target:input.target,values:input.values}
    return route.fulfill({json:draft})
  })
  const dialog=page.getByRole('dialog')
  const title=dialog.locator('#edit-cntTitle')
  const open=async()=>{
    await page.goto(url)
    await page.locator('.records tbody tr').first().getByRole('button',{name:'수정'}).click()
    await title.waitFor()
  }
  const close=async()=>{
    const accept=d=>d.accept()
    page.once('dialog',accept)
    await page.keyboard.press('Escape')
    page.off('dialog',accept)
    await dialog.waitFor({state:'hidden'})
  }
  try {
    await open()
    const guarded=()=>page.evaluate(()=>!window.dispatchEvent(new Event('beforeunload',{cancelable:true})))
    await dialog.locator('input[type=file]').setInputFiles({name:'draft.txt',mimeType:'text/plain',buffer:Buffer.from('temporary')})
    assert.equal(await guarded(),true)
    page.once('dialog',d=>d.dismiss())
    await page.keyboard.press('Escape')
    assert.equal(await dialog.locator('input[type=file]').evaluate(el=>el.files.length),1)
    await dialog.getByRole('button',{name:'원래대로'}).click()
    assert.equal(await guarded(),false)
    assert.equal(await dialog.locator('input[type=file]').evaluate(el=>el.files.length),0)
    await title.fill('수동 초안')
    await dialog.getByRole('button',{name:'임시 저장',exact:true}).click()
    await dialog.getByText('임시 저장됨 · v1').waitFor()
    assert.equal(calls.length,1)
    assert.equal(calls[0].automatic,false)
    await close()
    autoSeconds=1
    await open()
    await dialog.getByRole('button',{name:'초안 복원'}).click()
    await page.waitForFunction(()=>document.querySelector('#edit-cntTitle').value==='수동 초안')
    await title.fill('자동 초안')
    await dialog.getByText('임시 저장됨 · v2').waitFor()
    assert.equal(calls.length,2)
    assert.equal(calls[1].automatic,true)
    assert.equal(calls[1].revision,1)
    assert.equal(calls[1].id,'draft1')
    await close()
    await open()
    await dialog.getByRole('button',{name:'초안 복원'}).click()
    await page.waitForFunction(()=>document.querySelector('#edit-cntTitle').value==='자동 초안')
    await close()
    row.draftRevOid='rev2'
    await open()
    await dialog.getByRole('alert').filter({hasText:'원본'}).waitFor()
    assert.equal(await title.inputValue(),'현재 초안')
    assert.equal(draft.values.cntTitle,'자동 초안')
    assert.equal(row.liveRevOid,'published')
    assert.equal(updates,0)
    await page.keyboard.press('Escape')
    await page.goto(origin+'?screen=share-group')
    await page.locator('.branch').first().getByRole('button',{name:'작업'}).click()
    await dialog.getByRole('button',{name:'수정'}).click()
    await dialog.locator('#edit-groupName').fill('변경')
    assert.equal(await guarded(),true)
    page.once('dialog',d=>d.dismiss())
    await page.keyboard.press('Escape')
    assert.equal(await dialog.locator('#edit-groupName').inputValue(),'변경')
    await dialog.getByRole('button',{name:'원래대로'}).click()
    assert.equal(await guarded(),false)
    await page.keyboard.press('Escape')
    await page.goto(origin+'?screen=cms-content-taxon')
    await page.evaluate(()=>{document.documentElement.dataset.solutionViews=JSON.stringify({'cms-content-taxon':{saveMode:'staged'}})})
    await page.locator('.branch-title').first().click()
    await page.locator('[data-widget=Grid_CmsContent]').getByRole('button',{name:'등록',exact:true}).click()
    await dialog.locator('#edit-cntTitle').fill('단계 저장')
    await dialog.locator('#edit-cntBody').fill('본문')
    await dialog.getByRole('button',{name:'저장',exact:true}).click()
    await dialog.getByText('분류 충돌').waitFor()
    assert.equal(contents,1)
    assert.equal(links,1)
    assert.equal(await dialog.locator('#edit-cntTitle').isDisabled(),true)
    await dialog.getByRole('button',{name:'분류 연결 재시도'}).click()
    await dialog.waitFor({state:'hidden'})
    assert.equal(contents,1)
    assert.equal(links,2)
    assert.deepEqual(errors,[])
    console.log('PASS isolated CMS editor drafts, manual, automatic, revision conflict')
  } finally {await page.close()}
}
