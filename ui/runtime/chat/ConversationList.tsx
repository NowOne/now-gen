import { useLayoutEffect, useState } from 'react'
import { MessagesSquare, Users } from 'lucide-react'
import { Retention } from './Retention'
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

type Flags = { pin?:boolean; star?:boolean; archive?:boolean }
type Settings = { view:string; flags:Record<string,Flags> }
function Rooms({home,selected,session,storageKey}:Pick<Props,'home'|'session'> & {selected?:string;storageKey:string}) {
  const {actor}=home
  const [warning,warn]=useState(false)
  const [{view,flags},set]=useState<Settings>(()=>{
    try {
      const saved=JSON.parse(localStorage.getItem(storageKey)??'null')
      if (saved?.flags && ['all','star','archive'].includes(saved.view)) return saved
    } catch { /* 브라우저 저장 불가 */ }
    return {view:'all',flags:{}}
  })
  function save(next:Settings) {
    set(next)
    try { localStorage.setItem(storageKey,JSON.stringify(next)); warn(false) }
    catch { warn(true) }
  }
  const visible=home.rooms.filter(r=>{
    const f=flags[r.roomId]
    return view==='archive'?f?.archive:!f?.archive && (view==='all'||f?.star)
  }).sort((a,b)=>Number(!!flags[b.roomId]?.pin)-Number(!!flags[a.roomId]?.pin))
  return <>
      <h2>대화 <select id="room-view" aria-label="대화 필터" value={view} onChange={e=>save({view:e.target.value,flags})}>
        <option value="all">전체</option><option value="star">즐겨찾기</option><option value="archive">보관함</option>
      </select></h2>
      {warning && <small role="status">이 화면에서만 유지됩니다.</small>}
      <nav id="rooms" aria-label="대화">
        {!visible.length && <small className="hint">아직 대화가 없습니다.</small>}
        {visible.map(room => {
          const title = room.members.filter(user => user !== actor.user).join(', ')
          const unread = home.receipts.find(r => r.roomId === room.roomId)?.unread ?? 0
          const id=room.roomId
          const f=flags[id]??{}
          function toggle(k:keyof Flags) { save({view,flags:{...flags,[id]:{...f,[k]:!f[k]}}}) }
          return <div key={id} data-organize={id}><button data-room={room.roomId} data-avatar={Array.from(title)[0]} aria-current={selected === room.roomId} className={selected === room.roomId ? 'active' : undefined}
            onClick={() => session.enter(title, room.roomId)}>{home.receipts.some(r => r.roomId === room.roomId && r.roomType === 'GROUP') && '그룹 · '}{title}
            {unread > 0 && <small data-unread={unread} aria-label={'미확인 ' + unread + '건'}>{unread}</small>}
          </button>
          <div className="actions">
            <button data-pin aria-pressed={!!f.pin} onClick={()=>toggle('pin')}>{f.pin?'고정 해제':'고정'}</button>
            <button data-star aria-pressed={!!f.star} onClick={()=>toggle('star')}>{f.star?'★ 해제':'☆ 즐겨찾기'}</button>
            <button data-archive onClick={()=>toggle('archive')}>{f.archive?'복원':'보관'}</button>
          </div></div>
        })}
      </nav>
  </>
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
      {home.retentionAdmin && <Retention home={home} />}
      <AlertsMenu home={home} session={session} state={state} />
      <Search key={'search-' + roomId} session={session} home={home} />
      <Rooms key={key} home={home} selected={selected} session={session} storageKey={'chat.rooms.'+key} />
      <h2><Users size={15} aria-hidden />직원</h2>
      <Employees key={'employees-' + roomId} home={home} session={session} />
    </aside>
  )
}
