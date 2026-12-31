'use strict'
const {chromium}=require('playwright-core')
const assert=require('node:assert/strict')
const fs=require('node:fs/promises')
const path=require('node:path')
const origin=process.env.A2UI_ORIGIN
const root=origin+'/staff/boards'
const boardUrl=board=>root+'?board='+board
const change=async state=>{
  const name=path.join(process.env.FIXTURE_DIR,'change')
  await fs.writeFile(name+'.tmp',state)
  await fs.rename(name+'.tmp',name)
  for(let i=0;i<100;i++){
    try{await fs.access(name)}catch{return}
    await new Promise(resolve=>setTimeout(resolve,100))
  }
  throw Error('시험 데이터 전환 시간 초과')
}
const api=async (page,name,data,post=false)=>{
  const url=root+'/'+name
  if(!post)return page.request.get(url,{params:data})
  const token=await (await page.request.get(root+'/csrf')).json()
  return page.request.post(url,{data,headers:{[token.headerName]:token.token}})
}
const deny=async response=>assert.ok([401,403,404].includes((await response).status()),'차단 기대 '+(await response).status())
const login=async (browser,account,mobile=false)=>{
  const page=await (await browser.newContext({locale:'ko-KR',viewport:mobile?{width:360,height:780}:{width:1366,height:850}})).newPage()
  page.setDefaultTimeout(6500)
  page.on('response',res=>{if(res.status()>=400)console.error(new URL(res.url()).pathname,res.status())})
  await page.goto(root)
  const form=page.locator('#signin-form')
  await form.waitFor()
  assert.equal(await form.locator('[name=isa_dm]').inputValue(),'N')
  await form.locator('[type=text]').fill(process.env[account])
  await form.locator('[type=password]').fill(process.env[account+'_PASSWORD'])
  await form.locator('[type=password]').press('Enter')
  await page.locator('nav a').first().waitFor().catch(async e=>{throw Error('직원 로그인 '+new URL(page.url()).pathname+' '+await page.locator('body').innerText().then(s=>s.slice(0,180))+' '+e.message)})
  assert.equal(new URL(page.url()).pathname,'/staff/boards')
  return page
}
const run=async task=>{
  const browser=await chromium.launch({executablePath:process.env.CHROME_PATH})
  try{await task(browser)}catch(error){
    for(const context of browser.contexts())for(const page of context.pages())
      console.error(new URL(page.url()).pathname,new URL(page.url()).search,await page.locator('#error,[role=alert]').allTextContents().catch(()=>[]))
    console.error(error.message.slice(0,500),error.stack.split('\n').filter(l=>l.includes('staff-')).slice(0,4))
    process.exitCode=1
  }finally{await browser.close()}
}
module.exports={root,boardUrl,change,api,deny,login,run,assert}
