import { expect, test, vi } from 'vitest'
import { fields, screens } from '../src/contracts'
import { buildInput, dateInput } from '../src/domain/policy'
import { normalized, validateRows } from '../src/domain/input'
import { formatCount, formatInstant } from '../src/domain/preferences'
vi.mock('../src/network/api', () => ({ t: (s: string) => s }))
const s = screens.find(s=>s.route==='share-code')!
const w = s.widgets.find(w=>w.kind==='Grid')!

test('코드 DBML 한계와 독립된 행과 열의 오류를 모두 확인한다',()=>{
  const valid = {code:'A'.repeat(200),codeName:'코'.repeat(200),codeType:'JOB',codeNote:'x'.repeat(2000),sortOrder:'0'}
  expect(validateRows('ShareCode',fields.ShareCode,[valid])).toEqual([])
  const errors=validateRows('ShareCode',fields.ShareCode,[{...valid,codeName:'   ',code:valid.code+'B'},
    {...valid,codeNote:valid.codeNote+'x',sortOrder:'9007199254740992'}])
  expect(errors.map(e=>[e.row,e.field,e.reason])).toEqual([
    [1,'code','maxLength'],[1,'codeName','required'],[2,'codeNote','maxLength'],[2,'sortOrder','integer'],
  ])
})

test('정규화와 숨김, 빈 입력, 명시적 제거·기본값은 독립 처리한다',()=>{
  const current={oid:'id',codeName:'old',codeNote:'memo',sortOrder:8}
  const values={oid:'forged',codeName:' new  ',codeNote:'',sortOrder:''}
  expect(buildInput(s,w,values,current)).toEqual({...current,codeName:'new'})
  expect(buildInput(s,w,values,current,undefined,{codeNote:'CLEAR',sortOrder:'DEFAULT'}))
    .toEqual({oid:'id',codeName:'new',clearCodeNote:true,defaultSortOrder:true})
  expect(()=>buildInput(s,w,values,current,undefined,{codeName:'CLEAR'})).toThrow()
  for(const name of ['password','cntBody','codeNote']) expect(normalized('ShareCode',name,' a ')).toBe(' a ')
  expect(normalized('Other','code',' c ')).toBe(' c ')
})
test('자정 경계와 일광절약시간 변경 시 날짜 전용 값은 유지한다',()=>{
  for(const zone of ['Asia/Seoul','America/New_York','Pacific/Honolulu']) {
    const epoch=Date.parse('2026-11-01T00:01:00.125Z')
    expect(formatInstant(epoch,'en-US',zone)).toBeTruthy()
    expect(dateInput(epoch)).toBe('2026-11-01')
    expect(dateInput('2026-11-01')).toBe('2026-11-01')
  }
  expect(formatCount('12345678901234567890','en-US')).toBe('12,345,678,901,234,567,890')
  expect(formatCount('12345','de-DE')).toBe('12.345')
})

test('REQ-123 자동·부분·전용 폼의 순서와 노출만 바뀌며 필수값, 숨김 값과 작업은 수정할 수 없다',async()=>{
  const {formFields}=await import('../src/domain/input')
  const fieldsFor=(config:unknown)=>formFields('share-code',w.entity,fields.ShareCode,JSON.stringify({'share-code':{form:config}}))
  const partial=fieldsFor({model:'ShareCode',mode:'partial',order:['codeName']})
  expect(partial[0].name).toBe('codeName')
  expect(partial.length).toBe(fields.ShareCode.length)
  const order=['codeName','codeType','code']
  const dedicated=fieldsFor({model:'ShareCode',mode:'dedicated',order})
  expect(dedicated.map(f=>f.name)).toEqual(order)
  expect(dedicated.every(f=>f.required)).toBe(true)
  for(const wrong of [{order:['oid']},{order:['code']},{order:['code','code']},{order,operation:'delete'}]){
    expect(()=>fieldsFor({model:'ShareCode',mode:'dedicated',...wrong})).toThrow()
  }
})
test('REQ-125 선언한 열만 읽고 입력 한도를 넘은 묶음을 잘라 보내지 않는다',async()=>{
  const {readRows}=await import('../src/domain/input')
  const names=['codeType','code','codeName','codeNote','sortOrder']
  expect(readRows('JOB\t A \t 이름 \t memo \t0\n',names,'ShareCode',fields.ShareCode)).toEqual([
    {codeType:'JOB',code:'A',codeName:'이름',codeNote:' memo ',sortOrder:0},
  ])
  for (const invalid of ['x\tx\tx\tx\t1\tmore','x\tx\tx\tx\t9007199254740992',Array(101).fill('a').join('\n')])
    expect(()=>readRows(invalid,names,'ShareCode',fields.ShareCode)).toThrow()
})

test('REQ-133 게시물 신규 기본값과 사용자가 지정한 요약을 분리하고 서버 고정 항목은 보내지 않는다',async()=>{
  const {mutation}=await import('../src/domain/policy')
  const board=screens.find(s=>s.route==='cms-content-board')!.widgets.find(w=>w.entity==='CmsContentBoard')!
  const fields={boardOid:'board',cntTitle:'제목',cntBody:'본문',cntType:'PAGE',bodyFormat:'TEXT',ownerUserOid:'other'}
  expect(mutation(board,'create',fields)).toEqual({
    name:'createPostCmsContentBoard',
    vars:{input:{boardOid:'board',cntTitle:'제목',cntBody:'본문',primaryYn:'N'}},
  })
  expect(mutation(board,'create',{...fields,cntSummary:'직접 쓴 요약',primaryYn:'Y'}).vars)
    .toEqual({input:{boardOid:'board',cntTitle:'제목',cntBody:'본문',cntSummary:'직접 쓴 요약',primaryYn:'Y'}})
})
