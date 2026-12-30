import { expect, test } from 'vitest'
import { publicError } from '../src/network/publicError'

test('REQ-126 등록된 오류 문구만 교체하고 서버의 오류 코드·추적 ID를 함께 보여 준다',()=>{
  const response={message:'저장 거부',extensions:{errorId:'invalid',correlationId:'9f4b',dataMap:{password:'secret'},exception:'java.lang.IllegalArgumentException'}}
  expect(publicError(response,()=>undefined)).toBe('저장 거부 [invalid · 9f4b]')
  expect(publicError(response,key=>key==='error.invalid'?'입력 확인':undefined)).toBe('입력 확인 [invalid · 9f4b]')
  expect(publicError({message:'java.lang.RuntimeException: secret',extensions:{exception:'secret'}},()=>undefined)).not.toContain('secret')
})
