import assert from 'node:assert/strict'

export async function pickerSelection(server, chrome) {
  await choose(server, chrome, false)
  await choose(server, chrome, true)
}

async function choose(server, chrome, revoke) {
  const page = await chrome.newPage({ locale: 'ko-KR' })
  page.setDefaultTimeout(5000)
  let revoked = false, denied = false, foreign = false, saved
  await page.route('**/graphql', route => {
    const {operationName, variables} = route.request().postDataJSON()
    const {page = 0, size = 10} = variables.searchParam ?? {}
    if (operationName === 'listWithPageAmPerm') {
      if (denied && page > 0) return route.fulfill({ status: 403 })
      const list = Array.from({length: 13}, (_,i) => ({oid:'p'+i,clientOid:'target-client',permName:'권한 '+i}))
      if (revoked) list.splice(2,1)
      if (foreign && page > 0) list[11] = {oid:'other',compOid:'B',permName:'타사'}
      return route.fulfill({ json: { data: { records: {result:{list:list.slice(page*size,(page+1)*size),totalCount:13}} } } })
    }
    if (operationName === 'addPermListAmResource') saved = variables.permList
    const list = operationName === 'listWithPageAmResource' ? [{oid:'r1',clientOid:'target-client',resName:'자원'}]
      : operationName === 'listPermsAmResource' && saved ? saved.map(oid => ({oid,permOid:oid,permName:'저장한 '+oid})) : []
    if(operationName==='listPermsAmResource' && saved) return route.fulfill({json:{data:{records:{list}}}})
    return route.fulfill({json:{data:{records:{result:{list,totalCount:list.length}}}}})
  })
  try {
    await page.goto(server.resolvedUrls.local[0]+'?screen=am-resource-perm')
    await page.evaluate(() => {
      const marker = document.getElementById('server-val-id') ?? document.body.appendChild(document.createElement('div'))
      marker.id = 'server-val-id'
      document.documentElement.dataset.clientOid='login-client'
      marker.dataset.company = 'A'
    })
    await page.locator('[data-oid=r1]').first().click()
    await page.locator('[data-widget=Grid_AmPermHashList]').getByRole('button',{name:'등록',exact:true}).click()
    await page.locator('#edit-permOid + button').click()
    const dialog = page.getByRole('dialog').last()
    const button = name => dialog.getByRole('button',{name,exact:true})
    const box = id => dialog.locator('tr[data-oid="'+id+'"] input[type=checkbox]')
    await box('p0').waitFor()
    await button('현재 페이지 선택').click()
    await button('선택 완료 (10)').waitFor()
    await button('2').click()
    await box('p11').waitFor()
    assert.equal(await box('p11').isChecked(),false)
    denied = true
    await button('검색 결과 전체 선택').click()
    await dialog.getByRole('alert').waitFor()
    await button('선택 완료 (10)').waitFor()
    assert.equal(saved,undefined)
    assert.ok(await button('선택 완료 (10)').isDisabled())
    denied = false
    foreign = true
    await button('검색 결과 전체 선택').click()
    await dialog.getByText('검색 결과를 다시 확인해 주세요.').waitFor()
    assert.equal(await dialog.getByText('타사').count(),0)
    assert.ok(await button('선택 완료 (10)').isDisabled())
    foreign = false
    await button('검색 결과 전체 선택').click()
    await button('선택 완료 (13)').waitFor()
    await box('p11').uncheck()
    await button('1').click()
    await box('p0').waitFor()
    assert.equal(await box('p0').isChecked(),true)
    await button('2').click()
    await box('p11').waitFor()
    assert.equal(await box('p11').isChecked(),false)
    await button('선택 완료 (12)').click()
    if (revoke) {
      revoked = true
    await page.getByRole('dialog').locator('[type=submit]').click()
      await page.getByText(/실행 가능 11.*p2 권한 회수/).waitFor()
      assert.equal(saved,undefined)
    }
    await page.getByRole('dialog').locator('[type=submit]').click()
    await page.getByRole('dialog').waitFor({state:'hidden'})
    const grid = page.locator('[data-widget=Grid_AmPermHashList]')
    await grid.locator('tbody tr[data-oid=p0]').waitFor()
    assert.equal(await grid.locator('tbody tr[data-oid=p11]').count(),0)
    assert.deepEqual(saved,Array.from({length:13},(_,i)=>'p'+i).filter(id=>id!=='p11' && (!revoke || id!=='p2')))
  } catch (error) {
    console.error((await page.locator('body').innerText()).slice(-460))
    throw error
  } finally { await page.close() }
}
