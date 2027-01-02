import {expect,test} from 'vitest'
import {fields} from '../src/contracts'
import {compileRules} from '../src/domain/conditions'

const visible = {field:'codeType',equals:'JOB'}
const rules = {
  codeNote:{visible,enabled:{field:'code',equals:'yes'},required:visible},
  codeName:{calculate:{op:'concat',from:['codeType','code'],separator:' / '}},
}
test('REQ-134 숨김과 비활성은 수정 전 값을 보존하며 활성일 때만 필수 조건을 적용한다',()=>{
  const evaluate=compileRules('ShareCode',fields.ShareCode,rules)
  const original={codeNote:'원본'}
  const form={codeType:'JOB',code:'yes',codeNote:'입력'}
  expect(evaluate(form,original).states.codeNote).toMatchObject({visible:true,enabled:true,required:true})
  const disabled=evaluate({...form,code:'no'},original)
  expect(disabled.states.codeNote).toMatchObject({visible:true,enabled:false,required:false})
  expect(disabled.values.codeNote).toBe('원본')
  const hidden=evaluate({...form,codeType:'ROLE'},original)
  expect(hidden.states.codeNote.visible).toBe(false)
  expect(hidden.values.codeNote).toBe('원본')
  expect(hidden.values.codeName).toBe('ROLE / yes')
  expect(form.codeNote).toBe('입력')
})

test('REQ-134 역순 선언도 의존 순서로 계산하고 간접 순환과 숨김·비밀·미등록 참조를 거절한다',()=>{
  const copy=(name:string)=>({calculate:{op:'concat',from:[name]}})
  const calc=compileRules('ShareCode',fields.ShareCode,{codeNote:copy('codeName'),codeName:copy('code')})
  expect(calc({code:'A'},{}).values.codeNote).toBe('A')
  expect(()=>compileRules('ShareCode',fields.ShareCode,{codeName:copy('codeNote'),codeNote:copy('codeName')})).toThrow(/순환/)
  for(const ref of ['oid','compOid','password','missing','codeName'])
    expect(()=>compileRules('ShareCode',fields.ShareCode,{codeName:copy(ref)})).toThrow()
  expect(()=>compileRules('ShareCode',fields.ShareCode,{compOid:{visible}})).toThrow()
  expect(()=>compileRules('ShareCode',fields.ShareCode,{codeName:{script:'run'}})).toThrow()
})
test('REQ-134 속성 주체는 명시한 고정값을 저장하고 다른 유형은 선택한 값을 사용한다',()=>{
  const evaluate=compileRules('AmPermSubject',fields.AmPermSubject)
  const attr=evaluate({subjectType:'ATTR',subjectOid:'old'}, {})
  expect(attr.states.subjectOid.visible).toBe(false)
  expect(attr.values).toMatchObject({subjectOid:'ATTR',subjectName:'ATTR'})
  expect(evaluate({subjectType:'GROUP',subjectOid:'G'},{}).values.subjectOid).toBe('G')
})

test('REQ-134 정수 합계는 안전 범위를 넘거나 정수가 아니면 저장 후보를 만들지 않는다',()=>{
  const evaluate=compileRules('ShareCode',fields.ShareCode,{sortOrder:{calculate:{op:'sum',from:['code','codeName']}}})
  expect(evaluate({code:'4',codeName:'6'},{}).values.sortOrder).toBe('10')
  expect(evaluate({code:'9007199254740991',codeName:'1'},{}).values.sortOrder).toBe('')
  expect(evaluate({code:'1.3',codeName:'4'},{}).values.sortOrder).toBe('')
})
