import { expect, test } from 'vitest'
import { WidgetCatalog, widgetKey, type WidgetTemplate } from '../src/domain/widgetCatalog'

const scope={user:'a',company:'one',client:'pc'}
const counter:WidgetTemplate={id:'counter',title:'직원 수',component:'A2ViewUI',dataSource:'users',action:'open',formatter:'number'}
const grants=new Set(['users'])
test('Studio는 네 참조가 등록된 템플릿만 조립하고 회사·사용자·Client별로 분리한다',()=>{
  const catalog=new WidgetCatalog([counter])
  expect(catalog.resolve(['counter'],grants)).toEqual([counter])
  for(const key of ['component','dataSource','action','formatter'])
    expect(()=>new WidgetCatalog([{...counter,[key]:'unknown'}])).toThrow()
  expect(()=>new WidgetCatalog([counter,counter])).toThrow()
  expect(()=>new WidgetCatalog([{...counter,url:'/external'}])).toThrow()
  for(const key of ['company','user','client'])
    expect(widgetKey(scope)).not.toBe(widgetKey({...scope,[key]:'other'}))
})
test('권한 회수, 회사 변경, 위조한 참조와 중복은 기존 설정을 보존한다',()=>{
  const catalog=new WidgetCatalog([counter])
  const store=new Map<string,string>()
  const save=(ids:unknown,allowed=grants,current=scope)=>{
    const rows=catalog.resolve(ids,allowed)
    saveLayout(catalog,rows.map(({id})=>({id,mode:'DEFAULT',position:0,width:1})),scope,current,{},allowed,store)
  }
  save(['counter'])
  expect(()=>save(['counter'],new Set())).toThrow()
  expect(()=>save([],grants,{...scope,company:'two'})).toThrow()
  expect(()=>save(['counter','counter'])).toThrow()
  expect(()=>save(['forged'])).toThrow()
  expect(store.get(widgetKey(scope))).toBe('{}')
})

import {refreshPlan,RefreshClock} from '../src/domain/widgetRefresh'
test('최소 간격과 중복 제한, 비활성·가시성 복귀 및 실시간 신호',()=>{
  const clock=new RefreshClock(refreshPlan.parse({minimum:2000,interval:1000,event:'people'}))
  expect(clock.request('visible',0)).toBe(false)
  clock.active=true
  expect(clock.request('visible',0)).toBe(true)
  expect(clock.request('manual',500)).toBe(false)
  clock.finish(600)
  expect(clock.lastSuccess).toBe(600)
  expect(clock.request('manual',1000)).toBe(false)
  expect(clock.due(1000)).toBe(1600)
  clock.active=false
  expect(clock.request('period',3000)).toBe(false)
  clock.active=true
  expect(clock.request('visible',3000)).toBe(true)
  clock.finish(3100)
  expect(clock.request('event',3200)).toBe(false)
  expect(clock.due(3200)).toBe(1900)
  expect(refreshPlan.safeParse({minimum:0}).success).toBe(false)
})

import {retention,keepUntil,RetryState} from '../src/domain/widgetFailure'
test('취소·권한 오류는 유지 정책보다 우선하고 만료 기준은 마지막 성공 시각이다',()=>{
  const now=5000
  const end=(mode:string,denied=false)=>keepUntil(retention.parse({mode,ttl:3000}),now,denied,()=>1200)
  expect(end('CLEAR')).toBe(0)
  expect(end('KEEP_LAST')).toBe(Infinity)
  expect(end('KEEP_UNTIL_EXPIRED')).toBe(8000)
  expect(end('CUSTOM')).toBe(6200)
  expect(end('KEEP_LAST',true)).toBe(0)
  expect(end('CUSTOM',true)).toBe(0)
})
test('점진적 재시도 한도와 수동 복구는 개별 위젯에만 적용한다',()=>{
  const failed=new RetryState(),other=new RetryState()
  expect([failed.fail(),failed.fail(),failed.fail()]).toEqual([2000,4000,8000])
  expect(failed.fail()).toBeUndefined()
  expect(failed.paused).toBe(true)
  expect(other.paused).toBe(false)
  failed.recover()
  expect(failed.paused).toBe(false)
  expect(failed.fail()).toBe(2000)
})

import {createWidgets} from '../src/domain/widgetCatalog'
import {conditions,changeSelection,changeCommon} from '../src/domain/widgetFilters'
test('공통 매핑과 연쇄 선택은 영향받은 하위 위젯만 초기화한다',()=>{
  const items=createWidgets().available(new Set(['departments','members','codes','users']))
  const state={common:{},selected:{codes:{oid:'x'},departments:{oid:'a'},members:{oid:'m'}}}
  const next=changeSelection(items,state,'departments',{oid:'b'})
  expect(next.selected).toEqual({codes:{oid:'x'},departments:{oid:'b'}})
  expect(conditions(items.find(w=>w.id==='members')!,next)).toEqual({groupOid:'b'})
  const filtered=changeCommon(items,state,{name:'Kim'})
  expect(filtered.selected).toEqual({codes:{oid:'x'},departments:{oid:'a'}})
  expect(conditions(items.find(w=>w.id==='members')!,filtered)).toEqual({groupOid:'a',userName:'Kim'})
  expect(changeCommon(items,filtered,{name:'Kim'})).toBe(filtered)
  expect(conditions(items.find(w=>w.id==='codes')!,filtered)).toEqual({})
})
test('순환과 중복 매핑, 고정 조건 우회와 미등록 필드를 막는다',()=>{
  const linked={...counter,component:'A2GridUI',binding:{source:'second',filter:{oid:'oid'}}}
  expect(()=>new WidgetCatalog([linked,{...linked,id:'second',binding:{source:'counter',filter:{oid:'oid'}}}])).toThrow()
  expect(()=>new WidgetCatalog([{...counter,common:{name:'userName',title:'userName'}}])).toThrow()
  expect(()=>new WidgetCatalog([{...counter,common:{name:'password'}}])).toThrow()
  expect(()=>new WidgetCatalog([{...counter,dataSource:'departments',common:{name:'groupType'}}])).toThrow()
})

import {mergeLayout,restoreLayout,saveLayout,type DefaultSlot} from '../src/domain/widgetLayout'
const base:DefaultSlot[]=[
  {id:'head',mode:'FIXED',position:0,width:2},
  {id:'people',mode:'REQUIRED',position:2,width:1},
  {id:'codes',mode:'DEFAULT',position:3,width:1},
  {id:'posts',mode:'OPTIONAL',position:4,width:1},
]
test('고정과 필수는 유지하고 겹친 위젯을 빈 칸으로 이동하며 삭제·회수된 위젯을 제거한다',()=>{
  const delta={head:{position:3},people:{position:0,hidden:true},codes:{hidden:true},posts:{hidden:false,position:0},gone:{position:1}}
  const slots=mergeLayout(base,delta)
  expect(slots.map(x=>[x.id,x.position])).toEqual([['head',0],['people',2],['posts',3]])
  expect(mergeLayout(base.slice(0,2),delta).map(x=>x.id)).toEqual(['head','people'])
  expect(mergeLayout(base,restoreLayout(delta,'posts')).map(x=>x.id)).toEqual(['head','people'])
  expect(mergeLayout(base,restoreLayout(delta)).map(x=>x.id)).toEqual(['head','people','codes'])
})
test('거절된 개인 배치는 앞서 저장한 설정을 덮어쓰지 않는다',()=>{
  const catalog=createWidgets(),stored=new Map<string,string>()
  const allowed=new Set(['users','codes'])
  const save=(delta:unknown,permissions=allowed)=>saveLayout(catalog,base,scope,scope,delta,permissions,stored)
  save({codes:{hidden:true}})
  const snapshot=[...stored]
  for(const delta of [{people:{hidden:true}},{head:{width:1}},{codes:{width:4}},{other:{hidden:true}}])
    expect(()=>save(delta)).toThrow()
  expect(()=>save({codes:{position:5}},grants)).toThrow()
  expect([...stored]).toEqual(snapshot)
})

import {dashboards} from '../src/domain/dashboards'
test('솔루션·회사·Client·역할 순서로 적용하고 승인·알림이 없어도 기본 대시보드가 남는다',()=>{
  const catalog=createWidgets()
  const plain=catalog.available(new Set(['users','codes','home']))
  const layer=(title:string)=>JSON.stringify({dashboards:[{id:'main',title}]})
  const list=dashboards(plain,[layer('솔루션'),layer('회사'),layer('클라이언트'),layer('내 역할')])
  expect(list[0].title).toBe('내 역할')
  expect(list[0].slots.map(w=>w.id)).toContain('people')
  expect(list.flatMap(d=>d.slots).some(w=>['approval','notices'].includes(w.id))).toBe(false)
  expect(dashboards(plain,[layer('회사'),layer('Client')])[0].title).toBe('Client')
  const selected=dashboards(plain,[JSON.stringify({dashboards:[{id:'custom',title:'영업',slots:[base[1]]}]})])
  expect(selected.find(d=>d.id==='custom')?.slots).toEqual([base[1]])
  expect(widgetKey(scope,'custom')).not.toBe(widgetKey(scope,'main'))
  expect(()=>dashboards(plain,['{"dashboards":[{"id":"main","url":"bad"}]}'])).toThrow()
})

test('마지막 칸의 충돌은 범위 안에서 순환하고 고정 위치는 유지한다',()=>{
  const last:DefaultSlot[]=[{...base[0],position:71,width:1},{...base[1],position:71}]
  expect(mergeLayout(last,{}).map(s=>s.position)).toEqual([0,71])
  expect(mergeLayout([base[1]],{people:{position:71,width:3}})[0].position).toBe(0)
})
