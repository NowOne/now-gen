import { Push } from './Push'
import { Search } from './Search'
import { Upload } from './Attachment'
import { Employees } from './Employees'
import { useEffect, useLayoutEffect, useRef, useState, useSyncExternalStore } from 'react'
import { createRoot } from 'react-dom/client'
import type { Home } from './api'
import { MessageRow } from './MessageRow'
import { ChatSession } from './session'
import './chat.css'

type Props = { session: ChatSession; home: Home; state: ReturnType<ChatSession['snapshot']> }

function Timeline({ state, home, session }: Props) {
  const timeline = useRef<HTMLElement>(null)
  const follow = useRef(true)
  const anchor = useRef<{ first: Element; top: number } | null>(null)

  useLayoutEffect(() => {
    const list = timeline.current!
    if (state.target && follow.current) {
      list.querySelector('[data-target]')?.scrollIntoView({ block: 'center' })
      follow.current = false
      return
    }
    const saved = anchor.current
    if (saved && list.firstElementChild !== saved.first) {
      list.scrollTop += saved.first.getBoundingClientRect().top - saved.top
      anchor.current = null
    } else if (follow.current) {
      list.scrollTop = list.scrollHeight
    }
  }, [state.entries])

  const receipt = home.receipts.find(r => r.roomId === state.roomId)
  const last = state.entries.at(-1)?.message.messageSeq
  useEffect(() => {
    const list = timeline.current!
    const check = () => {
      if (!state.target && last && list.clientHeight && list.scrollHeight - list.scrollTop - list.clientHeight < 2) {
        void session.markRead(last)
      }
    }
    check()
    list.addEventListener('scroll', check)
    document.addEventListener('visibilitychange', check)
    return () => {
      list.removeEventListener('scroll', check)
      document.removeEventListener('visibilitychange', check)
    }
  }, [last, receipt, session, state.target])

  function scroll() {
    const list = timeline.current!
    follow.current = list.scrollHeight - list.scrollTop - list.clientHeight < 30
    const first = list.firstElementChild
    if (list.scrollTop <= 10 && first && state.entries[0].message.messageSeq > (receipt?.visibleAfter ?? 0) + 1) {
      anchor.current = { first, top: first.getBoundingClientRect().top }
      void session.older()
    }
  }

  return <section id="timeline" aria-label="대화 기록" ref={timeline} onScroll={scroll}>
    {state.entries.map(entry => {
      const { messageId, sender, content } = entry.message
      const view = home.cards.find(v => v.type === content.type && v.version === content.version)
      return <MessageRow target={state.target === messageId} key={messageId} read={entry.message.messageSeq <= (receipt?.peerReadSeq ?? 0)} entry={entry} mine={sender === home.actor.user} view={view} session={session} />
    })}
  </section>
}

function Composer({ state, session, home }: Props) {
  const draft = state.pending?.content ?? state.rejected
  const [body, setBody] = useState(draft?.body ?? '')
  const [type, setType] = useState(draft?.type ?? 'TEXT')
  const locked = state.sending || !!state.pending
  return <form onSubmit={event => {
    event.preventDefault()
    const version = home.cards.find(v => v.type === type)?.version ?? 1
    void session.send({ type, version, body })
  }}>
    <Upload key={state.roomId} roomId={state.roomId!} home={home} disabled={locked} />
    <select id="kind" aria-label="메시지 유형" value={type} onChange={e => setType(e.target.value)} disabled={locked}>
      <option value="TEXT">메시지</option>
      {home.cards.filter(v => v.type !== 'APPROVAL' ||
        home.receipts.some(r => r.roomId === state.roomId && r.roomType === 'GROUP')).map(v => <option key={v.type} value={v.type}>{v.label}</option>)}
    </select>
    <input id="body" maxLength={4000} aria-label="메시지" placeholder="메시지 입력" autoComplete="off"
      autoFocus required readOnly={locked} value={body} onChange={e => setBody(e.target.value)} />
    <button id="send" type="submit" disabled={state.sending}>{state.pending ? '재시도' : '보내기'}</button>
  </form>
}

function Chat() {
  const [session] = useState(() => new ChatSession())
  const state = useSyncExternalStore(session.listen, session.snapshot)
  useEffect(session.start, [session])
  const { home, roomId } = state
  if (state.denied) return <div><p>접근 권한이 없습니다. 다시 로그인하세요.</p><a href="login">로그인</a></div>
  if (!home) return <p role="status">{state.notice || '대화 목록을 불러오는 중'}</p>
  const { actor } = home
  return <>
    <aside>
      <header>
        <strong>사내 대화</strong>
        <small id="me" data-company={actor.company} data-csrf={home.csrf}>{actor.company} · {actor.user}</small>
        <Push home={home} />
        <select id="company" aria-label="회사" hidden={home.companies.length < 2} value={actor.company}
          onChange={event => session.changeCompany(event.target.value)}>
          {home.companies.map(name => <option key={name}>{name}</option>)}
        </select>
      </header>
      <Search key={roomId} session={session} home={home} />
      <h2>대화</h2>
      <nav id="rooms" aria-label="대화">
        {home.rooms.map(room => {
          const title = room.members.filter(user => user !== actor.user).join(', ')
          const unread = home.receipts.find(r => r.roomId === room.roomId)?.unread ?? 0
          return <button key={room.roomId} data-room={room.roomId} className={roomId === room.roomId ? 'active' : undefined}
            onClick={() => session.enter(title, room.roomId)}>{home.receipts.some(r => r.roomId === room.roomId && r.roomType === 'GROUP') && '그룹 · '}{title}
            {unread > 0 && <small data-unread={unread} aria-label={'미확인 ' + unread + '건'}>{unread}</small>}
          </button>
        })}
      </nav>
      <h2>직원</h2>
      <Employees key={roomId} home={home} session={session} />
    </aside>
    <main>
      <header><strong id="title">{home.receipts.some(r => r.roomId === roomId && r.roomType === 'GROUP')
        ? '그룹 · ' + home.rooms.find(r => r.roomId === roomId)?.members.join(', ') : state.title}</strong><small id="state" role="status">{state.status}</small></header>
      <Timeline key={roomId} state={state} home={home} session={session} />
      <output id="notice" role="alert">{state.notice}</output>
      {roomId && state.target && <div className="filters">
        <button id="earlier" onClick={() => session.older()}>이전 기록</button>
        <button id="later" onClick={() => session.later()}>다음 기록</button>
        <button id="latest" onClick={() => session.enter(state.title, roomId)}>최신 대화</button>
      </div>}
      {roomId && !state.target && <Composer key={state.revision} state={state} home={home} session={session} />}
    </main>
  </>
}

createRoot(document.getElementById('root')!).render(<Chat />)
