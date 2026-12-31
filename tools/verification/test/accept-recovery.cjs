// 운영자 명령은 모두 화면에서 실행한다. 방문자는 분리된 비로그인 브라우저로 직접 공개 주소를 연다.
'use strict'
const assert = require('node:assert/strict')
const {readFile,writeFile} = require('node:fs/promises')
const {join} = require('node:path')
const {setTimeout:delay} = require('node:timers/promises')
const {chromium} = require('playwright-core')
const {AdminPage} = require('./support.cjs')

const origin = process.env.A2UI_ORIGIN
const evidence = file => join(process.env.EVIDENCE_DIR,file)
const fixture = file => join(process.env.FIXTURE_DIR,file)
const button = (scope,name) => scope.getByRole('button',{name,exact:true})
const shot = (scope,name) => scope.screenshot({path:evidence(name+'.png'),animations:'disabled'})

async function schedule({admin,page,visitor,dialog}) {
  const row = page.locator('tr[data-oid="e2eNotice"]')
  const checkNotice = async title => {
    assert.equal((await visitor.goto(origin+'/site/notices/e2e/notice')).status(),200)
    assert.equal(await visitor.locator('h1').innerText(),title)
  }
  async function open() {
    await admin.openMenu('cms-content')
    await button(row,'작업').click()
    await button(dialog,'발행 관리').click()
    await dialog.getByText('현재 공개본').waitFor()
  }
  await checkNotice('공개 공지')
  await open()
  const due = Math.ceil((Date.now()+20000)/60000)*60000
  const local = new Date(due+9*3600000).toISOString().slice(0,16)
  await writeFile(fixture('due'),String(due))
  for(const attempt of [1,2]) {
    await dialog.getByLabel('예약 일시 (Asia/Seoul)').fill(local)
    await button(dialog,'예약하기').click()
    await button(dialog,'예약 확정').click()
    await dialog.getByText('발행을 예약했습니다.',{exact:true}).waitFor()
    await dialog.getByText('예약 대상 · 버전 3').waitFor()
    if(attempt===1) {
      await button(dialog,'예약 취소').click()
      await dialog.getByText(/예약을 취소했습니다/).waitFor()
      await checkNotice('공개 공지')
      await open()
    }
  }
  await shot(dialog,'schedule')
  await checkNotice('공개 공지')
  assert.ok(Date.now()<due,'예약 시각 전 확인')
  await delay(Math.max(0,due-Date.now()))
  for(let i=0;i<75;i++) {
    if(await readFile(fixture('failed'),'utf8').catch(()=>'')) break
    await delay(200)
  }
  assert.ok(Number(await readFile(fixture('failed'),'utf8'))>=due)
  await checkNotice('공개 공지')
  await open()
  await button(dialog,'다시 시도').waitFor()
  await shot(dialog,'failure')
  await writeFile(fixture('retry'),String(Date.now()))
  await button(dialog,'다시 시도').click()
  await dialog.getByText('재시도를 요청했습니다.',{exact:true}).waitFor()
  for(let i=0;i<25;i++) {
    await visitor.reload()
    if(await visitor.locator('h1').innerText()==='작업 중 공지') break
    await delay(300)
  }
  await checkNotice('작업 중 공지')
  await delay(2200)
  await checkNotice('작업 중 공지')
  await open()
  await dialog.getByText('버전 3',{exact:true}).first().waitFor()
  assert.equal(await button(dialog,'다시 시도').count(),0)
  await shot(dialog,'published')
}

async function recovery({admin,page,visitor,dialog}) {
  const log=[]
  const row = page.locator('tr').filter({hasText:'기록 '})
  const click = name => button(row,name).click()
  const confirm = name => button(dialog,name).click()
  const versions = new Map()
  const files = new Map()
  async function change(n) {
    await page.locator('#edit-cntTitle').fill('기록 '+n)
    await page.getByLabel('요약',{exact:true}).fill('요약 '+n)
    await page.locator('#edit-cntBody').fill('본문 '+n)
    await visitor.setContent('<h1>자료 '+n+'</h1>')
    const file = {name:'paper'+n+'.pdf',mimeType:'application/pdf',buffer:await visitor.pdf()}
    const image = {name:'cover'+n+'.png',mimeType:'image/png',buffer:await visitor.screenshot()}
    files.set(n,file.buffer)
    await page.getByLabel('첨부 파일').setInputFiles(file)
    await page.getByText(new RegExp(file.name+'.*업로드 완료')).waitFor()
    const chooser = page.waitForEvent('filechooser')
    await confirm(n===1?'대표 이미지 선택':'대표 이미지 교체')
    await (await chooser).setFiles(image)
    await page.getByText(new RegExp(image.name+'.*업로드 완료')).waitFor()
    if(!await dialog.getByLabel('변경 메모').isVisible()) await dialog.locator('summary').filter({hasText:'변경 이력'}).click()
    await page.getByLabel('변경 메모').fill('기록 수정 '+n)
    if(n===1) await page.getByLabel(/게시 시 이미지/).check()
    await confirm('바로 게시')
    await page.getByText('게시했습니다.',{exact:true}).waitFor()
    return page.getByRole('link',{name:'글 보기'}).getAttribute('href')
  }
  async function history(count) {
    await click('수정')
    await page.locator('#edit-cntTitle').waitFor()
    if(!await dialog.getByLabel('변경 메모').isVisible()) await dialog.locator('summary').filter({hasText:'변경 이력'}).click()
    const history = page.getByRole('region',{name:'버전 비교'})
    await history.getByText(/기록 수정 1/).waitFor()
    const labels = (await history.locator('ol li strong').allTextContents()).sort()
    assert.equal(labels.length,count)
    assert.match(labels[0],/^v1 .*기록 1/)
    assert.match(labels[1],/^v2 .*기록 2/)
    if(count===3) assert.match(labels[2],/^v3 .*현재 공개본.*기록 1/)
    return history
  }
  await admin.openMenu('cms-content')
  await button(page,'새 글 쓰기').click()
  const address = await change(1)
  const policy = process.argv[2]==='policy'
    ? await require('./cms-policy.cjs')({page,visitor,origin,address,versions,files}) : null
  async function verify(n,stage) {
    const expected = n?'기록 '+n:''
    assert.equal((await visitor.goto(origin+'/site/notices')).status(),200)
    assert.equal(await visitor.locator('a').filter({hasText:/기록 [12]/}).count(),n?1:0)
    if(n) await visitor.locator('a').filter({hasText:expected}).first().waitFor()
    await visitor.goto(origin+'/site/search?q='+encodeURIComponent('기록'))
    await visitor.getByText('검색 결과 '+(n?1:0)+'건').waitFor()
    if(n) await visitor.getByText(expected,{exact:true}).first().waitFor()
    assert.equal((await visitor.goto(address)).status(),n?200:404)
    if(!n) {
      if(policy) await policy(stage,n,versions.get(2))
      for(const url of versions.get(2)) assert.equal((await visitor.goto(url)).status(),404)
      log.push(stage+' 목록·검색 0건, 직접 주소·대표 이미지·첨부 404')
      return
    }
    assert.equal(await visitor.locator('h1').innerText(),expected)
    assert.match(await visitor.locator('article').innerText(),new RegExp('본문 '+n))
    const cover=visitor.locator('article img.cover')
    const file=visitor.locator('article a[download]')
    assert.ok(await cover.evaluate(el=>el.complete && el.naturalWidth>0))
    const links = [await cover.evaluate(el=>el.src),await file.evaluate(el=>el.href)]
    const download=visitor.waitForEvent('download')
    await file.click()
    assert.ok((await readFile(await (await download).path())).equals(files.get(n)))
    const media=links.map(url=>new URL(url).searchParams.get('media'))
    assert.ok(media.every(Boolean))
    if(versions.has(n)) assert.deepEqual(media,versions.get(n).map(url=>new URL(url).searchParams.get('media')))
    else versions.set(n,links)
    if(policy) await policy(stage,n,links)
    log.push(stage+' 목록·검색 1건, 같은 주소에서 '+expected+' 및 이미지·PDF 일치')
  }
  await verify(1,'최초 게시')
  await button(page,'계속 편집').click()
  assert.equal(await change(2),address)
  await verify(2,'수정 게시')
  await admin.openMenu('cms-content')
  await button(row,'게시 중단').waitFor()
  const actions=[]
  async function stop(scope,name) {
    await button(scope,name).click()
    actions.push(name)
  }
  await stop(row,'게시 중단')
  await stop(dialog,'중단 확정')
  await page.getByText(/게시를 중단했습니다/).waitFor()
  log.push('목록에서 게시 중단 '+actions.length+'회 ('+actions.join(' → ')+')')
  await verify(0,'중단')
  await click('휴지통으로 이동')
  await confirm('이동 확정')
  await page.getByText(/휴지통으로 이동했습니다/).waitFor()
  await verify(0,'휴지통')
  await button(page,'휴지통').click()
  await click('비공개로 복구')
  await confirm('복구 확정')
  await page.getByText(/비공개 초안으로 복구했습니다/).waitFor()
  await verify(0,'비공개 복구')
  await admin.openMenu('cms-content')
  const comparison = await history(2)
  await comparison.getByText(/대표 이미지 변경.*첨부 변경/).waitFor()
  await shot(comparison,'comparison')
  await confirm('이 버전으로 새 초안 만들기')
  await button(page,'새 초안 만들기').click()
  await dialog.first().waitFor({state:'hidden'})
  await verify(0,'v1 복원')
  await click('작업')
  await confirm('발행 관리')
  await dialog.getByText('버전 3',{exact:true}).waitFor()
  await confirm('지금 게시')
  await dialog.getByText('지금 게시했습니다.',{exact:true}).waitFor()
  await verify(1,'v3 재게시')
  await shot(visitor.locator('article'),'republished')
  await admin.openMenu('cms-content')
  await shot(await history(3),'history')
  await writeFile(evidence('recovery.txt'),log.join('\n')+'\n')
}

async function run() {
  const browser=await chromium.launch({executablePath:process.env.CHROME_PATH})
  const page=await browser.newPage({locale:'ko-KR',timezoneId:'Asia/Seoul',viewport:{width:1440,height:960}})
  const visitor=await browser.newPage({locale:'ko-KR'})
  const admin=new AdminPage(page,origin)
  const dialog=page.getByRole('dialog')
  page.setDefaultTimeout(9000)
  visitor.setDefaultTimeout(9000)
  try {
    await admin.loginAs(process.env.A2UI_TEST_LOGIN,process.env.A2UI_TEST_PASSWORD)
    const scenario = process.argv[2]==='schedule'?schedule:recovery
    await scenario({admin,page,visitor,dialog})
  } catch(error) {
    console.error(error.message.slice(0,460),await page.locator('[role=alert]').allTextContents(),error.stack.split('\n').filter(line=>line.includes('accept-recovery.cjs')).slice(0,4))
    process.exitCode=1
  } finally {
    await browser.close()
  }
}
run().catch(error=>{console.error(error.message);process.exitCode=1})
