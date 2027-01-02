import { useState } from 'react'
import { request,type Home } from './api'

type Result = {
  version:string; days:number; files:boolean; cutoff:number
  messages:number; filesDue:number; revisions:number; processed:number
  log:{actor:string;at:number;company:string;action:string;scope:string;total:number}[]
}
export function Retention({home}:{home:Home}) {
  const [data,set]=useState<Result>()
  const [days,period]=useState(0)
  const [files,include]=useState(false)
  const [busy,lock]=useState(false)
  const [status,notify]=useState('')
  const [saved,mark]=useState(false)
  async function run(action:string) {
    if (action==='APPLY' && !confirm(home.actor.company+'의 만료 대상 중 최대 100건을 영구 삭제할까요?')) return
    lock(true)
    try {
      const result=await request<Result>(home,'retention',{action,company:home.actor.company,days,files,
        version:data?.version,cutoff:action==='APPLY'?data?.cutoff:0,limit:100})
      period(result.days)
      include(result.files)
      set(result)
      mark(action!=='PREVIEW')
      notify(action==='APPLY'?result.processed+'건 처리 완료':action==='SAVE'?'저장 완료':'')
    } catch {
      set(undefined)
      notify('정책과 권한을 다시 조회하세요.')
    } finally { lock(false) }
  }
  return <details id="retention" onToggle={e=>{if(e.currentTarget.open) void run('VIEW')}}>
    <summary>보존 정책 · 감사 기록</summary>
    <fieldset disabled={busy}>
      <legend>{home.actor.company} · 메시지와 이력</legend>
      <label>보존 일수 (0은 중지)<input type="number" min="0" max="36500" value={days}
        onChange={e=>{period(e.target.valueAsNumber);set(undefined)}} /></label>
      <label><input type="checkbox" checked={files} onChange={e=>{include(e.target.checked);set(undefined)}} />첨부 포함</label>
      <div className="filters">
        <button onClick={()=>run('VIEW')}>다시 조회</button>
        <button disabled={!Number.isInteger(days)} onClick={()=>run('PREVIEW')}>미리보기</button>
        <button disabled={!data||saved} onClick={()=>run('SAVE')}>정책 저장</button>
      </div>
      {data && <>
        <p>{data.days?new Date(data.cutoff).toLocaleString()+' 이전':'처리 안 함'} · 메시지 {data.messages} · 이력 {data.revisions} · 첨부 {data.filesDue}</p>
        <small>결재·업무 카드 제외 · 수동 실행</small>
        <button disabled={!saved||!data.days||!(data.messages+data.filesDue)} onClick={()=>run('APPLY')}>최대 100건 처리</button>
        {data.log.map((item,i)=><p key={i}>{new Date(item.at).toLocaleString()} · {item.company} · {item.actor} · {item.action} · {item.scope} · {item.total}건</p>)}
      </>}
      <output>{status}</output>
    </fieldset>
  </details>
}
