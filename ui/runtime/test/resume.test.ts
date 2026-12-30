import { expect, test } from 'vitest'
import { recoveryValues, EditMemory } from '../src/domain/recovery'

const target={page:'share-code',model:'ShareCode',schema:'1',oid:'code1',version:'42'}
const scope={user:'user',company:'co',client:'client'}
const captured={password:'secret',code:'A',codeNote:'note',loginEncValue:'key',token:'token',unlisted:'field'}
const fields=['password','code','codeNote','loginEncValue','token']
test('REQ-164 복원 정책은 명시한 일반 필드만 메모리에 남긴다',()=>{
  const select=(resume:'NONE'|'AUTO'|'MEMORY'|'DRAFT'|'CUSTOM',saved=false)=>
    recoveryValues({fields,resume,restoreFields:['code','password','unlisted']},captured,saved)
  expect(select('NONE')).toEqual({})
  expect(select('DRAFT')).toEqual({})
  expect(select('MEMORY')).toEqual({code:'A',codeNote:'note'})
  expect(select('AUTO')).toEqual(select('MEMORY'))
  expect(select('AUTO',true)).toEqual({})
  expect(select('CUSTOM')).toEqual({code:'A'})
})
test('REQ-164 사용자·회사·앱·화면·모델·스키마·원본을 대조하고 만료되거나 사용한 입력은 재사용하지 않는다',()=>{
  const memory=new EditMemory()
  const values={codeName:'편집'}
  const keep=()=>memory.hold(scope,target,values,10)
  for (const key of Object.keys(scope)) {
    keep()
    expect(memory.authorize({...scope,[key]:'other'},11)).toBe(false)
    expect(memory.take(target,11)).toBeUndefined()
  }
  keep()
  expect(memory.take(target,11)).toBeUndefined()
  expect(memory.authorize(scope,11)).toBe(true)
  for (const key of Object.keys(target)) expect(memory.take({...target,[key]:'changed'},12)).toBeUndefined()
  expect(memory.take(target,12)).toEqual(values)
  expect(memory.take(target,12)).toBeUndefined()
  keep()
  expect(memory.authorize(scope,300010)).toBe(false)
})
