import { useEffect, useState } from 'react'
import { currentScope, sameScope, secretName, type RecoveryScope } from './recovery'
import type { Row, Field } from '../contracts'
import type { Changes } from './input'
import type { UseFormSetValue } from 'react-hook-form'

export type HistoryPolicy={limit:number;fields:string[]}
export function resumable(field:Field) {
  return !field.readonly && field.type!=='Hidden' && !secretName.test(field.name)
    && !/pwd|passphrase|configValue|configInfo|enc$|^pin$|^otp$|signature/i.test(field.name)
    && /^[A-Za-z][A-Za-z0-9_]*$/.test(field.name)
}

export function capture(fields:Field[],values:Row,changes:Changes) {
  const entries=fields.filter(resumable).map(({name})=>[name,values[name]??'',changes[name]??null])
  if(entries.some(([,value])=>!['string','boolean','number'].includes(typeof value)))return ''
  const frame=JSON.stringify(entries)
  return new TextEncoder().encode(frame).length<=65536?frame:''
}

type Stack={items:string[];index:number}
const empty:Stack={items:[],index:-1}
export function record(stack:Stack,frame:string,limit:number):Stack {
  if(!frame)return empty
  if(stack.items[stack.index]===frame)return stack
  const items=[...stack.items.slice(0,stack.index+1),frame].slice(-limit-1)
  return {items,index:items.length-1}
}

/** 한 번 렌더링된 변경 묶음만 보관한다. 원래대로와 저장은 별도의 경계다. */
export function useEditHistory(policy:HistoryPolicy|undefined,owner:RecoveryScope,fields:Field[],values:Row,
    changes:Changes,setValue:UseFormSetValue<Row>,change:(next:Changes)=>void) {
  const [generation,reset]=useState(0)
  const [stack,set]=useState(empty)
  const enabled=policy && sameScope(owner,currentScope(document))
  const frame=enabled?capture(fields.filter(f=>policy.fields.includes(f.name)),values,changes):''
  const limit=policy?.limit??0
  useEffect(()=>{set(previous=>record(previous,frame,limit))},[frame,limit,generation])
  function move(delta:number) {
    if(!sameScope(owner,currentScope(document))) {set(empty);return}
    const index=stack.index+delta
    const target=stack.items[index]
    if(!target||frame!==stack.items[stack.index])return
    const next={...changes}
    for(const [name,value,flag] of JSON.parse(target)) {
      if(flag)next[name]=flag
      else delete next[name]
      setValue(name,value,{shouldDirty:true,shouldValidate:true})
    }
    change(next)
    set({...stack,index})
  }
  return {enabled,back:stack.index>0,forward:stack.index+1<stack.items.length,move,clear:()=>{set(empty);reset(value=>value+1)}}
}
