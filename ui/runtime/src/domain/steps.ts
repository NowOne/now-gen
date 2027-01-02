import { useState } from 'react'
import { z } from 'zod'
import type { Row,Field } from '../contracts'
import { currentScope,sameScope,type RecoveryScope } from './recovery'
import { capture,resumable } from './editHistory'
import type { Changes } from './input'
import type { UseFormSetValue } from 'react-hook-form'

export const formSteps=z.array(z.strictObject({
  title:z.string().trim().min(1).max(80),fields:z.array(z.string()).min(1),
  when:z.strictObject({field:z.string(),equals:z.string(),not:z.boolean().optional()}).optional()
})).min(2).max(20)
export type Steps=z.infer<typeof formSteps>

export function checkSteps(steps:Steps,inputs:Field[]){
  if(new Set(steps.map(step=>step.title)).size!==steps.length)throw Error('단계 이름이 중복되었습니다.')
  const seen=new Set<string>()
  for(const step of steps){
    if(step.when && !seen.has(step.when.field))throw Error('앞 단계의 입력만 분기 조건으로 지정하세요.')
    for(const key of step.fields){
      const field=inputs.find(f=>f.name===key)
      if(!field||!resumable(field)||seen.has(key)||step.when&&field.required)throw Error('단계 항목을 확인하세요.')
      seen.add(key)
    }
  }
  if(inputs.some(f=>resumable(f)&&!seen.has(f.name)))throw Error('편집 항목을 단계에 배치하세요.')
  return steps
}

export function pathFor(steps:Steps,values:Row){
  const active=new Set<string>()
  return steps.filter(step=>{
    const test=step.when
    if(test&&(!active.has(test.field)||(String(values[test.field]??'')===test.equals)===Boolean(test.not)))return false
    step.fields.forEach(name=>active.add(name))
    return true
  })
}

let paused:{target:string;scope:RecoveryScope;frame:string;title:string;expires:number}|undefined

export function useSteps(steps:Steps,owner:RecoveryScope,key:unknown[],inputs:Field[],values:Row,
    changes:Changes,setValue:UseFormSetValue<Row>,change:(next:Changes)=>void) {
  const [position,go]=useState(0)
  const path=pathFor(steps,values)
  const index=Math.min(position,path.length-1)
  const current=path[index]
  const target=steps.length?JSON.stringify([key,steps]):''
  const valid=()=>sameScope(owner,currentScope(document))
  const active=new Set(path.flatMap(step=>step.fields))
  const skipped=new Set(steps.flatMap(step=>step.fields).filter(name=>!active.has(name)))
  const frame=current&&valid()?capture(inputs.filter(f=>active.has(f.name)),values,changes):''
  const ready=()=>Boolean(current&&paused&&paused.target===target&&paused.expires>Date.now()&&sameScope(owner,paused.scope)&&valid())
  function clear(){
    if(paused?.target===target&&sameScope(owner,paused.scope))paused=undefined
    go(0)
  }
  function resume(){
    if(!paused||!ready())return
    const entries=JSON.parse(paused.frame)
    const nextPath=pathFor(steps,Object.fromEntries(entries))
    const next:Changes={}
    for(const [name,value,flag] of entries){
      if(!nextPath.some(step=>step.fields.includes(name)))continue
      setValue(name,value,{shouldDirty:true})
      if(flag)next[name]=flag
    }
    change(next)
    go(Math.max(0,nextPath.findIndex(step=>step.title===paused?.title)))
    paused=undefined
  }
  function pause(close:()=>void){
    if(!current||!frame||!valid())return
    paused={target,scope:owner,frame,title:current.title,expires:Date.now()+300000}
    close()
  }
  function locate(names:string[]){
    const problem=path.findIndex(step=>step.fields.some(name=>names.includes(name)))
    if(problem<0)return
    go(problem)
    const key=path[problem].fields.find(name=>names.includes(name))
    requestAnimationFrame(()=>document.getElementById('edit-'+key)?.focus())
  }
  return {path,index,current,skipped,go,more:index+1<path.length,ready:ready(),resume,clear,pause,canPause:!!frame,locate,valid}
}
