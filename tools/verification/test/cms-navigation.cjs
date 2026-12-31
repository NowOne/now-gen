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
  page.setDefaultTimeout(6500)
  try {
    await admin.loginAs(process.env.A2UI_TEST_LOGIN,process.env.A2UI_TEST_PASSWORD)
    await admin.openMenu('cms-route')
    const site=origin+'/site'
    const intro=site+'/pages/intro'
    const menu=async expected=>{
      for(const width of [1400,360]){
        await visitor.setViewportSize({width,height:780})
        assert.equal((await visitor.goto(site)).status(),200)
        const nav=visitor.getByRole('navigation',{name:'주 메뉴'})
        assert.deepEqual(await nav.locator('a').allTextContents(),expected)
        if(expected.includes('소개')){
          await nav.getByText('소개',{exact:true}).click()
          assert.equal(visitor.url(),intro)
          assert.equal(await visitor.locator('h1').innerText(),'회사 소개')
        }
      }
    }
    const original=['홈','공지사항','뉴스','자주 묻는 질문','일반 페이지']
    const apply=async()=>{
      await button('메뉴 미리보기').click()
      await button('메뉴 적용').click()
      await page.getByText('메뉴를 적용했습니다.').waitFor()
    }
    await button('사이트 메뉴').click()
    await button('메뉴 추가').click()
    const names=page.getByLabel('메뉴명')
    const parent=page.getByLabel('상위 메뉴')
    const show=page.getByLabel('메뉴 노출')
    await names.last().fill('소개')
    await page.getByLabel('연결 대상').last().selectOption({label:'페이지 · 회사 소개'})
    assert.equal(await show.last().isChecked(),false)
    await show.last().check()
    await button('위로').last().press('Enter')
    await parent.nth(3).selectOption({label:'공지사항'})
    await parent.first().selectOption({label:'소개'})
    const attempted=page.waitForRequest(r=>r.url().endsWith('/navigation/preview'))
    await button('메뉴 미리보기').click()
    await page.getByText(/상위 메뉴가 순환/).waitFor()
    const req=await attempted
    for(const target of ['board:other','page:foreign','/adm/cms-route']){
      const response=await page.request.post(req.url(),{headers:req.headers(),data:{revision:0,items:[{id:'x',target,parent:'',label:'금지',visible:true}]}})
      assert.equal(response.status(),400)
    }
    await parent.first().selectOption('')
    await button('메뉴 미리보기').click()
    await page.getByRole('dialog').getByRole('link',{name:'↳ 소개'}).waitFor()
    await parent.nth(3).selectOption('')
    await page.getByLabel('연결 대상').first().selectOption('board:news')
    await names.first().fill('소식')
    await button('메뉴 미리보기').click()
    await page.getByRole('dialog').getByRole('link',{name:'소개'}).waitFor()
    await menu(original)
    await button('메뉴 적용').click()
    await page.getByText('메뉴를 적용했습니다.').waitFor()
    const shown=['홈','소식','뉴스','자주 묻는 질문','소개','일반 페이지']
    await menu(shown)
    assert.equal(await visitor.getByRole('link',{name:'소식',exact:true}).getAttribute('href'),'/site/news')
    await button('사이트 메뉴').click()
    await show.nth(3).uncheck()
    await apply()
    await menu(shown.filter(label=>label!=='소개'))
    assert.equal((await visitor.goto(intro)).status(),200)
    await button('사이트 메뉴').click()
    await show.nth(3).check()
    await apply()
    await menu(shown)
    await admin.query(operations.stopPublicationCmsContent,{oid:'e2eReview',liveRevOid:'e2ePending'})
    await menu(shown.filter(label=>label!=='소개'))
    assert.equal((await visitor.goto(intro)).status(),404)
  } finally {await browser.close()}
}
run().catch(error=>{console.error(error);process.exitCode=1})
