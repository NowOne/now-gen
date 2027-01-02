import { MessagesSquare, Users } from 'lucide-react'
import { Push } from './Push'
import { Search } from './Search'
import { Employees } from './Employees'
import type { Props } from './props'

export function ConversationList({ home, session, state }: Props) {
  const { roomId } = state
  const selected = roomId ?? state.selected
  const { actor } = home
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
      </header>
      {!roomId && state.notice && <output className="mobile">{state.notice}</output>}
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
