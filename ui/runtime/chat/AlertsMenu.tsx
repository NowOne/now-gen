import { useState } from 'react'
import { request, type Message } from './api'
import type { Props } from './props'

type Mention = Pick<Message,'messageId'|'roomId'|'messageSeq'|'sender'>

export function AlertsMenu({home,session,state}:Props) {
  const [room,select]=useState('')
  const [mentions,show]=useState<Mention[]>([])
  const [error,warn]=useState('')
  const [busy,lock]=useState(false)
  const {modes,incoming}=home.alerts
  const rooms=home.rooms
  const id=rooms.some(r=>r.roomId===room)?room:''
  const name=(key:string)=>rooms.find(r=>r.roomId===key)?.members.filter(u=>u!==home.actor.user).join(', ')
  async function change(mode:string,key?:string) {
    lock(true)
    warn('')
    try { await session.configure(mode,key) }
    catch { warn('알림 설정을 저장하지 못했습니다.') }
    finally { lock(false) }
  }
  function policy(key?:string) {
    return <select disabled={busy} aria-label={key?'방 알림':'개인 알림'}
      value={modes[key??'*']??(key?'DEFAULT':'ALL')} onChange={e=>change(e.target.value,key)}>
      {key && <option value="DEFAULT">개인 설정 따름</option>}
      <option value="ALL">전체 알림</option><option value="MENTIONS">멘션만</option><option value="OFF">끄기</option>
    </select>
  }
  return <details id="alert-menu" onToggle={async e=>{
    show([])
    if (!e.currentTarget.open) return
    select(state.roomId??rooms[0]?.roomId??'')
    try { show(await request<Mention[]>(home,'mentions')) }
    catch { warn('멘션을 불러오지 못했습니다.') }
  }}>
    <summary aria-live="polite">알림 {Object.keys(incoming).length || ''} · 내 멘션</summary>
    <div className="filters">개인 {policy()}
      {id && <><select aria-label="알림 설정할 방" value={id} onChange={e=>select(e.target.value)}>
        {rooms.map(r=><option key={r.roomId} value={r.roomId}>{name(r.roomId)}</option>)}
      </select>{policy(id)}</>}
    </div>
    {error && <small role="alert">{error}</small>}
    <nav>
      {Object.keys(incoming).filter(name).map(key=><button key={key} onClick={()=>session.enter(name(key)!,key)}>{name(key)} · 새 알림</button>)}
      {mentions.filter(m=>name(m.roomId)).map(m=><button key={m.messageId} data-mention={m.messageId}
        onClick={()=>session.jump(m,name(m.roomId)!)}>@{m.sender} · {name(m.roomId)} · {m.messageSeq}번</button>)}
    </nav>
  </details>
}
