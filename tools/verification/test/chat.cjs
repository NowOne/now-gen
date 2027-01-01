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
async function launch(folder, base, dir, port=0, extra=[]) {
  const jar = 'solutions/'+folder+'/build/libs/'+fs.readdirSync('solutions/'+folder+'/build/libs')
    .find(name=>name.endsWith('.jar')&&!name.endsWith('-plain.jar'))
  const init=path.join(dir,'company.sql')
  fs.writeFileSync(init, 'create schema if not exists OTHERCO;\n' +
    ['room','room_member','message','card_response'].map(t=>
      'create table if not exists OTHERCO.now_chat_'+t+' as select * from PUBLIC.now_chat_'+t+' where 1=0;').join('\n'))
  const child = spawn('java',['-jar',jar,'--spring.jpa.defer-datasource-initialization=true','--spring.sql.init.mode=always',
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
    server=await launch(folder,base,dir)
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
async function main(){
  for(const [folder,base] of [['chat','/chat'],['chat-host','/desk']]) await run(folder,base,first)
}
main().catch(e=>{console.error(e);process.exitCode=1})
