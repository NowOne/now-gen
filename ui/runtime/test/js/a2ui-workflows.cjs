'use strict'
const assert = require('node:assert/strict')
const { writeFileSync } = require('node:fs')
const screens = require('../../src/data/screens.json')
const click = (locator) => locator.evaluate((button) => button.click(), undefined, { timeout: 2500 })

async function settled(page, id) {
  await page.locator('[data-widget="' + id + '"][aria-busy=false]').waitFor({ timeout: 3500 })
  assert.deepEqual(await page.locator('[role=alert]').allTextContents(), [], id)
}

// 화면이 이전 결과를 계속 보여 주는 경우를 막기 위해 새 서버 응답까지 확인한다.
async function request(page, widget, action) {
  const [response] = await Promise.all([
    page.waitForResponse((r) => new URL(r.url()).pathname === '/graphql', { timeout: 4000 }),
    action(),
  ])
  assert.equal(response.status(), 200)
  const body = await response.json()
  assert.ok(!body.errors?.length, body.errors?.map((e) => e.message).join(', '))
  assert.ok(body.data)
  await settled(page, widget.id)
  const sent = response.request().postDataJSON()
  if (sent.operationName === 'requestByEncrypt') return null
  const op = widget.operations
  assert.equal(sent.operationName, widget.kind === 'View' ? op.get : (op.listWithPage ?? op.list))
  return sent.variables
}

async function modal(page, trigger, selector) {
  await click(trigger)
  const dialog = page.getByRole('dialog')
  await dialog
    .locator(selector + ', [role=alert]')
    .first()
    .waitFor({ state: 'attached', timeout: 3000 })
  assert.deepEqual(await dialog.locator('[role=alert]').allTextContents(), [])
  assert.ok(await dialog.locator(selector).count())
  await page.keyboard.press('Escape')
  await dialog.waitFor({ state: 'hidden', timeout: 2500 })
}

async function exercise(page, result, operation) {
  const { route, checks, empty } = result
  const s = screens.find((x) => x.route === route)
  assert.equal(s.operation, operation)
  const widgets = s.widgets.filter((w) => !s.dialogs.includes(w.id))
  for (const w of widgets) {
    const panel = page.locator('[data-widget="' + w.id + '"]')
    await settled(page, w.id)
    const test = (kind) => checks.push(w.id + '/' + kind)
    if (!w.binding) {
      await request(page, w, () => click(panel.getByRole('button', { name: /새로고침|Refresh/ })))
      test('refresh')
    }
    const create = panel.locator('.panel-head').getByRole('button', { name: /^(등록|New)$/ })
    if (await create.count()) {
      await modal(page, create, 'form [type=submit]')
      test('create-form')
    }
    const branch = panel.locator('.branch-title').first()
    const tree = /Tree|Folder/.test(w.kind)
    if (tree && (await branch.count())) {
      const search = panel.locator('input[type=search]')
      const name = await branch.textContent()
      await search.fill(name)
      assert.equal(await branch.textContent(), name)
      await search.fill('')
      test('tree-filter')
      const fold = panel.locator('[aria-expanded=true]').first()
      if (await fold.count()) {
        await click(fold)
        await click(panel.locator('[aria-expanded=false]').first())
        assert.equal(await panel.locator('[aria-expanded=false]').count(), 0)
        test('collapse-expand')
      }
    }
    const child = widgets.find((x) => x.binding?.source === w.id)
    if (child) {
      const rows = tree ? panel.locator('.branch-title') : panel.locator('.picker')
      if (!(await rows.count())) {
        empty.push(w.id, child.id + '/parent-empty')
        break
      }
      const available = route === 'hr-dept-user' ? 1 : Math.min(await rows.count(), 6)
      for (let index = 0; index < available; index++) {
        const selected = route === 'hr-dept-user' ? panel.locator('[data-oid=deptoid0002]') : rows.nth(index)
        const oid = await selected.getAttribute('data-oid')
        const inputs = await request(page, child, () => click(selected))
        const target = child.binding.filter?.oid ?? (s.flow === 'cms-content-taxon' ? 'taxonOid' : null)
        if (inputs && target)
          assert.ok(inputs.searchParam.columnList.some((c) => c.column === target && c.keyword === oid))
        if (inputs && child.entity === 'AmPermHashList') assert.equal(inputs.oid, oid)
        test('load-child')
        if (await page.locator('[data-widget="' + child.id + '"] :is(tbody tr, .picker)').count()) break
      }
    } else if (tree) {
      if (!(await branch.count())) empty.push(w.id)
      else {
        await click(branch)
        assert.equal(await panel.locator('.branch[data-selected=true]').count(), 1)
        test('select')
      }
    }
    if (w.kind === 'View') {
      if (await panel.locator('dl.details').count()) test('detail')
      else empty.push(w.id)
    }
    const pager = panel.locator('.pager select')
    if (await pager.count()) {
      const size = (await pager.inputValue()) === '20' ? '10' : '20'
      const params = await request(page, w, () => pager.selectOption(size))
      if (params) assert.equal(params.searchParam.size, Number(size))
      assert.equal(await pager.inputValue(), size)
      assert.ok((await panel.locator('tbody tr').count()) <= Number(size))
      test('resize')
    }
    if (w.kind !== 'Grid') continue
    if (w.id === 'Grid_HrUser') {
      for (const [column, keyword] of [['userName', '이'], ['userId', 'lee']]) {
        await panel.locator('.filters [name=' + column + ']').fill(keyword)
        const params = await request(page, w, () => click(panel.locator('.filters [type=submit]')))
        if (params) assert.deepEqual(params.searchParam.columnList, [{ column, keyword, opType: 'LIKE_LAST' }])
        const ids = await panel.locator('tbody tr[data-oid]').evaluateAll(rows => rows.map(row => row.dataset.oid))
        assert.deepEqual(ids.sort(), ['e2eLee1', 'e2eLee2'])
        await request(page, w, () => click(panel.getByRole('button', { name: /^(초기화|Reset)$/ })))
      }
      test('prefix-search')
    }
    const input = panel.locator('.filters input[type=search]').first()
    if (await input.count()) {
      const key = await input.getAttribute('name')
      await input.fill('A2UITest')
      const params = await request(page, w, () => click(panel.locator('.filters [type=submit]')))
      if (key === 'cacheKey') {
        assert.ok(!params?.searchParam.columnList.some((c) => c.column === key))
        assert.equal(await panel.locator('tbody tr').count(), 0)
      } else if (params)
        assert.ok(params.searchParam.columnList.some((c) => c.column === key && c.keyword === 'A2UITest'))
      test('search')
      await request(page, w, () => click(panel.getByRole('button', { name: /^(초기화|Reset)$/ })))
      assert.equal(await input.inputValue(), '')
      test('reset')
    }
    const row = panel.locator('tbody tr').first()
    if (!(await row.count())) {
      empty.push(w.id)
      continue
    }
    const sort = panel.locator('thead button:enabled').first()
    if (await sort.count()) {
      const before = await sort.textContent()
      await request(page, w, () => click(sort))
      assert.notEqual(await sort.textContent(), before)
      test('sort')
    }
    await modal(page, row.locator('.text-link').first(), 'dl.details')
    test('detail')
    const edit = row.getByRole('button', { name: /^(수정|Edit)$/ })
    if (await edit.count()) {
      await modal(page, edit, 'form [type=submit]')
      test('edit-form')
    }
    const actions = row.getByRole('button', { name: /^(작업|Actions)$/ })
    if (await actions.count()) {
      await modal(page, actions, 'button:not([aria-label])')
      test('actions')
    }
  }
}

async function attachment(page, origin) {
  const headers = await page.evaluate(() => ({
    [document.querySelector('meta[name=_csrf_header]').content]:
      document.querySelector('meta[name=_csrf]').content,
    'X-Requested-With': 'XMLHttpRequest',
  }))
  const multipart = {
    fileOid: 'e2e-temp-group',
    tempId: 'e2e-temp-item',
    file: { name: 'temp.txt', mimeType: 'text/plain', buffer: Buffer.from('E2E attachment') },
  }
  for (let i = 0; i < 2; i++) {
    const response = await page.request.post(origin + '/api/attach', { headers, multipart })
    assert.equal(response.status(), 201)
    assert.deepEqual(await response.json(), { fileOid: multipart.fileOid, itemOid: multipart.tempId })
  }
  const download = origin + '/api/attach/download/' + multipart.tempId
  const body = await page.request.get(download)
  assert.equal(body.status(), 200)
  assert.deepEqual(await body.body(), multipart.file.buffer)
  const cancel = await page.request.delete(
    origin + '/api/upload/' + multipart.tempId + '?fileOid=' + multipart.fileOid,
    { headers },
  )
  assert.equal(cancel.status(), 200)
  assert.equal((await page.request.get(download)).status(), 403)
  console.log('PASS 임시 첨부 재시도, 원본 조회, 취소, 취소 후 접근 거부')
}

function report(results, file = 'build/a2ui-coverage.json') {
  const counts = {}
  for (const { checks } of results)
    for (const check of checks) {
      const name = check.split('/').at(-1)
      counts[name] = (counts[name] ?? 0) + 1
    }
  const summary = {
    screens: results.length,
    failed: results.filter((r) => r.failure).length,
    empty: results.filter((r) => r.empty.length).length,
    counts,
  }
  writeFileSync(file, JSON.stringify({ summary, results }, null, 2) + '\n')
  console.log('COVERAGE', JSON.stringify(summary))
}

module.exports = { exercise, attachment, report }
