'use strict'
const {execFileSync,spawn}=require('node:child_process')
const {randomUUID}=require('node:crypto')
const {chromium}=require('playwright-core')
const assert=require('node:assert/strict')
const {setTimeout:delay}=require('node:timers/promises')
const fs=require('node:fs')

// 외부 DB 주소를 받지 않는다. 이번 시험에서 만든 임시 컨테이너만 제어한다.
module.exports=async ({launch,login,api,ok,send,selectCompany,at,renderedRange})=>{
  const password=randomUUID()
  const docker=(...args)=>execFileSync('docker',args,{encoding:'utf8',windowsHide:true,
    env:{...process.env,POSTGRES_PASSWORD:password}}).trim()
  const plan={db:'postgres:17.12-bookworm',dbCPUs:2,dbMemory:'1GiB',poolPerJVM:6,
    companies:2,users:[2,4],rooms:[1,4],rounds:4,perRound:'text+reply+reaction+question+answer+read',
    load:'fixed rounds, elapsed wall time per stage',pass:'no unexpected error, p95 < 5000 ms, recovery < 120 s, index range <= 52 rows'}
  console.log('plan',JSON.stringify(plan))
  const container=docker('run','--rm','-d','--cpus=2','--memory=1g','--tmpfs','/var/lib/postgresql/data:rw,size=512m',
    '-e','POSTGRES_PASSWORD','-p','127.0.0.1::5432',plan.db,'-c','log_lock_waits=on','-c','deadlock_timeout=10ms')
  assert.match(container,/^[a-f0-9]{64}$/)
  let primary,secondary,browser,monitor
  const sql=q=>docker('exec',container,'psql','-U','postgres','-XAt','-v','ON_ERROR_STOP=1','-c',q)
  const db=q=>sql('set search_path to "PUBLIC"; '+q).replace(/^SET\s*/,'')
  try {
    for(let n=0;n<100;n++){
      try{if(docker('exec',container,'pg_isready','-h','127.0.0.1','-U','postgres').includes('accepting'))break}catch{}
      await delay(250)
    }
    sql('create schema "PUBLIC"; create schema "ZETA"')
    const port=docker('port',container,'5432/tcp').split(':').at(-1)
    const pg={url:'jdbc:postgresql://127.0.0.1:'+port+'/postgres?currentSchema=%22PUBLIC%22&ApplicationName=chat-load&socketTimeout=5&connectTimeout=3',password}
    const start=(app,path)=>launch(app,path,require('node:os').tmpdir(),0,[
      '--spring.datasource.hikari.maximum-pool-size=6','--spring.datasource.hikari.connection-timeout=2500',
      '--spring.datasource.username=postgres','--now.chat.cluster=true'],false,pg)
    primary=await start('chat','/chat')
    for(const table of db("select tablename from pg_tables where schemaname='PUBLIC' and tablename like 'now_chat_%'").split('\n')){
      assert.match(table,/^now_chat_\w+$/)
      db('create table "ZETA".'+table+' (like '+table+' including all)')
    }
    db("alter table now_chat_message add constraint reject_one check(request_id <> 'rollback')")
    browser=await chromium.launch({channel:'chrome',headless:true})
    const users=['a','b','c','d']
    const connect=(s,names)=>Promise.all(names.map(u=>login(browser,s.url,u)))
    const first=await connect(primary,users)
    const [a,b]=first
    const group=async id=>(await ok(a,'groups',{requestId:id,members:users.slice(1)})).roomId
    const focus=await group('hot'), rooms=[]
    for(let i=0;i<4;i++)rooms.push(await group('group'+i))
    const one=await ok(a,'send',send(focus,'first','원본 검증'))
    assert.equal((await ok(a,'search?q=원본&roomId='+focus)).length,1,'본문 검색')
    await selectCompany(a,'ZETA')
    assert.equal((await ok(a,'home')).rooms.length,0)
    assert.equal((await api(a,'history?roomId='+focus))[0],403)
    await selectCompany(a,'PUBLIC')
    const retry=send(focus,'retry','동시 재시도')
    const saved=await Promise.all([ok(a,'send',retry),ok(a,'send',retry)])
    assert.equal(saved[0].messageId,saved[1].messageId)
    assert.ok((await api(a,'send',send(focus,'rollback','롤백')))[0]>=400)
    assert.equal(db("select count(*) from now_chat_message where request_id='rollback'"),'0')
    assert.equal(saved[0].messageSeq,one.messageSeq+1)
    let samples=[],buffer=''
    monitor=spawn('docker',['exec','-i',container,'psql','-XAt','-U','postgres'],{windowsHide:true})
    monitor.stdout.on('data',chunk=>{
      const lines=(buffer+chunk).split('\n')
      buffer=lines.pop()
      for(const line of lines)if(/^\d+\|\d+\|\d+/.test(line))samples.push(line.split('|').map(Number))
    })
    monitor.stdin.on("error",()=>{})
    monitor.stdin.write("select count(*),count(*) filter(where state='active'),count(*) filter(where wait_event_type='Lock') from pg_stat_activity where application_name='chat-load'\n\\watch 0.1\n")
    for(const nodes of [1,2]){
      const clients=first.slice()
      if(nodes===2){
        secondary=await start('chat-host','/desk')
        const other=await connect(secondary,['b','d'])
        clients[1]=other[0]
        clients[3]=other[1]
      }
      for(const layout of ['hot','split'])for(const size of plan.users){
        const times=[],calls={}
        let errors=0
        samples=[]
        const startTime=performance.now()
        const measure=async (page,route,data,operation=route)=>{
          const t=performance.now()
          try{return await ok(page,route,data)}
          catch(e){errors++;throw e}
          finally{
            const duration=performance.now()-t
            times.push(duration)
            ;(calls[operation]??=[]).push(duration)
          }
        }
        const completed=await Promise.allSettled(clients.slice(0,size).map(async(p,i)=>{
          const roomId=layout==='hot'?focus:rooms[i]
          for(let j=0;j<plan.rounds;j++){
            const id=[nodes,layout,size,i,j].join('-')
            const m=await measure(p,'send',send(roomId,id,'본문 '+id))
            const messageId=m.messageId
            await measure(p,'send',{...send(roomId,'r'+id,'답장'),replyTo:messageId},'reply')
            await measure(p,'reaction',{roomId,messageId,active:true})
            const card=await measure(p,'send',send(roomId,'q'+id,'확인','YES_NO'),'question')
            await measure(clients[(i+1)%size],'respond',{roomId,messageId:card.messageId,value:'YES'})
            await measure(p,'read',{roomId,seq:card.messageSeq})
          }
        }))
        const seconds=(performance.now()-startTime)/1000
        const summary=values=>{
          values.sort((a,b)=>a-b)
          return [values.length,+(values.length/seconds).toFixed(2),...[.5,.95,.99].map(q=>Math.round(values[Math.ceil(q*values.length)-1]))]
        }
        const peak=[0,1,2].map(idx=>Math.max(0,...samples.map(s=>s[idx])))
        const result=summary(times)
        console.log('stage',JSON.stringify({nodes,layout,size,seconds:+seconds.toFixed(2),errors,peak,samples:samples.length,
          result,operations:Object.fromEntries(Object.entries(calls).map(([op,v])=>[op,summary(v)]))}))
        for(const r of completed)if(r.status==='rejected')throw r.reason
        assert.ok(samples.length && peak[0]>0 && peak[0]<=6*nodes)
        assert.ok(result[3]<5000)
        assert.equal(times.length,size*plan.rounds*6)
      }
    }
    monitor.kill()
    assert.equal(db('select count(*) from now_chat_room r where r.message_seq<>(select count(*) from now_chat_message m where r.oid=m.room_oid)'), '0')
    assert.equal(db('select count(*) from now_chat_card_response'),'96')
    assert.equal(db('select count(*) from now_chat_reaction'),'96')
    const big=await group('big')
    assert.match(big,/^[a-zA-Z0-9_-]+$/)
    db("insert into now_chat_message(oid,room_oid,sender_oid,request_id,message_seq,change_seq,content_type,content_version,body) select 'm'||x,'"+big+"','a','r'||x,x,x,'TEXT',1,'기록 '||x from generate_series(1,100000) x; update now_chat_room set message_seq=100000,change_seq=100000 where oid='"+big+"'; analyze now_chat_message")
    for(const end of [100000,50000,50]){
      const plan=db("explain (analyze,format json) select * from now_chat_message where room_oid='"+big+"' and message_seq between "+(end-49)+" and "+end+" order by message_seq desc limit 50")
      const query=JSON.parse(plan)[0],scan=query.Plan.Plans[0]
      const t=performance.now()
      const page=await ok(a,'history?roomId='+big+'&before='+(end+1))
      console.log('range',end,scan['Node Type'],scan['Index Name'],scan['Actual Rows'],query['Execution Time'],Math.round(performance.now()-t))
      assert.match(scan['Node Type'],/Index/)
      assert.ok(scan['Actual Rows']+(scan['Rows Removed by Filter']||0)<=52)
      assert.deepEqual(page.entries.map(e=>e.message.messageSeq),Array.from({length:50},(_,i)=>end-49+i))
    }
    const roomId=await group('recovery')
    const peer=await login(browser,secondary.url,'b')
    const open=async p=>{
      await p.reload()
      await p.click('[data-room="'+roomId+'"]')
      await p.waitForSelector('#body')
    }
    await Promise.all([open(a),open(peer)])
    const card=await ok(a,'send',send(roomId,'choice','확인','YES_NO'))
    await at(peer,1)
    await ok(peer,'respond',{roomId,messageId:card.messageId,value:'YES'})
    await a.waitForSelector('[data-answer=YES]')
    // 이번 시험에서 생성한 컨테이너만 일시 정지한다. 중단 중 응답을 확인하지 못한 요청은 같은 ID로 복구한다.
    const pending=send(roomId,'pending','단절 중')
    for(const p of [a,peer])await p.fill('#body','중단 전 초안')
    const failedAt=performance.now()
    docker('pause',container)
    let status
    try {
      // 구독의 참여 자격 조회도 DB 소켓 제한 시간(5초)을 넘도록 중단한다.
      const sending=api(a,'send',pending)
      await delay(9000)
      ;[status]=await sending
    } finally {docker('unpause',container)}
    assert.ok(status>=400,'DB interrupt '+status)
    for(const p of [a,peer]){
      assert.equal(await p.isVisible('#me'),true,'DB 장애로 권한 만료 처리')
      await p.waitForSelector('#state[data-connected=true]')
      assert.equal(await p.inputValue('#body'),'중단 전 초안')
    }
    let confirmed
    for(let n=0;n<10&&!confirmed;n++){
      const [code,body]=await api(a,'send',pending)
      if(code===200)confirmed=body
      else await delay(500)
    }
    assert.equal(confirmed?.messageSeq,2)
    await at(peer,2)
    const dbTime=Math.round(performance.now()-failedAt)
    const lost=send(roomId,'lost','응답 유실')
    await peer.route('**/api/send',async r=>{const saved=await r.fetch();assert.ok(saved.ok());await r.abort()},{times:1})
    await assert.rejects(api(peer,'send',lost))
    const stoppedAt=performance.now()
    await secondary.stop()
    secondary=undefined
    const again=await login(browser,primary.url,'b')
    assert.equal((await ok(again,'send',lost)).messageSeq,3)
    await open(again)
    const ids=db("select oid from now_chat_message where room_oid='"+roomId+"' order by message_seq").split('\n')
    assert.equal(ids.length,3)
    for(const page of [again,a]){
      await at(page,3)
      await page.waitForSelector('[data-answer=YES]')
      assert.deepEqual((await renderedRange(page)).map(r=>r.id),ids)
      await ok(page,'read',{roomId,seq:3})
      const receipt=(await ok(page,'home')).receipts.find(r=>r.roomId===roomId)
      assert.equal(receipt.readSeq,3)
      assert.equal(receipt.unread,0)
    }
    assert.equal(db("select count(*) from now_chat_room_member where room_oid='"+roomId+"' and read_seq=3"),'2')
    const appTime=Math.round(performance.now()-stoppedAt)
    console.log('recovery ms',JSON.stringify({dbTime,appTime}))
    assert.ok(Math.max(dbTime,appTime)<120000)
    console.log('PASS PostgreSQL')
  }finally{
    monitor?.kill()
    try {await Promise.all([browser?.close(),secondary?.stop(),primary?.stop()])}
    finally {docker('stop','-t','3',container)}
  }
}
