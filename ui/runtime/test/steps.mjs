import assert from 'node:assert/strict'
import {editPage} from './formEditing.mjs'

export async function steps(server,chrome){
  const {page,button,edit,writes,deny}=await editPage(server,chrome,{steps:[
    {title:'기본',fields:['codeType','code']},
    {title:'설명',fields:['codeNote'],when:{field:'code',equals:'A'}},
    {title:'확인',fields:['codeName','sortOrder','itemStatus']}
  ]})
  try {
    const code=page.locator('#edit-code')
    const note=page.locator('#edit-codeNote')
    const name=page.locator('#edit-codeName')
    await button('다음 단계').click()
    await note.fill('이전 분기의 입력')
    assert.ok(await code.isHidden())
    await button('이전 단계').click()
    await code.fill('B')
    await button('다음 단계').click()
    await name.fill('재개할 이름')
    assert.ok(await note.isHidden())
    await button('중단').click()
    await edit.click()
    await button('이어서 입력').click()
    await name.waitFor()
    assert.equal(await name.inputValue(),'재개할 이름')
    await button('이전 단계').click()
    assert.equal(await code.inputValue(),'B')
    await code.fill('')
    await button('다음 단계').click()
    await page.locator('#edit-error-code').waitFor()
    assert.equal(await page.evaluate(()=>document.activeElement.id),'edit-code')
    assert.equal(writes.length,0)
    await code.fill('B')
    await button('다음 단계').click()
    assert.equal(await name.inputValue(),'재개할 이름')
    await button('저장').click()
    await name.waitFor({state:'hidden'})
    assert.equal(writes.at(-1).codeNote,'보존')
    assert.equal(writes.at(-1).code,'B')
    await edit.click()
    await code.fill('C')
    await button('중단').click()
    await page.evaluate(()=>{document.getElementById('server-val-id').dataset.company='B'})
    await edit.click()
    await code.waitFor()
    assert.equal(await button('이어서 입력').count(),0)
    await button('취소').click()
    deny()
    await edit.click()
    await page.getByRole('dialog').getByRole('alert').waitFor()
    assert.equal(await button('이어서 입력').count(),0)
  }finally{await page.close()}
}
