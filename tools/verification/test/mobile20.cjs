'use strict'

// 실제 Android IME·TalkBack 결과와 구분한다. Chromium의 조합 명령과 터치 입력을 사용한다.
const assert = require('node:assert/strict')
const fs = require('node:fs/promises')
const path = require('node:path')
const { chromium } = require('playwright-core')
const { AdminPage } = require('./support.cjs')
const { button, row } = require('./accept-staff.cjs')
const { A2UI_ORIGIN: origin, ACCEPT_EVIDENCE: directory } = process.env
const widths = [320, 360, 390, 412, 768]
const runId = Date.now().toString(36)
const report = { method: 'Chromium 모바일 문맥, 터치·화면 크기 전환·CDP 한글 조합 모의', cases: [] }
const file = name => path.join(directory, name)
const active = field => field.evaluate(el => el === document.activeElement)
const exact = (page, name) => page.getByRole('textbox', {name, exact:true})

async function layout(page, test, step, landscape = false) {
  const width = test.width
  const height = width === 768 ? 1024 : 780
  const size = landscape ? {width:height, height:width} : {width, height}
  await page.setViewportSize(size)
  await page.waitForFunction(w => innerWidth === w, size.width)
  const metrics = await page.evaluate(async () => {
    await new Promise(resolve => requestAnimationFrame(() => requestAnimationFrame(resolve)))
    return {
      width: innerWidth, height: innerHeight,
      overflow: Math.max(...[document.documentElement, ...document.querySelectorAll('[role=dialog]')]
        .map(el => el.scrollWidth - el.clientWidth)),
      touch: navigator.maxTouchPoints
    }
  })
  test.screens.push({step,...metrics})
  assert.equal(metrics.width,size.width)
  assert.equal(metrics.height,size.height)
  assert.ok(metrics.touch > 0)
  assert.ok(metrics.overflow <= 1,step + ' 가로 넘침 ' + metrics.overflow)
}

async function composition(page, field, start, completed, during) {
  if (!await active(field)) await field.tap()
  const session = await page.context().newCDPSession(page)
  try {
    await session.send('Input.imeSetComposition', {text:start, selectionStart:start.length, selectionEnd:start.length})
    if (during) await during()
    await session.send('Input.insertText', {text:completed})
  } finally { await session.detach() }
}

async function administrator(page, test) {
  const api = new AdminPage(page,origin)
  await api.openMenu('cms-content')
  await layout(page,test,'글 목록')
  await button(page,'새 글 쓰기').tap()
  const title = page.locator('#edit-cntTitle')
  const body = page.locator('#edit-cntBody')
  const publish = button(page,'바로 게시')
  await publish.tap()
  const titleError = page.locator('#title-error')
  await titleError.waitFor()
  assert.equal(await titleError.innerText(), '제목을 입력하세요.')
  assert.equal(await title.getAttribute('aria-invalid'), 'true')
  assert.ok(await titleError.evaluate(el => !el.closest('[role=alert],[aria-live]')))
  assert.equal(await title.getAttribute('aria-describedby'),'title-error')
  assert.ok(await active(title))
  assert.equal(await exact(page,'제목').count(),1)
  assert.equal(await exact(page,'본문').count(),1)
  const prefix = '공지 ' + runId + ' ' + test.width + ' '
  const heading = prefix + '한글'
  const text = '작은 화면의 한글 원고'
  const saves = []
  let submissions = 0
  page.on('request', req => {
    if (req.url().endsWith('/graphql') && req.postDataJSON()?.operationName === 'composeCmsContent') submissions++
    if (req.url().endsWith('/adm/api/drafts/save')) saves.push(req.postDataJSON())
  })
  await page.route('**/adm/api/drafts/save', r => r.abort('connectionfailed'),{times:1})
  await title.fill(prefix)
  await composition(page,title,'한ㄱ','한글',async () => {
    await page.keyboard.press('Enter')
    assert.equal(submissions,0)
  })
  assert.equal(await title.inputValue(),heading)
  await composition(page,body,'작은 화면의 한글 원','작은 화면의 한글 원고')
  assert.equal(await body.innerText(),text)
  await layout(page,test,'가로 편집',true)
  const retry = button(page,'임시 저장 재시도')
  await retry.waitFor()
  await page.getByText('저장 실패 · 입력을 유지했습니다.',{exact:true}).waitFor()
  assert.equal(saves.length,1)
  assert.equal(saves[0].automatic,true)
  assert.equal(await title.inputValue(),heading)
  assert.equal(await body.innerText(),text)
  assert.equal(submissions,0)
  await layout(page,test,'세로 재시도')
  await retry.tap()
  await page.getByText('임시 저장됨 · v1',{exact:true}).waitFor()
  assert.equal(saves.length,2)
  assert.equal(saves[1].automatic,false)
  assert.deepEqual(saves[0].values,saves[1].values)
  assert.equal(saves[1].values.cntTitle,heading)
  assert.ok(saves[1].values.cntBody.includes(text))
  // 조합 도중 두 번째 자동 저장을 발생시키고 조합 확정 뒤의 값도 직접 비교한다.
  await title.fill(prefix)
  await composition(page,title,'한ㄱ','한글',async () => {
    await page.getByText('임시 저장됨 · v2',{exact:true}).waitFor()
    assert.equal(saves[2].automatic,true)
    assert.equal(saves[2].values.cntTitle,prefix+'한ㄱ')
  })
  await page.getByText('임시 저장됨 · v3',{exact:true}).waitFor()
  assert.equal(saves.length,4)
  assert.equal(saves[3].automatic,true)
  assert.equal(saves[3].values.cntTitle,heading)
  assert.equal(await title.inputValue(),heading)
  assert.equal(await body.innerText(),text)
  test.draft = '자동 저장 실패 후 동일 원고 재시도(v1), 조합 중(v2)·확정 후(v3) 원고 대조'
  await button(page,'미리보기').tap()
  const preview = page.frameLocator('iframe[title="사이트 미리보기"]')
  await preview.getByRole('heading',{name:heading, exact:true}).waitFor()
  await page.keyboard.press('Escape')
  await page.locator('.writing :focus').waitFor()
  assert.equal(submissions,0)
  await publish.tap()
  await page.getByText('게시했습니다.', {exact:true}).waitFor()
  assert.equal(submissions,1)
  const link = await page.getByRole('link',{name:'글 보기'}).getAttribute('href')
  const visitor = await page.context().browser().newPage({isMobile:true,hasTouch:true,viewport:page.viewportSize()})
  try {
    assert.equal((await visitor.goto(new URL(link,origin).href)).status(),200)
    assert.equal(await visitor.locator('h1').innerText(),heading)
    assert.equal((await visitor.locator('article').innerText()).split(text).length-1,1)
  } finally { await visitor.close() }
  test.publish = submissions
}

async function employee(page, test) {
  await page.goto(origin + '/staff/boards?board=free20')
  await page.locator('#compose').tap()
  const heading = '직원 ' + runId + ' ' + test.width
  await page.locator('#title').fill(heading)
  await composition(page,page.locator('#body'),'회의 안','회의 안내')
  await layout(page,test,'가로 작성',true)
  await page.locator('#submit').tap()
  await page.locator('#subject').filter({hasText:heading}).waitFor()
  await page.locator('#modify').tap()
  await page.locator('#body').fill('수정한 회의 안내')
  await page.locator('#submit').tap()
  await page.locator('#content').filter({hasText:'수정한 회의 안내'}).waitFor()
  await layout(page,test,'세로 댓글')
  const field = exact(page,'댓글 쓰기')
  await composition(page,field,'언제인ㄱ','언제인가요')
  await page.route('**/staff/boards/comment', r=>r.abort('connectionfailed'),{times:1})
  await button(page.locator('#newComment'),'등록').tap()
  await page.locator('#newComment [role=alert]').filter({hasText:'다시 시도'}).waitFor()
  assert.equal(await field.inputValue(),'언제인가요')
  await button(page.locator('#newComment'),'등록').tap()
  const comment = row(page,'언제인가요')
  await comment.waitFor()
  assert.equal(await comment.count(),1)
  await button(comment,'답글').tap()
  const inline = page.locator('#inlineComment')
  await inline.locator('textarea').fill('두 시입니다')
  await button(inline,'등록').tap()
  for (const [from,to] of [['두 시입니다','세 시입니다'],['언제인가요','몇 시인가요']]) {
    await button(row(page,from),'수정').tap()
    await inline.locator('textarea').fill(to)
    await button(inline,'저장').tap()
    await row(page,to).waitFor()
  }
  await page.reload()
  for (const text of ['세 시입니다','몇 시인가요']) {
    await row(page,text).waitFor()
    assert.equal(await row(page,text).count(),1)
  }
  test.comments = '게시글·댓글·답글 등록 및 수정, 댓글 연결 실패 후 재시도와 재조회'
}

async function run() {
  assert.match(origin,/^http:\/\/127\.0\.0\.1:\d+$/)
  await fs.mkdir(directory,{recursive:true})
  const browser = await chromium.launch({executablePath:process.env.CHROME_PATH})
  try {
    report.browser = browser.version()
    for (const [role,task] of [['admin',administrator],['staff',employee]]) {
      const context = await browser.newContext({locale:'ko-KR',isMobile:true,hasTouch:true,viewport:{width:360,height:780}})
      const login = await context.newPage()
      if (role === 'admin') {
        await new AdminPage(login,origin).loginAs(process.env.A2UI_TEST_LOGIN,process.env.A2UI_TEST_PASSWORD)
      } else {
        await login.goto(origin+'/staff/boards')
        const form = login.locator('#signin-form')
        await form.locator('[type=text]').fill(process.env.AUTHOR)
        await form.locator('[type=password]').fill(process.env.AUTHOR_PASSWORD)
        await form.locator('[type=submit]').first().tap()
        await login.locator('nav a').first().waitFor()
      }
      await login.close()
      for (const width of widths) {
        const page = await context.newPage()
        page.setDefaultTimeout(9500)
        await page.setViewportSize({width,height:width===768 ? 1024 : 780})
        const test = {role,width,screens:[],pass:false}
        report.cases.push(test)
        try {
          await task(page,test)
          test.pass = true
        } catch (error) {
          test.error = error.message.slice(0,190)
          console.error(role,width,test.error,error.stack.split('\n').filter(s=>s.includes('mobile20.cjs:')).slice(0,2))
          await page.screenshot({path:file(role+'-'+width+'-failure.png'),mask:[page.locator('#signin-form,.user-panel,.user-menu')]})
          process.exitCode = 1
        } finally {
          await fs.writeFile(file('mobile20.json'),JSON.stringify(report,null,2)+'\n')
          await page.close()
        }
      }
      await context.close()
    }
  } finally {await browser.close()}
}
run().catch(e=>{ console.error(e.message.slice(0,200));process.exitCode=1 })
