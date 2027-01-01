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
const password = '$2a$05$L1bUyRDx6zcxZHS6KcJkueW/oiS9mIi/Fdt2/Hm7URkNECiDXfIKK'
const config = ['a','b','c','x'].flatMap((user,i)=>[
  '--solution.access.accounts['+i+'].username='+user,
  '--solution.access.accounts['+i+'].password='+password,
  '--solution.access.accounts['+i+'].role=READER'
])
async function launch(folder, base, dir, port=0, extra=[], probe=false) {
  const jar = 'solutions/'+folder+'/build/libs/'+fs.readdirSync('solutions/'+folder+'/build/libs')
    .find(name=>name.endsWith('.jar')&&!name.endsWith('-plain.jar')&&name.endsWith('-probe.jar')===probe)
  const init=path.join(dir,'company.sql')
  fs.writeFileSync(init, 'create schema if not exists OTHERCO;\n' +
    ['room','room_member','message','card_response'].map(t=>
      'create table if not exists OTHERCO.now_chat_'+t+' as select * from PUBLIC.now_chat_'+t+' where 1=0;').join('\n'))
  const child = spawn('java',['-XX:TieredStopAtLevel=1','-jar',jar,'--spring.jpa.defer-datasource-initialization=true','--spring.sql.init.mode=always',
    '--spring.sql.init.data-locations='+require('node:url').pathToFileURL(init), '--server.address=127.0.0.1','--server.port='+port,
    '--spring.datasource.url=jdbc:h2:file:'+path.join(dir,'chat')+';WRITE_DELAY=0',
    '--now.chat.companies[PUBLIC]=a,b,c','--now.chat.companies[OTHERCO]=x', ...config, ...extra],
    {windowsHide:true})
  let log=''
  for (const stream of [child.stdout,child.stderr]) stream.on('data',chunk=>{log+=chunk})
  const stop = async()=>{if(child.exitCode===null && !child.signalCode){child.kill(); await once(child,'exit')}}
  try {
    for(let n=0;n<400 && child.exitCode===null;n++){
      const found=log.match(/Tomcat started on port (\d+)/)
      if(found) return {url:'http://127.0.0.1:'+found[1]+base+'/',port:+found[1],stop,child,log:()=>log}
      await delay(150)
    }
    throw Error(log.split('\n').filter(l=>/Caused by|ERROR|failed|Exception/.test(l)).slice(-10).join('\n'))
  }catch(e){await stop();throw e}
}
async function login(browser,url,user){
  const p=await browser.newPage()
  p.setDefaultTimeout(8500)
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
    headers:{'Content-Type':'application/json','X-CSRF-TOKEN':document.querySelector('#me')?.dataset.csrf||''},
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
  console.log(url,'first OK',room)
}
async function run(folder,base,scenario){
  const dir=mkdtempSync(path.join(tmpdir(),'now-chat-'))
  const browser=await chromium.launch({channel:process.env.CHAT_BROWSER||'chrome',headless:true})
  let server
  try{
    server=await launch(folder,base,dir,0,[],scenario!==first)
    await scenario(browser,server,dir)
  }catch(e){
    for(const ctx of browser.contexts())for(const page of ctx.pages())console.error(page.url(),(await page.locator('body').innerText({timeout:1000}).catch(()=>'' )).slice(-280))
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
  assert.equal(db.rooms.length,1)
  assert.deepEqual(db.members,['a','b'])
  for (const peer of ['a','x','unknown']) assert.equal((await api(a,'open',{peer}))[0],403)
  assert.equal((await api(a,'send',send(id,'blank','   ')))[0],400)
  await a.reload()
  await a.click('[data-room]')
  let cmd,original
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
  db=await ok(a,'probe')
  assert.deepEqual(db.ids,saved.map(m=>m.messageId))
  assert.deepEqual(db.rooms,[{OID:id,MESSAGE_SEQ:12,CHANGE_SEQ:12}])
  assert.deepEqual(db.events.map(e=>e.changeSeq).sort((a,b)=>a-b),saved.map(m=>m.messageSeq))
  for(const p of [a,b]){
    await p.reload()
    await p.click('[data-room]')
    await p.waitForSelector('[data-seq="12"]')
    assert.equal(await p.locator('[data-room]').count(),1)
    assert.deepEqual(await p.locator('article').evaluateAll(rows=>rows.map(r=>r.dataset.id)),db.ids)
  }
  console.log('S01 S02 S03',id,db.ids.length,db.events.length)
}
async function main(){
  if(process.argv[2]==='writes')return run('chat-host','/desk',concurrent)
  for(const [folder,base] of [['chat','/chat'],['chat-host','/desk']]) await run(folder,base,first)
}
main().catch(e=>{console.error(e);process.exitCode=1})
