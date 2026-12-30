import { type Row, operations } from '../contracts'
type Read = (name: string, variables: Row, signal?: AbortSignal) => Promise<unknown>

export function validateResult(data:unknown) {
  const result = data as Row
  if (!result || typeof result !== 'object' || (!Object.hasOwn(result,'list') && !Object.hasOwn(result,'item')))
    throw Error('조회 결과 형식 오류')
  const rows = Object.hasOwn(result,'list') ? result.list : result.item == null ? [] : [result.item]
  if (!Array.isArray(rows) || rows.some(r => !r || typeof r !== 'object' || Array.isArray(r)))
    throw Error('목록 형식 오류')
  const total = Number(result.totalCount ?? rows.length)
  if (!Number.isSafeInteger(total) || total < 0) throw Error('건수 형식 오류')
  return {list:rows as Row[],totalCount:total}
}

// 공급자는 솔루션 조립 시 등록한다. 모델과 저장 화면은 URL이나 공급자를 직접 지정할 수 없다.
export class ProviderRegistry {
  private readonly custom = new Map<string,Read>()
  private readonly defaultRead: Read
  constructor(read: Read) { this.defaultRead = read }
  register(name: string, read: Read) {
    if (!Object.hasOwn(operations,name) || !operations[name].startsWith('query ') || this.custom.has(name))
      throw Error('등록할 수 없는 조회 작업')
    this.custom.set(name,read)
    return () => { if(this.custom.get(name) === read) this.custom.delete(name) }
  }
  async read(name:string, variables:Row, signal?:AbortSignal) {
    const response = await (this.custom.get(name) ?? this.defaultRead)(name,variables,signal)
    signal?.throwIfAborted()
    return validateResult(response)
  }
}
