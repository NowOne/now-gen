import assert from 'node:assert/strict'
export async function favorites(server,chrome){
  const page=await chrome.newPage({locale:'ko-KR'})
  page.setDefaultTimeout(5000)
  const data={favorites:[],recent:[],recording:true}
  let denied=false
  await page.addInitScript(()=>{
    new MutationObserver((_,o)=>{
      if(!document.documentElement)return
      document.documentElement.dataset.favorites='true'
      o.disconnect()
    }).observe(document,{childList:true})
  })
  await page.route('**/graphql',route=>route.fulfill({json:{data:{records:{result:{list:[],totalCount:0}}}}}))
  await page.route('**/api/a2ui/favorites',route=>{
    const {action,page}=route.request().postDataJSON()
    if(denied)return route.fulfill({status:403})
    if(action==='ADD')data.favorites.push({page,pinned:false})
    if(action==='VISIT'&&data.recording)data.recent=[page]
    if(action==='PIN')data.favorites.find(item=>item.page===page).pinned=true
    if(action==='STOP'){data.recent=[];data.recording=false}
    if(action==='REMOVE')data.favorites=[]
    return route.fulfill({json:data})
  })
  const button=name=>page.getByRole('button',{name,exact:true})
  try{
    await page.goto(server.resolvedUrls.local[0]+'?screen=hr-user')
    await button('대시보드').waitFor()
    const sidebar=page.locator('aside nav')
    for(const name of ['부서','사용자','부서']){
      const link=sidebar.getByRole('link',{name,exact:true})
      await link.click()
      await link.and(sidebar.locator('[aria-current="page"]')).waitFor()
      assert.equal(await sidebar.getByRole('button',{name:'대시보드',exact:true}).count(),1,`${name} 이동 후 대시보드 버튼`)
      assert.equal(await sidebar.getByRole('button',{name:'즐겨찾기',exact:true}).count(),1)
    }
    await page.goto(server.resolvedUrls.local[0]+'?screen=share-code')
    await button('즐겨찾기').click()
    await button('현재 화면 추가').click()
    await button('고정').click()
    await button('고정 해제').waitFor()
    await page.reload()
    await button('즐겨찾기').click()
    await button('고정 해제').waitFor()
    await button('방문 기록 끄기').click()
    await button('방문 기록 켜기').waitFor()
    assert.deepEqual(data.recent,[])
    await button('즐겨찾기 삭제').click()
    await button('현재 화면 추가').waitFor()
    assert.deepEqual(data.favorites,[])
    denied=true
    await button('현재 화면 추가').click()
    await page.getByRole('dialog').getByRole('alert').waitFor()
    assert.deepEqual(data.favorites,[])
  }finally{await page.close()}
}
