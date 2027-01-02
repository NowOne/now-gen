'use strict'
const assert = require('node:assert/strict')
const { chromium } = require('playwright-core')
const { exercise, attachment, report } = require('./a2ui-workflows.cjs')
const origin = process.env.A2UI_ORIGIN
assert.match(origin, /^http:\/\/127\.0\.0\.1:\d+$/)
// 같은 인증 세션의 읽기 검사를 분산한다. 쓰기는 모든 목록 검사가 끝난 뒤 실행한다.
async function inspectScreens(context, errors, workers) {
  const routes = require('../routes.json')
  const results = routes.map(([route]) => ({ route, checks: [], empty: [] }))
  const queue = routes.entries()
  async function inspect() {
    const page = await context.newPage()
    page.on('pageerror', (e) => errors.push(e.message))
    try {
      for (const [index, [route, view, operation]] of queue) {
        const result = results[index]
        try {
          const response = await page.goto(origin + '/adm' + (route === 'index' ? '?upload' : '/' + route), {
            waitUntil: 'domcontentloaded',
          })
          assert.equal(response.status(), 200)
          await page
            .locator('[data-surface="' + route + '"] [data-widget][aria-busy=false]')
            .first()
            .waitFor({ timeout: 6000 })
          assert.equal(await page.locator('.now-a2ui').getAttribute('data-view'), view)
          assert.deepEqual(await page.locator('[role=alert]').allTextContents(), [])
          result.checks.push('open')
          await exercise(page, result, operation)
          console.log('PASS', route, result.checks.length, result.checks.join(','), 'EMPTY', result.empty)
        } catch (e) {
          result.failure = e.message.slice(0, 150)
          console.log('FAIL', route, result.checks, result.failure)
        }
      }
    } finally {
      await page.close()
    }
  }
  await Promise.all(Array.from({ length: workers }, inspect))
  return results
}

async function run() {
  const browser = await chromium.launch({ executablePath: process.env.CHROME_PATH })
  const context = await browser.newContext({ locale: 'ko-KR', viewport: { width: 1350, height: 850 } })
  const page = await context.newPage()
  context.setDefaultTimeout(12000)
  const errors = []
  page.on('pageerror', (e) => errors.push(e.message))
  page.on('response', (r) => {
    if (r.status() >= 400) console.log(r.status(), new URL(r.url()).pathname)
  })
  try {
    await page.goto(origin + '/adm')
    const form = page.locator('#signin-form')
    await form.locator('[type=text]').first().fill('bandisso')
    await form.locator('[type=password]').fill(process.env.A2UI_TEST_PASSWORD)
    await form.locator('[type=submit]').click()
    // CMS 메뉴가 허용된 관리자는 글 목록으로 진입한다. 업로드는 시작 화면의 전용 주소에서 검사한다.
    await page.locator('[data-surface=cms-content]').waitFor()
    if (process.env.A2UI_UPLOAD_ONLY === 'true') {
      await page.goto(origin + '/adm?upload')
      await page.locator('[data-surface=index]').waitFor()
    }
    console.log('PASS 로그인')
    if (process.env.A2UI_REOPEN === 'true') {
      const denied = await page.request.get(origin + '/adm/share-code')
      assert.ok(
        denied.status() === 403 || !(await denied.text()).includes('data-view="admin/adminShareCode"'),
      )
      console.log('PASS 권한 회수')
      return
    }
    if (process.env.A2UI_UPLOAD_ONLY === 'true') {
      await page.getByLabel('폴더 ID').selectOption('f_user_test')
      const response = page.waitForResponse((r) => r.url() === origin + '/api/upload')
      await page
        .locator('[type=file]')
        .setInputFiles({ name: 'test.txt', mimeType: 'text/plain', buffer: Buffer.from('A2UI') })
      const upload = await response
      assert.equal(upload.status(), 201)
      const { fileOid, itemOid } = await upload.json()
      assert.ok(fileOid && itemOid)
      const list = await page.request.get(origin + '/api/files/list?folderOid=f_user_test')
      assert.ok((await list.json()).files.some((f) => f.oid === fileOid && f.itemOid === itemOid))
      console.log('PASS 파일 업로드 및 재조회')
      await attachment(page, origin)
      assert.deepEqual(errors, [])
      return
    }
    await page.goto(origin + '/adm/share-code')
    await page.locator('[data-widget=Grid_ShareCode] tbody tr').first().waitFor()
    const favorite = name=>page.getByRole('button',{name,exact:true})
    await favorite('대시보드').click()
    const board=page.locator('[data-dashboard]')
    await board.locator('[data-widget=people] time').waitFor()
    assert.equal(await board.getByRole('alert').count(),0)
    await favorite('나의 업무').click()
    await board.locator('[data-widget=links] a[href$="/share-code"]').waitFor()
    await board.locator('[data-widget=approval] time').waitFor()
    assert.equal(await board.getByRole('alert').count(),0)
    await page.keyboard.press('Escape')
    await page.getByRole('dialog').waitFor({state:'hidden'})
    console.log('PASS 서버 대시보드·사용자 수·허용 메뉴·승인함')
    await favorite('즐겨찾기').click()
    await favorite('현재 화면 추가').click()
    await favorite('고정').click()
    await favorite('고정 해제').waitFor()
    await page.reload()
    await favorite('즐겨찾기').click()
    await favorite('고정 해제').waitFor()
    await favorite('즐겨찾기 삭제').click()
    await favorite('현재 화면 추가').waitFor()
    await page.keyboard.press('Escape')
    await page.getByRole('dialog').waitFor({state:'hidden'})
    await page.locator('[data-widget=Grid_ShareCode] tbody tr').first().waitFor()
    await page.keyboard.press('Control+k')
    await page.getByRole('dialog').locator('input[type=search]').fill('등록')
    await page.locator('[data-palette]').filter({hasText:'등록'}).first().click()
    await page.locator('#edit-code').waitFor()
    await page.keyboard.press('Escape')
    console.log('PASS 서버 즐겨찾기·고정·재접속·삭제 및 명령 권한')
    await page.goto(origin + '/adm/hr-dept-user')
    await page.locator('[data-oid=deptoid0002]').click()
    const grid = page.locator('[data-widget=Grid_HrGroupUser]')
    await grid.locator('tbody tr').nth(5).waitFor()
    assert.equal(await grid.locator('tbody tr').count(), 6)
    await page.screenshot({ path: 'build/react-desktop.png' })
    await page.setViewportSize({ width: 390, height: 844 })
    await page.screenshot({ path: 'build/react-mobile.png', fullPage: true })
    assert.ok(await page.evaluate(() => document.body.scrollWidth <= innerWidth))
    await page.setViewportSize({ width: 1350, height: 850 })
    await grid.getByRole('button', { name: /등록|New/ }).click()
    const dialog = page.getByRole('dialog').last()
    await page.locator('#edit-userOid + button').click()
    const users = dialog.locator('table.records')
    await users.getByRole('columnheader', { name: /아이디|User ID/ }).waitFor()
    await dialog.getByRole('searchbox').fill('test')
    await dialog.getByRole('searchbox').press('Enter')
    await users.locator('tbody tr').filter({ hasText: 'Test(테스트)' }).getByRole('button', {name:/^(선택|Select)$/}).click()
    assert.equal(await page.locator('#edit-userOid').inputValue(), 'testoid')
    await page.locator('#edit-jobOid').fill('joboid05')
    await page.locator('#edit-itemStatus').selectOption('ENABLED')
    await page.locator('#edit-otherNote').fill('A2UI test')
    await dialog.locator('[type=submit]').click()
    const row = grid.locator('tbody tr').filter({ hasText: 'Test(테스트)' })
    await row.waitFor()
    console.log('PASS 소속 등록')
    await row.getByRole('button', { name: /수정|Edit/ }).click()
    await page.locator('#edit-otherNote').fill('A2UI edited')
    await dialog.locator('[type=submit]').click()
    await dialog.waitFor({ state: 'hidden' })
    await row.locator('td').first().locator('button').click()
    await dialog.getByText('A2UI edited', { exact: true }).waitFor()
    await page.keyboard.press('Escape')
    await row.getByRole('button', { name: /작업|Actions/ }).click()
    await dialog.getByText('삭제', { exact: true }).click()
    await dialog.locator('[type=submit]').click()
    await row.waitFor({ state: 'detached' })
    console.log('PASS 소속 수정, 상세, 삭제')
    // 격리된 H2의 관리자 설정에서 저장한 숫자를 다시 읽고 초기값을 복원한다.
    await page.goto(origin + '/adm/share-config')
    await page.locator('[data-oid=sharegroup0011]').first().click()
    const configGrid = page.locator('[data-widget=Grid_ShareConfig]')
    const configValue = dialog.locator('#edit-configValue')
    async function editSetting(oid) {
      const record = configGrid.locator('tr[data-oid="' + oid + '"]')
      await record.getByRole('button', { name: /수정|Edit/ }).click()
      await configValue.waitFor()
    }
    await editSetting('config0001')
    assert.equal(await configValue.evaluate(el => el.tagName), 'SELECT')
    assert.equal(await configValue.inputValue(), 'true')
    await page.keyboard.press('Escape')
    await dialog.waitFor({ state:'hidden' })
    await editSetting('config0002')
    assert.equal(await configValue.evaluate(el => el.tagName), 'INPUT')
    assert.equal(await configValue.inputValue(), '180')
    await configValue.fill('366')
    await dialog.locator('[type=submit]').click()
    await dialog.locator('#edit-error-configValue').waitFor()
    for (const days of ['179','180']) {
      await configValue.fill(days)
      await dialog.locator('[type=submit]').click()
      await dialog.waitFor({ state:'hidden' })
      await configGrid.locator('tr[data-oid=config0002]').getByText(days, {exact:true}).waitFor()
      await editSetting('config0002')
      assert.equal(await configValue.inputValue(), days)
    }
    await page.keyboard.press('Escape')
    await dialog.waitFor({state:'hidden'})
    console.log('PASS 관리자 설정 사용 여부, 숫자 범위, 저장·재조회·원복')
    await page.goto(origin + '/adm/hr-dept-user?editor=json')
    const spec = require('../fixtures/a2ui/hr-dept-user.page.json')
    await page.getByLabel('Page JSON').fill(JSON.stringify(spec))
    await page.getByLabel('Page URL').fill('dept-team')
    const posted = page.waitForResponse((r) => r.url().includes('/pages/dept-team?draft=false'))
    await page.getByRole('button', { name: '게시', exact: true }).click()
    assert.equal((await posted).status(), 201)
    await page.goto(origin + '/adm/a2ui/dept-team')
    await page.locator('.workspace.Column > .panel:first-child.empty').waitFor()
    await page.locator('[data-oid=deptoid0002]').click()
    await page.locator('[data-widget=Grid_HrGroupUser] tbody tr').nth(5).waitFor()
    assert.equal(await page.locator('.pager select').inputValue(), '20')
    console.log('PASS 게시 경로 복원 및 목록 행 수')
    const start = performance.now()
    const results = await inspectScreens(context, errors, 3)
    console.log('BROWSER', results.length, Math.round(performance.now() - start), 'ms')
    assert.deepEqual(
      results.filter((r) => r.failure),
      [],
    )
    if (process.env.A2UI_COMPARE_ROUNDS) {
      const { compare } = await import('../compare.mjs')
      await compare(page, origin, Number(process.env.A2UI_COMPARE_ROUNDS))
    }
    if (process.env.A2UI_MODEL_BUILD) await require('./model-server.cjs')(page, origin)
    await page.goto(origin + '/adm/approval-inbox')
    await page.getByText('문서 검토 요청',{exact:true}).click()
    await page.getByRole('button',{name:'승인',exact:true}).click()
    const decision=page.waitForResponse(r=>r.url()===origin+'/adm/api/approval/command')
    await page.getByRole('button',{name:'승인 확인',exact:true}).click()
    assert.equal((await decision).status(),204)
    await page.getByText('결재할 요청이 없습니다.',{exact:true}).waitFor()
    await page.getByRole('button',{name:'처리 이력',exact:true}).click()
    await page.getByText('문서 검토 요청',{exact:true}).click()
    await page.getByRole('dialog').getByText('반영 완료',{exact:true}).first().waitFor()
    await page.keyboard.press('Escape')
    console.log('PASS approval-inbox 승인·반영·이력')
    await page.goto(origin+'/adm/approval-settings')
    await page.getByRole('button',{name:'단계 추가',exact:true}).click()
    await page.getByLabel('후보 식별자').last().fill('testoid')
    await page.getByRole('button',{name:'설정 저장',exact:true}).click()
    await page.getByRole('button',{name:'적용 확인',exact:true}).click()
    await page.getByText('저장했습니다. 변경 차수 1',{exact:true}).waitFor()
    await page.reload()
    await page.getByText('2단계',{exact:true}).waitFor()
    await page.getByRole('button',{name:'업무 기본값 복원',exact:true}).click()
    await page.getByRole('button',{name:'적용 확인',exact:true}).click()
    await page.getByText('저장했습니다. 변경 차수 2',{exact:true}).waitFor()
    console.log('PASS approval-settings 설정·재조회·복원')
    const started = performance.now()
    const changes = await require('./crud-h2.cjs')(page, origin)
    changes.set('approval-settings',['결재선 저장','재조회','기본값 복원'])
    changes.set('approval-inbox',['승인','반영 완료','처리 이력'])
    console.log('H2 CRUD', changes.size, Math.round(performance.now() - started), 'ms')
    assert.deepEqual(errors, [])
    for (const route of changes.keys())
      assert.ok(
        results.some((r) => r.route === route),
        route,
      )
    for (const result of results) {
      if (result.empty.length) assert.ok(changes.has(result.route), result.route)
      result.changes = changes.get(result.route)
    }
    report(results, process.env.A2UI_COVERAGE)
  } catch (error) {
    console.log(
      errors,
      await page.locator('[role=alert],.alert').allTextContents(),
      new URL(page.url()).pathname,
    )
    await page.screenshot({ path: 'build/react-failure.png' })
    throw error
  } finally {
    await browser.close()
  }
}
run().catch((error) => {
  console.error(error)
  process.exitCode = 1
})
