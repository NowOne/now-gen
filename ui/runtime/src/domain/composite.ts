import type { Row } from '../contracts'

type Execute = (name:string,vars:Row)=>Promise<Row>
type Action = {name:string;vars:Row}

export function savePlan(route:string,name:string|undefined,views?:string) {
  if (name==='createPostCmsContentBoard' || name==='updatePostCmsContentBoard') return 'custom'
  if (name!=='addCmsContentTaxon') return 'independent'
  // 서버 단일 트랜잭션이 기본이다. 분리 저장은 명시한 분류 등록 화면에만 허용한다.
  try {
    if (JSON.parse(views||'{}')?.[route]?.saveMode==='staged') return 'staged'
  } catch { /* 잘못된 보기 설정은 저장 경계를 바꾸지 않는다. */ }
  return 'atomic'
}

export async function saveOperation(
  action:Action, mode:string, execute:Execute, committed:(binding:Row)=>void, prior?:Row,
) {
  if(mode!=='staged') return execute(action.name,action.vars)
  if(action.name!=='addCmsContentTaxon') throw Error('단계별 저장을 지원하지 않는 작업입니다.')
  if(prior) return execute('connectCmsContentTaxon',prior)
  const {cmsContent,taxonOid,sortOrder}=action.vars.input as Row
  if(!taxonOid || !cmsContent) throw Error('콘텐츠와 분류를 함께 선택하세요.')
  const result=await execute('addCmsContent',{input:cmsContent})
  const item=result.item as Row
  if(!item?.oid || !item.draftRevOid) throw Error('저장한 콘텐츠와 리비전을 확인할 수 없습니다.')
  const binding={cntOid:item.oid,revOid:item.draftRevOid,taxonOid,sortOrder}
  committed(binding)
  return execute('connectCmsContentTaxon',binding)
}
