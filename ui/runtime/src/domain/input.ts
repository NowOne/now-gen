import { formSteps } from './steps'
import { formRules } from './conditions'
import { z } from 'zod'
import type { Row, Field } from '../contracts'

export type Changes = Record<string,'CLEAR'|'DEFAULT'>
/** 식별 코드와 표시명만 정규화한다. 비밀값과 원문에는 적용하지 않는다. */
export function normalized(entity:string,key:string,raw:unknown) {
  return entity==='ShareCode' && ['code','codeName'].includes(key) && typeof raw==='string' ? raw.trim() : raw
}

export function issue(entity:string,field:Field,raw:unknown) {
  const value=normalized(entity, field.name,raw)
  if (value==null||value==='') return field.required?'required':undefined
  if (field.max && String(value).length>field.max) return 'maxLength'
  if (field.numeric && (!/^\d+$/.test(String(value)) || !Number.isSafeInteger(Number(value)))) return 'integer'
}

export function validateRows(entity:string,fields:Field[],rows:Row[]) {
  return rows.flatMap((data,index)=>fields.flatMap((field,column)=>{
    const reason=issue(entity,field,data[field.name])
    return reason ? [{row:index+1,column:column+1,field:field.name,reason}] : []
  }))
}
export function fieldValue(entity:string, field:Field, row:Row, values:Row, changes:Changes) {
  const previous = row[field.name]
  if (row.oid && (field.readonly || field.type==='Hidden')) return previous
  const change=changes[field.name]
  if(change) {
    if(entity==='ShareCode' && field.name==='codeNote' && change==='CLEAR') return ''
    if(entity==='ShareCode' && field.name==='sortOrder' && change==='DEFAULT') return field.default
    throw Error('허용하지 않은 변경입니다.')
  }
  const next=values[field.name]
  if (next==null || (next==='' && previous!=null)) return previous
  return normalized(entity,field.name,next)
}

export const formLayout = z.strictObject({
  history:z.strictObject({limit:z.number().int().min(1).max(50),fields:z.array(z.string()).min(1).max(100)}).optional(),
  steps:formSteps.optional(),
  rules:formRules.optional(),
  model:z.string(), mode:z.enum(['partial','dedicated']), order:z.array(z.string()).min(1),
})
export function formFields(route:string, entity:string, all:Field[], views?:string) {
  const raw=views && JSON.parse(views)?.[route]?.form
  if (!raw || raw.model!==entity) return all
  const {order,mode}=formLayout.parse(raw)
  if (new Set(order).size!==order.length) throw Error('중복된 입력 항목입니다.')
  const selected=order.map(name=>{
    const field=all.find(f=>f.name===name)
    if (!field?.type || field.type==='Hidden') throw Error('등록된 입력 항목이 아닙니다.')
    return field
  })
  const remaining=all.filter(f=>!order.includes(f.name))
  if (mode==='partial') return [...selected,...remaining]
  if (remaining.some(f=>f.required && f.type!=='Hidden')) throw Error('필수 입력 항목을 포함하세요.')
  return selected
}

export const batchValidation:Record<string,{operation:string;names:string[]}> = {
  ShareCode: {operation:'validateShareCodeRows',names:['codeType','code','codeName','codeNote','sortOrder']},
}
export function readRows(raw:string,names:string[],entity:string,fields:Field[]):Row[] {
  const lines=raw.replace(/\r?\n$/, '').split(/\r?\n/)
  if (!raw.trim() || lines.length>100 || raw.length>300000) throw Error('1~100행을 입력하세요.')
  return lines.map((line,index)=>{
    const cells=line.split('\t')
    if (cells.length>names.length) throw Error((index+1)+'행의 열 수를 확인하세요.')
    return Object.fromEntries(names.map((name,col)=>{
      const value=normalized(entity,name,cells[col]??'')
      if (!fields.find(f=>f.name===name)?.numeric) return [name,value]
      if (value==='') return [name,null]
      if (!/^-?\d+$/.test(String(value)) || !Number.isSafeInteger(Number(value)))
        throw Error((index+1)+'행 '+(col+1)+'열의 정수를 확인하세요.')
      return [name,Number(value)]
    }))
  })
}
