import { expect, test, vi } from 'vitest'
import { savePlan, saveOperation } from '../src/domain/composite'
import type { Row } from '../src/contracts'

const create={name:'addCmsContentTaxon',vars:{input:{taxonOid:'t1',sortOrder:0,cmsContent:{cntTitle:'제목'}}}}
const plan=(mode='atomic')=>JSON.stringify({'cms-content-taxon':{saveMode:mode}})
test('REQ-136 서버 일괄 저장과 독립 및 전용 저장은 원래 업무별 명령 하나만 호출한다',async()=>{
  const send=vi.fn(async()=>({item:{oid:'1'}}))
  for(const [name,mode] of [['addCmsContentTaxon','atomic'],['addCmsContent','independent'],['createPostCmsContentBoard','custom']]) {
    const act={...create,name}
    expect(savePlan('cms-content-taxon',name,plan())).toBe(mode)
    await saveOperation(act,mode,send,()=>{throw Error('부분 결과')})
    expect(send).toHaveBeenLastCalledWith(name,act.vars)
  }
  expect(send).toHaveBeenCalledTimes(3)
  const failed=vi.fn().mockRejectedValue(new Error('rollback'))
  await expect(saveOperation(create,'atomic',failed,vi.fn())).rejects.toThrow('rollback')
  expect(failed).toHaveBeenCalledTimes(1)
})
test('REQ-136 단계 저장에서 상세 실패 시 최초 원본을 보존하고 상세만 다시 시도한다',async()=>{
  const send=vi.fn().mockResolvedValueOnce({item:{oid:'c',draftRevOid:'r'}})
    .mockRejectedValueOnce(new Error('분류 연결 실패')).mockResolvedValueOnce({item:{oid:'1'}})
  let pending: Row|undefined
  const mode=savePlan('cms-content-taxon',create.name,plan('staged'))
  expect(mode).toBe('staged')
  await expect(saveOperation(create,mode,send,value=>pending=value)).rejects.toThrow('분류 연결 실패')
  expect(pending).toEqual({cntOid:'c',revOid:'r',taxonOid:'t1',sortOrder:0})
  await saveOperation(create,mode,send,vi.fn(),pending)
  expect(send.mock.calls).toEqual([
    ['addCmsContent',{input:{cntTitle:'제목'}}],
    ['connectCmsContentTaxon',pending],['connectCmsContentTaxon',pending],
  ])
})
