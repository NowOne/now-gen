import {admin,load,request,AccessError} from '../network/api'
import {currentScope,sameScope,type RecoveryScope} from './recovery'
import sources from '../data/sources.json'
import type {WidgetTemplate} from './widgetCatalog'
import type {Row} from '../contracts'
import {displayLayers,messages} from './dashboards'

// 솔루션이 명시적으로 연결한 공급자만 호출한다. 설정에는 코드·주소·업무 데이터를 받지 않는다.
type Assistant=(signal:AbortSignal)=>Promise<string>
let assistant:Assistant|undefined
export function registerDashboardAssistant(provider:Assistant){
  if(assistant)throw Error('이미 등록한 공급자')
  assistant=provider
  return ()=>{if(assistant===provider)assistant=undefined}
}
function approvalMenu(){
  return [...document.querySelectorAll<HTMLAnchorElement>('#allowed a[href]')].some(a=>
    a.origin===location.origin&&(a.pathname===admin+'/approval-inbox'||a.pathname==='/adm/approval-inbox'))
}
function optional(){
  const data=document.documentElement.dataset
  return ['home',...(data.notices==='true'?['alerts']:[]),...(approvalMenu()?['inbox']:[]),
    ...(assistant&&data.studioAi==='true'?['assistant']:[])]
}

export class WidgetDenied extends Error {}
export class ScopeChanged extends WidgetDenied {}
const generations=new WeakMap<RecoveryScope,string>()
export type BoardAccess={
  expire:()=>void
  ancestors:(item:WidgetTemplate)=>WidgetTemplate[]
  revoke:(id:string)=>void
}
export async function verifyOwner(scope:RecoveryScope,signal:AbortSignal){
  const proof=await request(admin+'/api/session',{cache:'no-store',signal}).catch(error=>{
    if(error instanceof AccessError)throw new ScopeChanged()
    throw error
  })
  const prefix=scope.user+':'+scope.company+':'
  signal.throwIfAborted()
  if(!sameScope(scope,currentScope(document))||!proof?.generation||proof.clientOid!==scope.client||
    typeof proof.owner!=='string'||!proof.owner.startsWith(prefix)||!/^\d+$/.test(proof.owner.slice(prefix.length)))
    throw new ScopeChanged()
  const previous=generations.get(scope)
  if(previous!==undefined&&previous!==proof.generation)throw new ScopeChanged()
  generations.set(scope,proof.generation)
  return proof.generation as string
}

export async function widgetGrants(scope:RecoveryScope,signal:AbortSignal){
  const generation=await verifyOwner(scope,signal)
  const catalog=await request(admin+'/api/a2ui/catalog',{cache:'no-store',signal})
  if(generation!==await verifyOwner(scope,signal))throw new ScopeChanged()
  return new Set([...optional(),...Object.entries(sources).filter(([key,s])=>{
    const allowed=catalog?.dataSources?.[key]
    return allowed?.operation===s.operation&&allowed.access===s.access&&allowed.source===s.source
  }).map(([key])=>key)])
}

async function authorize(source:typeof sources[keyof typeof sources],signal:AbortSignal){
  const body=new URLSearchParams({path:'/adm/'+source.source,access:source.access})
  const grants=await request(admin+'/api/a2ui/commands',{method:'POST',body,signal,cache:'no-store'})
  if(!Array.isArray(grants)||!grants.includes(source.access))throw new WidgetDenied()
}

export async function readWidget(scope:RecoveryScope,item:WidgetTemplate,signal:AbortSignal,filters:Record<string,string>,access?:BoardAccess){
  const generation=await verifyOwner(scope,signal)
  // 한 번 선택한 상위 행도 조회 시점에 원본 접근 권한이 있어야 한다.
  for(const parent of access?.ancestors(item)??[]){
    const key=parent.dataSource
    if(key==='home'||key==='assistant'||key==='alerts'||key==='inbox')throw new WidgetDenied()
    try{await authorize(sources[key],signal)}
    catch(error){
      if(!signal.aborted&&(error instanceof AccessError||error instanceof WidgetDenied))access?.revoke(parent.id)
      throw error
    }
  }
  const dataSource=item.dataSource
  if(dataSource==='inbox'||dataSource==='alerts'||dataSource==='home'||dataSource==='assistant'){
    if(!optional().includes(dataSource))throw new WidgetDenied()
    let list:Row[]=[]
    if(dataSource==='inbox'){
      const page=await request(admin+'/api/approval/list',{method:'POST',body:JSON.stringify({box:'WAITING',offset:0,size:5}),signal,cache:'no-store'})
      if(page?.enabled!==true||!Array.isArray(page.items))throw new WidgetDenied()
      list=page.items.slice(0,5).map((row:Row)=>({title:String(row.action),date:row.requestedAt}))
    }else if(dataSource==='alerts'){
      const notices=await request(admin+'/api/notices',{signal,cache:'no-store'})
      if(!Array.isArray(notices))throw new WidgetDenied()
      list=notices.slice(0,5).map(row=>({title:String(row.title)}))
    }else if(dataSource==='assistant'){
      const provider=assistant
      if(!provider)throw new WidgetDenied()
      const title=await provider(signal)
      if(typeof title!=='string'||assistant!==provider)throw new WidgetDenied()
      list=[{title:title.slice(0,600)}]
    }else if(item.id==='links'){
      const grants=await widgetGrants(scope,signal)
      const pages=new Map(Object.entries(sources).filter(([key])=>grants.has(key))
        .map(([,source])=>[source.source,source.label]))
      list=[...pages].map(([route,title])=>({route,title}))
    }else{
      const {announcements,agenda}=messages(displayLayers())
      list=item.id==='agenda'?agenda.map(row=>({title:row.date+' · '+row.title})):announcements.map(title=>({title}))
    }
    if(generation!==await verifyOwner(scope,signal))throw new ScopeChanged()
    return {list,total:list.length}
  }
  const source=sources[dataSource]
  await authorize(source,signal)
  const columnList=Object.entries({...filters,...source.fixedFilters}).map(([column,keyword])=>({column,keyword,opType:'EQUAL'}))
  const result=await load(source.operation,{searchParam:{size:5,page:0,needPage:true,columnList}},signal)
  if(generation!==await verifyOwner(scope,signal))throw new ScopeChanged()
  return result
}
