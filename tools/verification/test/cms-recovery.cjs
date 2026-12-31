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
  const dialog=page.getByRole('dialog')
  const query=(name,vars)=>admin.query(operations[name+'CmsContent'],vars).then(data=>data.cmsContent)
  const list=(view='')=>admin.query(operations.listCmsPosts,{title:'기록',board:'',view,kind:'',page:0,size:10}).then(data=>data.cmsContent.result.list)
  const search=async count=>{
    await visitor.goto(origin+'/site/search?q='+encodeURIComponent('기록'))
    await visitor.getByText('검색 결과 '+count+'건').waitFor()
  }
  const row=page.locator('tr').filter({hasText:'기록'})
  const click=name=>row.getByRole('button',{name,exact:true}).click()
  const change=async n=>{
    await page.locator('#edit-cntTitle').fill('기록 '+n)
    await page.getByLabel('요약',{exact:true}).fill('요약 '+n)
    await body.fill('본문 '+n)
    const file='paper'+n+'.pdf'
    await page.getByLabel('첨부 파일').setInputFiles({name:file,mimeType:'application/pdf',buffer:await visitor.pdf()})
    await page.getByText(new RegExp(file+'.*업로드 완료')).waitFor()
    const chooser=page.waitForEvent('filechooser')
    await button(n===1?'대표 이미지 선택':'대표 이미지 교체').click()
    const image='cover'+n+'.png'
    await (await chooser).setFiles({name:image,mimeType:'image/png',buffer:await visitor.screenshot()})
    await page.getByText(new RegExp(image+'.*업로드 완료')).waitFor()
    if(!await dialog.getByLabel('변경 메모').isVisible()) await dialog.locator('summary').filter({hasText:'변경 이력'}).click()
    await page.getByLabel('변경 메모').fill('기록 수정 '+n)
    if(n===1) await page.getByLabel(/게시 시 이미지/).check()
    await button('바로 게시').click()
    await page.getByText('게시했습니다.',{exact:true}).waitFor()
    return page.getByRole('link',{name:'글 보기'}).getAttribute('href')
  }
  page.setDefaultTimeout(7000)
  visitor.setDefaultTimeout(7000)
  try{
    await admin.loginAs(process.env.A2UI_TEST_LOGIN,process.env.A2UI_TEST_PASSWORD)
    await admin.openMenu('cms-content')
    await button('새 글 쓰기').click()
    const address=await change(1)
    await button('계속 편집').click()
    assert.equal(await change(2),address)
    const post=(await list())[0]
    const {oid,draftRevOid}=post
    const history=()=>query('history',{cntOid:oid}).then(r=>r.revisions)
    const versions=await history()
    assert.equal(versions.length,2)
    const [one,two]=versions
    assert.equal(two.oid,draftRevOid)
    assert.ok(one.authorName && two.insertTime && one.attachmentOid && two.attachmentOid)
    assert.notEqual(one.attachmentOid,two.attachmentOid)
    assert.notEqual(one.ogImageMediaOid,two.ogImageMediaOid)
    const live=async version=>{
      assert.equal((await visitor.goto(address)).status(),200)
      assert.equal(await visitor.locator('h1').innerText(),version.cntTitle)
      assert.match(await visitor.locator('article').innerText(),new RegExp('본문 '+version.cntTitle.at(-1)))
      for(const [selector,id] of [['img.cover',version.ogImageMediaOid],['a[download]',version.attachmentOid]]){
        const url=await visitor.locator('article '+selector).evaluate(el=>el.src||el.href)
        assert.equal(new URL(url).searchParams.get('media'),id)
        assert.equal((await visitor.request.get(url)).status(),200)
      }
    }
    await live(two)
    await assert.rejects(query('restore',{oid,draftRevOid,revisionOid:'e2eLive'}),/GRAPHQL/)
    await button('계속 편집').click()
    if(!await dialog.getByLabel('변경 메모').isVisible()) await dialog.locator('summary').filter({hasText:'변경 이력'}).click()
    const compare=page.getByRole('region',{name:'버전 비교'})
    await compare.getByText(/대표 이미지 변경.*첨부 변경/).waitFor()
    await compare.getByText(/기록 수정 1/).waitFor()
    for(const field of ['제목','요약','본문']) await compare.getByText(field+' · 변경',{exact:true}).waitFor()
    await page.getByLabel('비교 기준 버전').selectOption(two.oid)
    await page.getByLabel('선택한 버전').selectOption(one.oid)
    await button('이 버전으로 새 초안 만들기').click()
    await button('새 초안 만들기').click()
    await dialog.first().waitFor({state:'hidden'})
    const checkVersion=async (expected,count)=>{
      const all=await history()
      assert.equal(all.length,count)
      assert.deepEqual(all.slice(0,2),versions)
      for(const key of ['cntTitle','cntSummary','cntBody','ogImageMediaOid','attachmentOid','imageOids'])
        assert.deepEqual(all.at(-1)[key],expected[key],key)
      return all.at(-1).oid
    }
    const restored=await checkVersion(one,3)
    await live(two)
    await assert.rejects(query('restore',{oid,draftRevOid,revisionOid:one.oid}),/GRAPHQL/)
    await assert.rejects(query('trash',{oid,draftRevOid,updateTime:post.updateTime}),/GRAPHQL/)
    await checkVersion(one,3)
    await query('publishImmediately',{oid,draftRevOid:restored})
    await live(one)
    const next=(await query('restore',{oid,draftRevOid:restored,revisionOid:two.oid})).item
    assert.equal(next.draftRevOid,await checkVersion(two,4))
    await live(one)
    await query('publishImmediately',{oid,draftRevOid:next.draftRevOid})
    await live(two)
    const shared=(await query('compose',{input:{cntType:'POST',cntTitle:'공유 자료',cntBody:'같은 파일',bodyFormat:'HTML',ogImageMediaOid:one.ogImageMediaOid},boardOid:'notice',publicFiles:true,intent:'PUBLISH'})).item
    const link=origin+'/site/notices/'+shared.oid+'?revision='+shared.liveRevOid+'&media='+one.ogImageMediaOid
    await search(1)
    for(let i=0;i<2;i++){
      await admin.openMenu('cms-content')
      await click('휴지통으로 이동')
      await dialog.getByText(/게시가 중단되고/).waitFor()
      await button('이동 확정').click()
      await page.getByText(/휴지통으로 이동했습니다/).waitFor()
      await search(0)
      assert.equal((await visitor.goto(address)).status(),404)
      assert.equal((await list()).length,0)
      assert.equal((await query('get',{oid})).item,null)
      assert.equal((await query('list',{searchParam:{columnList:[{column:'oid',keyword:oid,opType:'EQUAL'}]}})).list.length,0)
      await assert.rejects(query('history',{cntOid:oid}),/GRAPHQL/)
      assert.equal((await visitor.request.get(link)).status(),200)
      await button('휴지통').click()
      await click('비공개로 복구')
      await button('복구 확정').click()
      await page.getByText(/비공개 초안으로 복구했습니다/).waitFor()
      assert.equal((await list('TRASH')).length,0)
      const [draft]=await list('DRAFT')
      assert.equal(draft.publication.liveRevOid,null)
      assert.equal(draft.publication.event,null)
      assert.equal((await visitor.goto(address)).status(),404)
      assert.equal((await visitor.request.get(link)).status(),200)
      await checkVersion(two,4)
    }
    await admin.openMenu('cms-content')
    await button('휴지통').click()
    for(const [title,error] of [[/공지/,/대표 주소를 사용할 수 없습니다/],[/발행 대기/,/이미지나 첨부를 사용할 수 없습니다/]]){
      await page.locator('tr').filter({hasText:title}).getByRole('button',{name:'비공개로 복구'}).click()
      await button('복구 확정').click()
      await dialog.getByText(error).waitFor()
      await dialog.getByRole('button',{name:'닫기'}).click()
    }
  }catch(e){
    console.error(e.message.slice(0,480),await page.locator('[role=alert]').allTextContents(),e.stack.split('\n').filter(line=>line.includes('cms-recovery.cjs')).slice(0,3))
    process.exitCode=1
  }finally{await browser.close()}
}
run().catch(e=>{console.error(e.message);process.exitCode=1})
