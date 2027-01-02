'use strict'
const {chromium} = require('playwright-core')
const assert = require('node:assert/strict')
const {spawn} = require('node:child_process')
const {once} = require('node:events')
const fs = require('node:fs')
const path = require('node:path')
const {mkdtempSync} = fs
const {tmpdir} = require('node:os')
const {setTimeout: delay} = require('node:timers/promises')
const password = '$2a$10$dH/7ZYSVG5mzkkGAMRgY7eDq7i9DAUOLMFLXE8pw39mhkY0jrlqJ.'
let direct = false
const config = ['a','b','c','d','x'].flatMap((user,i)=>[
  '--solution.access.accounts['+i+'].username='+user,
  '--solution.access.accounts['+i+'].password='+password,
  '--solution.access.accounts['+i+'].role='+(user==='a' && /^p11[6-8]$/.test(process.argv[2])?'EDITOR':'READER')
])
async function launch(folder, base, dir, port=0, extra=[], probe=false, pg)  {
  const jar = 'solutions/'+folder+'/build/libs/'+fs.readdirSync('solutions/'+folder+'/build/libs')
    .find(name=>name.endsWith('.jar')&&!name.endsWith('-plain.jar')&&name.endsWith('-probe.jar')===probe)
  const init=path.join(dir,'company.sql')
  if(!pg)fs.writeFileSync(init, 'create schema if not exists ZETA;\n' +
    ['room','room_member','message','card_response','attachment','revision','mention','preference','audit','policy','work','reaction'].map(t=>
      'create table if not exists ZETA.now_chat_'+t+' as select * from PUBLIC.now_chat_'+t+' where 1=0;').join('\n'))
  if(['p109','p110'].includes(process.argv[2])) extra.push('--now.chat.brand='+(folder==='chat-host'?'teal':'invalid'))
  if(process.argv[2]==='p99' && folder==='chat-host' && !port)extra.push('--now.chat.approval.reviewer=b','--now.chat.approval.company=PUBLIC')
  if(process.argv[2]==='p94' && folder==='chat-host'){
    extra.push('--now.chat.hr=true')
    fs.appendFileSync(init,`
      create table now_hr_group(oid varchar primary key,group_name varchar,item_status varchar);
      create table now_hr_user(oid varchar primary key,user_id varchar,user_name varchar,dept_oid varchar,item_status varchar,user_status varchar);
      insert into now_hr_group values('g','개발','ENABLED'),('h','기획','ENABLED');
      insert into now_hr_user values ('a','E01','나','g','ENABLED','ACTIVE'),('b','E02','동명','g','ENABLED','ACTIVE'),('c','E03','동명','h','ENABLED','ACTIVE'),('d','E04','휴직','h','ENABLED','INACTIVE'),('outside','E05','외부','h','ENABLED','ACTIVE');
      create table ZETA.now_hr_group as select * from now_hr_group;
      create table ZETA.now_hr_user as select * from now_hr_user where oid='a';
      insert into ZETA.now_hr_user values('x','Z01','다른회사','g','ENABLED','ACTIVE');`)
  }
  if(process.argv[2]==='p118')extra.push('--now.chat.assist-models=PUBLIC/local')
  if(/^p11[78]$/.test(process.argv[2])){
    extra.push('--now.chat.tasks=true','--now.chat.meetings=true')
    if(folder==='chat-host')extra.push('--now.chat.approval.reviewer=b','--now.chat.approval.company=PUBLIC')
  }
  if(/^p11[6-8]$/.test(process.argv[2])){
    extra.push('--now.chat.retention-admin=PUBLIC/a')
    fs.appendFileSync(init,`
      insert into now_chat_room(oid,room_type,direct_first,direct_second,message_seq,change_seq) values('policy','DIRECT','c','d',4,5);
      insert into now_chat_room_member(oid,room_oid,user_oid,joined_at,visible_after,joined_change,read_seq) values('pm','policy','c',1,0,0,2),('pn','policy','d',1,0,0,0);
      insert into now_chat_message(oid,room_oid,sender_oid,request_id,message_seq,change_seq,content_type,content_version,body,sent_at) values
        ('txt1','policy','d','e1',1,5,'TEXT',2,'만료원본',100),
        ('file1','policy','d','e2',2,2,'FILE',1,'첨부.txt',1999999),
        ('txt2','policy','d','e3',3,3,'TEXT',1,'경계',2000000),
        ('yes1','policy','d','e4',4,4,'YES_NO',1,'예외',100);
      insert into now_chat_revision(oid,message_oid,room_oid,request_id,actor,changed_at,action,previous_seq,next_seq,body) values('old','txt1','policy','e5','d',150,'EDIT',1,5,'예전 원문');
      insert into now_chat_attachment(message_oid,file_name,media_type,payload) values('file1','첨부.txt','text/plain',X'6162');
    `)
  }
  if(/^p11[4-8]$/.test(process.argv[2]) && folder==='chat-host')extra.push('--probe.push=true')
  if(process.argv[2]==='p100' && folder==='chat-host')extra.push('--now.chat.cluster=true','--probe.push=true')
  const child = spawn('java',['-Dh2.bindAddress=127.0.0.1','-XX:TieredStopAtLevel=1','-jar',jar,'--spring.jpa.defer-datasource-initialization=true','--spring.sql.init.mode='+(pg?'never':'always'),
    '--spring.sql.init.data-locations='+require('node:url').pathToFileURL(init), '--server.address=127.0.0.1','--server.port='+port,
    pg?'--spring.datasource.url='+pg.url:'--spring.datasource.url=jdbc:h2:file:'+path.join(dir,'chat')+(process.argv[2]==='p100' && folder==='chat-host'?';AUTO_SERVER=TRUE':'')+';WRITE_DELAY=0',
    '--now.chat.companies[PUBLIC]=a,b,c,d','--now.chat.companies[ZETA]='+(pg?'a,x':process.argv[2]==='security'?'a,b,x':(['p94','p95'].includes(process.argv[2]) || /^p(10[1-9]|11[03-8])$/.test(process.argv[2]))?'a,x':'x'), ...config, ...(process.argv[2]==='security'?['--spring.datasource.hikari.maximum-pool-size=1']:[]), ...(direct?['--probe.direct=true']:[]), ...(['recovery','swap'].includes(process.argv[2])?['--probe.resume='+path.basename(dir)]:[]), ...extra],
    {windowsHide:true,env:pg?{...process.env,SPRING_DATASOURCE_PASSWORD:pg.password}:process.env})
  let log=''
  for (const stream of [child.stdout,child.stderr]) stream.on('data',chunk=>{log+=chunk})
  const stop = async()=>{if(child.exitCode===null && !child.signalCode){child.kill(); await once(child,'exit')}}
  try {
    for(let n=0;n<400 && child.exitCode===null;n++){
      const found=log.match(/Tomcat started on port (\d+)/)
      if(found) return {url:'http://127.0.0.1:'+found[1]+base+'/',port:+found[1],stop,child,log:()=>log}
      await delay(150)
    }
    throw Error(log.split('\n').filter(l=>/Caused by|ERROR|failed|Exception/.test(l)&&!l.includes('at org.')).slice(-14).join('\n'))
  }catch(e){await stop();throw e}
}
async function login(browser,url,user,options){
  const p=await browser.newPage(options)
  p.setDefaultTimeout(18000)
  p.on('pageerror',e=>console.error(e))
  await p.goto(url)
  await p.fill('[name=username]',user)
  await p.fill('[name=password]','chat-test')
  await p.click('button[type=submit]')
  await p.waitForSelector('#me')
  await p.waitForFunction(u=>document.querySelector('#me').textContent.includes(u),user)
  return p
}
const api=(p,route,body)=>p.evaluate(async ([route,body])=>{
  const r=await fetch('api/'+route,{method:body?'POST':'GET',redirect:'manual',
    headers:{'Content-Type':'application/json','X-Chat-Company':document.querySelector('#me')?.dataset.company||'PUBLIC','X-CSRF-TOKEN':document.querySelector('#me')?.dataset.csrf||''},
    body:JSON.stringify(body)})
  return [r.status,await r.json().catch(()=>null)]
},[route,body])
async function first(browser,server){
  const {url}=server
  const a=await login(browser,url,'a'), b=await login(browser,url,'b')
  await a.click('[data-peer=b]')
  await a.fill('#body','첫 대화')
  await a.click('#send')
  await a.getByText('첫 대화',{exact:true}).waitFor()
  await b.reload()
  await b.click('[data-room]')
  await b.getByText('첫 대화',{exact:true}).waitFor()
  assert.equal(await b.locator('[data-room]').count(),1)
  const room=await b.locator('[data-room]').getAttribute('data-room')
  const anon=await browser.newPage()
  assert.ok([302,401,403].includes((await anon.request.get(url+'api/history?roomId='+room,{maxRedirects:0})).status()))
  for(const user of ['c','x']){
    const p=await login(browser,url,user)
    assert.equal((await api(p,'history?roomId='+room))[0],403)
    assert.equal((await api(p,'open',{peer:user==='x'?'a':'x'}))[0],403)
    await p.close()
  }
  assert.equal((await api(a,'open',{peer:'a'}))[0],403)
  assert.equal((await ok(b,'open',{peer:'a'})).roomId,room)
  assert.equal((await api(a,'history?roomId='+room+'&before=0'))[0],400)
  assert.equal((await api(a,'changes?roomId='+room+'&after=9'))[0],400)
  assert.equal((await api(a,'probe'))[0],404)
  assert.deepEqual((await ok(a,'home')).cards.map(v=>v.type),['YES_NO'])
  await a.fill('#body','   ')
  await a.click('#send')
  await a.getByText('내용을 입력하세요.').waitFor()
  assert.equal((await ok(a,'history?roomId='+room)).snapshot.messageSeq,1)
  let original
  await a.route('**/api/send',async route=>{
    original=route.request().postDataJSON()
    await route.abort()
  },{times:1})
  await a.fill('#body','재시도 문장')
  await a.click('#send')
  await a.getByText('재시도',{exact:true}).waitFor()
  assert.equal(await a.inputValue('#body'),'재시도 문장')
  const retry=a.waitForRequest('**/api/send')
  await a.click('#send')
  assert.deepEqual((await retry).postDataJSON(),original)
  await at(b,2)
  await b.context().setOffline(true)
  await a.selectOption('#kind','YES_NO')
  await a.fill('#body','회의 가능하세요?')
  await a.click('#send')
  await at(a,3)
  assert.equal(await b.locator('[data-seq="3"]').count(),0)
  const messageId=await a.locator('[data-seq="3"]').getAttribute('data-id')
  assert.equal((await api(a,'respond',{roomId:room,messageId,value:'YES'}))[0],403)
  await b.context().setOffline(false)
  await at(b,3)
  await b.route('**/api/respond',route=>route.abort(),{times:1})
  await b.click('[data-value=NO]')
  await b.getByText('응답을 저장하지 못했습니다.').waitFor()
  assert.equal(await b.locator('[data-answer]').count(),0)
  await b.click('[data-value=YES]')
  for(const p of [a,b])await answer(p,3,'YES')
  assert.equal((await api(b,'respond',{roomId:room,messageId,value:'NO'}))[0],409)
  await bulk(b,room,4,50)
  for(const p of [a,b]){
    await visit(p)
    await at(p,53)
    assert.equal(await p.getAttribute('#timeline','data-count'),'50')
    await p.evaluate(()=>document.querySelector('#timeline').scrollTop=0)
    await at(p,1)
    await answer(p,3,'YES')
    assert.deepEqual((await renderedRange(p)).map(r=>r.seq),seqs(1,53))
    assert.equal((await ok(p,'history?roomId='+room)).snapshot.changeSeq,54)
  }
  assert.deepEqual((await renderedRange(a)).map(r=>r.body),(await renderedRange(b)).map(r=>r.body))
  console.log('S11',url,'53 messages, 54 changes',room)
}
// 실제 서버 응답을 보류해 순서만 바꾼다.
async function holdResponse(p,pattern){
  const captured=Promise.withResolvers(), resume=Promise.withResolvers()
  const timer=setTimeout(()=>captured.reject(Error('응답 대기 시간 초과 '+pattern)),18000)
  await p.route(pattern,async route=>{
    const result=await route.fetch()
    captured.resolve(await result.json())
    clearTimeout(timer)
    await resume.promise
    await route.fulfill({response:result})
  },{times:1})
  return {captured:captured.promise,release:resume.resolve}
}
async function uiRecovery(browser,{url}){
  const [a,b]=await Promise.all(['a','b'].map(user=>login(browser,url,user)))
  const failures=[]
  const check=(name,expected,actual)=>{
    console.log(name,actual)
    if(!require('node:util').isDeepStrictEqual(expected,actual)) failures.push({name,expected,actual})
  }
  const pick=async id=>{
    await a.click('[data-room="'+id+'"]')
    await a.waitForFunction(id=>document.querySelector('[data-room].active')?.dataset.room===id &&
      !document.querySelector('form').hidden && document.querySelector('#state').textContent==='연결됨',id)
  }
  const late=await holdResponse(a,'**/api/open')
  await a.click('[data-peer=b]')
  const ab=(await late.captured).roomId
  await a.click('[data-peer=c]')
  await connected(a)
  const ac=await a.getAttribute('[data-room].active','data-room')
  assert.notEqual(ac,ab)
  await a.fill('#body','C에게만')
  const delivered=a.waitForResponse('**/api/open')
  late.release()
  await delivered
  await b.waitForSelector('[data-room="'+ab+'"]',{timeout:5500}).catch(e=>{if(e.name!=='TimeoutError')throw e})
  check('새 대화 목록',[ab],await b.locator('[data-room]').evaluateAll(rows=>rows.map(r=>r.dataset.room)))
  check('최종 선택과 입력',['c','C에게만'],[await a.textContent('#title'),await a.inputValue('#body')])

  const {roomId:ad}=await ok(a,'open',{peer:'d'})
  await a.waitForSelector('[data-room="'+ad+'"]',{timeout:7500})
  assert.equal(await a.inputValue('#body'),'C에게만')
  assert.equal(await a.getAttribute('[data-room].active','data-room'),ac)
  await pick(ab)
  await a.route('**/api/history?*',route=>route.abort(),{times:1})
  await a.click('[data-room="'+ac+'"]')
  await a.waitForSelector('#notice:not(:empty)')
  check('잘못된 연결 표시',false,await a.textContent('#state')==='연결됨')
  await a.waitForSelector('form:visible',{timeout:5500}).catch(e=>{if(e.name!=='TimeoutError')throw e})
  check('첫 기록 복구',['c',true],[await a.textContent('#title'),await a.isVisible('form')])
  await connected(a)
  await a.route('**/api/history?*',route=>route.abort(),{times:1})
  await a.click('[data-room="'+ab+'"]')
  await a.waitForSelector('#notice:not(:empty)')
  await pick(ac)
  await a.fill('#body','방 전환 후 입력')
  await delay(3400)
  assert.equal(await a.inputValue('#body'),'방 전환 후 입력')
  assert.equal(await a.getAttribute('[data-room].active','data-room'),ac)
  let original
  await a.route('**/api/send',async route=>{
    original=route.request().postDataJSON()
    assert.equal((await route.fetch()).status(),200)
    await route.abort()
  },{times:1})
  await a.selectOption('#kind','YES_NO')
  await a.fill('#body','재시도 질문')
  await a.click('#send')
  await a.getByText('재시도',{exact:true}).waitFor()
  await a.reload()
  await pick(ab)
  assert.equal(await a.inputValue('#body'),'')
  await pick(ac)
  check('새로고침 후 전송 복구',['재시도 질문','YES_NO','재시도'],
    [await a.inputValue('#body'),await a.inputValue('#kind'),await a.textContent('#send')])
  if(await a.textContent('#send')==='재시도'){
    const retry=a.waitForResponse('**/api/send')
    await a.click('#send')
    const response=await retry
    assert.equal(response.status(),200)
    assert.deepEqual(response.request().postDataJSON(),original)
    await a.getByText('보내기',{exact:true}).waitFor()
    await a.reload()
    await pick(ac)
    assert.equal(await a.inputValue('#body'),'')
    assert.equal((await ok(a,'history?roomId='+ac)).snapshot.messageSeq,1)
  }

  const card=await ok(b,'send',send(ab,'old','과거 질문','YES_NO'))
  await bulk(b,ab,2,50)
  await pick(ab)
  assert.equal(await a.getAttribute('#timeline','data-count'),'50')
  const old=await holdResponse(a,'**/api/history?*before=*')
  await a.locator('#timeline').evaluate(t=>t.scrollTop=0)
  const snapshot=await old.captured
  assert.equal(snapshot.entries[0].message.messageId,card.messageId)
  assert.ok(!snapshot.entries[0].answer)
  const other=await login(browser,url,'a')
  const caught=a.waitForResponse(r=>r.url().includes('/api/changes?')&&r.url().endsWith('after=52')&&r.ok())
  const command={roomId:ab,messageId:card.messageId,value:'YES'}
  assert.equal((await ok(other,'respond',command)).changeSeq,52)
  await caught
  old.release()
  await at(a,1)
  assert.equal((await api(other,'respond',{...command,value:'NO'}))[0],409)
  assert.equal((await ok(b,'history?roomId='+ab+'&before=2')).entries[0].answer.value,'YES')
  check('늦은 과거 기록과 응답',[1,0],[await a.locator('[data-answer=YES]').count(),await a.locator('article [data-surface] button:enabled').count()])
  // 다음 기록의 스냅샷보다 삭제·수정·답변 알림이 먼저 도착한다.
  const removed=await ok(b,'send',send(ab,'removed','삭제 전'))
  const edited=await ok(b,'send',send(ab,'edited','수정 전'))
  const question=await ok(b,'send',send(ab,'question','확정 질문','YES_NO'))
  // 병렬로 저장한 본문의 숫자와 실제 메시지 순번은 다를 수 있다.
  const anchor=(await ok(a,'history?roomId='+ab+'&before=28')).entries.at(-1).message
  assert.equal(anchor.messageSeq,27)
  await a.click('#message-search summary')
  await a.fill('#query',anchor.content.body)
  await a.click('#find-message')
  await a.click('[data-hit="'+anchor.messageId+'"]')
  await a.waitForSelector('[data-seq="27"][data-target]')
  await connected(a)
  const next=await holdResponse(a,'**/api/history?*after=*')
  await a.click('#later')
  try {
    const page=await next.captured
    assert.deepEqual(page.entries.map(e=>e.message.messageId),[removed,edited,question].map(m=>m.messageId))
    for(const [m,action,body] of [[removed,'DELETE'],[edited,'EDIT','수정 후']]){
      await ok(b,'revise',{roomId:ab,messageId:m.messageId,expected:m.changeSeq,requestId:action,action,body})
    }
    const saved=await ok(other,'respond',{roomId:ab,messageId:question.messageId,value:'YES'})
    await a.waitForResponse(r=>r.url().includes('/api/changes?')&&r.url().endsWith('after='+saved.changeSeq)&&r.ok())
  } finally {next.release()}
  await at(a,question.messageSeq)
  const row=m=>a.locator('article[data-id="'+m.messageId+'"]')
  check('늦은 다음 기록과 변경',['삭제된 메시지','수정 후',1],[
    await row(removed).locator('p').innerText(),await row(edited).locator('p').innerText(),
    await row(question).locator('[data-answer=YES]').count()])

  // 방 목록을 아직 받은 적이 없어도 첫 일시 오류 뒤에는 자동 복구한다.
  const unavailable=route=>route.fulfill({status:503,body:'Unavailable'})
  const firstHome=async handler=>{
    // 기존 화면의 주기 조회가 첫 요청용 응답을 가져가지 않도록 한다.
    await b.goto('about:blank')
    await b.route('**/api/home',handler,{times:1})
    await b.goto(url)
  }
  await firstHome(unavailable)
  await b.locator('#root > [role=status]').filter({hasText:'대화를 불러오지 못했습니다'}).waitFor()
  await b.waitForSelector('[data-room="'+ab+'"]',{timeout:7500}).catch(e=>{if(e.name!=='TimeoutError')throw e})
  check('첫 목록 자동 복구',true,await b.isVisible('[data-room="'+ab+'"]'))
  assert.deepEqual(failures,[])
  await firstHome(unavailable)
  await b.getByRole('button',{name:'다시 시도',exact:true}).click()
  await b.waitForSelector('[data-room="'+ab+'"]')
  await firstHome(route=>route.fulfill({status:403}))
  await b.getByText('접근 권한이 없습니다.',{exact:false}).waitFor()
  assert.equal(await b.getByRole('button',{name:'다시 시도'}).count(),0)
}
async function run(folder,base,scenario){
  const dir=mkdtempSync(path.join(tmpdir(),'now-chat-'))
  const browser=await chromium.launch({channel:process.env.CHAT_BROWSER||'chrome',headless:true})
  let server
  try{
    server=await launch(folder,base,dir,0,scenario===extension?['--probe.extension=true']:[],((scenario===p100 || /^p11[4-8]$/.test(process.argv[2])) && folder==='chat-host') || scenario!==first && scenario!==uiRecovery && !/^p\d+$/.test(process.argv[2]))
    await scenario(browser,server,dir)
  }catch(e){
    for(const ctx of browser.contexts())for(const page of ctx.pages())console.error(page.url(),(await page.locator('body').innerText({timeout:1000}).catch(()=>'' )).slice(-65))
    console.error(server?.log().split('\n').filter(l=>/ERROR|Exception|WARN/.test(l)).slice(-10))
    throw e
  }finally{
    await browser.close()
    await server?.stop()
    fs.rmSync(dir,{recursive:true,force:true,maxRetries:5})
  }
}
const send=(roomId,requestId,body,type='TEXT')=>({roomId,requestId,content:{type,version:1,body}})
async function ok(p,route,body){
  const [status,result]=await api(p,route,body)
  assert.equal(status,200,route+' '+JSON.stringify(result))
  return result
}
async function concurrent(browser,{url}){
  const [a,b]=await Promise.all(['a','b'].map(u=>login(browser,url,u)))
  const [x,y]=await Promise.all([ok(a,'open',{peer:'b'}),ok(b,'open',{peer:'a'})])
  assert.equal(x.roomId,y.roomId)
  const id=x.roomId
  let db=await ok(a,'probe')
  assert.deepEqual(db.notifiers,[direct?'directNotifier':'chatNotifier'])
  assert.equal(db.rooms.length,1)
  assert.deepEqual(db.members,['a','b'])
  for (const peer of ['a','x','unknown']) assert.equal((await api(a,'open',{peer}))[0],403)
  assert.equal((await api(a,'send',send(id,'blank','   ')))[0],400)
  await a.reload()
  await a.click('[data-room]')
  let cmd,original
  await a.route('**/api/changes?*',route=>route.abort())
  await a.route('**/api/send',async route=>{
    cmd=route.request().postDataJSON()
    original=await (await route.fetch()).json()
    await route.abort()
  },{times:1})
  await a.fill('#body','같은 문장')
  await a.click('#send')
  await a.waitForSelector('#notice:not(:empty)')
  assert.equal(await a.inputValue('#body'),'같은 문장')
  assert.equal(await a.locator('article').count(),0)
  await a.unroute('**/api/changes?*')
  const retried=a.waitForRequest('**/api/send')
  await a.click('#send')
  assert.deepEqual((await retried).postDataJSON(),cmd)
  await a.waitForSelector('article')
  const copies=await Promise.all(Array.from({length:98},()=>ok(a,'send',cmd)))
  for(const copy of copies)assert.deepEqual(copy,original)
  assert.equal(original.messageSeq,1)
  assert.equal((await api(a,'send',send(id,cmd.requestId,'변조')))[0],409)
  db=await ok(a,'probe')
  assert.deepEqual(db.ids,[original.messageId])
  assert.equal(db.events.length,1)
  assert.equal(await a.locator('article').count(),1)
  const next=await ok(a,'send',send(id,'another','같은 문장'))
  const writes=await Promise.all(Array.from({length:11},(_,i)=>api(i%2?a:b,'send',send(id,i===4?'rollback':'concurrent'+i,'동시'+i))))
  assert.equal(writes[4][0],500)
  const saved=[original,next,...writes.filter(([s])=>s===200).map(([,m])=>m)].sort((x,y)=>x.messageSeq-y.messageSeq)
  assert.equal(saved.length,12)
  assert.deepEqual(saved.slice(2).map(m=>m.requestId).sort(),seqs(0,11).filter(i=>i!==4).map(i=>'concurrent'+i).sort())
  assert.deepEqual(saved.map(m=>m.messageSeq),seqs(1,12))
  db=await ok(a,'probe')
  assert.deepEqual(db.ids,saved.map(m=>m.messageId))
  assert.deepEqual(db.rooms,[{OID:id,MESSAGE_SEQ:12,CHANGE_SEQ:12}])
  assert.deepEqual(db.events.map(e=>e.changeSeq).sort((a,b)=>a-b),saved.map(m=>m.messageSeq))
  for(const p of [a,b]){
    await p.reload()
    await p.click('[data-room]')
    await p.waitForSelector('[data-seq="12"]')
    assert.equal(await p.locator('[data-room]').count(),1)
    assert.deepEqual((await renderedRange(p)).map(r=>r.id),db.ids)
  }
  const requests=[]
  a.on('request',req=>{if(req.url().includes('before='))requests.push(req.url())})
  await a.evaluate(()=>{for(let i=0;i<3;i++) document.querySelector('#timeline').dispatchEvent(new Event('scroll'))})
  await delay(200)
  assert.deepEqual(requests,[])
  console.log('S01 S02 S03',id,db.ids.length,db.events.length)
}
const seqs=(start,count)=>Array.from({length:count},(_,i)=>start+i)
// 동일한 H2 기록을 미리 조회해 네트워크 시간과 브라우저 렌더링을 분리한다.
async function virtualBench(browser,server,dir) {
  const p = await login(browser,server.url,'a')
  const {roomId} = await ok(p,'open',{peer:'b'})
  await ok(p,'seed',{room:roomId})
  await measureTimeline(p,browser,roomId)
  await p.close()
  await server.stop()
  // 같은 H2 파일을 독립 앱에서도 읽어 UI와 조회 비용을 각각 비교한다.
  Object.assign(server,await launch('chat','/chat',dir))
  const standalone = await login(browser,server.url,'a')
  await measureTimeline(standalone,browser,roomId)
}

async function measureTimeline(p,browser,roomId) {
  console.log('host',new URL(p.url()).pathname)
  const records = []
  const start = performance.now()
  let snapshot
  for (let before=100001; before>90001; before-=50) {
    const page = await ok(p,'history?roomId='+roomId+'&before='+before)
    snapshot ??= page.snapshot
    records.unshift(...page.entries)
  }
  assert.deepEqual(records.map(e=>e.message.messageSeq),seqs(90001,10000))
  console.log('H2+HTTP 200 pages ms',Math.round(performance.now()-start),browser.version())
  const cdp = await p.context().newCDPSession(p)
  for (const count of [100,1000,10000]) {
    await p.reload()
    await p.waitForSelector('[data-room]')
    await p.route('**/api/history?*', r=>r.fulfill({json:{snapshot,entries:records.slice(-count)}}),{times:1})
    await p.click('[data-room]')
    await p.waitForSelector('[data-seq="100000"]')
    await cdp.send('HeapProfiler.collectGarbage')
    const heap = (await cdp.send('Runtime.getHeapUsage')).usedSize
    const stats = await p.evaluate(async () => {
      const el = document.querySelector('#timeline')
      const samples = []
      let rows = 0
      for (let i=1;i<=25;i++) {
        const t = performance.now()
        el.scrollTop = (el.scrollHeight-el.clientHeight)*(1-i/30)
        await new Promise(done=>requestAnimationFrame(()=>requestAnimationFrame(done)))
        samples.push(performance.now()-t)
        rows = Math.max(rows,el.querySelectorAll('article').length)
      }
      return {rows,p95:samples.sort((a,b)=>a-b)[23]}
    })
    console.log('virtual',JSON.stringify({count,heap,...stats}))
    if (process.argv[3] !== 'baseline') {
      assert.ok(stats.rows>0 && stats.rows<60)
      const drift = await p.locator('#timeline').evaluate(async el => {
        const top = el.getBoundingClientRect().top
        const rows = [...el.querySelectorAll('article')]
        const visible = rows.find(r=>r.getBoundingClientRect().top >= top)
        const before = visible.getBoundingClientRect().top
        // 화면 밖에서 뒤늦게 이미지 높이가 확정되는 상황을 재현한다.
        const img = document.createElement('img')
        img.alt = '늦은 첨부'
        rows[0].append(img)
        img.src = 'data:image/svg+xml,<svg xmlns="http://www.w3.org/2000/svg" width="60" height="120"/>'
        await img.decode()
        await new Promise(done=>setTimeout(done,250))
        return Math.abs(visible.getBoundingClientRect().top - before)
      })
      assert.ok(drift<2, 'image drift '+drift)
    }
  }
}

async function bench(browser,{url}){
  const [a,b]=await Promise.all(['a','b'].map(u=>login(browser,url,u)))
  const {roomId:room}=await ok(a,'open',{peer:'b'})
  await ok(a,'seed',{room})
  console.log(require('node:os').cpus()[0].model,Math.round(require('node:os').totalmem()/2**30),'GiB')
  for(const end of [100000,50000,50,75050]){
    const plan=await a.evaluate(async url=>(await fetch(url)).text(),'api/plan?room='+room+'&end='+end)
    console.log(end,plan.match(/PUBLIC\.\w+_INDEX_\w+|scanCount: \d+/g))
    assert.match(plan,/INDEX_/)
    assert.ok(+plan.match(/scanCount: (\d+)/)[1]<=52,plan)
    const route='history?roomId='+room+(end===100000?'':end===75050?'&after=75000':'&before='+(end+1))
    const times=[]
    for(let i=-2;i<20;i++){
      const t=performance.now()
      const {entries}=await ok(b,route)
      if(i>=0)times.push(performance.now()-t)
      assert.deepEqual(entries.map(e=>e.message.messageId),seqs(end-49,50).map(n=>'m'+n))
    }
    times.sort((x,y)=>x-y)
    console.log('ms',end,((times[9]+times[10])/2).toFixed(2),times[18].toFixed(2))
  }
  await a.reload()
  await a.click('[data-room]')
  await a.waitForSelector('[data-seq="100000"]')
  await a.evaluate(()=>document.querySelector('#timeline').scrollTop=0)
  await a.waitForSelector('#timeline[data-first="99901"]')
  const anchor=a.locator('[data-seq="99951"]')
  const top=await anchor.evaluate(e=>e.getBoundingClientRect().top)
  await ok(b,'send',send(room,'more','새 기록'))
  await a.fill('#body','마지막')
  await a.click('#send')
  await a.waitForSelector('#timeline[data-last="100002"]')
  assert.equal(await anchor.evaluate(e=>e.getBoundingClientRect().top),top)
  assert.deepEqual((await renderedRange(a)).map(r=>r.seq),seqs(99901,102))
  console.log('S14 OK')
}
const connected=p=>p.waitForFunction(()=>document.querySelector('#state')?.textContent==='연결됨')
async function visit(p){
  await p.reload()
  await p.click('[data-room]')
  await connected(p)
}
// 화면 밖 행은 DOM에서 빠지므로 실제로 스크롤하며 적재 구간과 원문을 대조한다.
async function at(p,n){
  await p.waitForFunction(n=>{
    const el=document.querySelector('#timeline')
    return +el?.dataset.first<=n && +el?.dataset.last>=n
  },n,{timeout:20000})
  await p.evaluate(n=>{
    const el=document.querySelector('#timeline')
    if(!el.querySelector('[data-seq="'+n+'"]'))
      el.scrollTop=Math.max(15,(n-Number(el.dataset.first))*el.scrollHeight/Number(el.dataset.count)-el.clientHeight/2)
  },n)
  await p.waitForSelector('[data-seq="'+n+'"]',{timeout:5000})
}
async function renderedRange(p){
  return p.locator('#timeline').evaluate(async el=>{
    const rows=new Map()
    el.scrollTop=15
    for(let i=0;i<Number(el.dataset.count)+2;i++){
      await new Promise(done=>requestAnimationFrame(()=>requestAnimationFrame(done)))
      for(const r of el.querySelectorAll('article')){
        const {id,seq}=r.dataset
        if(rows.has(+seq) && rows.get(+seq).id!==id) throw Error('순번 충돌')
        rows.set(+seq,{id,seq:+seq,body:r.querySelector('p')?.innerText})
      }
      if(el.scrollTop+el.clientHeight>=el.scrollHeight-1)break
      el.scrollTop+=el.clientHeight*0.8
    }
    if(rows.size!==Number(el.dataset.count)) throw Error('렌더링 누락 '+rows.size+'/'+el.dataset.count)
    return [...rows.values()]
  })
}
async function same(p,ids){
  await at(p,ids.length)
  assert.deepEqual((await renderedRange(p)).map(r=>r.id),ids)
}
async function recovery(browser,server,dir){
  const [a,b]=await Promise.all(['a','b'].map(u=>login(browser,server.url,u)))
  const {roomId:id}=await ok(a,'open',{peer:'b'})
  await Promise.all([visit(a),visit(b)])
  const crash=once(server.child,'exit')
  await ok(a,'crash',{})
  const req=a.waitForRequest('**/api/send')
  await a.fill('#body','커밋 직후')
  await a.click('#send')
  const cmd=(await req).postDataJSON()
  assert.equal((await crash)[0],87)
  await a.waitForSelector('#notice:not(:empty)')
  assert.equal(await b.locator('article').count(),0)
  Object.assign(server,await launch('chat-host','/desk',dir,server.port,[],true))
  await at(b,1)
  await Promise.all([connected(a),connected(b)])
  const retried=a.waitForResponse('**/api/send')
  await a.click('#send')
  const response=await retried
  assert.equal(response.status(),200)
  await a.waitForFunction(()=>document.querySelector('#send').textContent==='보내기')
  const saved=(await ok(a,'history?roomId='+id)).entries[0].message
  assert.equal(saved.requestId,cmd.requestId)
  let db=await ok(a,'probe')
  assert.deepEqual(db.ids,[saved.messageId])
  assert.equal(db.events.length,0)
  await same(a,db.ids); await same(b,db.ids)
  console.log('S04',saved.messageId)
  const pages=[]
  let block=true
  await b.route('**/api/changes?*',async route=>{
    const params=new URL(route.request().url()).searchParams
    const after=+params.get('after')
    pages.push([after,+params.get('through')])
    if(block && after>=51)return route.abort()
    await route.continue()
  })
  await b.context().setOffline(true)
  for(let i=0;i<105;i+=5)await Promise.all(seqs(i,5).map(n=>ok(a,'send',send(id,'delay'+n,'누락 '+n))))
  await b.context().setOffline(false)

  for(let i=0;i<100&&!pages.some(([k])=>k===51);i++)await delay(100)
  assert.ok(pages.some(([k,t])=>k===51&&t===106),JSON.stringify(pages))
  await b.context().setOffline(true)
  await ok(a,'send',send(id,'late','추가'))
  block=false
  await b.context().setOffline(false)
  db=await ok(a,'probe')
  await same(b,db.ids)
  assert.ok(pages.filter(([k])=>k===51).length>=2)
  console.log('S05',JSON.stringify(pages.slice(-8)))
  const c=await login(browser,server.url,'b'), d=await login(browser,server.url,'b')
  const frames=[]
  await c.routeWebSocket('**/signal/**',socket=>{
    const target=socket.connectToServer()
    target.onMessage(frame=>{
      if(frame==='ready')return socket.send(frame)
      frames.push(frame)
      if(frames.length===2)for(const value of [frame,frame,frames[0]])socket.send(value)
    })
  })
  await Promise.all([visit(c),visit(d)])
  await d.context().setOffline(true)
  for(const key of ['one','two'])await ok(a,'send',send(id,key,key))
  await at(c,109)
  await delay(250)
  const start=performance.now()
  await ok(b,'send',send(id,'lost','유실'))
  await at(c,110)
  assert.deepEqual(frames.map(Number),[108,109,110])
  console.log('S06 3000ms',Math.round(performance.now()-start))
  await d.context().setOffline(false)
  const tail=async(p,n)=>{
    await at(p,n)
    // 복구된 전체 구간을 스크롤하며 DOM에서 읽고 서버의 마지막 N개와 순서까지 대조한다.
    const rendered=await renderedRange(p)
    assert.ok(rendered.length>=50)
    const ids=(await ok(a,'probe')).ids
    assert.equal(ids.length,n)
    assert.deepEqual(rendered.map(r=>r.seq),seqs(n-rendered.length+1,rendered.length))
    assert.deepEqual(rendered.map(r=>r.id),ids.slice(-rendered.length))
  }
  for(const p of [b,c,d])await tail(p,110)
  await c.close()
  await ok(d,'send',send(id,'last','마지막'))
  await tail(b,111); await tail(d,111)
  console.log('S07 OK')
}
async function bulk(p,room,start,count) {
  for(let i=start;i<start+count;i+=6)await Promise.all(seqs(i,Math.min(6,start+count-i)).map(n=>ok(p,'send',send(room,'n'+n,'메시지'+n))))
}
const answer=async(p,n,value)=>{await at(p,n);return p.waitForSelector('[data-seq="'+n+'"] [data-answer="'+value+'"]')}
async function cards(browser,{url}){
  for(const next of [false,true]){
    const who=next?'c':'b'
    const [a,b,c]=await Promise.all(['a',who,who].map(u=>login(browser,url,u)))
    const {roomId}=await ok(a,'open',{peer:who})
    await bulk(a,roomId,1,79)
    for(const p of [a,b,c]){
      await p.reload()
      await p.click('[data-room="'+roomId+'"]')
      await connected(p)
    }
    await a.selectOption('#kind','YES_NO')
    await a.fill('#body','같이 갈까요?')
    await a.click('#send')
    await at(b,80)
    const messageId=await b.locator('[data-seq="80"]').getAttribute('data-id')
    await bulk(a,roomId,81,20)
    await at(a,100); await at(c,100)
    await at(b,80); await at(c,80)
    await a.context().setOffline(true)
    const before=await ok(b,'probe')
    await ok(b,'rejectAnswer',{})
    const rejected=b.waitForResponse('**/api/respond')
    await b.click('[data-value="YES"]')
    assert.equal((await rejected).status(),500)
    await b.waitForSelector('article [data-surface] button:enabled')
    assert.equal(await b.locator('[data-answer]').count(),0)
    assert.deepEqual(await ok(b,'probe'),before)
    await ok(b,'allowAnswer',{})
    const r1=b.waitForResponse('**/api/respond'),r2=c.waitForResponse('**/api/respond')
    await Promise.all([b.click('[data-value="YES"]'),c.click('[data-value="NO"]')])
    const responses=await Promise.all([r1,r2])
    assert.deepEqual(responses.map(r=>r.status()).sort(),[200,409])
    const value=responses[0].status()===200?'YES':'NO'
    const again=await ok(b,'respond',{roomId,messageId,value})
    assert.equal(again.changeSeq,101)
    assert.equal((await api(b,'respond',{roomId,messageId,value:value==='YES'?'NO':'YES'}))[0],409)
    for(const p of [b,c])await answer(p,80,value)
    assert.equal(await a.locator('[data-answer]').count(),0)
    const db=await ok(b,'probe')
    assert.equal(db.answers,before.answers+1)
    assert.equal(db.events.length,before.events.length+1)
    if(next)await ok(b,'send',send(roomId,'n101','추가'))
    await a.context().setOffline(false)
    await answer(a,80,value)
    if(next)await at(a,101)
    const last=next?101:100
    assert.equal((await ok(a,'history?roomId='+roomId)).snapshot.messageSeq,last)
    for(const p of [a,b]){
      await p.reload()
      await p.click('[data-room="'+roomId+'"]')
      await answer(p,80,value)
      await p.evaluate(()=>document.querySelector('#timeline').scrollTop=0)
      await at(p,last-99)
      await answer(p,80,value)
    }
    await bulk(b,roomId,last+1,35)
    await a.reload()
    await a.click('[data-room="'+roomId+'"]')
    await at(a,last+35)
    assert.equal(await a.locator('[data-seq="80"]').count(),0)
    await a.evaluate(()=>document.querySelector('#timeline').scrollTop=0)
    await answer(a,80,value)
    console.log('S08',last,value,again.changeSeq)
    await Promise.all([a,b,c].map(p=>p.close()))
  }
}
function watch(page){
  const frames=[]
  page.on('websocket',ws=>ws.on('framereceived',f=>{if(f.payload!=='ready')frames.push(f.payload)}))
  return frames
}
async function noSocket(p,room,company='PUBLIC'){
  const result=await p.evaluate(([room,company])=>new Promise(resolve=>{
    const ws=new WebSocket(new URL('signal/'+company+'/'+room,location.href).href.replace(/^http/,'ws'))
    ws.onmessage=()=>{resolve('leak');ws.close()}
    ws.onclose=()=>resolve('closed')
    setTimeout(()=>{resolve('timeout');ws.close()},5000)
  }),[room,company])
  assert.equal(result,'closed')
}
async function selectCompany(p,company){
  await p.selectOption('#company',company)
  await p.waitForFunction(company=>document.querySelector('#me')?.dataset.company===company,company)
}
async function security(browser,{url}){
  const [a,b,c,x,y]=await Promise.all(['a','b','c','a','b'].map(u=>login(browser,url,u)))
  const {roomId:id}=await ok(a,'open',{peer:'b'})
  const other=(await ok(a,'open',{peer:'c'})).roomId
  await ok(a,'mirror',{room:id})
  const open=async p=>{await p.reload();await p.click('[data-room="'+id+'"]');await connected(p)}
  const pub=watch(b), alt=watch(y)
  await Promise.all([open(a),open(b)])
  for(const p of [x,y]){
    await selectCompany(p,'ZETA')
    await open(p)
    assert.equal(await p.locator('[data-room]').count(),1)
  }
  const original=await ok(a,'send',send(id,'same','회사 A','YES_NO'))
  await at(b,1)
  assert.equal(await y.locator('article').count(),0)
  const remote=await ok(x,'send',send(id,'same','회사 Z','YES_NO'))
  await at(y,1)
  await y.click('[data-value="NO"]')
  await answer(x,1,'NO')
  assert.equal(await b.locator('[data-answer]').count(),0)
  assert.deepEqual(pub,['1']);assert.deepEqual(alt,['1','2'])
  const query='history?roomId='+id
  const changes='changes?roomId='+id+'&after=0'
  const response={roomId:id,messageId:original.messageId,value:'YES'}
  const before=await ok(a,'probe')
  const anon=await browser.newPage()
  await anon.goto(url+'login')
  for(const p of [anon,c]){
    for(const args of [[query],[changes],['send',send(id,'deny','拒')],['respond',response]]){
      assert.ok([0,401,403].includes((await api(p,...args))[0]))
    }
    await noSocket(p,id)
  }
  for(const args of [['respond',response],['respond',{...response,roomId:other}],
    ['send',{...send(id,'bad','변조'),company:'ZETA'}],['send',{...send(id,'bad','변조'),sender:'b'}],
    ['respond',{...response,messageId:remote.messageId}],['company',{company:'MISSING'}]]) {
    assert.ok([400,403].includes((await api(a,...args))[0]))
  }
  await noSocket(b,id,'ZETA')
  assert.deepEqual(await ok(a,'probe'),before)
  assert.deepEqual(pub,['1']);assert.deepEqual(alt,['1','2'])
  await b.click('[data-value="YES"]')
  await answer(a,1,'YES')
  await selectCompany(a,'ZETA')
  await open(a)
  await answer(a,1,'NO')
  assert.equal(await a.locator('article p').innerText(),'회사 Z')
  await ok(b,'send',send(id,'pub','A 전용'))
  await at(b,2)
  await ok(x,'send',send(id,'z','Z 전용'))
  await at(a,2)
  assert.deepEqual(await a.locator('article p').allInnerTexts(),['회사 Z','Z 전용'])
  await selectCompany(a,'PUBLIC')
  await open(a)
  await answer(a,1,'YES')
  assert.deepEqual(await a.locator('article p').allInnerTexts(),['회사 A','A 전용'])
  assert.deepEqual(alt,['1','2','3'])
  assert.deepEqual(pub,['1','2','3'])
  console.log('S09',pub,alt)
  const expired=await login(browser,url,'b'), stale=watch(expired)
  await open(expired)
  await ok(expired,'expire',{})
  await ok(a,'send',send(id,'after','만료 이후'))
  await at(b,3)
  await expired.getByText('접근 권한이 없습니다.',{exact:false}).waitFor()
  assert.deepEqual(stale,[])
  assert.ok([0,401,403].includes((await api(expired,query))[0]))
  await ok(a,'revoke',{room:id})
  const prev=pub.slice()
  await ok(a,'send',send(id,'after2','퇴장 이후'))
  await b.getByText('접근 권한이 없습니다.',{exact:false}).waitFor()
  assert.deepEqual(pub,prev)
  assert.equal((await api(b,query))[0],403)
  assert.equal(await b.locator('article').count(),0)
  console.log('S10 OK')
}
async function extension(browser,server,dir){
  let [a,b]=await Promise.all(['a','b'].map(u=>login(browser,server.url,u)))
  const {roomId}=await ok(a,'open',{peer:'b'})
  assert.deepEqual((await ok(a,'home')).cards.map(v=>v.type).sort(),['ACK','YES_NO'])
  const extra=await ok(a,'send',send(roomId,'extra','확인 요청','ACK'))
  const question=await ok(a,'send',send(roomId,'base','일정 확인','YES_NO'))
  await ok(a,'send',send(roomId,'legacy','이전 카드','ACK'))
  await ok(a,'send',send(roomId,'plain','일반 메시지'))
  await ok(a,'futureVersion',{})
  await Promise.all([visit(a),visit(b)])
  await b.waitForSelector('[data-value="YES"]')
  await b.click('[data-value="ACK"]')
  await answer(a,1,'ACK')
  await b.getByText('지원하지 않는 카드입니다.').waitFor()
  await a.close();await b.close()
  await server.stop()
  Object.assign(server,await launch('chat-host','/desk',dir,server.port,['--probe.extension=true','--probe.confirm=확인완료'],true))
  b=await login(browser,server.url,'b')
  await visit(b)
  await b.getByText('응답 · 확인완료').waitFor()
  assert.equal((await ok(b,'history?roomId='+roomId)).entries[0].answer.value,'ACK')
  await b.close()
  await server.stop()
  Object.assign(server,await launch('chat-host','/desk',dir,server.port,[],true))
  ;[a,b]=await Promise.all(['a','b'].map(u=>login(browser,server.url,u)))
  await Promise.all([visit(a),visit(b)])
  assert.deepEqual((await ok(a,'home')).cards.map(v=>v.type),['YES_NO'])
  for(const p of [a,b]){
    assert.equal(await p.getByText('지원하지 않는 카드입니다.').count(),2)
    assert.equal(await p.locator('[data-value="ACK"]').count(),0)
    await p.getByText('일반 메시지').waitFor()
  }
  const before=await ok(a,'probe')
  for(const messageId of [extra.messageId,before.ids[2]]){
    assert.equal((await api(b,'respond',{roomId,messageId,value:'ACK'}))[0],400)
  }
  assert.equal((await api(a,'send',send(roomId,'again','제거된 유형','ACK')))[0],400)
  assert.deepEqual(await ok(a,'probe'),before)
  await b.click('[data-value="YES"]')
  await answer(a,2,'YES')
  assert.equal((await ok(a,'history?roomId='+roomId)).entries[1].message.messageId,question.messageId)
  console.log('S13 OK')
}
async function trio(browser,{url}){
  const [a,b,c,d]=await Promise.all(['a','b','c','d'].map(user=>login(browser,url,user)))
  const id='trio'
  assert.equal(await a.locator('#peers button').count(),3)
  assert.equal(await a.locator('#peers select[multiple]').count(),0)
  assert.equal((await api(a,'open',{peer:'b',members:['b','c']}))[0],400)
  assert.equal((await api(a,'open',{peer:['b','c']}))[0],400)
  assert.equal((await ok(a,'probe')).rooms.length,0)
  await ok(a,'trio',{})
  const people=[a,b,c],frames=people.map(watch)
  await Promise.all(people.map(visit))
  const sent=[]
  for(const p of people){
    assert.deepEqual((await ok(p,'home')).rooms,[{roomId:id,members:['a','b','c']}])
    sent.push(await ok(p,'send',send(id,'shared','본문'+sent.length)))
    await Promise.all(people.map(page=>at(page,sent.length)))
  }
  const db=await ok(a,'probe')
  assert.deepEqual(sent.map(m=>m.sender),['a','b','c'])
  assert.deepEqual(db.ids,sent.map(m=>m.messageId))
  assert.deepEqual(db.members,['a','b','c'])
  assert.equal(db.events.length,3)
  assert.equal((await ok(d,'home')).rooms.length,0)
  assert.equal((await api(d,'history?roomId='+id))[0],403)
  assert.equal((await api(d,'changes?roomId='+id+'&after=0'))[0],403)
  assert.equal((await api(d,'send',send(id,'denied','차단')))[0],403)
  await noSocket(d,id)
  assert.deepEqual(await ok(a,'probe'),db)
  for(const p of people){
    assert.deepEqual((await ok(p,'history?roomId='+id)).entries.map(e=>e.message),sent)
    await same(p,db.ids)
  }
  for(const f of frames)assert.deepEqual(f,['1','2','3'])
  console.log('S15',frames)
}
async function p94(browser,{url}){
  const [a,b]=await Promise.all(['a','b'].map(u=>login(browser,url,u)))
  const hr=url.includes('/desk/')
  const result=await ok(a,'employees?q=b')
  assert.ok(result.people.every(e=>e.id!=='a'&&e.id!=='x'))
  if(hr){
    assert.equal((await ok(a,'employees?q=동명')).people.length,2)
    assert.deepEqual((await ok(a,'employees?q=E02')).people.map(p=>p.id),['b'])
    assert.deepEqual((await ok(a,'employees?department=개발')).people.map(p=>p.id),['b'])
    assert.equal((await api(a,'open',{peer:'d'}))[0],403)
  }
  for(const peer of ['a','x','outside'])assert.equal((await api(a,'open',{peer}))[0],403)
  await a.fill('#employee-query','없는이름')
  await a.click('#find-employee')
  await a.getByText('검색 결과가 없습니다.').waitFor()
  await a.route('**/api/employees?*',r=>r.abort(),{times:1})
  await a.fill('#employee-query',hr?'동명':'b')
  await a.click('#find-employee')
  await a.getByText('직원 조회 실패').waitFor()
  await a.click('#find-employee')
  await a.waitForSelector('[data-peer=b]')
  if(hr){
    await a.selectOption('#department','개발')
    await a.waitForFunction(()=>!document.querySelector('[data-peer=c]'))
    assert.match(await a.textContent('[data-peer=b]'),/개발/)
  }
  const [x,y]=await Promise.all([ok(a,'open',{peer:'b'}),ok(b,'open',{peer:'a'})])
  assert.equal(x.roomId,y.roomId)
  await ok(b,'send',send(x.roomId,'first','계속'))
  await a.click('[data-peer=b]')
  await at(a,1)
  assert.equal((await ok(a,'home')).rooms.length,1)
  await selectCompany(a,'ZETA')
  await a.waitForSelector('[data-peer=x]')
  assert.equal(await a.locator('[data-peer=b]').count(),0)
  assert.equal((await api(a,'open',{peer:'b'}))[0],403)
  assert.equal((await ok(a,'home')).rooms.length,0)
  console.log('P94 OK',url)
}
async function p95(browser,{url}){
  const [a,b,second,c]=await Promise.all(['a','b','b','c'].map(u=>login(browser,url,u)))
  const {roomId}=await ok(a,'open',{peer:'b'})
  const read=async p=>(await ok(p,'home')).receipts.find(r=>r.roomId===roomId)
  const mark=(p,seq)=>api(p,'read',{roomId,seq})
  const msg=send(roomId,'one','첫째')
  await ok(a,'send',msg)
  await ok(a,'send',msg)
  const card=await ok(a,'send',send(roomId,'two','둘째','YES_NO'))
  assert.equal((await read(b)).unread,2)
  assert.equal((await read(a)).unread,0)
  await ok(b,'respond',{roomId,messageId:card.messageId,value:'YES'})
  assert.equal((await read(a)).unread,0)
  assert.equal((await mark(c,2))[0],403)
  assert.equal((await mark(b,3))[0],400)
  assert.equal((await read(b)).unread,2)
  await b.waitForSelector('[data-unread="2"]')
  await a.reload(); await a.click('[data-room]'); await at(a,2)
  await b.evaluate(()=>Object.defineProperty(document,'hidden',{configurable:true,value:true}))
  await b.click('[data-room]'); await at(b,2)
  assert.equal((await read(b)).readSeq,0)
  assert.equal(await b.locator('[data-unread-start]').count(),1)
  assert.equal(await b.getAttribute('[data-unread-start]', 'data-unread-start'),'1')
  // 재인증 직후 첫 자동 읽음이 이전 세션의 CSRF 토큰으로 거부되는 순서를 고정한다.
  let rejected=0
  await b.route('**/api/read',route=>{rejected++;return route.fulfill({status:403})},{times:1})
  await b.evaluate(()=>{delete document.hidden;document.dispatchEvent(new Event('visibilitychange'))})
  await a.waitForSelector('[data-seq="2"] [data-read]')
  assert.equal(rejected,1)
  await connected(b)
  assert.equal((await mark(second,1))[1],2)
  await visit(second); await at(second,2)
  assert.equal((await read(second)).unread,0)
  assert.equal(await second.locator('[data-unread-start]').count(),0)
  assert.equal((await read(second)).readSeq,2)
  await selectCompany(a,'ZETA')
  assert.equal((await mark(a,1))[0],403)
  assert.equal((await read(b)).readSeq,2)
  console.log('P95 OK',url)
}
async function p96(browser,{url}){
  const [a,b,c,d]=await Promise.all(['a','b','c','d'].map(u=>login(browser,url,u)))
  const direct=await ok(a,'open',{peer:'b'})
  assert.equal((await api(a,'groups',{members:['b']}))[0],400)
  await a.click('#new-group')
  await a.check('[data-pick=b]');await a.check('[data-pick=c]')
  const created=a.waitForResponse('**/api/groups')
  await a.click('#confirm-group')
  const response=await created
  assert.equal(response.status(),200)
  const {roomId}=await response.json()
  assert.equal((await ok(a,'groups',response.request().postDataJSON())).roomId,roomId)
  assert.notEqual(roomId,direct.roomId)
  const members=async p=>(await ok(p,'home')).rooms.find(x=>x.roomId===roomId)?.members
  const join={roomId,members:['d']}
  assert.equal((await api(d,'invite',join))[0],403)
  assert.equal((await api(b,'invite',{roomId,members:['d','x']}))[0],403)
  assert.deepEqual(await members(c),['a','b','c'])
  const open=async p=>{await p.reload();await p.click('[data-room="'+roomId+'"]');await connected(p)}
  await Promise.all([open(b),open(c)])
  await ok(a,'send',send(roomId,'n1','가입 전'))
  for(const p of [a,b,c])await at(p,1)
  await a.click('#invite');await a.check('[data-pick=d]')
  await Promise.all([a.click('#confirm-group'),ok(b,'invite',join)])
  assert.deepEqual(await members(d),['a','b','c','d'])
  assert.equal((await ok(d,'history?roomId='+roomId)).entries.length,0)
  const frames=watch(d)
  await open(d)
  await ok(c,'send',send(roomId,'n2','참여 중'))
  for(const p of [a,b,c,d])await at(p,2)
  await d.waitForFunction(()=>document.querySelectorAll('article').length===1)
  await d.click('#leave-group')
  await d.waitForFunction(()=>!document.querySelector('.active'))
  const before=frames.slice()
  await ok(c,'send',send(roomId,'n3','퇴장 후'))
  await at(a,3)
  assert.equal(await members(d),undefined)
  assert.equal((await api(d,'history?roomId='+roomId))[0],403)
  assert.deepEqual(frames,before)
  await ok(a,'invite',join)
  assert.equal((await ok(d,'history?roomId='+roomId)).entries.length,0)
  await ok(a,'send',send(roomId,'n4','재가입'))
  assert.equal((await ok(d,'home')).receipts.find(r=>r.roomId===roomId).unread,1)
  await open(d)
  await at(d,4)
  assert.deepEqual(await d.locator('article p').allInnerTexts(),['재가입'])
  await open(b); await at(b,4)
  assert.deepEqual(await b.locator('article').evaluateAll(ns=>ns.map(n=>+n.dataset.seq)),[1,2,3,4])
  const old=await ok(a,'send',send(roomId,'hidden','이전 질문','YES_NO'))
  await ok(d,'leave',{roomId})
  const cursor=await ok(a,'invite',join)
  await ok(b,'respond',{roomId,messageId:old.messageId,value:'YES'})
  const delta=await ok(d,'changes?roomId='+roomId+'&after='+cursor.changeSeq)
  assert.equal(delta.items[0].skipped,true)
  assert.ok(!JSON.stringify(delta).includes(old.messageId))
  assert.equal((await api(d,'changes?roomId='+roomId+'&after=0'))[0],403)
  console.log('P96 OK',url)
}
async function p97(browser,{url}){
  const [a,b,c,d,x]=await Promise.all(['a','b','c','d','x'].map(u=>login(browser,url,u)))
  const {roomId}=await ok(a,'open',{peer:'b'})
  await visit(a)
  await a.setInputFiles('#attachment',{name:'취소.txt',mimeType:'text/plain',buffer:Buffer.from('no')})
  await a.click('#cancel-file')
  assert.equal((await ok(b,'history?roomId='+roomId)).entries.length,0)
  const upload=async(name,buffer,mimeType='text/plain')=>{
    await a.setInputFiles('#attachment',{name,mimeType,buffer})
    await a.click('#send-file')
  }
  for(const [name,bytes,error] of [['큰.txt',Buffer.alloc(1048577),'크기'],['문서.exe',Buffer.from('no'),'유형'],['가짜.png',Buffer.from('fake'),'검사']]){
    await upload(name,bytes)
    await a.waitForFunction(e=>document.body.innerText.includes(e),error)
    await a.click('#cancel-file')
  }
  assert.equal((await ok(b,'history?roomId='+roomId)).entries.length,0)
  const lost=async route=>{await route.fetch();await route.abort()}
  await a.route('**/api/attachment?*',lost,{times:1})
  await upload('기록.txt',Buffer.from('처음'))
  await a.waitForFunction(()=>document.querySelector('#send-file')?.textContent.includes('재시도'))
  await a.click('#send-file')
  await a.waitForSelector('#send-file',{state:'detached'})
  await upload('기록.txt',Buffer.from('변경'))
  await a.waitForSelector('#send-file',{state:'detached'})
  const entries=(await ok(b,'history?roomId='+roomId)).entries
  assert.equal(entries.length,2)
  const get=(p,m,preview=false)=>p.evaluate(async({roomId,messageId,preview})=>{
    const res=await fetch('api/attachment?'+new URLSearchParams({roomId,messageId,preview}),{headers:{'X-Chat-Company':document.querySelector('#me').dataset.company}})
    return [res.status,await res.text(),res.headers.get('Content-Disposition')]
  },{...m,preview})
  assert.deepEqual((await get(b,entries[0].message)).slice(0,2),[200,'처음'])
  assert.deepEqual((await get(b,entries[1].message)).slice(0,2),[200,'변경'])
  await visit(b)
  const download=b.waitForEvent('download')
  await b.locator('[data-download]').first().click()
  assert.equal((await download).suggestedFilename(),'기록.txt')
  const group=await ok(a,'groups',{requestId:'img',members:['b','c']})
  await a.reload()
  await a.click('[data-room="'+group.roomId+'"]')
  const png=await a.screenshot({clip:{x:0,y:0,width:32,height:32}})
  await upload('사진.png',png,'image/png')
  await a.waitForSelector('#send-file',{state:'detached'})
  const img=(await ok(c,'history?roomId='+group.roomId)).entries[0].message
  await c.reload()
  await c.click('[data-room="'+group.roomId+'"]')
  await c.waitForFunction(()=>document.querySelector('article img')?.naturalWidth===32)
  await c.click('#leave-group')
  await c.waitForFunction(()=>!document.querySelector('.active'))
  for(const p of [c,d,x])for(const mode of [true,false]){
    const [status,body,header]=await get(p,img,mode)
    assert.deepEqual([status,body,header],[403,'DENIED',null])
  }
  await ok(a,'invite',{roomId:group.roomId,members:['c','d']})
  for(const p of [c,d])assert.equal((await get(p,img,true))[0],403)
  await upload('그룹.txt',Buffer.from('기록'))
  await a.waitForSelector('#send-file',{state:'detached'})
  const latest=(await ok(c,'history?roomId='+group.roomId)).entries
  assert.equal(latest.length,1)
  assert.equal((await get(c,latest[0].message))[1],'기록')
  await a.click('[data-room="'+roomId+'"]')
  await connected(a)
  await upload('확인.png',png,'image/png')
  await a.waitForSelector('#send-file',{state:'detached'})
  await b.reload()
  await b.click('[data-room="'+roomId+'"]')
  await b.waitForFunction(()=>document.querySelector('article img')?.naturalWidth===32)
  assert.equal((await ok(b,'history?roomId='+roomId+'&before=3')).entries.length,2)
  assert.equal((await get(b,entries[0].message))[1],'처음')
  console.log('P97 OK',url)
}
async function p98(browser,{url}){
  const [a,b,c,d,x]=await Promise.all(['a','b','c','d','x'].map(u=>login(browser,url,u)))
  const {roomId}=await ok(a,'groups',{requestId:'search',members:['b','c']})
  assert.equal((await api(a,'search?q='))[0],400)
  await bulk(a,roomId,1,40)
  await ok(b,'send',send(roomId,'needle','업무 100%_확정'))
  await bulk(a,roomId,42,80)
  await visit(b)
  const route='search?q=메시지&roomId='+roomId
  const results=await ok(b,route)
  assert.equal(results[0].roomId,roomId)
  assert.equal(results.length,20)
  await ok(a,'send',send(roomId,'new','메시지 추가'))
  for(let page=1;page<6;page++){
    const {roomId:cursorRoom,messageSeq:before}=results.at(-1)
    results.push(...await ok(b,route+'&'+new URLSearchParams({before,cursorRoom})))
  }
  assert.ok(results.every(m=>m.roomId===roomId))
  assert.deepEqual(results.map(m=>m.messageSeq),seqs(1,121).filter(n=>n!==41).reverse())
  for(const p of [d,x])assert.deepEqual(await ok(p,'search?q=업무'),[])
  await ok(a,'invite',{roomId,members:['d']})
  assert.deepEqual(await ok(d,'search?q=업무'),[])
  const search=async p=>{await p.click('#message-search summary');await p.fill('#query','업무 100%_');await p.click('#find-message');await p.waitForSelector('[data-hit]')}
  await search(b)
  assert.match(await b.textContent('[data-hit]'),/확정/)
  await b.click('[data-hit]')
  await b.waitForSelector('[data-seq="41"][data-target]')
  assert.equal(await b.locator('[data-unread-start]').count(),0)
  await b.click('#earlier')
  await at(b,1)
  assert.equal(await b.locator('[data-day]').count(),1)
  await b.click('#later')
  await at(b,100)
  await b.click('#latest')
  await at(b,122)
  await search(c)
  await ok(c,'leave',{roomId})
  await c.click('[data-hit]')
  await c.waitForFunction(()=>document.querySelector('#notice')?.textContent.includes('원문을 열 수 없습니다') && !document.querySelector('article') && !document.querySelector('[data-hit]'))
  await d.click('#message-search summary')
  await d.click('#find-message')
  assert.match(await d.textContent('#message-search'),/검색어를 입력/)
  await d.fill('#query','업무')
  await d.click('#find-message')
  await d.waitForFunction(()=>document.querySelector('#message-search').textContent.includes('일치하는 대화가 없습니다'))
  await d.route('**/api/search?*',r=>r.abort(),{times:1})
  await d.click('#find-message')
  await d.waitForFunction(()=>document.querySelector('#message-search').textContent.includes('검색 실패'))
  assert.deepEqual(await ok(c,'search?q=업무'),[])
  console.log('P98 OK',url)
}
async function searchBenchmark(browser,{url}){
  const a=await login(browser,url,'a')
  const {roomId:room}=await ok(a,'open',{peer:'b'})
  await ok(a,'seed',{room})
  for(const q of ['기록','기록 50000']){
    const t=performance.now()
    const matches=await ok(a,'search?roomId='+room+'&q='+q)
    assert.equal(matches[0].messageSeq,q==='기록'?100000:50000)
    console.log('검색 100000',q,(performance.now()-t).toFixed(1),'ms')
  }
}
async function p99(browser,server,dir){
  const {url}=server
  const [a,b,c]=await Promise.all(['a','b','c'].map(u=>login(browser,url,u)))
  const {roomId}=await ok(a,'groups',{requestId:'group',members:['b','c']})
  const supported=(await ok(a,'home')).cards.some(v=>v.type==='APPROVAL')
  assert.equal(supported,url.includes('/desk/'))
  const cmd=send(roomId,'notice','내일 회의는 10시입니다','APPROVAL')
  assert.equal((await api(a,'send',cmd))[0],400)
  if(!supported){
    await ok(a,'send',send(roomId,'no','질문','YES_NO'))
    await ok(b,'send',send(roomId,'plain','메시지'))
    console.log('P99 no provider OK',url)
    return
  }
  await Promise.all([visit(a),visit(b),visit(c)])
  await a.selectOption('#kind','APPROVAL')
  await a.fill('#body',cmd.content.body)
  a.once('dialog',dialog=>dialog.accept())
  const submitted=a.waitForResponse('**/api/approval')
  await a.click('#send')
  const response=await submitted
  assert.equal(response.status(),200)
  const card=await response.json()
  assert.equal((await ok(a,'approval',response.request().postDataJSON())).messageId,card.messageId)
  const ref={roomId,messageId:card.messageId}
  const info='approval?'+new URLSearchParams(ref)
  const {version}=await ok(b,info)
  for(const p of [a,b])await p.waitForFunction(s=>document.body.innerText.includes(s),'내일 회의')
  await at(c,1)
  assert.equal((await api(c,info))[0],403)
  assert.ok(!(await c.textContent('#timeline')).includes('회의'))
  const choice={...ref,version,status:'APPROVED',key:'accept'}
  for(const p of [a,c]){
    assert.equal(await p.locator('[data-decision]').count(),0)
    assert.equal((await api(p,'approval/decision',choice))[0],403)
  }
  await b.click('[data-decision=APPROVED]:visible')
  assert.equal((await ok(a,info)).status,'PENDING')
  await b.route('**/api/approval/decision',async route=>{await route.fetch();await route.abort()},{times:1})
  await b.click('[data-confirm]:visible')
  for(const p of [a,b])await p.waitForSelector('[data-status=APPROVED]')
  await at(c,2)
  assert.equal((await ok(c,'history?roomId='+roomId)).entries.length,2)
  const second=await ok(a,'approval',send(roomId,'two','다음 공지','APPROVAL'))
  const other=await login(browser,url,'b')
  const vote={roomId,messageId:second.messageId,version}
  const votes=await Promise.all([api(b,'approval/decision',{...vote,status:'REJECTED',key:'reject'}),api(other,'approval/decision',{...vote,status:'APPROVED',key:'yes'})])
  assert.equal(votes.filter(v=>v[0]===200).length,1)
  const outcome=(await ok(a,'approval?'+new URLSearchParams({roomId,messageId:second.messageId}))).status
  await visit(a)
  await a.waitForSelector('[data-seq="3"] [data-status='+outcome+']')
  assert.equal((await ok(a,'history?roomId='+roomId)).entries.length,outcome==='APPROVED'?4:3)
  const third=await ok(a,'approval',send(roomId,'three','보류할 공지','APPROVAL'))
  await b.waitForSelector('[data-id="'+third.messageId+'"] [data-detail]')
  await b.click('[data-id="'+third.messageId+'"] [data-detail]')
  await b.click('dialog [data-decision=REJECTED]')
  await b.click('dialog [data-confirm]')
  await a.waitForSelector('[data-id="'+third.messageId+'"] [data-status=REJECTED]')
  await ok(b,'leave',{roomId})
  assert.equal((await api(other,info))[0],403)
  await Promise.all([a,b,c,other].map(p=>p.close()))
  await server.stop()
  Object.assign(server,await launch('chat-host','/desk',dir,server.port))
  const legacy=await login(browser,url,'a')
  await visit(legacy)
  await legacy.waitForSelector('[data-seq="1"]')
  assert.match(await legacy.textContent('[data-seq="1"]'),/지원하지 않는 카드/)
  assert.equal(await legacy.locator('[data-decision]').count(),0)
  const plain=await ok(legacy,'send',send(roomId,'fallback','결재 제외 메시지'))
  const question=await ok(legacy,'send',send(roomId,'fallback2','응답 가능','YES_NO'))
  const peer=await login(browser,url,'c')
  await ok(peer,'respond',{roomId,messageId:question.messageId,value:'YES'})
  await at(legacy,plain.messageSeq)
  await answer(legacy,question.messageSeq,'YES')
  console.log('P99 OK',url)
}
async function p100(browser,server,dir){
  const {url}=server
  const a=await login(browser,url,'a')
  const settings=await ok(a,'push')
  if(!url.includes('/desk/')){
    assert.equal(settings.publicKey,'')
    assert.equal(await a.locator('#push').count(),0)
    await ok(a,'open',{peer:'b'})
    console.log('P100 single OK',url)
    return
  }
  assert.ok(settings.publicKey)
  const {roomId}=await ok(a,'groups',{requestId:'cluster',members:['b','c']})
  const d=await login(browser,url,'c')
  const x=await login(browser,url,'x')
  const token=(p,id,expires=Date.now()+90000)=>ok(p,'push',{endpoint:id?'https://fcm.googleapis.com/fcm/send/'+id:'',expires})
  const reports=()=>ok(a,'deliveries')
  const waitCount=async n=>{
    for(let i=0;i<60;i++){if((await reports()).length>=n)return;await delay(200)}
    assert.fail('push '+JSON.stringify(await reports()))
  }
  await token(x,'zeta')
  await token(d,'old')
  const endpoint='https://fcm.googleapis.com/fcm/send/'
  assert.equal((await api(d,'push',{previous:endpoint+'wrong',endpoint:endpoint+'retry'}))[0],403)
  await ok(d,'push',{previous:endpoint+'old',endpoint:endpoint+'retry'})
  const one=await ok(a,'send',send(roomId,'1','잠금 화면 비공개'))
  await waitCount(2)
  let sent=await reports()
  assert.deepEqual(sent.map(v=>v.name),['retry','retry'])
  assert.equal(sent[0].topic,sent[1].topic)
  const handlers={},notifications=[],opens=[]
  const self={addEventListener:(name,handler)=>{handlers[name]=handler},
    clients:{openWindow:target=>opens.push(target)},
    registration:{scope:url,pushManager:{getSubscription:async()=>({endpoint:endpoint+'retry'})},
      showNotification:(text,data)=>notifications.push({text,data})}}
  const fetch=async(route,init)=>({ok:true,json:()=>ok(d,route.slice(4),init?.body && JSON.parse(init.body))})
  const worker=await d.evaluate(async()=>(await window.fetch('chat-push.js')).text())
  require('node:vm').runInNewContext(worker,{self,fetch,URL,URLSearchParams})
  const fire=async(type,event={})=>{let done;handlers[type]({...event,waitUntil:p=>{done=p}});await done}
  assert.equal((await api(d,'push/open',{endpoint:endpoint+'old'}))[0],403)
  await fire('push')
  await fire('push')
  assert.equal(notifications.length,1)
  assert.equal(notifications[0].text,'새 대화가 있습니다')
  assert.ok(!JSON.stringify(notifications).includes('비공개'))
  await fire('notificationclick',{notification:{...notifications[0].data,close(){}}})
  assert.equal(new URL(opens[0]).searchParams.get('chatRoom'),roomId)
  const next=await ok(d,'push/open',{endpoint:'https://fcm.googleapis.com/fcm/send/retry'})
  assert.deepEqual(next,[])
  await d.goto(opens[0])
  await at(d,1)
  await d.goto(url)
  await d.waitForSelector('#me')
  await token(d,'')
  await ok(a,'send',send(roomId,'2','해제'))
  await delay(2600)
  assert.equal((await reports()).length,2)
  await token(d,'expired',Date.now()+300)
  await delay(650)
  await ok(a,'send',send(roomId,'3','만료'))
  await delay(2600)
  assert.equal((await reports()).length,2)
  await token(d,'gone')
  await ok(a,'send',send(roomId,'4','제공자 만료'))
  await waitCount(3)
  await token(d,'fail')
  await ok(a,'send',send(roomId,'5','장애'))
  await waitCount(4)
  await token(d,'leave')
  await ok(d,'leave',{roomId})
  await ok(a,'send',send(roomId,'6','퇴장 후'))
  await delay(2600)
  assert.ok(!(await reports()).some(r=>r.name==='leave'))
  await d.goto(url+'?chatRoom='+roomId+'&chatCompany=PUBLIC')
  await d.waitForFunction(()=>document.body.innerText.includes('열 수 없'))
  assert.equal(await d.locator('article').count(),0)
  const out=await login(browser,url,'b')
  await token(out,'logout')
  await out.click('#logout')
  await out.waitForURL('**/login?logout')
  const second=await launch('chat-host','/desk',dir,0,['--probe.drop=true'],true)
  try{
    const b=await login(browser,second.url,'b')
    const frames=[]
    await b.routeWebSocket('**/signal/**',ws=>{
      const peer=ws.connectToServer()
      peer.onMessage(data=>{
        if(data==='ready')return ws.send(data)
        frames.push(data)
        if(frames.length===2)for(const f of [data,data,frames[0]])ws.send(f)
      })
    })
    await Promise.all([visit(a),visit(b)])
    for(const i of [7,8]){
      await ok(a,'send',send(roomId,'multi'+i,'서버 간 '+i))
      await at(b,i)
      for(let n=0;n<35 && frames.length<i-6;n++)await delay(100)
    }
    assert.ok(frames.length>=2)
    const card=await ok(b,'send',send(roomId,'card','결정','YES_NO'))
    await at(a,9)
    await ok(a,'respond',{roomId,messageId:card.messageId,value:'YES'})
    await answer(b,9,'YES')
    const started=performance.now()
    await bulk(b,roomId,10,30)
    await at(a,39)
    const elapsed=performance.now()-started
    assert.equal((await ok(b,'history?roomId='+roomId)).entries[0].message.messageId,one.messageId)
    const start=performance.now()
    await second.stop()
    const recovered=await login(browser,url,'b')
    await visit(recovered)
    await at(recovered,39)
    await answer(recovered,9,'YES')
    const ids=(await ok(a,'history?roomId='+roomId)).entries.map(e=>e.message.messageId)
    await same(recovered,ids)
    await same(a,ids)
    assert.ok((await reports()).every(r=>['retry','gone','fail'].includes(r.name)))
    console.log('P100 OK two JVM H2 30 sends ms',Math.round(elapsed),'stop, login, recovery ms',Math.round(performance.now()-start))
  }finally{await second.stop()}
}
async function main(){
  if(process.argv[2]==='p111')return require('./chat-postgres.cjs')({launch,login,api,ok,send,selectCompany,at,renderedRange})
  if (/^p11[3-8]$/.test(process.argv[2])) {
    const scenario = require('./chat-phase4.cjs')({login, ok, api, send, selectCompany, delay})
    await Promise.all([run('chat','/chat',scenario), run('chat-host','/desk',scenario)])
    return
  }
  if(process.argv[2]==='virtual') return run('chat-host','/desk',virtualBench)
  if (/^p(10[1-9]|110)$/.test(process.argv[2])) {
    const scenario = require('./chat-ui.cjs')({login, ok, api, send, selectCompany, delay})
    await Promise.all([run('chat','/chat',scenario), run('chat-host','/desk',scenario)])
    return
  }
  if(process.argv[2]==='p100'){
    for(const [folder,base] of [['chat','/chat'],['chat-host','/desk']]) await run(folder,base,p100)
    return
  }
  if(process.argv[2]==='p99'){
    for(const [folder,base] of [['chat','/chat'],['chat-host','/desk']]) await run(folder,base,p99)
    return
  }
  if(process.argv[2]==='p98'){
    for(const [folder,base] of [['chat','/chat'],['chat-host','/desk']]) await run(folder,base,p98)
    return
  }
  if(process.argv[2]==='p97'){
    for(const [folder,base] of [['chat','/chat'],['chat-host','/desk']]) await run(folder,base,p97)
    return
  }
  if(process.argv[2]==='p96'){
    for(const [folder,base] of [['chat','/chat'],['chat-host','/desk']]) await run(folder,base,p96)
    return
  }
  if(process.argv[2]==='p95'){
    for(const [folder,base] of [['chat','/chat'],['chat-host','/desk']]) await run(folder,base,p95)
    return
  }
  if(process.argv[2]==='p94'){
    for(const [folder,base] of [['chat','/chat'],['chat-host','/desk']]) await run(folder,base,p94)
    return
  }
  if(process.argv[2]==='searchBench')return run('chat-host','/desk',searchBenchmark)
  if(process.argv[2]==='trio')return run('chat-host','/desk',trio)
  if(process.argv[2]==='extension')return run('chat-host','/desk',extension)
  if(process.argv[2]==='swap'){
    for(direct of [true,false]){
      console.log('S12',direct?'direct':'spring')
      await run('chat-host','/desk',concurrent)
      await run('chat-host','/desk',recovery)
    }
    return
  }
  if(process.argv[2]==='security')return run('chat-host','/desk',security)
  if(process.argv[2]==='cards')return run('chat-host','/desk',cards)
  if(process.argv[2]==='recovery')return run('chat-host','/desk',recovery)
  if(process.argv[2]==='history')return run('chat-host','/desk',bench)
  if(process.argv[2]==='writes')return run('chat-host','/desk',concurrent)
  assert.ok(!process.argv[2] || ['hosts','ui'].includes(process.argv[2]),'지원하지 않는 시험')
  for(const [folder,base] of [['chat','/chat'],['chat-host','/desk']]) await run(folder,base,process.argv[2]==='ui'?uiRecovery:first)
}
main().catch(e=>{console.error(e);process.exitCode=1})
