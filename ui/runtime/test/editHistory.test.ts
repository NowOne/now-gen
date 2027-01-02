import {expect,test} from 'vitest'
import {capture,record} from '../src/domain/editHistory'

test('비밀값과 큰 입력은 복구하지 않고 한 단계 복원 뒤 새 분기를 생성한다',()=>{
  const fields=['password','apiKey','secret','otp','configValue','name'].map(name=>({name,label:name,en:name}))
  const frame=capture(fields,{password:'secret1',apiKey:'secret2',name:'공개'},{})
  expect(JSON.parse(frame)).toEqual([['name','공개',null]])
  expect(capture(fields,{name:'한'.repeat(30000)},{})).toBe('')
  const saved=record({items:['1','2'],index:1},'3',1)
  expect(saved.items).toEqual(['2','3'])
  expect(record({...saved,index:0},'4',1).items).toEqual(['2','4'])
  expect(record(saved,'',1).items).toEqual([])
})
