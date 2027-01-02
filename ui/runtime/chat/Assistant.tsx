import { useState } from 'react'
import { request,type Entry,type Home } from './api'

export type Range={first:number;last:number;versions:number[]}
type Result=Range & {model:string;highlights:number[];actions:number[];reply:string}
type Props={entries:Entry[];home:Home;roomId:string;apply:(text:string,type:string,range:Range)=>void}

export function current(entries:Entry[],r:Range) {
  const versions=entries.map(e=>e.message).filter(m=>m.messageSeq>=r.first && m.messageSeq<=r.last && m.content.type==='TEXT').map(m=>m.changeSeq)
  return versions.length===r.versions.length && versions.every((v,i)=>r.versions[i]===v)
}

export function Assistant({entries,home,roomId,apply}:Props) {
  const end=entries.at(-1)?.message.messageSeq??1
  const [first,from]=useState(Math.max(entries[0]?.message.messageSeq??1,end-9))
  const [last,to]=useState(end)
  const [result,set]=useState<Result>()
  const [error,warn]=useState('')
  const [busy,lock]=useState(false)
  const valid=result && current(entries,result)
  function line(seq:number){return entries.find(e=>e.message.messageSeq===seq)?.message.content.body??''}
  async function summarize(){
    lock(true)
    warn('')
    set(undefined)
    try {
      const response=await request<Result>(home,'assist',{roomId,first,last})
      set({...response,first,last})
    } catch { warn('구간과 접근 권한을 확인하세요. 모델을 사용할 수 없으면 일반 대화를 계속할 수 있습니다.') }
    finally { lock(false) }
  }
  return <details id="assistant" onKeyDown={e=>{if(e.key==='Enter')e.preventDefault()}}>
    <summary>대화 요약 · 답변 제안</summary>
    <div className="filters">
      <label>시작<input id="assist-first" type="number" disabled={busy} value={first} onChange={e=>{from(+e.target.value);set(undefined)}} /></label>
      <label>끝<input id="assist-last" type="number" disabled={busy} value={last} onChange={e=>{to(+e.target.value);set(undefined)}} /></label>
      <button disabled={busy || first<1 || first>last || last-first>=30 || last>end} type="button" id="summarize" onClick={summarize}>요약</button>
    </div>
    <small>메시지 순번 기준 최대 30건 · 일반 텍스트만 사용</small>
    {error && <p role="alert">{error}</p>}
    {result && (!valid?<p>원문이 바뀌었습니다. 다시 조회하세요.</p>:<>
      <h3>핵심 문장 · {result.model}</h3>
      {result.highlights.map(seq=><details key={seq}>
        <summary>#{seq} · {line(seq).slice(0,80)}</summary><p>{line(seq)}</p>
      </details>)}
      <h3>할 일 후보</h3>
      {!result.actions.length && <p>근거가 부족합니다.</p>}
      {result.actions.map(seq=><p key={seq}>#{seq} · {line(seq)} · 담당자 미정 · 기한 미정
        {home.cards.some(c=>c.type==='TASK') && <button type="button" data-propose={seq} onClick={()=>apply(line(seq),'TASK',result)}>업무 초안</button>}
      </p>)}
      <label>답변 초안<input id="assist-reply" value={result.reply} onChange={e=>set({...result,reply:e.target.value})} /></label>
      <button id="apply-reply" type="button" onClick={()=>apply(result.reply,'TEXT',result)}>입력창에 적용</button>
      <button type="button" onClick={()=>set(undefined)}>취소</button>
    </>)}
  </details>
}
