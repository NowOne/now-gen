import { captureInput, currentScope, memory, recoveryValues, secretName, type RecoveryTarget } from './recovery'
import { useEffect, useState } from 'react'
import { useMutation, useQuery } from '@tanstack/react-query'
import { useWatch, type Control, type UseFormSetValue } from 'react-hook-form'
import { z } from 'zod'
import type { Field, Row } from '../contracts'
import { admin, preferenceId, request, t, load } from '../network/api'
import { Button, ErrorText } from '../ui'
import { value } from './policy'

const schema = z.object({
  model:z.string(), schema:z.string().min(1), fields:z.array(z.string()).min(1),
  resume:z.enum(['NONE','MEMORY','DRAFT','AUTO','CUSTOM']).default('DRAFT'),
  restoreFields:z.array(z.string()).optional(),
  autoSeconds:z.number().int().nonnegative().max(86400).default(0),
})
type Policy = z.infer<typeof schema>
export function draftPolicy(page:string, model:string, fields:Field[]) {
  try {
    const configured=schema.parse(JSON.parse(document.documentElement.dataset.draftPolicy || '{}')[page])
    if(configured.model!==model || configured.fields.some(name => secretName.test(name)
      || !fields.some(f=>f.name===name && !f.readonly && f.type!=='Hidden'))) return null
    return configured
  } catch { return null }
}

type Target=RecoveryTarget
type Snapshot = {id:string;revision:number;target:Target;values:Record<string,string>}
// 목록·복원도 서버 명령의 기본형 필드를 명시해 JSON 역직렬화 규칙을 지킨다.
type DraftCommand = {target:Target; revision:number; automatic:boolean; id?:string; values?:Record<string,string>}
const post = (action:'list'|'save'|'restore', body:DraftCommand,signal?:AbortSignal) =>
  request(admin + '/api/drafts/' + action,{method:'POST',body:JSON.stringify(body),signal,cache:'no-store'})

/** 공개 리비전을 수정하지 않는다. 기존 CMS 초안 리비전과 편집 버전이 같을 때만 입력을 복원한다. */
export function DraftBar({page,policy,row,control,setValue,dirty,pending,lookup,held}:{
  held?:(values:Record<string,string>)=>void;
  page:string;policy:Policy;row:Row;control:Control<Row>;setValue:UseFormSetValue<Row>;dirty:boolean;pending:boolean;lookup?:string
}) {
  const {model,fields,schema,autoSeconds}=policy
  const target:Target={page,model,schema,oid:value(row.oid),version:value(row.draftRevOid??row.updateTime)}
  const [selected,select]=useState<Snapshot>()
  const [savedAt,time]=useState('')
  const [last,setLast]=useState('')
  const entries=useQuery<Snapshot[]>({
    queryKey:['draft',preferenceId,target],gcTime:0,
    queryFn:({signal})=>post('list',{target,revision:0,automatic:false},signal),
  })
  const watched = useWatch({control,name:fields})
  const content = JSON.stringify(Object.fromEntries(fields.map((key,index)=>[key,value(watched[index])])))
  useEffect(()=>{
    if (!dirty) return
    const capture=()=>{
      const permitted=recoveryValues(policy,JSON.parse(content),content===last)
      memory.hold(currentScope(document),target,permitted)
    }
    window.addEventListener(captureInput,capture)
    return ()=>window.removeEventListener(captureInput,capture)
  },[dirty,pending,policy,content,last,target])

  async function verifyOriginal() {
    if (!target.oid) return
    if (!lookup || !target.version) throw Error(t('원본을 확인할 수 없습니다.', 'Cannot verify source.'))
    const original=(await load(lookup,{oid:target.oid})).list[0]
    if (!original || value(original.oid)!==target.oid || value(original.draftRevOid??original.updateTime)!==target.version)
      throw Error(t('원본이 변경되어 복원을 중단했습니다.', 'Source changed. Restore cancelled.'))
  }
  function apply(values:Record<string,string>) {
    for(const name of fields) if (Object.hasOwn(values,name))
      setValue(name,values[name],{shouldDirty:true,shouldValidate:true})
  }
  const recover = useMutation({
    mutationFn:async()=>{
      await verifyOriginal()
      const values=memory.take(target)
      if (!values) throw Error(t('복원할 입력이 만료되었습니다.', 'Input has expired.'))
      return recoveryValues(policy,values,false)
    },
    onSuccess:apply,
  })
  const recovery=memory.status(target)
  const bytes = new TextEncoder().encode(content).length
  const oversized = bytes>65536
  const embedded = model==='CmsContent' && /data\s*:[^,]{0,150};\s*base64\s*,/i.test(content)
  const save = useMutation({
    mutationFn:async(automatic:boolean):Promise<Snapshot>=>post('save',{
      target, id:selected?.id, revision:selected?.revision??0,values:JSON.parse(content),automatic,
    }),
    onSuccess:saved=>{
      held?.(saved.values)
      time(new Date().toLocaleTimeString())
      select(saved)
      setLast(JSON.stringify(Object.fromEntries(fields.map(field=>[field,saved.values[field]]))))
    },
  })
  const restore = useMutation({
    mutationFn:async(snapshot:Snapshot):Promise<Snapshot>=>{
      await verifyOriginal()
      return post('restore',{target,id:snapshot.id,revision:snapshot.revision,automatic:false})
    },
    onSuccess:saved=>{
      select(saved)
      apply(saved.values)
      setLast(JSON.stringify(Object.fromEntries(fields.map(field=>[field,saved.values[field]]))))
    },
  })
  const conflict = (entry:Snapshot)=>entry.target.version!==target.version || entry.target.schema!==schema
  const waiting = Boolean(target.oid && !selected && entries.data?.some(entry=>!conflict(entry)))
  const ready = !oversized && !embedded && !recover.isPending && entries.isSuccess && !pending && dirty && !save.isPending && !restore.isPending && !waiting && content!==last
  useEffect(()=>{
    if (!ready || !autoSeconds || save.isError) return
    const timer=setTimeout(()=>save.mutate(true),autoSeconds*1000)
    return ()=>clearTimeout(timer)
  },[ready,autoSeconds,content,save.isError,selected])
  return (
    <div className="draft-bar flex flex-wrap gap-2 items-center">
      <span>{autoSeconds?t('자동 저장 간격 '+autoSeconds+'초','Autosave after '+autoSeconds+'s')
        :t('자동 저장 꺼짐 · 임시 저장을 이용하세요.','Autosave off · Save drafts manually.')}</span>
      {oversized && <p role="alert">{bytes.toLocaleString()} / 65,536 B · {t('임시 저장 한도 초과. 본문을 줄이거나 저장으로 작업본을 남기세요.','Draft too large. Shorten the body or save the working copy.')}</p>}
      {embedded && <p role="alert">{t('파일 원본은 임시 저장할 수 없습니다. 파일 참조를 사용하세요.','Use image references instead of inline data.')}</p>}
      {save.isPending ? <span role="status">{t('임시 저장 중…','Saving draft…')}</span>
        : save.isError ? <span role="alert">{t('저장 실패 · 입력을 유지했습니다.','Save failed · Input retained.')}</span>
        : dirty && content!==last && <span role="status">{t('저장되지 않음','Unsaved')}</span>}
      {savedAt && <span>{t('마지막 임시 저장 ','Last draft ')}{savedAt}</span>}
      {entries.isError && <Button onClick={()=>entries.refetch()}>{t('초안 다시 조회','Reload drafts')}</Button>}
      {recovery==='ready' && <Button disabled={pending||recover.isPending||save.isPending||restore.isPending}
        onClick={()=>{if(!dirty||confirm(t('현재 입력을 바꿀까요?','Replace current input?'))) recover.mutate()}}>
        {t('만료 전 입력 복원','Restore previous input')}</Button>}
      {recovery==='conflict' && <p role="alert">{t('원본 버전이 변경되어 이전 입력을 복원할 수 없습니다.', 'Source version changed.')}</p>}
      <ErrorText error={recover.error}/>
      <Button disabled={!ready} onClick={()=>save.mutate(false)}>{save.isError?t('임시 저장 재시도','Retry draft'):t('임시 저장','Save draft')}</Button>
      {!selected && entries.data?.map(entry=>conflict(entry)
        ? <p role="alert" key={entry.id}>{t('원본 또는 화면 버전이 변경되어 초안을 유지했습니다.','Source or form changed. Draft preserved.')}</p>
        : <Button key={entry.id} disabled={pending||save.isPending||restore.isPending||recover.isPending}
            onClick={()=>{ if(!dirty||confirm(t('입력한 내용을 초안으로 바꿀까요?','Replace changes with the draft?'))) restore.mutate(entry) }}>
            {t('초안 복원','Restore draft')} · {entry.id.slice(-8)} · v{entry.revision}
          </Button>)}
      {selected && content===last && !save.isError && <span role="status">{t('임시 저장됨','Draft saved')} · v{selected.revision}</span>}
      <ErrorText error={entries.error??save.error??restore.error}/>
    </div>
  )
}
