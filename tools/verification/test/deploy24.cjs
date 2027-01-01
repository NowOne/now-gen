'use strict'

// accept-editor.cjs가 남긴 공개 주소와 해시를 같은 설치 주소에서 버전별로 대조한다.
const assert = require('node:assert/strict')
const { randomUUID } = require('node:crypto')
const fs = require('node:fs/promises')
const path = require('node:path')
const { chromium } = require('playwright-core')
const { AdminPage } = require('./support.cjs')
const { visit } = require('./accept-editor.cjs')

const env = process.env
const origin = env.A2UI_ORIGIN
const phase = env.DEPLOY_PHASE
const file = name => path.join(env.ACCEPT_EVIDENCE, name)
const read = async name => JSON.parse(await fs.readFile(file(name), 'utf8'))
const endpoint = '/adm/api/a2ui/pageinfo'

async function pageInfo(page, headers) {
  return page.request.post(origin + endpoint, {
    form: { path: '/adm/cms-content' }, headers: { ...headers, 'X-Requested-With':'XMLHttpRequest', Accept:'application/json' }, maxRedirects: 0
  })
}

async function verifyAccess(browser, posts) {
  const page = await browser.newPage({ locale: 'ko-KR' })
  const admin = new AdminPage(page, origin)
  await admin.loginAs(env.A2UI_TEST_LOGIN, env.A2UI_TEST_PASSWORD)
  await admin.openMenu('cms-content')
  for (const post of posts) await page.locator('.records tbody tr').filter({ hasText: post.title }).waitFor()
  const allowed = await pageInfo(page, admin.headers)
  assert.equal(allowed.status(), 200)
  assert.equal((await allowed.json()).kind, 'a2ui-page')

  // 직원용 게시판이 없는 설치에서도 로그인은 가능하다. 로그인 세션의 CSRF 토큰으로 같은 메뉴를 요청한다.
  const employee = await browser.newPage({ locale: 'ko-KR' })
  const staff = origin + '/staff/boards'
  await employee.goto(staff)
  const form = employee.locator('#signin-form')
  assert.equal(await form.locator('[name=isa_dm]').inputValue(), 'N')
  await form.locator('[type=text]').fill(env.A2UI_STAFF_LOGIN)
  await form.locator('[type=password]').fill(env.A2UI_STAFF_PASSWORD)
  const menu = employee.waitForResponse(response => response.url() === staff + '/menu')
  await form.locator('[type=password]').press('Enter')
  assert.equal((await menu).status(), 200)
  const csrf = await employee.request.get(staff + '/csrf', { maxRedirects: 0 })
  assert.equal(csrf.status(), 200)
  const token = await csrf.json()
  assert.ok(token.headerName && token.token)
  const requestId = 'deploy24-' + randomUUID()
  const denied = await pageInfo(employee, { [token.headerName]: token.token, 'X-Request-ID': requestId })
  assert.equal(denied.status(), 403)
  const trace = requestId + ' POST ' + endpoint + ' 403'
  const logs = await fs.readdir(env.DEPLOY_TRACE)
  for (const log of logs.filter(name => name.endsWith('.log'))) {
    const lines = await fs.readFile(path.join(env.DEPLOY_TRACE, log), 'utf8')
    if (lines.split(/\r?\n/).includes(trace))
      return { admin: allowed.status(), staff: denied.status(), requestId, trace }
  }
  throw Error('접근 로그에서 거부 요청을 찾지 못했습니다. ' + trace)
}

async function run() {
  assert.match(phase, /^(previous|candidate|restored)$/)
  const posts = await Promise.all(['public.json', 'official15.json'].map(read))
  const { stoppedUrl } = await read('editor.json')
  for (const url of [...posts.map(post => post.url), stoppedUrl]) assert.equal(new URL(url).origin, origin)
  const browser = await chromium.launch({ executablePath: env.CHROME_PATH })
  try {
    const report = await verifyAccess(browser, posts)
    report.browser = browser.version()
    report.phase = phase
    report.published = []
    const visitor = await browser.newPage({ locale: 'ko-KR' })
    for (const [i, post] of posts.entries()) {
      await visit(visitor, post, 'deploy24-' + phase + '-' + i)
      report.published.push({ path: new URL(post.url).pathname, status: 200, sha256: post.sha256 })
    }
    const stopped = await visitor.request.get(stoppedUrl, { maxRedirects: 0 })
    assert.equal(stopped.status(), 404)
    assert.ok(!(await stopped.text()).includes('정원 산책로가 열렸습니다.'))
    report.stopped = { path: new URL(stoppedUrl).pathname, status: stopped.status() }
    await fs.writeFile(file('deploy24-' + phase + '.json'), JSON.stringify(report, null, 2) + '\n')
  } finally {
    await browser.close()
  }
}

run().catch(error => {
  console.error(error.message.slice(0, 450), error.stack.split('\n').filter(line => line.includes('.cjs:')).slice(0, 5))
  process.exitCode = 1
})
