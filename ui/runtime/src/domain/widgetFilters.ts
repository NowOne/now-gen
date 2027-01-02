import type {Row} from '../contracts'
import type {WidgetTemplate} from './widgetCatalog'
import sources from '../data/sources.json'

export type FilterState={common:Record<string,string>;selected:Record<string,Row|undefined>}
export const emptyFilters:FilterState={common:{},selected:{}}

export function checkBindings(items:Map<string,WidgetTemplate>){
  for(const item of items.values()){
    const source=sources[item.dataSource]
    const targets=[...Object.values(item.common??{}),...Object.keys(item.binding?.filter??{})]
    if(new Set(targets).size!==targets.length||targets.some(key=>
      !source.searchable.includes(key)||Object.hasOwn(source.fixedFilters,key)))throw Error('잘못된 검색 조건')
    const visited=new Set([item.id])
    let cursor=item
    while(cursor.binding){
      const parent=items.get(cursor.binding.source)
      if(!parent||parent.component!=='A2GridUI'||visited.has(parent.id))throw Error('위젯 연결 오류')
      const fields=sources[parent.dataSource].searchable
      const keys=Object.values(cursor.binding.filter)
      if(!keys.length||keys.some(key=>!fields.includes(key)))throw Error('선택 필드 오류')
      visited.add(parent.id)
      cursor=parent
    }
  }
}
export function conditions(item:WidgetTemplate,state:FilterState){
  const result:Record<string,string>={}
  if(item.binding){
    const row=state.selected[item.binding.source]
    for(const [key,field] of Object.entries(item.binding.filter)){
      const value=row?.[field]
      if(value==null||value==='')return
      result[key]=String(value)
    }
  }
  for(const [param,key] of Object.entries(item.common??{})){
    const text=state.common[param]?.trim()
    if(text)result[key]=text
  }
  return result
}

// 상위 조건이 실제로 달라진 가지에서만 선택을 해제한다. 위젯 표시 순서와 무관하다.
function propagate(items:WidgetTemplate[],before:FilterState,next:FilterState){
  const cleared=new Set<string>()
  for(let changed=true;changed;){
    changed=false
    for(const item of items){
      if(cleared.has(item.id)||!next.selected[item.id])continue
      if(JSON.stringify(conditions(item,before))===JSON.stringify(conditions(item,next)))continue
      delete next.selected[item.id]
      cleared.add(item.id)
      changed=true
    }
  }
  return next
}
export function changeSelection(items:WidgetTemplate[],state:FilterState,id:string,row?:Row){
  const selected={...state.selected}
  if(row)selected[id]=row
  else delete selected[id]
  return propagate(items,state,{common:state.common,selected})
}
export function changeCommon(items:WidgetTemplate[],state:FilterState,common:Record<string,string>){
  if(JSON.stringify(state.common)===JSON.stringify(common))return state
  return propagate(items,state,{common,selected:{...state.selected}})
}
