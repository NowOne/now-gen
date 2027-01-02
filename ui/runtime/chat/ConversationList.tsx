import { useLayoutEffect, useState } from 'react'
import { MessagesSquare, Users } from 'lucide-react'
import { AlertsMenu } from './AlertsMenu'
import { Push } from './Push'
import { Search } from './Search'
import { Employees } from './Employees'
import type { Props } from './props'

function Theme({ storageKey, brand }: { storageKey: string; brand?: string }) {
  const [mode, change] = useState(() => {
    try {
      const saved = localStorage.getItem(storageKey)
      if (saved === 'dark' || saved === 'light') return saved
    } catch { /* 브라우저 저장을 허용하지 않으면 현재 탭에서만 적용한다. */ }
    return 'system'
  })
  useLayoutEffect(() => {
    const root = document.getElementById('root')!
    const system = matchMedia('(prefers-color-scheme: dark)')
    const apply = () => {
      root.dataset.theme = mode === 'system' ? (system.matches ? 'dark' : 'light') : mode
      root.dataset.brand = brand === 'teal' ? 'teal' : 'default'
    }
    apply()
    if (mode === 'system') system.addEventListener('change', apply)
    return () => {
      system.removeEventListener('change', apply)
      delete root.dataset.theme
      delete root.dataset.brand
    }
  }, [mode, brand])
  return <select id="theme" aria-label="화면 모드" value={mode} onChange={event => {
    const value = event.target.value
    change(value)
    try { localStorage.setItem(storageKey, value) } catch { /* 탭 내 설정은 유지한다. */ }
  }}>
    <option value="system">시스템 설정</option>
    <option value="light">밝게</option>
    <option value="dark">어둡게</option>
  </select>
}

export function ConversationList({ home, session, state }: Props) {
  const { roomId } = state
  const selected = roomId ?? state.selected
  const { actor } = home
  const key = 'chat.theme.' + JSON.stringify([location.pathname, actor.company, actor.user])
  return (
    <aside>
      <header>
        <strong className="brand"><MessagesSquare size={20} aria-hidden />사내 대화</strong>
        <small id="me" data-company={actor.company} data-csrf={home.csrf}>{actor.company} · {actor.user}</small>
        <Push home={home} />
        <select id="company" aria-label="회사" hidden={home.companies.length < 2} value={actor.company}
          onChange={event => session.changeCompany(event.target.value)}>
          {home.companies.map(name => <option key={name}>{name}</option>)}
        </select>
        <Theme key={key} storageKey={key} brand={home.brand} />
      </header>
      {!roomId && state.notice && <output className="mobile">{state.notice}</output>}
      <AlertsMenu home={home} session={session} state={state} />
      <Search key={'search-' + roomId} session={session} home={home} />
      <h2>대화</h2>
      <nav id="rooms" aria-label="대화">
        {!home.rooms.length && <small className="hint">아직 대화가 없습니다.</small>}
        {home.rooms.map(room => {
          const title = room.members.filter(user => user !== actor.user).join(', ')
          const unread = home.receipts.find(r => r.roomId === room.roomId)?.unread ?? 0
          return <button key={room.roomId} data-room={room.roomId} data-avatar={Array.from(title)[0]} aria-current={selected === room.roomId} className={selected === room.roomId ? 'active' : undefined}
            onClick={() => session.enter(title, room.roomId)}>{home.receipts.some(r => r.roomId === room.roomId && r.roomType === 'GROUP') && '그룹 · '}{title}
            {unread > 0 && <small data-unread={unread} aria-label={'미확인 ' + unread + '건'}>{unread}</small>}
          </button>
        })}
      </nav>
      <h2><Users size={15} aria-hidden />직원</h2>
      <Employees key={'employees-' + roomId} home={home} session={session} />
    </aside>
  )
}
