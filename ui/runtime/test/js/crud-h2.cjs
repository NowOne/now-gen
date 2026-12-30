'use strict'
const assert = require('node:assert/strict')
const screens = require('../../src/data/screens.json')

function controls(page, origin, results, failures) {
  const dialog = page.getByRole('dialog').last()
  const button = (parent, name) => parent.getByRole('button', { name, exact: true })
  const panel = (id) => page.locator('[data-widget="' + id + '"]')
  const check = (route, description) => {
    assert.ok(!results.has(route), route)
    results.set(route, description)
    console.log('PASS CRUD', route, description)
  }
  async function settled(id) {
    await page.locator('[data-widget="' + id + '"][aria-busy=false]').waitFor()
    assert.deepEqual(await page.getByRole('alert').allTextContents(), [], id)
    return panel(id)
  }
  async function open(route, parent) {
    const screen = screens.find((s) => s.route === route)
    const response = await page.goto(origin + '/adm/' + route)
    assert.equal(response.status(), 200)
    await page.locator('[data-surface="' + route + '"]').waitFor()
    const primary = await settled(screen.primary)
    if (!parent) return primary
    const children = screen.widgets.filter((w) => w.kind === 'Grid' && w.binding?.source === screen.primary)
    assert.equal(children.length, 1, route)
    await primary.locator('[data-oid="' + parent + '"]').click()
    return settled(children[0].id)
  }
  async function submit(values = {}) {
    for (const [key, value] of Object.entries(values)) {
      const input = dialog.locator('#edit-' + key)
      if (await input.evaluate((e) => e.tagName === 'SELECT')) await input.selectOption(value)
      else await input.fill(value)
    }
    await dialog.locator('[type=submit]').click()
    await dialog.waitFor({ state: 'hidden' })
    assert.deepEqual(await page.getByRole('alert').allTextContents(), [])
  }
  async function action(target, name) {
    const tree = await target.evaluate((e) => e.matches('.branch-title'))
    await button(tree ? target.locator('..') : target, '작업').click()
    await button(dialog, name).click()
  }
  async function add(p, values) {
    await button(p, '등록').click()
    await submit(values)
  }
  async function edit(target, values) {
    await action(target, '수정')
    await submit(values)
  }
  async function remove(target) {
    await action(target, '삭제')
    await submit()
  }

  // 화면을 다시 열 때마다 같은 부모를 선택한다. 수정한 행은 표시 순서가 아닌 서버 ID로 찾는다.
  async function grid(
    route,
    { values, created, changes, updated, parent, status, prepare, linked, afterDelete },
  ) {
    const p = await open(route, parent)
    const target = p.locator('tbody tr').filter({ has: page.getByText(created, { exact: true }) })
    assert.equal(await target.count(), 0, route)
    await button(p, '등록').click()
    if (prepare) await prepare()
    await submit(values)
    const oid = await target.getAttribute('data-oid')
    assert.ok(oid, route)
    const saved = p.locator('tr[data-oid="' + oid + '"]')
    await edit(saved, changes)
    await saved.getByText(updated, { exact: true }).waitFor()
    if (linked) await linked(oid)
    await open(route, parent)
    await saved.getByText(updated, { exact: true }).waitFor()
    await remove(saved)
    await open(route, parent)
    if (status) await saved.getByText(status, { exact: true }).waitFor()
    else assert.equal(await saved.count(), 0, route + ' 삭제 후 재조회')
    const detail = afterDelete ? await afterDelete(saved) : ''
    check(route, '등록·동일 ID 수정·삭제 후 재조회' + (status ? ' (' + status + ')' : '') + detail)
  }

  // 각 묶음이 독립된 화면에서 시작한다. 실패한 화면을 모두 보고하고 정상 결과만 기록한다.
  async function attempt(route, run) {
    try {
      await run()
    } catch (error) {
      console.error(
        'FAIL',
        route,
        error.message.slice(0, 300),
        await page.getByRole('alert').allTextContents(),
      )
      failures.push(error)
    }
  }
  return { page, open, add, edit, remove, action, grid, check, attempt }
}

// 업로드한 파일을 CMS가 참조하므로 두 검사는 한 탭에서 순서를 지킨다.
async function media(ui, origin) {
  const { page, open, edit, remove, check, attempt } = ui
  const row = (oid) => page.locator('tr[data-oid="' + oid + '"]')
  async function files() {
    return open('flm-file-manager', 'f_user_test')
  }
  async function upload() {
    const grid = await files()
    const [response] = await Promise.all([
      page.waitForResponse((r) => r.url() === origin + '/api/upload'),
      grid.locator('[type=file]').setInputFiles({
        name: 'crud.txt',
        mimeType: 'text/plain',
        buffer: Buffer.from('now-js CRUD'),
      }),
    ])
    assert.equal(response.status(), 201)
    const { fileOid, itemOid } = await response.json()
    assert.ok(fileOid && itemOid)
    await row(fileOid).getByText('crud.txt', { exact: true }).waitFor()
    const file = await page.request.get(origin + '/api/files/download/' + fileOid)
    assert.equal(file.status(), 200)
    assert.equal((await file.body()).toString(), 'now-js CRUD')
    return fileOid
  }

  const fileOid = await upload()
  await attempt('cms-content', () => require('./crud-cms.cjs')({ ...ui, fileOid }))
  await files()
  await edit(row(fileOid), { fileName: 'edited.txt' })
  await row(fileOid).getByText('edited.txt', { exact: true }).waitFor()
  await remove(row(fileOid))
  await files()
  await row(fileOid).getByText('비활성', { exact: true }).waitFor()
  const file = await page.request.get(origin + '/api/files/download/' + fileOid)
  assert.ok([403, 404].includes(file.status()), '삭제 후 다운로드 응답 ' + file.status())
  check('flm-file-manager', '업로드·이름 수정·삭제 후 비활성 및 다운로드 거절')
}

module.exports = async (page, origin) => {
  const results = new Map()
  const failures = []
  const other = await page.context().newPage()
  other.on('pageerror', (error) => failures.push(error))
  try {
    const admin = controls(page, origin, results, failures)
    const content = controls(other, origin, results, failures)
    await Promise.all([
      admin.attempt('admin', () => require('./crud-admin.cjs')(admin)),
      content.attempt('flm-file-manager', () => media(content, origin)),
    ])
  } finally {
    await other.close()
  }
  if (failures.length) throw new AggregateError(failures, '화면 변경 검증 실패')
  return results
}
