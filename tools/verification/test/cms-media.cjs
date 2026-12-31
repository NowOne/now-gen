'use strict'
const assert = require('node:assert/strict')
const {chromium}=require('playwright-core')
const {AdminPage}=require('./support.cjs')
const operations=require('../../../ui/runtime/src/data/operations.json')
async function run(){
  const browser=await chromium.launch({executablePath:process.env.CHROME_PATH})
  const page=await browser.newPage({locale:'ko-KR',viewport:{width:1440,height:920}})
  const visitor=await browser.newPage()
  const origin=process.env.A2UI_ORIGIN
  const admin=new AdminPage(page,origin)
  const button=name=>page.getByRole('button',{name,exact:true})
  const body=page.locator('#edit-cntBody')
  const picture=async name=>({name,mimeType:'image/png',buffer:Buffer.from(await page.evaluate(async()=>{
    const canvas=document.createElement('canvas')
    canvas.width=canvas.height=180
    const c=canvas.getContext('2d')
    const image=c.createImageData(180,180)
    for(let i=0;i<image.data.length;i++) image.data[i]=i%4===3?255:Math.random()*256
    c.putImageData(image,0,0)
    return [...new Uint8Array(await (await new Promise(resolve=>canvas.toBlob(resolve))).arrayBuffer())]
  }))})
  const failures=[]
  page.on('response',r=>{if(r.status()>=400) failures.push([r.status(),new URL(r.url()).pathname.split('/').slice(0,5).join('/')])})
  page.on('pageerror',e=>failures.push(e.message))
  page.setDefaultTimeout(7000)
  visitor.setDefaultTimeout(5000)
  try{
    await admin.loginAs(process.env.A2UI_TEST_LOGIN,process.env.A2UI_TEST_PASSWORD)
    await admin.openMenu('cms-content')
    const first=await picture('spring.png'),second=await picture('summer.png')
    const pdf={name:'news.pdf',mimeType:'application/pdf',buffer:await visitor.pdf()}
    assert.ok(first.buffer.length>=49152)
    const start=async()=>{await button('새 글 쓰기').click();await body.waitFor()}
    await start()
    await page.locator('#edit-cntTitle').fill('자료 공지')
    await body.fill('방문자 자료')
    const pick=async (label,file)=>{
      const chooser=page.waitForEvent('filechooser')
      await button(label).click()
      await (await chooser).setFiles(file)
    }
    const send=async(type,file)=>body.evaluate((el,{type,name,bytes})=>{
      const data=new DataTransfer()
      data.items.add(new File([new Uint8Array(bytes)],name,{type:'image/png'}))
      el.dispatchEvent(type==='paste'?new ClipboardEvent(type,{clipboardData:data,bubbles:true}):new DragEvent(type,{dataTransfer:data,bubbles:true}))
    },{type,name:file.name,bytes:[...file.buffer]})
    await page.route('**/api/attach',async route=>{await route.fetch();await route.abort()},{times:1})
    await send('paste',first)
    await button('업로드 재시도').click()
    await body.locator('img').first().waitFor()
    await send('drop',second)
    await body.locator('img').nth(1).waitFor()
    await page.getByLabel('대체 텍스트').first().fill('봄 풍경')
    await page.getByLabel('표시 너비(px)').first().fill('240')
    await button('기존 이미지').click()
    await page.getByLabel('파일명 검색').fill('summer')
    await page.locator('.editor-library .editor-image').filter({hasText:'summer.png'}).getByRole('button',{name:'대표로 지정'}).click()
    await button('기존 이미지').click()
    await page.getByLabel('첨부 파일').setInputFiles(pdf)
    await page.getByText(/news.pdf.*업로드 완료/).waitFor()
    await page.getByLabel(/게시 시 이미지/).check()
    await page.getByText(/임시 저장됨 · v1/).waitFor({timeout:16000})
    page.once('dialog',d=>d.accept())
    await button('목록').click()
    await start()
    await page.getByRole('button',{name:/초안 복원/}).first().click()
    await page.getByText(/news.pdf.*업로드 완료/).waitFor()
    await body.locator('img').nth(1).waitFor()
    assert.equal(await page.getByLabel('대체 텍스트').first().inputValue(),'봄 풍경')
    assert.equal(await page.getByLabel('표시 너비(px)').first().inputValue(),'240')
    assert.ok(await page.getByLabel(/게시 시 이미지/).isChecked())
    await button('HTML 원문').click()
    assert.doesNotMatch(await body.inputValue(),/base64|src=/)
    await button('서식 편집').click()
    const preview=async()=>{
      await button('미리보기').click()
      const article=page.frameLocator('iframe[title="사이트 미리보기"]').locator('article')
      await article.locator('img').nth(2).waitFor()
      return article
    }
    const urls=async article=>article.locator('img,a[download]').evaluateAll(els=>els.map(e=>e.src||e.href))
    const check=async (client,links,files)=>{
      assert.equal(links.length,files.length)
      for(const [i,link] of links.entries()){
        const r=await client.get(link)
        assert.equal(r.status(),200)
        assert.ok((await r.body()).equals(files[i].buffer),'파일 불일치 '+i)
      }
    }
    const expected=[second,first,second,pdf]
    const temp=await urls(await preview())
    await check(page.request,temp,expected)
    for(const link of temp)assert.ok((await visitor.request.get(link,{maxRedirects:0})).status()>=300)
    await button('편집으로 돌아가기').click()
    await button('바로 게시').click()
    const view=page.getByRole('link',{name:'글 보기'})
    await view.waitFor()
    const address=await view.getAttribute('href')
    await visitor.goto(address)
    const live=await urls(visitor.locator('article'))
    await check(visitor.request,live,expected)
    assert.equal((await visitor.request.get(live[0]+'&variant=thumb')).status(),200)
    assert.equal((await visitor.request.get(live[0].replace('/notices/','/news/'))).status(),404)
    await button('계속 편집').click()
    await body.waitFor()
    const third=await picture('autumn.png')
    await pick('대표 이미지 교체',third)
    await page.getByText(/autumn.png.*업로드 완료/).waitFor()
    const updated=await urls(await preview())
    await check(page.request,updated,[third,first,second,pdf])
    const {cmsPreviewToken}=await admin.query('query { cmsPreviewToken { listActive { oid } } }')
    for(const {oid} of cmsPreviewToken.listActive) await admin.query('mutation Revoke($oid:String!) { cmsPreviewToken { revoke(oid:$oid){itemStatus} } }',{oid})
    assert.equal((await page.request.get(updated[0])).status(),403)
    await button('편집으로 돌아가기').click()
    await check(visitor.request,live,expected)
    await button('바로 게시').click()
    await page.getByText('게시했습니다.',{exact:true}).waitFor()
    await view.waitFor()
    await visitor.reload()
    const published=await urls(visitor.locator('article'))
    await check(visitor.request,published,[third,first,second,pdf])
    assert.equal((await visitor.request.get(live[0])).status(),404)
    const posts=await admin.query(operations.listCmsPosts,{title:'자료 공지',board:'',view:'',kind:'',page:0,size:10})
    const oid=posts.cmsContent.result.list.find(row=>row.cntTitle==='자료 공지').oid
    const sharedId=new URL(published[1]).searchParams.get('media')
    const another=async publicFiles=>{
      const {cmsContent}=await admin.query(operations.composeCmsContent,{input:{cntTitle:'다른 글',cntType:'POST',bodyFormat:'HTML',cntBody:'<img data-media-oid="'+sharedId+'" alt="공유">',ogImageMediaOid:sharedId},boardOid:'notice',intent:'PUBLISH',publicFiles})
      return origin+'/site/notices/'+cmsContent.item.oid+'?revision='+cmsContent.item.liveRevOid+'&media='+sharedId
    }
    const hidden=await another(false)
    assert.equal((await visitor.request.get(hidden)).status(),404)
    assert.equal((await visitor.request.get(hidden+'&variant=thumb')).status(),404)
    const shared=await another(true)
    await check(visitor.request,[shared],[first])
    await admin.query(operations.stopPublicationCmsContent,{oid,liveRevOid:new URL(published[0]).searchParams.get('revision')})
    for(const link of published)assert.equal((await visitor.request.get(link)).status(),404)
    await check(visitor.request,[shared],[first])
    const sharedOid=new URL(shared).pathname.split('/').pop()
    const {cmsContentMediaRef}=await admin.query('query Files($cntOid:String!,$revOid:String!){cmsContentMediaRef{list:listByRevision(cntOid:$cntOid,revOid:$revOid){oid cntOid}}}',{cntOid:sharedOid,revOid:new URL(shared).searchParams.get('revision')})
    const refs=cmsContentMediaRef.list.filter(ref=>ref.cntOid===sharedOid)
    assert.equal(refs.length,2)
    for(const ref of refs)await admin.query('mutation Drop($oid:String!){cmsContentMediaRef{unlink(oid:$oid){oid}}}',{oid:ref.oid})
    assert.equal((await visitor.request.get(shared)).status(),404)
    assert.equal((await visitor.request.get(shared+'&variant=thumb')).status(),404)
  }catch(e){
    console.error(e.message.slice(0,430),failures.slice(-6),await page.locator('[role=alert]').allTextContents(),e.stack.split('\n').filter(line=>line.includes('cms-media.cjs')).slice(0,3))
    process.exitCode=1
  } finally {await browser.close()}
}
run().catch(e=>{console.error(e.message);process.exitCode=1})
