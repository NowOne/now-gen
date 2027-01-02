import assert from 'node:assert/strict'

export async function shortcuts(server,chrome) {
  const page=await chrome.newPage({locale:'ko-KR'})
  page.setDefaultTimeout(4500)
  await page.route('**/graphql',route=>route.fulfill({json:{data:{records:{result:{list:[],totalCount:0}}}}}))
  await page.addInitScript(()=>{
    new MutationObserver((_,o)=>{
      if(!document.documentElement)return
      document.documentElement.dataset.solutionViews=JSON.stringify({'share-code':{shortcuts:{help:'j'}}})
      o.disconnect()
    }).observe(document,{childList:true})
  })
  try{
    await page.goto(server.resolvedUrls.local[0]+'?screen=share-code')
    await page.locator('[data-widget]').first().waitFor()
    const fire=options=>page.evaluate(options=>document.body.dispatchEvent(new KeyboardEvent('keydown',{bubbles:true,cancelable:true,...options})),options)
    assert.ok(await fire({key:'k',ctrlKey:true,isComposing:true}))
    assert.ok(await fire({key:'l',metaKey:true}))
    assert.ok(await fire({key:'k',ctrlKey:true,altKey:true}))
    const dialog=page.getByRole('dialog')
    await page.keyboard.press('j')
    const keys=dialog.getByLabel('메뉴 검색')
    await keys.waitFor()
    assert.ok(await fire({key:'k',ctrlKey:true}))
    assert.equal(await dialog.count(),1)
    await keys.selectOption('m')
    await dialog.getByRole('button',{name:'저장',exact:true}).click()
    await dialog.waitFor({state:'hidden'})
    await page.reload()
    await page.locator('[data-widget]').first().waitFor()
    assert.ok(await fire({key:'k',ctrlKey:true}))
    await page.keyboard.press('m')
    const search=dialog.locator('input[type=search]')
    await search.fill('m')
    assert.equal(await search.inputValue(),'m')
    await page.keyboard.press('Escape')
    await dialog.waitFor({state:'hidden'})
    await page.keyboard.press('j')
    await keys.selectOption('')
    await dialog.getByRole('button',{name:'저장',exact:true}).click()
    await dialog.waitFor({state:'hidden'})
    assert.ok(await fire({key:'m'}))
    assert.equal(await dialog.count(),0)
  }finally{await page.close()}
}
