import assert from 'node:assert/strict'

// 같은 편집 창을 모바일과 데스크톱 양방향으로 전환한다. 외부 AI와 별도 렌더러를 사용하지 않는다.
export async function responsive(server, browser) {
  const page = await browser.newPage({ locale: 'ko-KR' })
  page.setDefaultTimeout(4500)
  await page.addInitScript(() => document.addEventListener('DOMContentLoaded', () => { document.documentElement.dataset.notices='true' }))
  const origin = server.resolvedUrls.local[0]
  const errors = []
  page.on('pageerror', error => errors.push(error.message))
  let stored = { code: 'B1', codeName: '기본', oid: '1', codeType: 'JOB', itemStatus:'ENABLED', codeNote:'설명 원본',sortOrder:12345,updateTime:1777777777777 }
  let edits = 0, assertions=0
  let malformed = false
  await page.route('**/graphql', route => {
    if (malformed) return route.fulfill({json:{data:{records:{result:{list:'invalid'}}}}})
    const {operationName, variables} = route.request().postDataJSON()
    if (operationName === 'validateShareCodeRows') {
      assertions++
      assert.equal(variables.rows.length,2)
      assert.equal(variables.rows[0].code,'A')
      return route.fulfill({json:{data:{shareCode:{issues:[
        {row:1,column:3,field:'codeName',reason:'required'},
        {row:2,column:2,field:'code',reason:'conflict'},
      ]}}}})
    }
    if (operationName === 'editShareCode') {
      edits++
      assert.equal(variables.input.updateTime,stored.updateTime)
      stored = { ...stored, ...variables.input, updateTime:stored.updateTime+1 }
      if (variables.input.clearCodeNote) {
        assert.equal('codeNote' in variables.input,false)
        stored.codeNote=''
      }
      if (variables.input.defaultSortOrder) {
        assert.equal('sortOrder' in variables.input,false)
        stored.sortOrder=0
      }
    }
    return route.fulfill({json:{data:{records:{result:{list:[stored], totalCount:1}}}}})
  })
  let notice = true
  let updated = 0
  let available = true
  await page.route('**/adm/api/notices/preferences*', route => {
    if (!available) return route.fulfill({status:404})
    if (route.request().method() === 'PUT') {
      const query = new URL(route.request().url()).searchParams
      assert.equal(query.get('level'),'NORMAL')
      notice = query.get('enabled') === 'true'
      updated++
      return route.fulfill({status:204})
    }
    return route.fulfill({json:{NORMAL:notice, OPTIONAL:true, REQUIRED:true, CRITICAL:true}})
  })
  try {
    await page.goto(origin + '?screen=share-code')
    const row = page.locator('.records tbody tr').first()
    const dialog = page.getByRole('dialog')
    for (const [before, after] of [[1280,320],[320,1280]]) {
      await page.setViewportSize({width:before,height:720})
      await row.getByRole('button',{name:'수정'}).click()
      const input = dialog.locator('#edit-codeName')
      const expected = '코드 ' + after
      await input.fill(' '+expected+' ')
      await dialog.locator('#edit-codeNote').fill('')
      assert.equal(await dialog.getByText('12,345',{exact:true}).count(),1)
      const columns = () => dialog.locator('.form-grid').evaluate(element =>
        getComputedStyle(element).gridTemplateColumns.split(' ').length)
      assert.equal(await columns(), before === 320 ? 1 : 2)
      await page.setViewportSize({width:after,height:720})
      assert.equal(await columns(), after === 320 ? 1 : 2)
      assert.equal(await input.inputValue(), ' '+expected+' ')
      assert.ok(await dialog.evaluate(element => element.scrollWidth <= element.clientWidth + 1))
      await dialog.getByRole('button',{name:'저장',exact:true}).click()
      await row.getByText(expected,{exact:true}).waitFor()
    }
    assert.equal(edits, 2)
    assert.equal(stored.codeNote,'설명 원본')
    await row.getByRole('button',{name:'수정'}).click()
    await dialog.getByRole('button',{name:'설명 지우기'}).click()
    await dialog.getByRole('button',{name:'기본 순서로'}).click()
    await dialog.getByRole('button',{name:'저장',exact:true}).click()
    await dialog.waitFor({state:'hidden'})
    assert.equal(edits,3)
    assert.equal(stored.clearCodeNote,true)
    assert.equal(stored.defaultSortOrder,true)
    assert.equal(stored.codeNote,'')
    assert.equal(stored.sortOrder,0)
    await row.getByRole('button',{name:'수정'}).click()
    await dialog.locator('#edit-codeName').fill('늦은 저장')
    stored = {...stored, updateTime:stored.updateTime+1,codeName:'먼저 저장'}
    await dialog.getByRole('button',{name:'저장',exact:true}).click()
    await dialog.getByRole('alert').filter({hasText:'원본이 변경'}).waitFor()
    assert.equal(await dialog.locator('#edit-codeName').inputValue(),'늦은 저장')
    assert.equal(edits,3)
    assert.equal(stored.codeName,'먼저 저장')
    page.once('dialog',d=>d.accept())
    await page.keyboard.press('Escape')
    await dialog.waitFor({state:'hidden'})
    await page.goto(origin + '?screen=share-code')
    await row.getByText('먼저 저장',{exact:true}).waitFor()
    await page.addStyleTag({content:':root { --card: rgb(236 241 235); --body-font: monospace; --form-gap: 23px; }'})
    await row.getByRole('button',{name:'수정'}).click()
    await dialog.locator('#edit-codeName').waitFor()
    const styles = await page.evaluate(() => {
      const modal = getComputedStyle(document.querySelector('.dialog-card'))
      const panel = getComputedStyle(document.querySelector('.panel'))
      return [modal.backgroundColor, panel.backgroundColor, modal.fontFamily, panel.fontFamily,
        getComputedStyle(document.querySelector('.form-grid')).gap]
    })
    assert.deepEqual(styles, ['rgb(236, 241, 235)','rgb(236, 241, 235)','monospace','monospace','23px'])
    await page.keyboard.press('Escape')
    malformed = true
    await page.locator('.filters [name=code]').fill('bad')
    await page.locator('.filters [name=code]').press('Enter')
    await page.getByRole('alert').filter({hasText:'목록 형식 오류'}).waitFor()
    assert.equal(await page.locator('.records tbody tr').count(),0)
    const settings = page.getByRole('button',{name:'환경설정'})
    await settings.click()
    await dialog.getByText('알림 설정',{exact:true}).click()
    assert.ok(await dialog.getByLabel('필수 알림').isDisabled())
    assert.ok(await dialog.getByLabel('긴급 알림').isDisabled())
    await dialog.getByLabel('일반 알림').click()
    await dialog.getByText('알림 설정을 저장했습니다.').waitFor()
    assert.equal(await dialog.getByLabel('일반 알림').isChecked(), false)
    await page.keyboard.press('Escape')
    await settings.click()
    await dialog.getByText('알림 설정',{exact:true}).click()
    assert.equal(await dialog.getByLabel('일반 알림').isChecked(),false)
    assert.equal(updated,1)
    await page.keyboard.press('Escape')
    available = false
    const absent = page.waitForResponse(r => r.url().endsWith('/notices/preferences'))
    await settings.click()
    assert.equal((await absent).status(),404)
    assert.equal(await dialog.getByText('알림 설정').count(),0)
    assert.equal(await dialog.getByLabel('시간대').count(),1)
    await dialog.getByLabel('지역 형식').selectOption('de-DE')
    await dialog.getByLabel('언어').selectOption('en')
    malformed = false
    stored.sortOrder=98765
    await dialog.getByRole('button',{name:'적용'}).click()
    await row.getByText('98.765',{exact:true}).waitFor()
    await row.getByRole('button',{name:'Edit'}).click()
    await dialog.getByText('98.765',{exact:true}).waitFor()
    assert.equal(await dialog.locator('#edit-sortOrder').inputValue(),'98765')
    await page.keyboard.press('Escape')
    await page.getByRole('button',{name:'Validate rows'}).click()
    await dialog.locator('textarea').fill('JOB\t A \t\nJOB\tB\tBeta')
    await dialog.getByRole('button',{name:'Validate only'}).click()
    await dialog.getByText('Row 1 · Column 3 · code name · Required').waitFor()
    await dialog.getByText('Row 2 · Column 2 · Code · Conflict').waitFor()
    assert.equal(assertions,1)
    assert.equal(edits,3)
    page.once('dialog',d=>d.accept())
    await page.keyboard.press('Escape')
    for (const mode of ['auto','partial','dedicated']) {
      await page.evaluate(mode=>{
        document.documentElement.dataset.solutionViews=mode==='auto'?'{}':JSON.stringify({
          'share-code':{form:{mode,model:'ShareCode',order:['codeName','code','codeType']}}
        })
      },mode)
      await row.getByRole('button',{name:'Edit'}).click()
      await dialog.locator('form[data-cm-crud=ShareCode]').waitFor()
      const keys=await dialog.locator('[id^=edit-]').evaluateAll(nodes=>nodes.map(n=>n.id))
      assert.equal(keys[0],mode==='auto'?'edit-codeType':'edit-codeName')
      assert.equal(keys.includes('edit-sortOrder'),mode!=='dedicated')
      const title=dialog.locator('#edit-codeName')
      await title.fill('')
      await dialog.getByRole('button',{name:'Save',exact:true}).click()
      await dialog.getByRole('alert').filter({hasText:'Required'}).waitFor()
      await title.fill('Saved '+mode)
      await dialog.getByRole('button',{name:'Save',exact:true}).click()
      await row.getByText('Saved '+mode,{exact:true}).waitFor()
      assert.equal(stored.sortOrder,98765)
    }
    assert.equal(edits,6)
    assert.deepEqual(errors,[])
    console.log('PASS responsive form, shared design tokens, optional notice preferences')
  } finally {
    await page.close()
  }
}
