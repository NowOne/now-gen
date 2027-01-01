'use strict'
// 시뮬레이션 화면과 접근성 트리는 실제 기기·화면 읽기 프로그램의 관찰 결과와 분리한다.
const fs = require('node:fs/promises')
const path = require('node:path')
const {chromium} = require('playwright-core')
const {AdminPage} = require('./support.cjs')
const {A2UI_ORIGIN, A2UI_TEST_LOGIN, A2UI_TEST_PASSWORD, ACCEPT_EVIDENCE, CHROME_PATH} = process.env
const file = name => path.join(ACCEPT_EVIDENCE, 'admin-' + name)
const results = {method:'Chrome 키보드 자동화 · 조합 이벤트 모의 · 화면 폭 모의', checks:[], focus:[], screens:[]}
const button = (page, name) => page.getByRole('button', {name, exact:true})

async function exercise(context, width) {
  const page = await context.newPage()
  page.setDefaultTimeout(9000)
  await page.setViewportSize({width, height:width === 320 ? 720 : 900})
  const key = value => page.keyboard.press(value)
  const check = (name, pass, detail) => results.checks.push({width, name, pass:Boolean(pass), detail})
  const title = page.locator('#edit-cntTitle')
  const body = page.locator('#edit-cntBody')
  const publish = button(page,'바로 게시')
  const heading = '문화관 토요일 개장 ' + (width === 320 ? '모바일' : 'PC') + ' 공지 ' + '야외 정원과 어린이 문화 교실 이용 안내 '.repeat(4).trim()
  const copy = '토요일에 정원을 무료로 엽니다.'
  const active = locator => locator.evaluate(el => el === document.activeElement)

  async function shot(step) {
    const image = width + '-' + step + '.png'
    await page.screenshot({path:file(image), animations:'disabled',
      mask:[page.locator('input[type=password],#signin-form,.user-menu,.user-panel,[data-account]')]})
    const screen = await page.evaluate(() => ({
      pageOverflow:document.documentElement.scrollWidth - innerWidth,
      dialogOverflow:[...document.querySelectorAll('[role=dialog]')].map(el=>el.scrollWidth - el.clientWidth),
      focus:document.activeElement.id || document.activeElement.tagName
    }))
    results.screens.push({width, step, image:'admin-' + image, ...screen})
    check(step + ' 가로 넘침 없음', screen.pageOverflow <= 1 && screen.dialogOverflow.every(n => n <= 1))
  }

  // 목표를 찾을 때도 강제 focus, locator.press 또는 포인터 조작을 쓰지 않는다.
  async function tabTo(target, name, backwards = false) {
    await target.waitFor()
    for (let tabs = 0; tabs < 110; tabs++) {
      if (await active(target)) {
        const visible = await target.evaluate(el => {
          const box = el.getBoundingClientRect()
          const x = box.left + box.width / 2, y = box.top + box.height / 2
          return el.contains(document.elementFromPoint(x, y))
        })
        results.focus.push({width, name, tabs, backwards, visible})
        check(name + ' 키보드 초점 중심 노출', visible)
        return
      }
      await key(backwards ? 'Shift+Tab' : 'Tab')
    }
    throw Error(name + ' 키보드 접근 실패')
  }
  async function enter(name, backwards = false) {
    await tabTo(button(page,name),name,backwards)
    await key('Enter')
  }

  const admin = new AdminPage(page, A2UI_ORIGIN)
  await admin.openMenu('cms-content')
  await button(page,'새 글 쓰기').waitFor()
  const search = page.locator('.filters input[type=search]').first()
  const row = page.locator('.records tr[data-oid=e2eNotice]')
  await row.waitFor()
  await shot('list')
  check('공개본과 수정본 텍스트 구분', (await row.innerText()).includes('발행됨 · 수정본 있음'))
  await tabTo(search,'제목 검색')
  await page.keyboard.insertText('등록되지않은문화관공지')
  await key('Enter')
  await page.getByText('조회된 항목이 없습니다.').first().waitFor()
  await shot('empty')
  await tabTo(search,'조건 변경')
  await key('Control+a')
  await page.keyboard.insertText('공지')
  await key('Enter')
  await row.waitFor()
  check('제목 검색 결과 복귀', await row.isVisible())
  await enter('새 글 쓰기',true)
  await title.waitFor()
  await enter('바로 게시')
  const required = page.locator('#title-error')
  await required.waitFor()
  check('빈 제목 오류와 초점', await active(title) && await title.getAttribute('aria-describedby') === 'title-error'
    && await title.getAttribute('aria-invalid') === 'true' && await required.innerText() === '제목을 입력하세요.'
    && await required.evaluate(el => !el.closest('[role=alert],[aria-live]')), await required.ariaSnapshot())
  await shot('validation')
  await tabTo(title,'제목')
  await page.keyboard.insertText(heading)
  await tabTo(body,'본문')
  await page.keyboard.insertText(copy)
  await tabTo(title,'조합 입력',true)
  const before = []
  const monitor = req => {
    if (req.url().endsWith('/graphql') && req.postDataJSON()?.operationName === 'composeCmsContent') before.push('저장')
  }
  page.on('request',monitor)
  await title.dispatchEvent('compositionstart')
  await key('Enter')
  await title.dispatchEvent('compositionend')
  await page.getByLabel('대표 주소 경로').waitFor()
  page.off('request',monitor)
  check('한글 조합 중 미제출', before.length === 0 && await title.inputValue() === heading)
  check('입력 이름', await page.getByRole('textbox',{name:'제목',exact:true}).count() === 1
    && await page.getByRole('textbox',{name:'본문',exact:true}).count() === 1, [await title.ariaSnapshot(), await body.ariaSnapshot()])
  await shot('edit')
  await enter('미리보기',true)
  const iframe = page.frameLocator('iframe[title="사이트 미리보기"]')
  await iframe.getByRole('heading',{name:heading,exact:true}).waitFor()
  const preview = await iframe.locator('html').evaluate(el => ({client:el.clientWidth,scroll:el.scrollWidth}))
  check('미리보기 내용과 폭', preview.client === (width === 320 ? 320 : 1280) && preview.scroll <= preview.client, preview)
  await shot('preview')
  await key('Escape')
  await page.locator('iframe[title="사이트 미리보기"]').waitFor({state:'detached'})
  check('미리보기 종료 후 편집기 내 초점', await page.locator('.writing :focus').waitFor({timeout:2000}).then(() => true, () => false), await page.evaluate(() => document.activeElement.id || document.activeElement.tagName))

  // 저장 요청을 가로막아 대기 화면을 관찰한 뒤 한 번만 연결 실패를 발생시킨다.
  let release
  const hold = new Promise(resolve => {release = resolve})
  let interrupted = false
  const interrupt = async route => {
    if (route.request().postDataJSON()?.operationName !== 'composeCmsContent') return route.continue()
    interrupted = true
    await hold
    await route.abort('connectionfailed')
  }
  await page.route('**/graphql',interrupt)
  try {
    await enter('바로 게시')
    const busy = button(page,'저장 중…')
    await busy.waitFor()
    check('저장 중 중복 게시 차단', await publish.isDisabled() && await busy.isDisabled(), await busy.ariaSnapshot())
    await shot('pending')
  } finally {
    release()
  }
  const error = page.locator('.writing > [role=alert]').first()
  await error.waitFor()
  await page.unroute('**/graphql',interrupt)
  check('저장 실패 안내와 원고 유지', interrupted && await title.inputValue() === heading
    && (await body.innerText()).includes(copy) && await publish.isEnabled(), await error.ariaSnapshot())
  await shot('failure')
  await enter('바로 게시')
  const message = page.getByText('게시했습니다.',{exact:true})
  await message.waitFor()
  const link = page.getByRole('link',{name:'글 보기'})
  await link.waitFor()
  check('발행 완료 상태 안내',await message.getAttribute('role') === 'status', await message.ariaSnapshot())
  await shot('published')
  const visitor = await context.browser().newPage({locale:'ko-KR',viewport:page.viewportSize()})
  try {
    const response = await visitor.goto(await link.getAttribute('href'))
    check('비로그인 방문자 공개본 일치',response.status() === 200 && await visitor.locator('h1').innerText() === heading
      && (await visitor.locator('article').innerText()).includes(copy))
  } finally {await visitor.close()}
  await enter('목록')
  const notice = button(page,heading)
  await notice.waitFor()
  await shot('long-title')
  await tabTo(notice,'게시한 긴 제목')
  await key('Enter')
  await title.waitFor()
  check('재편집 원고 일치', await title.inputValue() === heading && (await body.innerText()).includes(copy))
  await page.close()
}

async function run() {
  await fs.mkdir(ACCEPT_EVIDENCE,{recursive:true})
  const browser = await chromium.launch({executablePath:CHROME_PATH})
  try {
    results.browser = browser.version()
    const context = await browser.newContext({locale:'ko-KR',timezoneId:'Asia/Seoul'})
    const login = await context.newPage()
    await new AdminPage(login,A2UI_ORIGIN).loginAs(A2UI_TEST_LOGIN,A2UI_TEST_PASSWORD)
    for (const width of [1440,320]) {
      try {await exercise(context,width)}
      catch (error) {
        const detail = error.message.slice(0,360)
        results.checks.push({width,name:'시나리오 중단',pass:false,detail})
        console.error(width,detail,error.stack.split('\n').filter(line=>line.includes('usability-admin.cjs')))
      }
      await fs.writeFile(file('results.json'),JSON.stringify(results,null,2)+'\n')
    }
    if(results.checks.some(item => !item.pass)) process.exitCode=1
  } finally {await browser.close()}
}

run().catch(error => {console.error(error.message.slice(0,400));process.exitCode=1})
