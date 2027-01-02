import { Forward, Reply, ThumbsUp } from 'lucide-react'
import { useEffect, useRef, useState } from 'react'
import { HttpError, request, type Home, type Message } from './api'
import type { ChatSession } from './session'
import { syncInterval } from './stream'

type Quote = Pick<Message,'messageId'|'messageSeq'|'sender'> & { summary:string }
type Interaction = { messageId:string; count:number; mine:boolean; forwarded:boolean; quote?:Quote }

// 현재 보이는 구간만 한 번에 조회한다. 방 전환이나 스크롤 뒤 늦게 온 응답은 버린다.
export function useInteractions(home: Home, roomId: string | undefined, ids: string[]) {
  const [items, setItems] = useState<Map<string,Interaction>>(new Map())
  const stamp = useRef(0)
  const keys = JSON.stringify(ids)
  useEffect(() => {
    if (!roomId || keys === '[]') return
    let disposed = false
    let timer: number
    async function refresh() {
      const version = ++stamp.current
      try {
        const result = await request<Interaction[]>(home, 'interactions', {roomId, messageIds: JSON.parse(keys)})
        if (!disposed && version === stamp.current) setItems(new Map(result.map(i=>[i.messageId,i])))
      } catch {
        if (!disposed && version === stamp.current) setItems(new Map())
      } finally {
        if (!disposed) timer = window.setTimeout(refresh, syncInterval)
      }
    }
    timer = window.setTimeout(refresh, 100)
    return () => { disposed = true; clearTimeout(timer) }
  }, [keys, roomId, home.csrf, home.actor.company])

  async function react(messageId:string, active:boolean) {
    const result = await request<Interaction>(home,'reaction',{roomId,messageId,active})
    stamp.current++
    setItems(previous=>new Map(previous).set(messageId,result))
  }
  return {items, react}
}

export type Actions = {
  info?: Interaction
  react: (id:string, active:boolean)=>Promise<void>
}

export function Reference({info, message, session}: {info?:Interaction; message:Message; session:ChatSession}) {
  const q = info?.quote
  if (q && !session.snapshot().entries.some(e=>e.message.messageId===q.messageId && e.message.content.type==='DELETED')) return <button className="quote" data-quote onClick={() =>
    session.jump({...q,roomId:message.roomId},session.snapshot().title)}>
    <strong>{q.sender}</strong> · {q.summary}
  </button>
  return info?.forwarded ? <small> · 전달됨</small> : null
}

export function MessageActions({message, session, info, react}: Actions & {message:Message;session:ChatSession}) {
  const {home, pending, target, sending} = session.snapshot()
  const dialog = useRef<HTMLDialogElement>(null)
  const [open, setOpen] = useState(false)
  useEffect(()=>{ if (open) dialog.current?.showModal() },[open])
  const [destination, setDestination] = useState('')
  const [busy, setBusy] = useState(false)
  const [retry, setRetry] = useState('')
  const [error, setError] = useState('')
  if (!home) return null
  const {messageId, roomId, content} = message
  const rooms = home.rooms.filter(r=>r.roomId !== roomId)
  const eligible = content.type === 'TEXT' || (content.type === 'FILE' && message.sender === home.actor.user)
  async function forward() {
    const requestId = retry || crypto.randomUUID()
    setBusy(true)
    try {
      await request(home,'forward',{roomId,messageId,target:destination,requestId})
      setRetry('')
      setError('')
      dialog.current?.close()
      session.forwarded(roomId)
    } catch (e) {
      const denied = e instanceof HttpError && [400,403,409].includes(e.status)
      setRetry(denied ? '' : requestId)
      setError(denied ? '전달 권한과 대화방을 확인하세요.' : '전달 결과를 확인하지 못했습니다.')
    } finally { setBusy(false) }
  }
  return <div className="actions">
    <button data-react aria-label="좋아요" aria-pressed={!!info?.mine} disabled={!info || busy} onClick={async () => {
      setBusy(true)
      try { await react(messageId,!info?.mine); setError('') }
      catch { setError('반응을 저장하지 못했습니다.') }
      finally { setBusy(false) }
    }}><ThumbsUp size={14} />{info?.count || ''}</button>
    {!target && <button data-reply aria-label="답장" disabled={!!pending || sending} onClick={()=>session.reply(message)}>
      <Reply size={15} />
    </button>}
    {eligible && <button data-forward aria-label="전달" onClick={()=>{
      if (!retry) {setDestination(''); setError('')}
      setOpen(true)
    }}><Forward size={15} /></button>}
    {!target && content.type==='TEXT' && home.actor.user===message.sender && <>
      <button data-edit onClick={()=>{
        const body=window.prompt('메시지 수정',content.body)
        if(body?.trim() && body!==content.body) void session.revise(message,body)
      }}>수정</button>
      <button data-delete onClick={()=>{
        if(window.confirm('메시지를 삭제할까요? 이미 전달된 사본은 유지됩니다.')) void session.revise(message)
      }}>삭제</button>
      {content.version>1 && <button onClick={async()=>{
        try {
          const rows=await request<{version:number;body:string;at:number}[]>(home,'revisions?'+new URLSearchParams({roomId,messageId}))
          if(session.snapshot().entries.some(e=>e.message===message))
            window.alert(rows.map(r=>new Date(r.at).toLocaleString()+' · 변경 전 '+r.body).join('\n'))
        } catch { setError('이력을 열 수 없습니다.') }
      }}>이력</button>}
    </>}
    {error && !open && <small role="alert">{error}</small>}
    {open && <dialog onClose={()=>setOpen(false)} className="forward" ref={dialog} aria-label="메시지 전달" onCancel={e=>{if (busy) e.preventDefault()}}>
      <strong>메시지 전달</strong>
      <div>{content.body}</div>
      <select id="destination" aria-label="전달할 방" value={destination} disabled={busy || !!retry}
        onChange={e=>setDestination(e.target.value)}>
        <option value="">{rooms.length ? '대화방 선택' : '전달할 다른 대화방이 없습니다'}</option>
        {rooms.map(r=><option key={r.roomId} value={r.roomId}>{r.members.join(', ')}</option>)}
      </select>
      {error && <small role="alert">{error}</small>}
      <button id="cancel-forward" disabled={busy} onClick={()=>{setError(''); dialog.current?.close()}}>취소</button>
      <button id="confirm-forward" disabled={busy || !destination} onClick={forward}>{retry ? '다시 전달' : '전달하기'}</button>
    </dialog>}
  </div>
}
