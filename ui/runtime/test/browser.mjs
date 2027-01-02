import {dashboard} from './dashboard.mjs'
import { favorites } from './favorites.mjs'
import { palette } from './palette.mjs'
import { shortcuts } from './shortcuts.mjs'
import { steps } from './steps.mjs'
import { formEditing } from './formEditing.mjs'
import { conditionalForm } from './conditionalForm.mjs'
import { formatterDisplay } from './formatterDisplay.mjs'
import { pickerSelection } from './pickerSelection.mjs'
import { approval } from './approval.mjs'
import { approval as approvalSettings } from './approvalSettings.mjs'
import { publication } from './publication.mjs'
import { navigation } from './navigation.mjs'
import { recovery } from './recovery.mjs'
import { drafts } from './draft.mjs'
import { studio } from './studio.mjs'
import { responsive } from './responsive.mjs'
import { lifecycle } from './lifecycle.mjs'
import { chromium } from 'playwright-core'
import { build, preview, createServer } from 'vite'
import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'
const screens = JSON.parse(readFileSync('src/data/screens.json', 'utf8'))
const mode = process.argv[2] ?? 'preview'
const options = { host: '127.0.0.1', port: 0 }
async function serve() {
  if (mode === 'preview') {
    await build({ logLevel: 'error' })
    process.send?.('built')
    return preview({ preview: options })
  }
  const server = await createServer({ server: options })
  await server.listen()
  return server
}

async function exercise(server, page, routes) {
  page.setDefaultTimeout(8000)
  const calls = [],
    errors = []
  let firstCodeName = '업무 0'
  let rejectSave = false
  const configs = [
    {configId:'admin.login.two.factor.check',configValue:'false',configInfo:'{"inputUi":"useYn"}'},
    {configId:'admin.password.max.fail.count',configValue:'5',configInfo:'{"inputUi":"number","valid":{"digits":true,"min":1,"max":5}}'},
    {configId:'user.add.init.status',configValue:'ACTIVE',configInfo:'{"inputUi":"select","input":{"options":[{"value":"INIT","title":"초기"},{"value":"ACTIVE","title":"활성"}]}}'},
  ].map((item,i) => ({...item,oid:'config'+i,groupOid:'item0',configTitle:item.configId,itemStatus:'ENABLED'}))
  page.on('pageerror', (e) => errors.push(e.message))
  await page.route('**/api/approval/settings/list', r => {
    calls.push({name:'approvalSettings'})
    return r.fulfill({json:{entries:[],enabled:true}})
  })
  await page.route('**/api/approval/list', r => {
    calls.push({name:'approvalInbox',v:r.request().postDataJSON()})
    return r.fulfill({json:{items:[],more:false,enabled:true}})
  })
  await page.route('**/api/files/folders', (r) => r.fulfill({ json: [{ oid: 'root', name: '문서' }] }))
  await page.route('**/graphql', (r) => {
    const { operationName: name, variables: v } = r.request().postDataJSON()
    calls.push({ name, v })
    if (name === 'getShareHistoryChanges')
      return r.fulfill({json:{data:{shareHistory:{item:{previousVersion:1,version:2,fields:['userName']}}}}})
    if (name === 'listWithPageShareConfig')
      return r.fulfill({json:{data:{shareConfig:{result:{list:configs,totalCount:configs.length}}}}})
    if (name === 'getShareConfig' || name === 'editShareConfig') {
      const item = configs.find(c => c.oid === (v.input?.oid ?? v.oid))
      if (v.input) Object.assign(item, v.input)
      return r.fulfill({json:{data:{shareConfig:{item}}}})
    }
    if (name === 'listShareSettings') {
      const list = [
        { key: 'ssx.default.grid.page-size', owner: 'ShareConfig', source: 'COMPANY',
          value: '25', defaultValue: '20', type: 'INTEGER', min: 1, max: 1000, policy: 'OVERRIDE' },
        { key: 'ssx.default.client.oid', owner: 'STARTUP', source: 'STARTUP',
          value: 'client-demo', defaultValue: '', type: 'STRING', policy: 'FIXED' },
      ]
      return r.fulfill({json: {data: {shareConfig: {list}}}})
    }
    if (name === 'editShareCode') {
      if (rejectSave) return r.fulfill({ status:409, json:{ message:'중복 문구' } })
      firstCodeName = v.input.codeName
    }
    const size = v.searchParam?.size ?? 1
    const list = Array.from({ length: Math.min(65, size) }, (_, i) => ({
      oid: 'item' + i,
      code: 'C' + i,
      codeType: 'JOB',
      codeName: i ? '업무 ' + i : firstCodeName,
      userName: '사용자 ' + i,
      userId: 'ID' + i,
      groupName: '부서 ' + i,
      groupId: 'D' + i,
      itemStatus: 'ENABLED',
    }))
    return r.fulfill({ json: { data: { records: { result: { list, totalCount: 65 } } } } })
  })
  for (const screen of routes) {
    try {
      await check(screen)
    } catch (error) {
      console.error(screen.route, page.url(), errors)
      throw error
    }
  }

  if (mode === 'preview' && !process.env.AI_PROOF) {
    const url = server.resolvedUrls.local[0] + '?screen=share-code'
    async function editCode(selector) {
      const row = page.locator(selector).first()
      await row.getByText('업무 0', { exact: true }).waitFor()
      calls.length = 0
      const edit = row.getByRole('button', { name: '수정', exact: true })
      assert.equal(await edit.locator('svg[aria-hidden=true]').count(), 1)
      await edit.click()
      const dialog = page.getByRole('dialog', { name: '수정', exact: true })
      const name = dialog.locator('#edit-codeName')
      await name.waitFor()
      const heading = dialog.getByRole('heading', { name: '수정', exact: true })
      assert.equal(await heading.locator('svg[aria-hidden=true]').count(), 1)
      assert.equal(await name.inputValue(), '업무 0')
      await name.fill('변경된 이름')
      await page.getByRole('dialog').getByRole('button', { name: '저장', exact: true }).click()
      await row.getByText('변경된 이름', { exact: true }).waitFor()
      assert.equal(calls.filter(c => c.name === 'editShareCode').length, 1)
      assert.equal(calls.filter(c => c.name === 'listWithPageShareCode').length, 1)
      firstCodeName = '업무 0'
      return [...calls]
    }
    await page.goto(url)
    const list = await editCode('[data-grid-engine=datatables] table.dataTable tbody tr')
    async function checkPager() {
      const pager = page.locator('.pager').first()
      await pager.locator('select').selectOption('10')
      await pager.getByRole('button', {name:'5', exact:true}).waitFor()
      assert.deepEqual(await pager.locator('[aria-current=page]').allTextContents(), ['1'])
      assert.ok(await pager.getByLabel('이전', {exact:true}).isDisabled())
      const request = page.waitForRequest(r => r.url().endsWith('/graphql') &&
        r.postDataJSON().variables?.searchParam?.page === 4)
      await pager.getByRole('button', {name:'5', exact:true}).click()
      await request
      await pager.getByText('41–50 / 65').waitFor()
      assert.deepEqual(await pager.locator('[aria-current=page]').allTextContents(), ['5'])
      await pager.getByLabel('마지막 페이지').click()
      await pager.getByText('61–65 / 65').waitFor()
      assert.ok(await pager.getByLabel('다음', {exact:true}).isDisabled())
      assert.deepEqual(await pager.locator('[aria-current=page]').allTextContents(), ['7'])
      // 마지막 페이지를 보는 동안 다른 사용자가 남은 행을 모두 삭제했다.
      await page.route('**/graphql', route => {
        const {page:index, size} = route.request().postDataJSON().variables.searchParam
        const list = index === 6 ? [] : Array.from({length:size}, (_, i) => ({oid:'row'+i,code:'K'+i}))
        return route.fulfill({json:{data:{records:{result:{list,totalCount:60}}}}})
      }, {times:2})
      await page.getByRole('button',{name:'새로고침',exact:true}).click()
      await pager.getByText('51–60 / 60').waitFor()
      assert.deepEqual(await pager.locator('[aria-current=page]').allTextContents(), ['6'])
      await page.setViewportSize({width:320,height:720})
      assert.ok(await pager.evaluate(el => el.scrollWidth <= el.clientWidth))
      await page.setViewportSize({width:1280,height:720})
      await pager.locator('select').selectOption('100')
      await pager.getByText('1–65 / 65').waitFor()
      assert.deepEqual(await pager.locator('[aria-current=page]').allTextContents(), ['1'])
    }
    async function checkGridScroll(rows) {
      const grid = page.locator('.scroll').first()
      await page.locator(rows).nth(64).waitFor({state:'attached'})
      for (const width of [1280, 320]) {
        await page.setViewportSize({width,height:720})
        assert.deepEqual(await grid.evaluate(root => [root, ...root.querySelectorAll('*')]
          .filter(el => {
            const style = getComputedStyle(el)
            return (/auto|scroll/.test(style.overflowY) && el.scrollHeight > el.clientHeight + 1) ||
              (/auto|scroll/.test(style.overflowX) && el.scrollWidth > el.clientWidth + 1)
          }).map(el => el.className)), [])
        const lastCell = page.locator(rows).nth(64).locator('td, .tabulator-cell').last()
        await lastCell.scrollIntoViewIfNeeded()
        assert.ok(await page.evaluate(() => window.scrollY > 0))
        assert.ok(await lastCell.evaluate(el => {
          const rect = el.getBoundingClientRect()
          return rect.right <= innerWidth + 1 && rect.bottom <= innerHeight + 1 && rect.left >= -1 && rect.top >= 0
        }))
        assert.deepEqual(await grid.evaluate(el => [el.scrollTop, el.scrollLeft]), [0, 0])
      }
      await page.setViewportSize({width:1280,height:720})
    }
    await checkPager()
    await checkGridScroll('table.dataTable tbody tr')
    const context = page.context()
    await context.route('**/graphql', route => route.fulfill({
      json: {data: {records: {result: {list: [], totalCount: 0}}}},
    }))
    await page.locator('aside details:has(a[href="?screen=hr-user"]) summary').click()
    const [opened] = await Promise.all([
      context.waitForEvent('page'),
      page.locator('aside a[href="?screen=hr-user"]').first().click({button:'middle'}),
    ])
    await opened.bringToFront()
    await opened.locator('[data-surface=hr-user] [data-widget][aria-busy=false]').first().waitFor()
    assert.equal(opened.url(), server.resolvedUrls.local[0] + '?screen=hr-user')
    assert.equal(page.url(), url)
    for (const tab of [opened, page]) {
      assert.equal(await tab.locator('[data-surface]').count(), 1)
      assert.equal(await tab.getByRole('tablist').count(), 0)
    }
    await opened.close()
    await page.bringToFront()
    let pagePolicy = 'confirm'
    await page.route(url, async (route) => {
      const html = await (await fetch(server.resolvedUrls.local[0])).text()
      const options = JSON.stringify({ screens: { 'share-code': 'tabulator' }, solution: 'datatables' })
      const policies = JSON.stringify({ 'share-code': pagePolicy })
      await route.fulfill({ contentType: 'text/html', body: html.replace('<html ', "<html data-page-policies='" + policies + "' data-grid-engines='" + options + "' ") })
    })
    await page.goto(url)
    const editable = '[data-grid-engine=tabulator] .tabulator-row'
    assert.deepEqual(await editCode(editable), list)
    await page.locator('.pager select').first().selectOption('100')
    await checkGridScroll(editable)
    await page.locator('.pager select').first().selectOption('10')
    await page.locator('.pager').first().getByText('1–10 / 65').waitFor()
    // 응답을 보류한 상태로 다른 메뉴에 진입한다. 이전 응답이 도착해도 새 표와 이벤트를 바꾸면 안 된다.
    let hold
    const held = new Promise(resolve => { hold = resolve })
    await page.route('**/graphql', route => hold(route), {times:1})
    await page.getByRole('button',{name:'새로고침',exact:true}).click()
    const late = await held
    assert.equal(late.request().postDataJSON().operationName, 'listWithPageShareCode')
    const cancelled = page.waitForEvent('requestfailed', {predicate: req => req === late.request()})
    await page.locator('aside a[href="?screen=hr-user"]').first().evaluate(element => element.click())
    await page.locator('[data-surface=hr-user] table.dataTable tbody tr').first().waitFor()
    await cancelled
    await late.fulfill({json:{data:{records:{result:{list:[{oid:'stale', codeName:'지난 화면'}],totalCount:1}}}}})
    assert.equal(await page.locator('[data-surface]').count(),1)
    assert.equal(await page.locator('[data-surface=hr-user]').count(),1)
    assert.equal(await page.getByText('지난 화면').count(),0)
    await page.locator('aside a[href="?screen=share-code"]').first().evaluate(element => element.click())
    assert.deepEqual(await editCode(editable), list)
    await page.locator('aside a[href="?screen=hr-user"]').first().evaluate(element => element.click())
    await page.locator('table.dataTable tbody tr').first().waitFor()
    await page.locator('aside a[href="?screen=share-code"]').first().evaluate(element => element.click())
    assert.deepEqual(await editCode(editable), list)
    for (pagePolicy of ['confirm', 'block', 'keep', 'save']) {
      await page.goto(url)
      await page.locator(editable).first().getByRole('button', { name: '수정' }).click()
      const dialog = page.getByRole('dialog')
      const name = dialog.locator('#edit-codeName')
      await name.fill('편집 중')
      calls.length = 0
      const next = dialog.getByRole('button', { name: /다음 페이지/ })
      if (pagePolicy === 'confirm') {
        page.once('dialog', d => d.dismiss())
        await next.click()
        assert.equal(await name.inputValue(), '편집 중')
        assert.equal(calls.length, 0)
        page.once('dialog', d => d.accept())
      }
      if (pagePolicy === 'save') {
        rejectSave = true
        await next.click()
        await dialog.getByText('중복 문구').waitFor()
        assert.equal(await name.inputValue(), '편집 중')
        assert.deepEqual(calls.map(c => c.name), ['editShareCode'])
        rejectSave = false
        calls.length = 0
      }
      if (pagePolicy === 'block') {
        assert.ok(await next.isDisabled())
        assert.equal(calls.length, 0)
      } else {
        const moved = page.waitForRequest(r => r.url().endsWith('/graphql') &&
          r.postDataJSON().variables?.searchParam?.page === 1)
        await next.click()
        await moved
        assert.equal(calls.filter(c => c.name === 'editShareCode').length, Number(pagePolicy === 'save'))
      }
      if (pagePolicy === 'keep' || pagePolicy === 'block') {
        assert.equal(await name.inputValue(), '편집 중')
        page.once('dialog', d => d.accept())
        await page.keyboard.press('Escape')
      }
      await dialog.waitFor({ state: 'hidden' })
    }
    assert.deepEqual(errors, [])
  }

  async function check(screen) {
    calls.length = 0
    if (!page.url().startsWith(server.resolvedUrls.local[0]))
      await page.goto(server.resolvedUrls.local[0] + '?screen=' + screen.route, {
        waitUntil: 'domcontentloaded',
      })
    else
      await page
        .locator('aside a[href="?screen=' + screen.route + '"]')
        .first()
        .evaluate((el) => el.click())
    await page.locator('[data-surface="' + screen.route + '"]').waitFor()
    await page.locator('[data-widget="' + screen.primary + '"][aria-busy=false]').waitFor()
    assert.equal(calls[0]?.name, screen.operation, screen.route)
    assert.deepEqual(await page.getByRole('alert').allTextContents(), [])
    assert.deepEqual(errors, [])
    if (screen.route === 'share-code-review' || screen.route === 'hr-user') {
      const count =
        process.env.AI_PROOF === '1' ? (screen.route === 'share-code-review' ? 20 : 50) : screen.pageSize
      assert.equal(calls[0].v.searchParam.size, count)
      await page.locator('[data-grid-engine=datatables] table.dataTable').first().waitFor()
      assert.equal(await page.locator('tbody tr').count(), count)
      if (process.env.AI_PROOF === '1' && screen.route === 'share-code-review')
        assert.equal(await page.locator('h1').textContent(), '코드 검토')
      console.log('PASS', screen.route, count)
    }
    if (screen.route === 'hr-user' && !process.env.AI_PROOF) {
      await page.locator('tbody tr').first().getByRole('button', { name: '작업', exact: true }).click()
      const dialog = page.getByRole('dialog')
      const actions = dialog.getByRole('button', { name: /^(상세|수정|삭제|IP 접근 조건|사용자 속성)$/ })
      await actions.first().waitFor()
      assert.equal(await actions.count(), 5)
      const dialogBackground = await dialog.evaluate(el => getComputedStyle(el).backgroundColor)
      const backgrounds = await actions.evaluateAll(buttons => buttons.map(button => getComputedStyle(button).backgroundColor))
      assert.ok(backgrounds.every(color => color !== dialogBackground), '행 작업 버튼에 배경색을 표시한다')
      const deleteBackground = await dialog.getByRole('button', { name: '삭제', exact: true })
        .evaluate(el => getComputedStyle(el).backgroundColor)
      assert.notEqual(deleteBackground, backgrounds[0], '삭제 버튼 배경색을 구분한다')
      const viewport = page.viewportSize()
      for (const width of [viewport.width, 320]) {
        await page.setViewportSize({ width, height: viewport.height })
        const boxes = await actions.evaluateAll(buttons => buttons.map(button => {
          const { x, top, bottom, width } = button.getBoundingClientRect()
          return { x, top, bottom, width, icon: Boolean(button.querySelector('svg[aria-hidden="true"]')) }
        }))
        for (const [index, box] of boxes.entries()) {
          assert.equal(box.x, boxes[0].x)
          assert.equal(box.width, boxes[0].width)
          assert.ok(index === 0 || box.top >= boxes[index - 1].bottom, '행 작업 버튼은 세로로 배치한다')
          assert.ok(box.icon, '행 작업 버튼에 장식 아이콘을 표시한다')
        }
      }
      await page.keyboard.press('Escape')
      await dialog.waitFor({ state: 'hidden' })
      await page.setViewportSize(viewport)
    }
    if (process.env.AI_PROOF === 'complex' && ['dept-review', 'hr-user'].includes(screen.route)) {
      const created = screen.route === 'dept-review'
      if (created) {
        assert.equal(await page.locator('h1').textContent(), '부서별 검토')
        await page.locator('.workspace.Column [data-oid=item1]').click()
        await page.locator('tbody tr').first().waitFor()
        assert.ok(
          calls.at(-1).v.searchParam.columnList.some((c) => c.column === 'groupOid' && c.keyword === 'item1'),
        )
        assert.equal(calls.at(-1).name, 'listWithPageHrGroupUser')
      }
      const size = created ? 20 : 30
      assert.equal(calls.at(-1).v.searchParam.size, size)
      assert.equal(await page.locator('tbody tr').count(), size)
      assert.deepEqual(
        (await page.locator('thead th').allTextContents()).map((x) => x.trim()),
        ['이름', created ? '직무 아이디' : '이메일', '상태', '작업'],
      )
      const key = created ? 'userName' : 'userEmail'
      assert.deepEqual(
        await page.locator('.filters [name]').evaluateAll((nodes) => nodes.map((n) => n.name)),
        [key, 'itemStatus'],
      )
      const input = page.locator('.filters [name=' + key + ']')
      await input.fill('review')
      const submitted = page.waitForRequest(
        (r) => r.url().endsWith('/graphql') && r.postData()?.includes('review'),
      )
      await input.press('Enter')
      // 이전 검색 응답이 다음 메뉴의 첫 조회로 기록되지 않도록 전송과 렌더링을 모두 기다린다.
      const request = await submitted
      const response = await request.response()
      assert.equal(response?.status(), 200)
      assert.equal(await response.finished(), null)
      await page.locator('[data-widget][aria-busy=false] .records tbody tr').first().waitFor()
      const vars = request.postDataJSON().variables
      assert.ok(vars.searchParam.columnList.some((c) => c.column === key && c.keyword === 'review'))
      if (created) {
        assert.ok(vars.searchParam.columnList.some((c) => c.column === 'groupOid' && c.keyword === 'item1'))
        await checkUserGrid()
      }
      console.log('PASS complex', screen.route, size, key)
    }
    if (['ct-client', 'login-config'].includes(screen.route)) {
      await page.locator('tbody tr').first().getByRole('button',{name:'작업'}).click()
      await page.getByRole('dialog').getByRole('button',{name:'상세',exact:true}).click()
      await page.getByRole('dialog').locator('.dialog-body .details')
        .getByText(screen.widgets[0].entity + ' · DB', { exact: true }).waitFor()
      await page.keyboard.press('Escape')
      await page.getByRole('dialog').waitFor({state:'hidden'})
    }
    if (screen.route === 'share-config') {
      await page.locator('[data-widget=SimpleTree_ShareGroup] [data-oid=item0]').first().click()
      const grid = page.locator('[data-widget=Grid_ShareConfig]')
      const dialog = page.getByRole('dialog')
      const field = dialog.locator('#edit-configValue')
      const editSetting = async index => {
        await grid.locator('tbody tr').nth(index).getByRole('button',{name:'수정',exact:true}).click()
        await field.waitFor()
      }
      await editSetting(0)
      assert.equal(await field.evaluate(el => el.tagName), 'SELECT')
      assert.equal(await field.inputValue(), 'false')
      await field.selectOption('true')
      await dialog.locator('[type=submit]').click()
      await dialog.waitFor({state:'hidden'})
      assert.equal(configs[0].configValue, 'true')
      await editSetting(0)
      assert.equal(await field.inputValue(), 'true')
      await page.keyboard.press('Escape')
      await editSetting(1)
      assert.equal(await field.evaluate(el => el.tagName), 'INPUT')
      assert.equal(await field.inputValue(), '5')
      await field.fill('6')
      await dialog.locator('[type=submit]').click()
      await dialog.locator('#edit-error-configValue').waitFor()
      assert.equal(calls.filter(c => c.name==='editShareConfig').length, 1)
      await field.fill('3')
      await dialog.locator('[type=submit]').click()
      await dialog.waitFor({state:'hidden'})
      assert.equal(configs[1].configValue, '3')
      await editSetting(2)
      assert.equal(await field.inputValue(), 'ACTIVE')
      assert.deepEqual(await field.locator('option').allTextContents(), ['초기', '활성'])
      await dialog.locator('#edit-configInfo').fill('{"inputUi":"text"}')
      assert.equal(await dialog.locator('input#edit-configValue').inputValue(), 'ACTIVE')
      await dialog.locator('#edit-configInfo').fill('{')
      assert.equal(await dialog.locator('textarea#edit-configValue').inputValue(), 'ACTIVE')
      page.once('dialog', d => d.accept())
      await page.keyboard.press('Escape')
      await dialog.waitFor({state:'hidden'})
      await grid.getByRole('button', {name:'등록', exact:true}).click()
      assert.equal(await dialog.locator('textarea#edit-configValue').inputValue(),'')
      const definitions = dialog.locator('details').filter({hasText:'모듈 설정과 적용 출처'})
      await definitions.getByText('ssx.default.grid.page-size').waitFor()
      assert.match(await definitions.innerText(), /ShareConfig · COMPANY/)
      assert.match(await definitions.innerText(), /STARTUP · STARTUP/)
      assert.match(await definitions.innerText(), /client-demo/)
      assert.equal(await definitions.getByRole('button').count(), 1)
      await definitions.getByRole('button').click()
      assert.equal(await dialog.locator('#edit-configId').inputValue(), 'ssx.default.grid.page-size')
      assert.equal(await dialog.locator('#edit-configValue').inputValue(), '25')
      page.once('dialog', d => d.accept())
      await page.keyboard.press('Escape')
      await dialog.waitFor({state:'hidden'})
    }
    if (screen.route === 'share-history') {
      await page.locator('tbody tr').first().getByRole('button', {name:'작업'}).click()
      await page.getByRole('dialog').getByRole('button',{name:'상세',exact:true}).click()
      await page.getByRole('dialog').getByText('1 → 2 · userName').waitFor()
      await page.keyboard.press('Escape')
      await page.getByRole('dialog').waitFor({state:'hidden'})
      await page.locator('tbody tr').first().getByRole('button', { name: '작업' }).click()
      await page.getByRole('button', { name: '이력 복구' }).click()
      const dialog = page.getByRole('dialog')
      assert.equal(await dialog.locator('[name=oid]').inputValue(), 'item0')
      await dialog.locator('[name=reason]').fill('오류 정정')
      await dialog.locator('[type=submit]').click()
      await dialog.locator('pre').waitFor()
      assert.deepEqual(calls.find((c) => c.name === 'rollbackShareHistory')?.v, {
        oid: 'item0',
        reason: '오류 정정',
      })
      await page.keyboard.press('Escape')
    }
    if (screen.route === 'cms-content-taxon') {
      await page.locator('[data-oid=item1]').click()
      await page.locator('tbody tr').first().waitFor()
      assert.ok(
        calls.at(-1).v.searchParam.columnList.some((c) => c.column === 'taxonOid' && c.keyword === 'item1'),
      )
      await page.getByRole('button', { name: '연결', exact: true }).click()
      assert.equal(await page.getByRole('dialog').locator('[name=taxonOid]').inputValue(), 'item1')
      await page.keyboard.press('Escape')
    }
    async function checkJoinedPicker(field) {
      const geometry = await page.locator(field).evaluate(input => {
        const button = input.nextElementSibling
        const inputBox = input.getBoundingClientRect()
        const buttonBox = button.getBoundingClientRect()
        const inputStyle = getComputedStyle(input)
        const buttonStyle = getComputedStyle(button)
        return {
          gap: Math.round(buttonBox.left - inputBox.right),
          sameHeight: Math.abs(inputBox.height - buttonBox.height) < 1,
          seam: [inputStyle.borderTopRightRadius, buttonStyle.borderTopLeftRadius],
          seamWidth: parseFloat(inputStyle.borderRightWidth) + parseFloat(buttonStyle.borderLeftWidth),
        }
      })
      assert.deepEqual(geometry, { gap: 0, sameHeight: true, seam: ['0px', '0px'], seamWidth: 1 }, field)
    }
    if (screen.route === 'corp-schema') {
      await page.getByRole('button', { name: '등록', exact: true }).click()
      await checkJoinedPicker('#edit-compOid')
      await page.keyboard.press('Escape')
      await page.getByRole('dialog').waitFor({ state: 'hidden' })
    }
    async function checkUserGrid() {
      await page.getByRole('button', { name: '등록', exact: true }).click()
      await checkJoinedPicker('#edit-userOid')
      await page.setViewportSize({ width: 320, height: 320 })
      await checkJoinedPicker('#edit-userOid')
      const editor = page.getByRole('dialog')
      const originalDark = await page.evaluate(() => document.documentElement.classList.contains('dark'))
      for (const dark of [false, true]) {
        await page.evaluate(dark => document.documentElement.classList.toggle('dark', dark), dark)
        const layout = await editor.evaluate(card => {
          const field = card.querySelector('#edit-userOid')
          const body = field.closest('.dialog-body') ?? card
          const header = card.querySelector('header')
          const footer = card.querySelector('form footer')
          const top = element => element.getBoundingClientRect().top
          const before = [top(header), top(footer), top(field)]
          body.scrollTop = body.scrollHeight
          const after = [top(header), top(footer), top(field)]
          const result = {
            scrollsContent: body.scrollTop > 0 && after[2] < before[2],
            shellScroll: card.scrollTop,
            stableBars: after[0] === before[0] && after[1] === before[1],
            trackMatchesBody: getComputedStyle(body).scrollbarColor.endsWith(
              getComputedStyle(card).backgroundColor,
            ),
          }
          body.scrollTop = 0
          return result
        })
        assert.deepEqual(layout, {
          scrollsContent: true,
          shellScroll: 0,
          stableBars: true,
          trackMatchesBody: true,
        })
      }
      await page.evaluate(dark => document.documentElement.classList.toggle('dark', dark), originalDark)
      await page.setViewportSize({ width: 1280, height: 720 })
      await page.locator('#edit-userOid + button').click()
      const picker = page.getByRole('dialog').last()
      const grid = picker.locator('table.records')
      await grid.locator('tbody tr').first().waitFor()
      assert.equal(await picker.getByRole('heading', { name: '항목 선택', exact: true })
        .locator('svg[aria-hidden=true]').count(), 1)
      assert.equal(await grid.locator('tbody tr').count(), 10)
      assert.ok(await grid.getByText('ID0', {exact:true}).isVisible())
      assert.ok(await grid.getByText('사용자 0', {exact:true}).isVisible())
      await picker.locator('.pager').getByRole('button',{name:'2',exact:true}).click()
      await picker.locator('.pager [aria-current=page]').getByText('2',{exact:true}).waitFor()
      assert.equal(calls.at(-1).v.searchParam.page,1)
      await grid.locator('thead button:enabled').first().click()
      await grid.locator('th[aria-sort]').waitFor()
      assert.equal(calls.at(-1).v.searchParam.sortList[0].column,'userId')
      const keyword = picker.getByRole('searchbox')
      await keyword.fill('ID0')
      await keyword.press('Enter')
      await picker.locator('[aria-busy=false]').first().waitFor()
      assert.equal(calls.at(-1).name,'listWithPageHrUser')
      assert.ok(calls.at(-1).v.searchParam.group.columnList.some(f => f.column === 'userId' && f.keyword === 'ID0'))
      assert.deepEqual(calls.at(-1).v.searchParam.group.columnList.map(f => f.column), ['userId','userName'])
      await page.setViewportSize({width:320,height:740})
      assert.ok(await picker.evaluate(el => el.scrollWidth <= el.clientWidth + 1))
      await page.setViewportSize({width:1280,height:720})
      await grid.locator('tbody tr').first().getByText('사용자 0',{exact:true}).click()
      assert.equal(await page.locator('#edit-userOid').inputValue(), 'item0')
      page.once('dialog', (d) => d.accept())
      await page.keyboard.press('Escape')
      await page.getByRole('dialog').waitFor({ state: 'hidden' })
    }
    if (screen.route === 'hr-dept-user') {
      assert.equal(calls.length, 1)
      await page.locator('[data-oid=item1]').click()
      await page.locator('tbody tr').first().waitFor()
      assert.ok(
        calls.at(-1).v.searchParam.columnList.some((c) => c.column === 'groupOid' && c.keyword === 'item1'),
      )
      await checkUserGrid()
      await page.screenshot({ path: 'build/' + mode + '-desktop.png' })
      await page.setViewportSize({ width: 390, height: 844 })
      assert.ok(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth))
      const grid = page.locator('.scroll').filter({ has: page.locator('tbody tr') }).first()
      assert.ok(await grid.evaluate((el) => el.scrollWidth <= el.clientWidth + 1))
      await page.screenshot({ path: 'build/' + mode + '-mobile.png', fullPage: true })
      await page.setViewportSize({ width: 320, height: 740 })
      assert.ok(await grid.evaluate((el) => el.scrollWidth <= el.clientWidth + 1))
      await grid.locator('thead button:enabled').first().click()
      await grid.locator('th[aria-sort]').first().waitFor()
      await grid.locator('tbody tr').first().getByRole('button', { name: '작업', exact: true }).click()
      await page.getByRole('dialog').waitFor()
      await page.keyboard.press('Escape')
      await page.setViewportSize({ width: 1280, height: 720 })
      await page.keyboard.press('Control+k')
      await page.getByRole('dialog').waitFor()
      await page.keyboard.press('Escape')
    }
    assert.deepEqual(errors, [])
  }
}

// 빌드와 Chrome 시작은 서로 독립이다. 한쪽이 실패해도 다른 자원을 정리한다.
const [web, chrome] = await Promise.allSettled([
  serve(),
  chromium.launch({ executablePath: process.env.CHROME_PATH }),
])
try {
  if (web.status === 'rejected') throw web.reason
  if (chrome.status === 'rejected') throw chrome.reason
  if (mode === 'preview' && !process.env.AI_PROOF) {
    await dashboard(web.value,chrome.value)
    await favorites(web.value,chrome.value)
    await palette(web.value,chrome.value)
    await shortcuts(web.value,chrome.value)
    await steps(web.value,chrome.value)
    await formEditing(web.value,chrome.value)
    await conditionalForm(web.value,chrome.value)
    await formatterDisplay(web.value,chrome.value)
    await pickerSelection(web.value,chrome.value)
    await approval(web.value,chrome.value)
    await approvalSettings(web.value,chrome.value)
  }
  if (mode === 'preview' && !process.env.AI_PROOF) await navigation(web.value,chrome.value)
  if (mode === 'preview' && !process.env.AI_PROOF) await recovery(web.value,chrome.value)
  if (mode === 'preview' && !process.env.AI_PROOF) await publication(web.value,chrome.value)
  if (mode === 'preview' && !process.env.AI_PROOF) await drafts(web.value,chrome.value)
  if (mode === 'preview' && !process.env.AI_PROOF) await studio(web.value,chrome.value)
  if (mode === 'preview' && !process.env.AI_PROOF) await responsive(web.value,chrome.value)
  if (mode === 'preview' && process.env.AI_PROOF !== '1') await lifecycle(web.value,chrome.value)
  // 두 탭의 경계를 한 화면 겹쳐, 기존의 모든 인접 메뉴 전환도 검사한다.
  const split = Math.floor(screens.length / 2)
  const batches = [screens.slice(0, split + 1), screens.slice(split)]
  await Promise.all(
    batches.map(async (routes) => {
      const page = await chrome.value.newPage({ locale: 'ko-KR' })
      await exercise(web.value, page, routes)
    }),
  )
  console.log('PASS', mode, screens.length, 'screens')
} finally {
  await Promise.all([chrome.value?.close(), web.value?.close()])
}
