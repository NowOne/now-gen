export type Policy = 'all' | 'valid' | 'confirm' | ((id:string) => string | undefined)

// 사용자 정의 판정도 권한과 명시적 제외를 되돌릴 수 없다. 저장 단위는 호출자가 선택한다.
export function eligibility(
  ids: readonly string[], skip: ReadonlySet<string>, denied: (id:string)=>string|undefined,
  policy: Policy='confirm', confirmed?: readonly string[],
) {
  const valid:string[]=[], excluded:string[]=[], rejected:{id:string;reason:string}[]=[]
  for (const id of new Set(ids)) {
    if (skip.has(id)) { excluded.push(id); continue }
    const reason=denied(id) ?? (typeof policy==='function' ? policy(id) : undefined)
    if (reason !== undefined) rejected.push({id,reason})
    else valid.push(id)
  }
  const blocked=policy==='all' && rejected.length>0
  const needsConfirmation=policy==='confirm' &&
    (!confirmed || confirmed.length!==valid.length || valid.some((id,i)=>confirmed[i]!==id))
  return {valid,excluded,rejected,ready:blocked||needsConfirmation?[]:valid}
}
