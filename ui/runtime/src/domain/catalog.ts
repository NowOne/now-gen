import { z } from 'zod'
import { type Widget, operations } from '../contracts'

const args = z.record(z.string(), z.unknown()).optional()
const format = z.union([
  z.strictObject({event:z.strictObject({name:z.string(),context:args})}),
  z.strictObject({functionCall:z.strictObject({
    '@call':z.string().optional(),call:z.string().optional(),args,returnType:z.literal('void').optional(),
  })}),
])
type Command = {name:string; operation:string; args:Record<string,string>}

// 화면 정의에서 선택한 동작에는 행 키만 전달한다. 실제 저장 내용은 해당 폼이 따로 만든다.
export function actionFor(widget: Widget, input: unknown): Command {
  const action = format.parse(input)
  const fn = 'functionCall' in action ? action.functionCall : undefined
  if (fn && fn.call && fn['@call']) throw Error('중복 동작')
  const name = 'event' in action ? action.event.name : fn?.['@call'] ?? fn?.call
  const params = 'event' in action ? action.event.context : fn?.args
  if (!name || !Object.hasOwn(widget.operations,name)) throw Error('등록되지 않은 동작')
  const operation = widget.operations[name]
  if (!Object.hasOwn(operations,operation)) throw Error('등록되지 않은 작업')
  const oid = params?.oid
  const values: Record<string,string> = {}
  if (typeof oid === 'string' && oid) values.oid = oid
  return {name,operation,args:values}
}

export function runAction<T>(widget: Widget, input: unknown, readOnly: boolean, perform: (action:Command)=>T) {
  const action = actionFor(widget,input)
  if (readOnly && operations[action.operation].startsWith('mutation')) throw Error('읽기 전용')
  return perform(action)
}

type Destination = {
  kind:'menu'|'page'|'modal'|'tab'|'panel'|'inline'|'step'|'custom'
  accept:readonly string[]
  run:(values:Record<string,string>)=>void|Promise<void>
  refresh?:()=>void|Promise<void>
}
// 이동 완료 시점을 아는 소유자가 Promise를 완료한다. 화면 정의는 실행 함수나 URL을 보낼 수 없다.
export class NavigationCatalog {
  private entries = new Map<string,Destination>()
  register(name:string, destination:Destination) {
    if (!name || this.entries.has(name) || destination.accept.some(key=>
      !/^[a-zA-Z][a-zA-Z0-9_]*$/.test(key) || /password|passwd|secret|token|credential|apikey|constructor|prototype/i.test(key)))
      throw Error('허용되지 않은 이동 설정입니다.')
    this.entries.set(name,{...destination,accept:[...new Set(destination.accept)]})
    return ()=>{this.entries.delete(name)}
  }
  async open(name:string, params:Record<string,unknown>) {
    const target=this.entries.get(name)
    if(!target) throw Error('등록되지 않은 이동입니다.')
    const values:Record<string,string>={}
    for (const key of target.accept) {
      const value=params[key]
      if (Object.hasOwn(params,key) && typeof value==='string' && value.length<=512) values[key]=value
    }
    await target.run(values)
    await target.refresh?.()
  }
}
