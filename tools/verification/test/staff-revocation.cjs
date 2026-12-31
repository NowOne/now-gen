'use strict'

// 회수 전 열었던 원작성자 세션과 동일한 주소를 끝까지 사용한다.
const fs = require('node:fs/promises')
const path = require('node:path')
const {root, api, boardUrl, change, login, run, assert} = require('./staff-support.cjs')
const site = process.env.A2UI_ORIGIN + '/site'
const board = 'team'
const title = '열람범위확인13'
const report = path.resolve(__dirname, '../../../build/accept13/staff.json')
const ok = async request => {
  const response = await request
  assert.equal(response.status(), 200, response.url())
  return response.json()
}

run(async browser => {
  let author = await login(browser,'AUTHOR')
  const visitor = await browser.newPage()
  const create = {board, title, body:'사내 원문', requestId:'staff13post'}
  const free = await ok(api(author, 'save', {...create, board:'allstaff', title:'자유 소식', requestId:'staff13free'}, true))
  await author.goto(boardUrl(board))
  await author.locator('#compose').click()
  await author.locator('#title').fill(title)
  await author.locator('#body').fill(create.body)
  await author.locator('#file').setInputFiles({name:'internal.png',mimeType:'image/png',buffer:await author.screenshot()})
  await author.locator('#submit').click()
  await author.locator('#download').waitFor()
  const url = author.url()
  const article = {board,oid:new URL(url).searchParams.get('oid')}
  const file = await author.locator('#download').evaluate(el => el.href)
  const original = await ok(api(author,'post',article))
  const edit = {...article,revision:original.revision}
  const note = {...article,body:'부서 댓글',requestId:'staff13note'}
  const {id} = await ok(api(author,'comment',note,true))
  const reply = {...article,parentId:id,body:'부서 답글',requestId:'staff13reply'}
  const child = await ok(api(author,'comment',reply,true))
  const comments = await ok(api(author,'comments',article))
  assert.equal(comments.length,2)
  const originalFile = await author.request.get(file)
  assert.equal(originalFile.status(),200)
  const search = () => api(author,'list',{board,q:title})
  const warm = async () => {
    await author.goto(url)
    await author.locator('.comment-body').filter({hasText:reply.body}).waitFor()
    assert.deepEqual(await ok(api(author,'post',article)),original)
    assert.deepEqual(await ok(api(author,'comments',article)),comments)
    assert.equal((await ok(search())).total,1)
    assert.ok((await (await author.request.get(file)).body()).equals(await originalFile.body()))
  }

  // 직원 편집 API로 연결 추가·이전 시도 후 원본과 연결 수를 확인한다.
  for (const other of ['notice','allstaff']) {
    for (const fields of [{board:other},{boardOids:[board,other]}]) {
      const response = await api(author,'save',{...create,...edit,...fields},true)
      assert.ok([400,403,404].includes(response.status()))
    }
  }
  const results = []
  for (const [event,restore] of [['transfer','return'],['expire','renew'],['retire','reinstate'],['revoke','grant'],['mix',null]]) {
    await warm()
    const start = Date.now()
    const record = {event,start:new Date(start).toISOString(),revision:original.revision,comments:comments.length,status:{}}
    // 퇴직 시 로그인 자체가 해제된다. 기존 화면이 들고 있던 유효 토큰으로 회수 뒤 요청을 재현한다.
    const token = await ok(api(author,'csrf',{}))
    await change(event)
    const deny = async (name, request) => {
      const response = await request
      record.status[name] = response.status()
      assert.ok([401,403,404].includes(response.status()),event+' '+name+' '+response.status())
    }
    await deny('detail',api(author,'post',article))
    await deny('file',author.request.get(file))
    await deny('conversation',api(author,'comments',article))
    const write = (name,method,data) => deny(name,author.request.post(root+'/'+method,{
      data,headers:{[token.headerName]:token.token}
    }))
    await write('edit','save',{...edit,title:'수정 시도',body:'다른 내용'})
    await write('delete','remove',edit)
    // 같은 요청 ID로 재시도해도 이전 성공 응답을 다시 내주면 안 된다.
    await write('repeatComment','comment',note)
    await write('repeatReply','comment',reply)
    for (const [kind,input,key] of [['note',note,id],['reply',reply,child.id]]) {
      await write(kind+'Create','comment',{...input,requestId:event+kind})
      await write(kind+'Edit','comment',{...article,id:key,body:'수정 시도'})
      await write(kind+'Delete','remove-comment',{...article,id:key})
    }
    const otherBoard = api(author,'post',{board:'allstaff',oid:free.oid})
    if (event === 'retire') await deny('allstaff',otherBoard)
    else assert.equal((await ok(otherBoard)).revision,free.revision)
    if (event === 'mix') {
      const result = await ok(search())
      assert.equal(result.total,0)
      assert.equal(result.items.length,0)
      const detail = site+'/notices/'+article.oid
      for (const uri of [site,site+'/notices',site+'/search?q='+encodeURIComponent(title.slice(0,-2))]) {
        const page = await visitor.request.get(uri)
        assert.equal(page.status(),200)
        const html = await page.text()
        assert.ok(!html.includes(title) && !html.includes(create.body))
        if (uri.includes('search?')) assert.ok(html.includes('검색 결과 0건'))
      }
      const media = detail+'?revision='+original.revision+'&media='+original.fileOid
      await deny('public',visitor.request.get(detail))
      await deny('media',visitor.request.get(media))
      await deny('thumbnail',visitor.request.get(media+'&variant=thumb'))
    } else {
      await deny('search',search())
      await write('postCreate','save',{...create,requestId:event+'post'})
    }
    await author.goto(url)
    const signedOut = event === 'retire' && await author.locator('#signin-form').isVisible()
    if (signedOut) record.status.session = '퇴직 후 로그인 해제'
    else await author.locator('#error').waitFor()
    assert.ok(!(await author.locator('body').innerText()).includes(title))
    if (restore) {
      await change(restore)
      if (signedOut) author = await login(browser,'AUTHOR')
      await warm()
      record.recovered = new Date().toISOString()
    }
    record.elapsedMs = Date.now()-start
    results.push(record)
  }
  await fs.mkdir(path.dirname(report),{recursive:true})
  await fs.writeFile(report,JSON.stringify({requestIds:[note.requestId,reply.requestId],results},null,2)+'\n')
})
