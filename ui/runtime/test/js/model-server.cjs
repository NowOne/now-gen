'use strict'
const assert = require('node:assert/strict')
const fs = require('node:fs')
const path = require('node:path')

// 인증된 원본 메뉴에서 격리 빌드만 주입한다. 서버 라우팅과 GraphQL 응답은 바꾸지 않는다.
module.exports = async function testGeneratedUI(parent, origin, build = process.env.A2UI_MODEL_BUILD) {
  assert.match(origin, /^http:\/\/127\.0\.0\.1:\d+$/)
  const base = path.resolve(__dirname, '../../build')
  const target = fs.realpathSync(build)
  assert.match(path.relative(base, target).replaceAll('\\', '/'), /^inference-[\w-]+\/ui\/runtime\/dist$/)
  const bundle = fs.readFileSync(path.join(target, 'index.min.js'), 'utf8')
  const page = await parent.context().newPage()
  const errors = []
  page.on('pageerror', (error) => errors.push(error.message))
  page.setDefaultTimeout(9000)
  try {
    await page.route('**/dist/vite/nowjs.min.js*', (r) =>
      r.fulfill({
        contentType: 'text/javascript',
        body:
          'const previewRoot=document.querySelector(".now-a2ui");previewRoot.classList.remove("now-a2ui");previewRoot.id="app";\n' +
          bundle,
      }),
    )
    for (const [source, screen, size, key] of [
      ['hr-dept-user', 'dept-review', 20, 'userName'],
      ['hr-user', 'hr-user', 30, 'userEmail'],
    ]) {
      const response = await page.goto(origin + '/adm/' + source + '?screen=' + screen)
      assert.equal(response.status(), 200)
      const root = page.locator('[data-surface="' + screen + '"]')
      if (screen === 'dept-review') {
        await root.locator('.workspace.Column [data-oid=deptoid0002]').click()
        await root.locator('tbody tr').nth(5).waitFor()
        assert.equal(await root.locator('tbody tr').count(), 6)
        assert.equal(await root.locator('h1').textContent(), '부서별 검토')
      }
      await root.locator('tbody tr').first().waitFor()
      assert.equal(await root.locator('.pager select').inputValue(), String(size))
      const filter = root.locator('.filters [name=' + key + ']')
      await filter.fill('no-match-nowjs-0029')
      await filter.press('Enter')
      await root.locator('tbody tr').first().waitFor({ state: 'detached' })
      await root.getByRole('button', { name: '초기화', exact: true }).click()
      await root.locator('tbody tr').first().waitFor()
      assert.deepEqual(await page.getByRole('alert').allTextContents(), [])
      assert.deepEqual(errors, [])
      console.log('PASS MODEL H2', screen, size, key, '조회·검색·초기화')
    }
  } finally {
    await page.close()
  }
}
