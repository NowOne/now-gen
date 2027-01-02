import assert from 'node:assert/strict'

export async function formatterDisplay(server, chrome) {
  const page = await chrome.newPage({locale:'ko-KR'})
  page.setDefaultTimeout(5500)
  let saved
  await page.addInitScript(() => {
    const formats = {fields:{'ShareCode.sortOrder':{kind:'currency',currency:'USD',locale:'en-US'}}}
    new MutationObserver((_, observer) => {
      if (!document.documentElement) return
      document.documentElement.dataset.companyFormats = JSON.stringify(formats)
      observer.disconnect()
    }).observe(document,{childList:true})
  })
  const row = {oid:'a', codeType:'JOB', code:'test', codeName:'업무', sortOrder:1234, updateTime:100, itemStatus:'ENABLED'}
  await page.route('**/graphql', route => {
    const {operationName,variables} = route.request().postDataJSON()
    if (operationName === 'editShareCode') {
      saved = variables.input
      Object.assign(row,saved)
    }
    return route.fulfill({json:{data:{records:{item:row,result:{list:[row],totalCount:1}}}}})
  })
  try {
    await page.goto(server.resolvedUrls.local[0]+'?screen=share-code')
    await page.getByText('$1,234.00',{exact:true}).waitFor()
    await page.getByRole('button',{name:'수정',exact:true}).first().click()
    const dialog = page.getByRole('dialog')
    assert.equal(await dialog.locator('#edit-sortOrder').inputValue(),'1234')
    await dialog.locator('#edit-codeName').fill('새 업무')
    await dialog.getByRole('button',{name:'저장',exact:true}).click()
    await page.getByText('새 업무',{exact:true}).waitFor()
    assert.equal(String(saved.sortOrder),'1234')
    await page.getByText('$1,234.00',{exact:true}).waitFor()
  } finally { await page.close() }
}
