import assert from 'node:assert/strict'

export async function editPage(server, chrome, options) {
  const page=await chrome.newPage({locale:'ko-KR'})
  page.setDefaultTimeout(4500)
  const row={oid:'a',codeType:'JOB',code:'A',codeName:'원본',codeNote:'보존',sortOrder:1,itemStatus:'ENABLED',updateTime:10}
  const writes=[]
  let denied=false
  await page.route('**/graphql',route=>{
    const {operationName,variables}=route.request().postDataJSON()
    if(denied && operationName==='getShareCode')return route.fulfill({status:403})
    if(operationName==='editShareCode'){writes.push(variables.input);Object.assign(row,variables.input)}
    return route.fulfill({json:{data:{records:{item:row,result:{list:[row],totalCount:1}}}}})
  })
  await page.goto(server.resolvedUrls.local[0]+'?screen=share-code')
  const edit=page.getByRole('button',{name:'수정',exact:true}).first()
  await edit.waitFor()
  await page.evaluate(options=>{
    const marker=document.getElementById('server-val-id')??document.body.appendChild(document.createElement('div'))
    marker.id='server-val-id'
    marker.dataset.company='A'
    Object.assign(document.documentElement.dataset,{languageOwner:'u',clientOid:'client',solutionViews:JSON.stringify({
      'share-code':{form:{model:'ShareCode',mode:'partial',order:['code'],...options}}
    })})
  },options)
  const button=name=>page.getByRole('dialog').getByRole('button',{name,exact:true})
  await edit.click()
  await page.locator('#edit-code').waitFor()
  return {page,button,edit,writes,deny:()=>{denied=true}}
}

export async function formEditing(server,chrome) {
  const {page,button,edit,writes}=await editPage(server,chrome,{history:{limit:2,fields:['codeName','codeNote']}})
  try {
    const input=page.locator('#edit-codeName')
    const undo=button('실행 취소')
    await undo.waitFor()
    await page.locator('#edit-code').fill('B')
    await button('원래대로').click()
    await input.fill('초기화 후')
    await undo.click()
    assert.equal(await input.inputValue(),'원본')
    await input.fill('하나')
    await input.fill('둘')
    await input.selectText()
    await input.focus()
    await input.press('Control+a')
    await page.keyboard.insertText('붙여넣은 전체 문장')
    await undo.click()
    assert.equal(await input.inputValue(),'둘')
    await undo.click()
    assert.equal(await input.inputValue(),'하나')
    assert.ok(await undo.isDisabled())
    await button('다시 실행').click()
    assert.equal(await input.inputValue(),'둘')
    await input.fill('저장본')
    assert.ok(await button('다시 실행').isDisabled())
    await button('저장').click()
    await input.waitFor({state:'hidden'})
    assert.equal(writes.at(-1).codeName,'저장본')
    await edit.click()
    await undo.waitFor()
    assert.ok(await undo.isDisabled())
    await input.fill('다른 회사')
    await page.evaluate(()=>{document.getElementById('server-val-id').dataset.company='B'})
    await undo.click()
    assert.equal(await input.inputValue(),'다른 회사')
  } finally {await page.close()}
}
