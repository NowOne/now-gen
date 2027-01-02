import {z} from 'zod'
import {widgetId,widgetKey,type WidgetCatalog,type WidgetTemplate} from './widgetCatalog'
import {sameScope,type RecoveryScope} from './recovery'

const position=z.number().int().min(0).max(71)
const width=z.number().int().min(1).max(3)
export const slot=z.strictObject({id:widgetId,position,width,mode:z.enum(['FIXED','REQUIRED','DEFAULT','OPTIONAL'])})
export type DefaultSlot=z.infer<typeof slot>
export const changes=z.record(widgetId,z.strictObject({position:position.optional(),width:width.optional(),hidden:z.boolean().optional()}))
export type Changes=z.infer<typeof changes>
export function standardSlots(choices:WidgetTemplate[]):DefaultSlot[]{
  return choices.map(({id},index)=>({id,position:index,width:1,
    mode:id==='departments'?'FIXED':id==='people'?'REQUIRED':id==='posts'?'OPTIONAL':'DEFAULT'}))
}

export function restoreLayout(delta:Changes,id?:string):Changes{
  if(!id)return {}
  const next={...delta}
  delete next[id]
  return next
}

export function normalize(base:DefaultSlot[],raw:unknown):Changes{
  const input=changes.parse(raw)
  const result:Changes={}
  for(const item of base){
    if(item.mode==='FIXED'||!Object.hasOwn(input,item.id))continue
    const patch={...input[item.id]}
    if(item.mode==='REQUIRED'||patch.hidden===(item.mode==='OPTIONAL'))delete patch.hidden
    if(patch.position===item.position)delete patch.position
    if(patch.width===item.width)delete patch.width
    if(Object.keys(patch).length)result[item.id]=patch
  }
  return result
}

export function mergeLayout(base:DefaultSlot[],input:Changes){
  const defaults=z.array(slot).max(24).parse(base)
  if(new Set(defaults.map(s=>s.id)).size!==defaults.length)throw Error('중복 배치')
  const delta=normalize(defaults,input)
  const occupied=new Set<number>()
  const result:DefaultSlot[]=[]
  const fixed=(item:DefaultSlot)=>Number(item.mode==='FIXED')
  for(const item of defaults.sort((a,b)=>fixed(b)-fixed(a))){
    const patch=Object.hasOwn(delta,item.id)?delta[item.id]:{}
    if(patch.hidden??(item.mode==='OPTIONAL'))continue
    const span=patch.width??item.width
    let start=patch.position??item.position
    const cells=Array.from({length:span},(_,i)=>i)
    while(start%3+span>3||cells.some(i=>occupied.has(start+i))){
      if(item.mode==='FIXED')throw Error('고정 위치 충돌')
      start=(start+1)%72
      if(start===(patch.position??item.position))throw Error('배치 공간 부족')
    }
    cells.forEach(i=>occupied.add(start+i))
    result.push({...item,width:span,position:start})
  }
  return result.sort((a,b)=>a.position-b.position)
}

export function saveLayout(catalog:WidgetCatalog,base:DefaultSlot[],scope:RecoveryScope,current:RecoveryScope,
  input:unknown,grants:ReadonlySet<string>,store:{set:(key:string,value:string)=>void},board='main'){
  if(!sameScope(scope,current))throw Error('소유자 변경')
  const delta=changes.parse(input)
  const available=catalog.available(grants)
  for(const [id,patch] of Object.entries(delta)){
    const item=base.find(d=>d.id===id)
    if(!item||!available.some(w=>w.id===id)||item.mode==='FIXED'||(item.mode==='REQUIRED'&&patch.hidden))
      throw Error('변경할 수 없는 위젯')
  }
  const allowed=base.filter(d=>available.some(w=>w.id===d.id))
  const next=normalize(allowed,delta)
  const slots=mergeLayout(allowed,next)
  catalog.resolve(slots.map(s=>s.id),grants)
  store.set(widgetKey(scope,board),JSON.stringify(next))
  return next
}
