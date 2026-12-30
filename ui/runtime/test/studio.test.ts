import { expect, test } from 'vitest'
import { screens, buildMessages } from '../src/contracts'
import { compileStudio, studioInput } from '../src/domain/studio'
import { actionFor, runAction } from '../src/domain/catalog'
import { ProviderRegistry, validateResult } from '../src/network/providers'

const screen = screens.find(s => s.route === 'share-code')!
const widget = screen.widgets[0]
const expr = `root = Column(children=[title,body])
title = Text(text=$/title)
body = Column(children=[Grid_ShareCode])
Grid_ShareCode = A2GridUI(kind="Grid", entity="ShareCode")`
test('REQ-042-1 공식 Express와 표준 JSON이 같은 배치·이벤트 계약을 저장한다', async () => {
  const expected = buildMessages(screen)[0]
  const compiled = await compileStudio(expr, screen)
  expect(compiled).toEqual(expected)
  const spec = studioInput(JSON.parse(JSON.stringify(compiled)), screen)
  expect(spec.surface).toEqual(expected)
  expect(studioInput(JSON.parse(JSON.stringify(spec)), screen)).toEqual(spec)
  for (const mutate of [(s:any)=>s.version='0.9',(s:any)=>s.createSurface.components[3].entity='HrUser',
      (s:any)=>s.createSurface.components[1].text={'@path':'/password'},(s:any)=>s.createSurface.components[0].children.push('bad')]) {
    const bad = structuredClone(expected)
    mutate(bad)
    expect(()=>studioInput(bad,screen)).toThrow()
  }
  await expect(compileStudio(expr.replace('A2GridUI','Script'),screen)).rejects.toThrow()
  expect(buildMessages(screen)[0]).toEqual(expected)
})

test('REQ-043 등록 동작만 event와 functionCall에서 실행되고 불필요한 인수는 제거한다', async () => {
  const event = {event:{name:'get',context:{oid:'42',compOid:'other'}}}
  const fn = {functionCall:{'@call':'get',args:{oid:'42',admin:true},returnType:'void'}}
  const action = {name:'get',operation:'getShareCode',args:{oid:'42'}}
  expect(actionFor(widget,event)).toEqual(action)
  expect(actionFor(widget,fn)).toEqual(action)
  const calls:string[] = []
  await runAction(widget,fn,false,a=>calls.push(a.operation))
  expect(()=>runAction(widget,{event:{name:'unknown'}},false,a=>calls.push(a.operation))).toThrow()
  expect(()=>runAction(widget,{event:{name:'delete'}},true,a=>calls.push(a.operation))).toThrow()
  expect(calls).toEqual(['getShareCode'])
})

test('REQ-044 GraphQL·REST·맞춤 공급자가 같은 목록·건수 계약을 따른다',async()=>{
  const result = {list:[{oid:'1',codeName:'코드'}],totalCount:1}
  const registry = new ProviderRegistry(async()=>result)
  const rest = async()=>result
  const unregister=registry.register('listWithPageShareCode',rest)
  expect(await registry.read('listWithPageShareCode',{})).toEqual(result)
  unregister()
  expect(await registry.read('listWithPageShareCode',{})).toEqual(result)
  registry.register('listWithPageShareCode',async()=>({list:'bad'}))
  await expect(registry.read('listWithPageShareCode',{})).rejects.toThrow()
  expect(()=>validateResult({list:[1]})).toThrow()
  expect(()=>registry.register('editShareCode',rest)).toThrow()
})
test('REQ-161 메뉴·페이지·모달·새 탭·패널·인라인·단계·확장 동작은 등록한 인수만 전달하고 복귀 후 갱신한다',async()=>{
  const {NavigationCatalog}=await import('../src/domain/catalog')
  const actions=new NavigationCatalog()
  const events:string[]=[]
  for(const kind of ['menu','page','modal','tab','panel','inline','step','custom'] as const) {
    const unregister=actions.register(kind,{kind,accept:['oid'],run:async(values:Record<string,string>)=>{
      expect(values).toEqual({oid:'abc'})
      events.push(kind)
    },refresh:()=>{events.push('refresh')}})
    await actions.open(kind,{oid:'abc',password:'x',other:'x'})
    expect(events.slice(-2)).toEqual([kind,'refresh'])
    unregister()
    await expect(actions.open(kind,{})).rejects.toThrow()
  }
  expect(()=>actions.register('test',{kind:'tab',accept:['password'],run:()=>{}})).toThrow()
})
