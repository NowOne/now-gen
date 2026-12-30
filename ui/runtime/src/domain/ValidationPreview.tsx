import { useState } from 'react'
import { useMutation } from '@tanstack/react-query'
import { fields, type Row } from '../contracts'
import { execute, t } from '../network/api'
import { Button, Modal, ErrorText } from '../ui'
import { batchValidation, readRows, validateRows } from './input'
import { label } from './policy'
import { useEditGuard, mayLeave } from './lifecycle'

/** 로컬 형식 검사와 서버 도메인 검증을 모두 통과해도 저장은 수행하지 않는다. */
export function ValidationPreview({entity,close}:{entity:string;close:()=>void}) {
  const {names,operation}=batchValidation[entity]
  const [raw,edit]=useState('')
  useEditGuard(Boolean(raw))
  const columns=names.map(name=>fields[entity].find(field=>field.name===name)!)
  const result=useMutation({
    mutationFn:async()=>{
      const rows=readRows(raw,names,entity,columns)
      const local=validateRows(entity,columns,rows)
      const {issues}=await execute(operation,{rows})
      if (!Array.isArray(issues)) throw Error(t('검증 응답 오류','Invalid validation result'))
      const values=[...local,...(issues as Row[])]
      return values.filter((item,i)=>values.findIndex(v=>v.row===item.row && v.field===item.field && v.reason===item.reason)===i)
    },
  })
  const reasons:Record<string,string>={
    required:t('필수 입력','Required'),maxLength:t('최대 길이 초과','Too long'),
    integer:t('정수 형식','Integer'),conflict:t('상충된 입력','Conflict'),
  }
  return <Modal title={t('여러 행 검증','Validate rows')} close={()=>mayLeave()&&close()}>
    <p>{columns.map(label).join(' · ')}</p>
    <label>{t('탭으로 구분한 1~100행','Paste 1–100 tab-separated rows')}
      <textarea rows={6} value={raw} disabled={result.isPending} onChange={event=>{
        edit(event.target.value)
        result.reset()
      }}/>
    </label>
    <Button disabled={!raw||result.isPending} onClick={()=>result.mutate()}>{t('검증만 실행','Validate only')}</Button>
    <ErrorText error={result.error}/>
    {result.data?.length===0 && <p role="status">{t('검증 통과 · 저장 안 함','Valid · not saved')}</p>}
    {!!result.data?.length && <ol role="alert">{result.data.map((item,index)=>{
      const field=columns.find(f=>f.name===item.field)
      return <li key={index}>{t('행','Row')} {Number(item.row)} · {t('열','Column')} {Number(item.column)}
        {' · '}{field && label(field)} · {reasons[String(item.reason)]??t('입력 오류','Invalid value')}</li>
    })}</ol>}
  </Modal>
}
