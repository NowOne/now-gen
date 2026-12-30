'use strict'
const assert = require('node:assert/strict')
const { chromium } = require('playwright-core')
const { AdminPage } = require('./support.cjs')

async function run() {
  const browser = await chromium.launch({ headless: true, executablePath: process.env.CHROME_PATH })
  try {
    const page = await browser.newPage({ locale: 'ko-KR' })
    page.setDefaultTimeout(7000)
    const admin = new AdminPage(page, process.env.A2UI_ORIGIN)
    page.on('response', response => {
      if(response.url().endsWith('/graphql')) console.log('GraphQL',response.status())
    })
    await admin.loginAs(process.env.A2UI_TEST_LOGIN, process.env.A2UI_TEST_PASSWORD)
    const read = async () => (await admin.query('query { shareCode { get(oid:"e2eCode") { codeName codeNote sortOrder updateTime } } }')).shareCode.get
    const edit = async input => (await admin.query('mutation($input: ShareCodeInput) { shareCode { edit(input:$input) { codeName codeNote sortOrder updateTime } } }', {
      input: {oid:'e2eCode',updateTime:(await read()).updateTime,...input}
    })).shareCode.edit
    const check = async rows => (await admin.query('mutation($rows:[ShareCodeInput!]!){ shareCode { validateRows(rows:$rows){ row column field reason } } }',{rows})).shareCode.validateRows
    const original = await read()
    const valid = {code:'OK', codeType:'ORG', codeName:'표시명'}
    assert.deepEqual(await check([valid,{...valid,codeName:'',code:'X'.repeat(201)},{...valid,codeNote:'X'.repeat(2001)}]),[
      {row:2,column:2,field:'code',reason:'maxLength'},
      {row:2,column:3,field:'codeName',reason:'required'},
      {row:3,column:4,field:'codeNote',reason:'maxLength'}
    ])
    await assert.rejects(check(Array(101).fill(valid)), /GRAPHQL/)
    await assert.rejects(edit({codeName:'버전 누락',updateTime:undefined}), /GRAPHQL/)
    await assert.rejects(edit({codeName:'Z'.repeat(201)}), /GRAPHQL/)
    assert.deepEqual(await read(),original)
    console.log('SET')
    await edit({codeNote:'설명 원본',sortOrder:15})
    await edit({codeNote:''})
    assert.equal((await read()).codeNote,'설명 원본')
    await assert.rejects(edit({clearCodeName:true}), /GRAPHQL/)
    await edit({clearCodeNote:true,defaultSortOrder:true})
    const cleared=await read()
    assert.equal(cleared.codeNote,null)
    assert.equal(cleared.sortOrder,0)
    console.log('SET')
    await edit({codeNote:'설명 원본',sortOrder:15})
    console.log('GRID')
    await admin.openMenu('share-code')
    const filter = page.locator('.filters [name=code]')
    await filter.fill('E2E_ONLY')
    await filter.press('Enter')
    const row=page.locator('.records tbody tr').filter({hasText:'테스트 전용 직무'}).first()
    const dialog=page.getByRole('dialog')
    const open=async()=> {
      await row.getByRole('button',{name:'수정'}).click()
      await dialog.locator('#edit-codeName').waitFor()
    }
    await open()
    await dialog.getByRole('button',{name:'설명 지우기'}).click()
    await dialog.getByRole('button',{name:'기본 순서로'}).click()
    await dialog.locator('button[type=submit]').click()
    await dialog.waitFor({state:'hidden'})
    const changed=await read()
    assert.equal(changed.codeNote,null)
    assert.equal(changed.sortOrder,0)
    await open()
    await dialog.locator('#edit-codeName').fill('늦은 저장')
    await edit({codeName:'먼저 저장',updateTime:changed.updateTime})
    await dialog.locator('button[type=submit]').click()
    await dialog.getByRole('alert').filter({hasText:'원본이 변경'}).waitFor()
    assert.equal(await dialog.locator('#edit-codeName').inputValue(),'늦은 저장')
    await assert.rejects(edit({codeName:'늦은 저장',updateTime:changed.updateTime}), /GRAPHQL/)
    assert.equal((await read()).codeName,'먼저 저장')
  } finally { await browser.close() }
}
run().catch(error=>{console.error(error.stack);process.exitCode=1})
