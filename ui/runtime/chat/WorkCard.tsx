import { useEffect, useState, useRef } from 'react'
import { request, type CardView, type Message, type WorkInput } from './api'
import type { ChatSession } from './session'
import { syncInterval } from './stream'

type Detail={ original:WorkInput & {title:string}; done:boolean; canFinish:boolean }
export function WorkCard({message,view,session}:{message:Message;view:CardView;session:ChatSession}){
  const [data,show]=useState<Detail>()
  const [busy,lock]=useState(false)
  const stamp=useRef(0)
  const {roomId,messageId}=message
  async function refresh(finish=false){
    const seq=++stamp.current
    try {
      const next=await request<Detail>(session.snapshot().home,finish?'work/finish':'work?'+new URLSearchParams({roomId,messageId}),
        finish?{roomId,messageId}:undefined)
      if(seq===stamp.current) show(next)
    } catch { if(seq===stamp.current) show(undefined) }
  }
  useEffect(()=>{
    void refresh()
    const timer=setInterval(()=>{if(!document.hidden)void refresh()},syncInterval)
    return ()=>{clearInterval(timer);stamp.current++}
  },[messageId])
  if(!data)return <div>업무 원본을 확인할 수 없습니다.</div>
  const item=data.original
  const surface=view.surface.createSurface
  return <div data-surface={surface.surfaceId}>
    <strong data-work-state={data.done?'DONE':'OPEN'}>{view.label} · {data.done?'완료':'진행 중'}</strong>
    {surface.components.map(node=>{
      if(node.component==='Text')return <p key={node.id}>{item.title}<br/>
        {view.type==='MEETING'?'참여자':'담당자'} {item.people.join(', ')} · {new Date(item.due).toLocaleString()}</p>
      if(node.component!=='Button'||node.action.value!=='DONE'||!data.canFinish||session.snapshot().target)return null
      return <button key={node.id} disabled={busy} onClick={async()=>{
        if (!confirm(item.title+' · 완료할까요?')) return
        lock(true)
        await refresh(true)
        lock(false)
      }}>{node.label}</button>
    })}
  </div>
}
