import assert from 'node:assert/strict'

export async function conditionalForm(server, chrome) {
  const page = await chrome.newPage({locale:'ko-KR'})
  page.setDefaultTimeout(5000)
  const row = {oid:'a',codeType:'JOB',code:'A',codeName:'original',codeNote:'보존',sortOrder:1,itemStatus:'ENABLED'}
  const writes=[]
  let denied = false
  const test = {field:'code',equals:'ABC'}
  const form = {model:'ShareCode',mode:'partial',order:['code'],rules:{
    codeNote:{visible:{field:'code',equals:'HIDE',not:true},enabled:test,required:test},
    codeName:{calculate:{op:'concat',from:['codeType','code'],separator:'-'}}
  }}
  await page.addInitScript(form => {
    new MutationObserver((_,observer)=>{
      if(!document.documentElement)return
      document.documentElement.dataset.solutionViews=JSON.stringify({'share-code':{form}})
      observer.disconnect()
    }).observe(document,{childList:true})
  },form)
  await page.route('**/graphql', route=>{
    const {operationName:name,variables} = route.request().postDataJSON()
    if (denied && name === 'getShareCode') return route.fulfill({status:403})
    if(name==='editShareCode'||name==='addAmPermSubject')writes.push(variables.input)
    if(name==='editShareCode')Object.assign(row,variables.input)
    const list = name==='listWithPageShareCode' ? [row] :
      name==='listWithPageAmPermSubject' ? [] : [{oid:'one',groupName:'그룹',permName:'권한'}]
    return route.fulfill({json:{data:{records:{item:row,result:{list,totalCount:list.length}}}}})
  })
  try {
    const base = server.resolvedUrls.local[0]+'?screen='
    await page.goto(base+'share-code')
    await page.getByRole('button',{name:'수정',exact:true}).first().click()
    const note = page.locator('#edit-codeNote')
    await note.waitFor()
    assert.ok(await note.isDisabled())
    await page.locator('#edit-code').fill('ABC')
    assert.equal(await note.getAttribute('aria-required'),'true')
    await note.fill('')
    const save = page.getByRole('dialog').getByRole('button',{name:'저장',exact:true})
    await save.click()
    await page.locator('#edit-error-codeNote').waitFor()
    assert.equal(writes.length,0)
    await page.locator('#edit-code').fill('HIDE')
    await note.waitFor({state:'hidden'})
    await save.click()
    await page.getByText('JOB-HIDE',{exact:true}).waitFor()
    assert.equal(writes[0].codeNote,'보존')
    assert.equal(writes[0].clearCodeNote,undefined)
    assert.equal(writes[0].codeName,'JOB-HIDE')
    denied = true
    await page.goto(base+'share-code')
    await page.getByRole('button',{name:'수정',exact:true}).first().click()
    await page.getByRole('dialog').getByRole('alert').waitFor()
    assert.equal(await page.locator('#edit-codeNote').count(),0)
    assert.equal(writes.length,1)
    await page.goto(base+'am-perm-subject')
    await page.locator('[data-widget=SimpleTree_ShareGroup] [data-oid]').first().click()
    await page.locator('[data-widget=List_AmPerm] [data-oid]').first().click()
    await page.locator('[data-widget=Grid_AmPermSubject]').getByRole('button',{name:'등록',exact:true}).click()
    const type = page.locator('#edit-subjectType')
    await type.selectOption('ATTR')
    await page.locator('#edit-subjectOid').waitFor({state:'hidden'})
    await type.selectOption('GROUP')
    assert.equal(await page.locator('#edit-subjectOid').inputValue(),'')
    await type.selectOption('ATTR')
    await save.click()
    await page.getByRole('dialog').waitFor({state:'hidden'})
    assert.equal(writes[1].subjectOid,'ATTR')
    assert.equal(writes[1].subjectName,'ATTR')
  } catch (error) {
    console.error((await page.locator('body').innerText()).slice(-390))
    throw error
  } finally { await page.close() }
}
