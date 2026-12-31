'use strict'

const assert = require('node:assert/strict')
const { attachment, uploadManagedFile } = require('../../../ui/runtime/test/js/a2ui-files.cjs')

// 실행 JAR와 같은 세션·하위 경로로 실제 관리 화면과 임시 첨부 API를 확인한다.
module.exports = async function checkFiles(page, baseUrl) {
  const recovery = process.env.NOWJS_M9_CANCEL_RECOVERY === 'true'
  const fileManager = process.env.NOWJS_M9_FILE_MANAGER === 'true'
  const result = { fileManager, recovery }
  if (fileManager) {
    const route = 'flm-file-manager'
    const screen = require('../../../ui/runtime/src/data/screens.json').find((s) => s.route === route)
    const widget = screen.widgets.find((w) => w.kind === 'Grid' && w.entity === 'FlmFile')
    const folder = page.locator('[data-widget="' + screen.primary + '"] [data-oid="m9FixtureFolder"]')
    const grid = page.locator('[data-widget="' + widget.id + '"][aria-busy=false]')
    const response = await page.goto(baseUrl + '/adm/' + route)
    assert.equal(response.status(), 200)
    await folder.click()
    const oid = await uploadManagedFile(page, baseUrl, grid)
    await page.reload()
    await folder.click()
    await grid.locator('tr[data-oid="' + oid + '"]').getByText('crud.txt', { exact: true }).waitFor()
    assert.deepEqual(await page.getByRole('alert').allTextContents(), [])
    result.upload = 'PASS'
  }
  await attachment(page, baseUrl, recovery)
  result.temporary = 'PASS'
  return result
}
