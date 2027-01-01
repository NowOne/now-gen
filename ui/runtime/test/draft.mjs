import assert from 'node:assert/strict'

// 긴 제목으로 만든 공개 주소가 본문 위에 표시되는 시점은 네트워크 응답에 따라 달라진다.
async function mobileBodyFocus(page,url) {
  await page.route('**/adm/api/drafts/list',route=>route.fulfill({json:[]}))
  await page.setViewportSize({width:320,height:720})
  let release
  const gate=new Promise(resolve=>{release=resolve})
  await page.route('**/api/cms/navigation/address',async route=>{
    await gate
    await route.fulfill({json:{section:'/notices',available:true}})
  })
  await page.route('**/graphql',route=>{
    if(route.request().postDataJSON().operationName!=='editorCmsContent') return route.fallback()
    return route.fulfill({json:{data:{cmsContent:{item:{
      canSave:true,canPublish:true,canReview:true,canRoute:true,boards:[{oid:'notice',name:'공지'}],taxons:[],taxonOids:[]
    }}}}})
  })
  const title=page.locator('#edit-cntTitle')
  const body=page.locator('#edit-cntBody')
  async function checkBody(){
    assert.ok(await body.evaluate(el=>{
      const box=el.getBoundingClientRect()
      return el===document.activeElement && el.contains(document.elementFromPoint(
        box.left+box.width/2,box.top+box.height/2))
    }),'320px 본문 키보드 초점 중심 노출')
  }
  await page.goto(url)
  await page.getByRole('button',{name:'새 글 쓰기',exact:true}).click()
  await page.getByRole('button',{name:'바로 게시',exact:true}).click()
  const error=page.locator('#title-error')
  await error.waitFor()
  assert.equal(await title.getAttribute('aria-invalid'),'true')
  assert.equal(await title.getAttribute('aria-describedby'),'title-error')
  assert.equal(await error.innerText(),'제목을 입력하세요.')
  assert.ok(await error.evaluate(el=>!el.closest('[role=alert],[aria-live]')),'제목 오류는 초점 설명으로만 읽는다')
  assert.ok(await title.evaluate(el=>el===document.activeElement))
  const heading='문화관 토요일 개장 모바일 공지 '+'야외 정원과 어린이 문화 교실 이용 안내 '.repeat(4).trim()
  await page.keyboard.insertText(heading)
  async function tabTo(target,key) {
    for(let i=0;i<24;i++) {
      await page.keyboard.press(key)
      if(await target.evaluate(el=>el===document.activeElement)) return
    }
    assert.fail('키보드로 편집기 입력란에 접근할 수 없습니다.')
  }
  await tabTo(body,'Tab')
  release()
  await page.getByLabel('대표 주소 경로').waitFor()
  await checkBody()
  // 주소가 이미 펼쳐진 상태에서도 제목부터 다시 탭으로 이동한다.
  await tabTo(title,'Shift+Tab')
  await tabTo(body,'Tab')
  await checkBody()
  assert.equal(await title.inputValue(),heading)
}

export async function drafts(server,browser) {
  const page=await browser.newPage({locale:'ko-KR'})
  page.setDefaultTimeout(4500)
  const origin=server.resolvedUrls.local[0]
  const url=origin+'?screen=cms-content'
  const row={oid:'content1',cntTitle:'현재 초안',cntType:'PAGE',cntBody:'원문',bodyFormat:'HTML',draftRevOid:'rev1',liveRevOid:'published'}
  const errors=[]
  let updates=0,autoSeconds=0
  let fields=['cntTitle','cntBody']
  let fail=false
  let draft, contents=0, links=0
  page.on('pageerror',e=>errors.push(e.message))
  await page.route(url,async route=>{
    const html=await (await fetch(origin)).text()
    const config=JSON.stringify({'cms-content':{model:'CmsContent',schema:'1',fields,autoSeconds}})
    return route.fulfill({contentType:'text/html',body:html.replace('<html ',"<html data-attachments='true' data-draft-policy='"+config+"' ")})
  })
  await page.route('**/graphql',route=>{
    const {operationName,variables}=route.request().postDataJSON()
    if(operationName==='editorCmsContent') return route.fulfill({json:{data:{cmsContent:{item:{
      canSave:true,boards:[],taxons:[{oid:'news',name:'새소식'}],taxonOids:[]
    }}}}})
    if(operationName==='addCmsContent') {
      contents++
      return route.fulfill({json:{data:{cmsContent:{item:{oid:'created',draftRevOid:'draft'}}}}})
    }
    if(operationName==='connectCmsContentTaxon') {
      assert.deepEqual(variables,{cntOid:'created',revOid:'draft',taxonOid:row.oid,sortOrder:0})
      if(++links===1) return route.fulfill({status:409,json:{message:'분류 충돌'}})
      return route.fulfill({json:{data:{cmsContentTaxon:{item:{oid:'link'}}}}})
    }
    if (!operationName.startsWith('get') && !operationName.startsWith('list')) updates++
    return route.fulfill({json:{data:{records:{result:{list:[row],totalCount:1,canGet:true,canAdd:true,canEdit:true}}}}})
  })
  const cover={id:'cover',name:'cover.png',size:75000,image:true,temporary:true}
  await page.route('**/api/attach',route=>{
    const body=route.request().postDataBuffer().toString()
    const field=name=>body.split('name="'+name+'"\r\n\r\n')[1].split('\r\n')[0]
    return route.fulfill({json:{fileOid:field('fileOid'),itemOid:field('tempId')}})
  })
  await page.route('**/api/upload/**',route=>route.fulfill({status:204}))
  await page.route('**/api/cms/media**',route=>{
    const url=new URL(route.request().url())
    const id=url.pathname.split('/').pop()
    if(id==='thumb')return route.fulfill({status:204})
    return route.fulfill({json:id==='media'?[cover]:id==='cover'?cover:{id,name:'test.txt',size:9,image:false,temporary:true}})
  })
  const calls=[]
  await page.route('**/adm/api/drafts/*',route=>{
    const action=route.request().url().split('/').pop()
    const input=route.request().postDataJSON()
    assert.equal(input.target.oid,row.oid)
    assert.equal(input.target.model,'CmsContent')
    if(action!=='save') {
      assert.equal(input.automatic,false)
      assert.equal(input.revision,action==='list' ? 0 : draft.revision)
    }
    if(action==='list') return route.fulfill({json:draft ? [{id:draft.id,revision:draft.revision,target:draft.target}] : []})
    if(action==='restore') return route.fulfill({json:draft})
    assert.deepEqual(Object.keys(input.values).sort(),[...fields].sort())
    if(fail) return route.fulfill({status:409,json:{message:'충돌'}})
    calls.push(input)
    draft={id:'draft1',revision:(draft?.revision??0)+1,target:input.target,values:input.values}
    return route.fulfill({json:draft})
  })
  const dialog=page.getByRole('dialog')
  const title=dialog.locator('#edit-cntTitle')
  const open=async()=>{
    await page.goto(url)
    await page.locator('.records tbody tr').first().getByRole('button',{name:'수정'}).click()
    await title.waitFor()
  }
  const close=async()=>{
    const accept=d=>d.accept()
    page.once('dialog',accept)
    await page.keyboard.press('Escape')
    page.off('dialog',accept)
    await dialog.waitFor({state:'hidden'})
  }
  try {
    await open()
    await dialog.getByText('자동 저장 꺼짐 · 임시 저장을 이용하세요.').waitFor()
    const rich=dialog.locator('#edit-cntBody')
    for(const [name,tag] of [['소제목','h2'],['글머리 기호 목록','ul'],['링크','a[href="/notice"]'],['표','table'],['구분선','hr']]){
      await rich.fill('안내')
      await rich.press('Control+a')
      if(name==='링크') page.once('dialog',d=>d.accept('/notice'))
      await dialog.getByRole('button',{name,exact:true}).click()
      await rich.locator(tag).first().waitFor({state:'attached'})
      await dialog.getByRole('button',{name:'원래대로'}).click()
      await dialog.getByRole('button',{name:'원래대로'}).waitFor({state:'hidden'})
    }
    const guarded=()=>page.evaluate(()=>!window.dispatchEvent(new Event('beforeunload',{cancelable:true})))
    await dialog.locator('input[type=file]:not([accept])').setInputFiles({name:'draft.txt',mimeType:'text/plain',buffer:Buffer.from('temporary')})
    assert.equal(await guarded(),true)
    page.once('dialog',d=>d.dismiss())
    await page.keyboard.press('Escape')
    assert.equal(await dialog.locator('input[type=file]:not([accept])').evaluate(el=>el.files.length),1)
    await dialog.getByRole('button',{name:'원래대로'}).click()
    await dialog.getByRole('button',{name:'원래대로'}).waitFor({state:'hidden'})
    assert.equal(await guarded(),false)
    assert.equal(await dialog.locator('input[type=file]:not([accept])').evaluate(el=>el.files.length),0)
    await dialog.getByRole('button',{name:'HTML 원문'}).click()
    const source=dialog.locator('#edit-cntBody')
    await source.fill('한'.repeat(22000))
    await dialog.getByText(/임시 저장 한도 초과/).waitFor()
    assert.equal(await source.inputValue(),'한'.repeat(22000))
    await source.fill('원문')
    fail=true
    await title.fill('수동 초안')
    await dialog.getByRole('button',{name:'임시 저장',exact:true}).click()
    await dialog.getByText(/저장 실패 · 입력을 유지했습니다/).waitFor()
    assert.equal(await title.inputValue(),'수동 초안')
    assert.equal(await dialog.getByText(/임시 저장됨/).count(),0)
    fail=false
    await dialog.getByRole('button',{name:'임시 저장 재시도',exact:true}).click()
    await dialog.getByText('임시 저장됨 · v1').waitFor()
    assert.equal(calls.length,1)
    assert.equal(calls[0].automatic,false)
    await close()
    autoSeconds=1
    await open()
    await dialog.getByRole('button',{name:'초안 복원'}).click()
    await page.waitForFunction(()=>document.querySelector('#edit-cntTitle').value==='수동 초안')
    await dialog.getByText('자동 저장 간격 1초').waitFor()
    await title.fill('자동 초안')
    await dialog.getByText('임시 저장됨 · v2').waitFor()
    assert.equal(calls.length,2)
    assert.equal(calls[1].automatic,true)
    assert.equal(calls[1].revision,1)
    assert.equal(calls[1].id,'draft1')
    await close()
    await open()
    await dialog.getByRole('button',{name:'초안 복원'}).click()
    await page.waitForFunction(()=>document.querySelector('#edit-cntTitle').value==='자동 초안')
    await close()
    row.draftRevOid='rev2'
    await open()
    await dialog.getByRole('alert').filter({hasText:'원본'}).waitFor()
    assert.equal(await title.inputValue(),'현재 초안')
    assert.equal(draft.values.cntTitle,'자동 초안')
    assert.equal(row.liveRevOid,'published')
    assert.equal(updates,0)
    await page.keyboard.press('Escape')
    autoSeconds=0
    draft=undefined
    fields.push('taxonOids','bodyMediaOids','ogImageMediaOid','attachmentOid')
    await open()
    await dialog.getByRole('button',{name:'HTML 원문'}).click()
    const markup='<p>본문</p><img data-media-oid="media1" alt="안내">'
    await source.fill(markup)
    await dialog.getByLabel('새소식').check()
    await dialog.getByRole('button',{name:'기존 이미지'}).click()
    await dialog.getByRole('button',{name:'대표로 지정'}).click()
    await dialog.getByRole('button',{name:'기존 이미지'}).click()
    await dialog.locator('input[type=file]:not([accept])').setInputFiles({name:'test.txt',mimeType:'text/plain',buffer:Buffer.from('reference')})
    await dialog.getByRole('button',{name:'임시 저장',exact:true}).click()
    await dialog.getByText('임시 저장됨 · v1').waitFor()
    assert.equal(draft.values.bodyMediaOids,'["media1"]')
    assert.equal(draft.values.taxonOids,'["news"]')
    assert.ok(draft.values.attachmentOid)
    await close()
    await open()
    await dialog.getByRole('button',{name:'초안 복원'}).click()
    await dialog.getByText(/test.txt.*업로드 완료/).waitFor()
    await dialog.getByText(/cover.png.*업로드 완료/).waitFor()
    assert.equal(draft.values.ogImageMediaOid,'cover')
    assert.equal(await dialog.getByAltText('대표 이미지').getAttribute('src'),'/adm/api/cms/media/cover/thumb')
    assert.ok(await dialog.getByLabel('새소식').isChecked())
    await dialog.getByRole('button',{name:'HTML 원문'}).click()
    assert.equal(await source.inputValue(),markup)
    row.draftRevOid='rev3'
    await dialog.getByRole('button',{name:'저장',exact:true}).click()
    await dialog.getByText(/최신 글과 비교하세요/).waitFor()
    assert.equal(await source.inputValue(),markup)
    assert.equal(updates,0)
    await close()
    draft=undefined
    for(const [format,raw] of [['HTML','<P class="old"> A &amp; B </P>'],['TEXT','  본문  '],['MARKDOWN','## 제목\n\n**강조**'],['JSON','{ "a" : 1 }']]){
      row.bodyFormat=format
      row.cntBody=raw
      await open()
      if(format==='HTML') await dialog.getByRole('button',{name:'HTML 원문'}).click()
      assert.equal(await source.inputValue(),raw)
      assert.equal(await guarded(),false)
      await close()
    }
    await page.goto(origin+'?screen=share-group')
    await page.locator('.branch').first().getByRole('button',{name:'작업'}).click()
    await dialog.getByRole('button',{name:'수정'}).click()
    await dialog.locator('#edit-groupName').fill('변경')
    assert.equal(await guarded(),true)
    page.once('dialog',d=>d.dismiss())
    await page.keyboard.press('Escape')
    assert.equal(await dialog.locator('#edit-groupName').inputValue(),'변경')
    await dialog.getByRole('button',{name:'원래대로'}).click()
    assert.equal(await guarded(),false)
    await page.keyboard.press('Escape')
    await page.goto(origin+'?screen=cms-content-taxon')
    await page.evaluate(()=>{document.documentElement.dataset.solutionViews=JSON.stringify({'cms-content-taxon':{saveMode:'staged'}})})
    await page.locator('.branch-title').first().click()
    await page.locator('[data-widget=Grid_CmsContent]').getByRole('button',{name:'등록',exact:true}).click()
    await dialog.locator('#edit-cntTitle').fill('단계 저장')
    await dialog.locator('#edit-cntBody').fill('본문')
    await dialog.getByRole('button',{name:'저장',exact:true}).click()
    await dialog.getByText('분류 충돌').waitFor()
    assert.equal(contents,1)
    assert.equal(links,1)
    assert.equal(await dialog.locator('#edit-cntTitle').isDisabled(),true)
    await dialog.getByRole('button',{name:'분류 연결 재시도'}).click()
    await dialog.waitFor({state:'hidden'})
    assert.equal(contents,1)
    assert.equal(links,2)
    await mobileBodyFocus(page,url)
    assert.deepEqual(errors,[])
    console.log('PASS isolated CMS editor drafts, manual, automatic, revision conflict')
  } finally {await page.close()}
}
