import {admin,load,request} from '../network/api'
import {currentScope,sameScope,type RecoveryScope} from './recovery'
import sources from '../data/sources.json'
import type {WidgetTemplate} from './widgetCatalog'

export class WidgetDenied extends Error {}
export async function verifyOwner(scope:RecoveryScope,signal:AbortSignal){
  const proof=await request(admin+'/api/session',{cache:'no-store',signal})
  const prefix=scope.user+':'+scope.company+':'
  signal.throwIfAborted()
  if(!sameScope(scope,currentScope(document))||!proof?.generation||proof.clientOid!==scope.client||
    typeof proof.owner!=='string'||!proof.owner.startsWith(prefix)||!/^\d+$/.test(proof.owner.slice(prefix.length)))
    throw new WidgetDenied()
  return proof.generation as string
}

export async function widgetGrants(scope:RecoveryScope,signal:AbortSignal){
  const generation=await verifyOwner(scope,signal)
  const catalog=await request(admin+'/api/a2ui/catalog',{cache:'no-store',signal})
  if(generation!==await verifyOwner(scope,signal))throw new WidgetDenied()
  return new Set(Object.entries(sources).filter(([key,s])=>{
    const allowed=catalog?.dataSources?.[key]
    return allowed?.operation===s.operation&&allowed.access===s.access&&allowed.source===s.source
  }).map(([key])=>key))
}

export async function readWidget(scope:RecoveryScope,item:WidgetTemplate,signal:AbortSignal,filters:Record<string,string>){
  const source=sources[item.dataSource]
  const generation=await verifyOwner(scope,signal)
  const body=new URLSearchParams({path:'/adm/'+source.source,access:source.access})
  const grants=await request(admin+'/api/a2ui/commands',{method:'POST',body,signal,cache:'no-store'})
  if(!Array.isArray(grants)||!grants.includes(source.access))throw new WidgetDenied()
  const columnList=Object.entries({...filters,...source.fixedFilters}).map(([column,keyword])=>({column,keyword,opType:'EQUAL'}))
  const result=await load(source.operation,{searchParam:{size:5,page:0,needPage:true,columnList}},signal)
  if(generation!==await verifyOwner(scope,signal))throw new WidgetDenied()
  return result
}
