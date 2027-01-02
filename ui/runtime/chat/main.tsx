import { useEffect, useState, useSyncExternalStore } from 'react'
import { createRoot } from 'react-dom/client'
import { ChatSession } from './session'
import { ConversationList } from './ConversationList'
import { ConversationHeader } from './ConversationHeader'
import { Timeline } from './Timeline'
import { Composer } from './Composer'
import './chat.css'

function Chat() {
  const [session] = useState(() => new ChatSession())
  const state = useSyncExternalStore(session.listen, session.snapshot)
  useEffect(session.start, [session])
  const { home, roomId } = state
  if (state.denied) return <div><p>접근 권한이 없습니다. 다시 로그인하세요.</p><a href="login">로그인</a></div>
  if (!home) return <p role="status">{state.notice || '대화 목록을 불러오는 중'}</p>
  const props = { home, session, state }
  return <>
    <ConversationList {...props} />
    <main>
      <ConversationHeader {...props} />
      <Timeline key={roomId} {...props} />
      <output id="notice" role="alert">{state.notice}</output>
      {roomId && state.target && <div className="filters">
        <button id="earlier" onClick={() => session.older()}>이전 기록</button>
        <button id="later" onClick={() => session.later()}>다음 기록</button>
        <button id="latest" onClick={() => session.enter(state.title, roomId)}>최신 대화</button>
      </div>}
      {roomId && !state.target && <Composer key={state.revision} {...props} />}
    </main>
  </>
}

createRoot(document.getElementById('root')!).render(<Chat />)
