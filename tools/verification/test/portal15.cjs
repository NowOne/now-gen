'use strict'

// A에서 검토를 통과한 페이지의 주소·파일을 그대로 B에서 읽는다. 브라우저별 쿠키는 공유하지 않는다.
const fs = require('node:fs/promises')
const path = require('node:path')
const {setTimeout: delay} = require('node:timers/promises')
const {chromium} = require('playwright-core')
const {assert, login, api} = require('./staff-support.cjs')
const {visit} = require('./accept-editor.cjs')
const {converse, restricted, free, team} = require('./accept-staff.cjs')

const {verifyRegistration, denyRegistration} = require('./portal-boards.cjs')
const origin = process.env.A2UI_ORIGIN
const file = name => path.join(process.env.ACCEPT_EVIDENCE, name)
const report = {official: {}, staff: {}}

async function checkOfficial(page, role, urls, post, allowed) {
  const statuses = report.official[role] = {}
  for (const [name, url] of Object.entries(urls)) {
    assert.equal(new URL(url).origin, origin)
    const response = await page.request.get(url, {maxRedirects: 0})
    statuses[name] = response.status()
    if (allowed) {
      assert.equal(response.status(), 200, role + ' ' + name)
      if (['home', 'list', 'search', 'detail'].includes(name))
        assert.ok((await response.text()).includes(post.title), role + ' ' + name)
    } else {
      assert.ok([401, 403, 404].includes(response.status()), role + ' ' + name + ' ' + response.status())
      const text = await response.text()
      assert.ok(!text.includes(post.title) && !text.includes(post.body))
      assert.ok(!response.headers()['content-disposition'])
    }
  }
}

async function checkTeam(page, role, article, attachment, allowed) {
  const statuses = report.staff[role] = {}
  for (const action of ['list', 'post', 'comments', 'file']) {
    const response = action === 'file'
      ? await page.request.get(attachment, {maxRedirects: 0})
      : await api(page, action, action === 'list' ? {board:article.board} : article)
    statuses[action] = response.status()
    if (allowed) {
      assert.equal(response.status(), 200, role + ' ' + action)
      if (action === 'comments') assert.equal((await response.json()).length, 2)
    } else {
      assert.ok([401, 403, 404].includes(response.status()), role + ' ' + action + ' ' + response.status())
    }
  }
}

async function revoke() {
  await fs.writeFile(file('revoke15'), 'AUTHOR')
  for (let i = 0; i < 300; i++) {
    if (await fs.access(file('revoked15')).then(() => true, () => false)) return
    await delay(100)
  }
  throw Error('시험 계정 소속 회수 신호 시간 초과')
}

async function run() {
  const post = JSON.parse(await fs.readFile(file('official15.json'), 'utf8'))
  post.url = origin + new URL(post.url).pathname
  const browser = await chromium.launch({executablePath:process.env.CHROME_PATH})
  try {
    report.registration = await verifyRegistration(browser, process.env.ACCEPT_EVIDENCE)
    const author = await login(browser, 'AUTHOR')
    const peer = await login(browser, 'PEER', true)
    const sales = await login(browser, 'SALES', true)
    report.employeeRegistration = await denyRegistration(sales)
    const visitor = await (await browser.newContext({locale:'ko-KR'})).newPage()
    visitor.setDefaultTimeout(8000)

    // 승인된 원문·대표 이미지·본문 이미지·첨부 PDF의 해시를 A와 대조한다.
    const reader = await author.context().newPage()
    reader.setDefaultTimeout(12000)
    await visit(reader, post, 'portal-approved')
    const urls = {
      home:origin+'/site', list:origin+'/site/pages',
      search:origin+'/site/search?q='+encodeURIComponent(post.title), detail:post.url,
      cover:await reader.locator('article img').first().evaluate(img => img.src),
      inline:await reader.locator('article img').last().evaluate(img => img.src),
      pdf:await reader.locator('article a[download]').evaluate(a => a.href)
    }
    urls.thumbnail = urls.cover + '&variant=thumb'
    report.path = new URL(post.url).pathname
    report.sha256 = post.sha256
    await checkOfficial(author, '개발팀', urls, post, true)
    await checkOfficial(sales, '영업팀', urls, post, false)
    await checkOfficial(visitor, '익명', urls, post, false)

    const freePage = await converse(author, sales, free, '사내 소풍', '영업팀 다')
    const teamPage = await converse(author, peer, team, '개발 일정', '개발팀 나')
    await restricted(sales, visitor, peer, teamPage)
    report.boards = ['자유·부서 글, 댓글과 답글', '부서 첨부 직접 다운로드', '전보 전후 동일 세션 확인']
    const params = new URL(teamPage).searchParams
    const article = {board:params.get('board'), oid:params.get('oid')}
    const attachment = await peer.locator('#download').evaluate(a => a.href)
    await checkTeam(author, '작성자', article, attachment, true)
    await checkTeam(sales, '영업팀', article, attachment, false)
    await checkTeam(visitor, '익명', article, attachment, false)

    // 같은 세션과 동일한 직접 주소에서 회수 직후를 확인한다. 다른 개발팀 직원의 권한은 유지된다.
    await revoke()
    await checkOfficial(author, '회수한 작성자', urls, post, false)
    await checkTeam(author, '회수한 작성자', article, attachment, false)
    await checkOfficial(peer, '회수 후 동료', urls, post, true)
    await checkTeam(peer, '회수 후 동료', article, attachment, true)
    const freeParams = new URL(freePage).searchParams
    const common = await api(author, 'post', {board:freeParams.get('board'), oid:freeParams.get('oid')})
    assert.equal(common.status(), 200)
    assert.equal((await common.json()).title, '사내 소풍')
    report.browser = browser.version()
    await fs.writeFile(file('portal15.json'), JSON.stringify(report, null, 2) + '\n')
  } finally {
    await browser.close()
  }
}

run().catch(error => {
  console.error(error.message.slice(0,500), error.stack.split('\n').filter(line => line.includes('.cjs:')).slice(0,5))
  process.exitCode = 1
})
