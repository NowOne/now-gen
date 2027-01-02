import assert from 'node:assert/strict'

export async function palette(server,chrome){
  const page=await chrome.newPage({locale:'ko-KR'})
  page.setDefaultTimeout(5000)
  let allowed=true,checks=0
  const writes=[]
  await page.route('**/graphql',route=>{
    const body=route.request().postDataJSON()
    if(body.query.startsWith('mutation'))writes.push(body.variables.input)
    return route.fulfill({json:{data:{records:{result:{list:[],totalCount:0},item:{oid:'one'}}}}})
  })
  await page.route('**/api/a2ui/commands*',route=>{
    checks++
    const paths=new URLSearchParams(route.request().postData()).getAll('access')
    return route.fulfill({json:allowed?paths.filter(value=>value==='GQL:ShareCodeMutation.add'):[]})
  })
  try{
    await page.goto(server.resolvedUrls.local[0]+'?screen=share-code')
    await page.getByRole('button',{name:'등록',exact:true}).first().waitFor()
    const dialog=page.getByRole('dialog')
    const item=dialog.locator('button[data-palette]').filter({hasText:'등록'})
    await page.keyboard.press('Control+k')
    await dialog.locator('input').fill('등록')
    await item.waitFor()
    assert.equal(await dialog.locator('button[data-palette]').count(),1)
    allowed=false
    await item.click()
    await dialog.getByRole('alert').waitFor()
    assert.equal(writes.length,0)
    assert.equal(await page.locator('#edit-code').count(),0)
    await page.keyboard.press('Escape')
    await dialog.waitFor({state:'hidden'})
    allowed=true
    await page.keyboard.press('Meta+k')
    await dialog.locator('input').fill('등록')
    await item.waitFor()
    await dialog.locator('input').press('Enter')
    await page.locator('#edit-code').fill('ABC')
    await page.locator('#edit-codeName').fill('등록 확인')
    assert.equal(writes.length,0)
    await dialog.getByRole('button',{name:'저장',exact:true}).click()
    await dialog.waitFor({state:'hidden'})
    assert.equal(writes.length,1)
    assert.equal(writes[0].code,'ABC')
    assert.ok(checks>=4)
  }finally{await page.close()}
}
