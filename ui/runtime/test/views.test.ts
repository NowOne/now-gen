import {expect, test} from 'vitest'
import {screens} from '../src/contracts'
import {composeView,displayLayer,personalViewKey} from '../src/domain/views'

const screen=screens.find(s=>s.route==='share-code')!
test('REQ-045 플랫폼, 솔루션, 회사, 역할, 개인 표시값을 순차 적용하고 업무 연결과 숨은 필드는 바꿀 수 없다',()=>{
  const layers = [{title:'솔루션', pageSize:12},{title:'회사',pageSize:15},{title:'역할',pageSize:20},{title:'개인',pageSize:25}]
  expect(composeView(screen,[])).toEqual(screen)
  for(let count=1;count<=4;count++)
    expect(composeView(screen,layers.slice(0,count))).toMatchObject(layers[count-1])
  expect(()=>composeView(screen,[{columns:['oid','secret']}])).toThrow()
  expect(()=>composeView(screen,[{operation:'removeShareCode'}])).toThrow()
  expect(()=>composeView(screen,[{pageSize:9999}])).toThrow()
  expect(screen.title).toBe('공통 코드')
})
test('REQ-046 개인 보기는 사용자, 앱, 회사와 화면별로 다르며 다른 기본값을 변경하지 않는다',()=>{
  const original=JSON.stringify({'share-code':{pageSize:20}})
  const shared=displayLayer(original,screen.route)
  expect(composeView(screen,[shared,{pageSize:45}]).pageSize).toBe(45)
  expect(composeView(screen,[shared]).pageSize).toBe(20)
  expect(composeView(screen,[]).pageSize).toBe(screen.pageSize)
  expect(personalViewKey('a',screen.route)).not.toBe(personalViewKey('b',screen.route))
})
