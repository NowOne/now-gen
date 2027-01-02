import { SearchIcon } from 'lucide-react'
import { useRef, useState } from 'react'
import { request, type Home, type Message } from './api'
import type { ChatSession } from './session'

export function Search({ home, session }: { home: Home; session: ChatSession }) {
  const [term, setTerm] = useState('')
  const [local, setLocal] = useState(false)
  const [hits, setHits] = useState<Message[]>([])
  const [more, setMore] = useState(false)
  const [status, setStatus] = useState('')
  const token = useRef(0)
  const roomId = session.snapshot().roomId
  function clear() {
    token.current++
    setHits([])
    setStatus('')
    setMore(false)
  }
  async function find(next = false) {
    if (!next) clear()
    const stamp = ++token.current
    if (!term.trim()) return setStatus('검색어를 입력하세요.')
    const params = new URLSearchParams({ q: term.trim() })
    if (local && roomId) params.set('roomId', roomId)
    const tail = next && hits.at(-1)
    if (tail) {
      params.set('cursorRoom', tail.roomId)
      params.set('before', String(tail.messageSeq))
    }
    setStatus('검색 중')
    try {
      const data = await request<Message[]>(home, 'search?' + params)
      if (stamp !== token.current) return
      setHits(next ? [...hits, ...data] : data)
      setMore(data.length === 20)
      setStatus(!next && !data.length ? '일치하는 대화가 없습니다.' : '')
    } catch {
      if (stamp === token.current) setStatus('대화 검색 실패')
    }
  }
  return <details id="message-search">
    <summary><SearchIcon size={16} aria-hidden />대화 검색</summary>
    <div className="filters">
      <input id="query" placeholder="메시지 검색" aria-label="메시지 검색" maxLength={200} value={term}
        onChange={e => { clear(); setTerm(e.target.value) }} onKeyDown={e => { if (e.key === 'Enter') void find() }} />
      <button id="find-message" onClick={() => find()}>찾기</button>
      {roomId && <label><input type="checkbox" checked={local}
        onChange={e => { clear(); setLocal(e.target.checked) }} />현재 방만</label>}
      <small role="status">{status}</small>
    </div>
    <nav>
      {hits.map(m => {
        if (!home.rooms.some(r=>r.roomId===m.roomId)) return null
        const latest=session.snapshot().entries.find(e=>e.message.messageId===m.messageId)?.message
        if (latest && latest.changeSeq!==m.changeSeq) return null
        const room = home.rooms.find(r => r.roomId === m.roomId)
        const title = room?.members.join(', ') ?? m.roomId
        return <button data-hit={m.messageId} key={m.messageId} onClick={() => { clear(); void session.jump(m, title) }}>
          <small>{title} · {m.sender}</small><br />{m.content.body}
        </button>
      })}
    </nav>
    {more && <button onClick={() => find(true)}>다음 결과</button>}
  </details>
}
