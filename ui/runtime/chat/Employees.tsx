import { useEffect, useRef, useState } from 'react'
import { request, type Home } from './api'
import type { ChatSession } from './session'

type Person = { id: string; name: string; number: string; department: string }
type Results = { people: Person[]; departments: string[]; more: boolean }

export function Employees({ home, session }: { home: Home; session: ChatSession }) {
  const id = session.snapshot().roomId
  const group = home.receipts.some(r => r.roomId === id && r.roomType === 'GROUP')
  const [mode, setMode] = useState<'groups' | 'invite'>()
  const [picked, setPicked] = useState<string[]>([])
  const [busy, setBusy] = useState(false)
  const key = useRef('')
  function reset(action?: 'groups' | 'invite') {
    setPicked([])
    key.current = crypto.randomUUID()
    setMode(action)
  }
  async function submit(action: 'groups' | 'invite' | 'leave') {
    setBusy(true)
    if (await session.group(action, picked, key.current)) reset()
    setBusy(false)
  }
  const [text, setText] = useState('')
  const [department, setDepartment] = useState('')
  const [failed, setFailed] = useState(false)
  const [results, setResults] = useState<Results>({
    people: home.peers.map(id => ({ id, name: id, number: id, department: '' })),
    departments: [], more: home.peers.length === 20,
  })
  const generation = useRef(0)
  async function search(dept: string, offset = 0) {
    const stamp = ++generation.current
    setDepartment(dept)
    setFailed(false)
    const params = new URLSearchParams({ q: text, department: dept, offset: String(offset) })
    try {
      const data = await request<Results>(home, 'employees?' + params)
      if (generation.current === stamp) setResults(offset ? { ...data, people: [...results.people, ...data.people] } : data)
    } catch {
      if (generation.current === stamp) setFailed(true)
    }
  }
  useEffect(() => {
    if (!home.peers.length) void search('')
    return () => { generation.current++ }
  }, [])
  return <>
    <div className="filters">
      {mode ? <>
        <small>새 참여자는 초대 이후 대화만 볼 수 있습니다.</small>
        <button id="confirm-group" disabled={busy || picked.length < (mode === 'groups' ? 2 : 1)}
          onClick={() => submit(mode)}>{mode === 'groups' ? '만들기' : '초대'} ({picked.length})</button>
        <button disabled={busy} onClick={() => reset()}>취소</button>
      </> : <>
        <button id="new-group" onClick={() => reset('groups')}>새 그룹</button>
        {group && <>
          <button id="invite" onClick={() => reset('invite')}>초대</button>
          <button id="leave-group" disabled={busy} onClick={() => submit('leave')}>나가기</button>
        </>}
      </>}
    </div>
    <div className="filters">
      <input id="employee-query" aria-label="직원 검색" placeholder="이름·사번" value={text}
        onChange={e => setText(e.target.value)} onKeyDown={e => { if (e.key === 'Enter') void search('') }} />
      <button id="find-employee" onClick={() => search('')}>검색</button>
      {results.departments.length > 0 && <select id="department" aria-label="부서" value={department}
        onChange={e => search(e.target.value)}>
        <option value="">모든 부서</option>
        {results.departments.map(d => <option key={d}>{d}</option>)}
      </select>}
    </div>
    <nav id="peers" aria-label="직원">
      {failed ? <p role="alert">직원 조회 실패</p> : results.people.length === 0 ? <p>검색 결과가 없습니다.</p> :
        results.people.map(p => mode ? <label key={p.id}>
          <input type="checkbox" data-pick={p.id} checked={picked.includes(p.id)}
            disabled={busy || (mode === 'invite' && home.rooms.find(r => r.roomId === id)?.members.includes(p.id))}
            onChange={e => {
              key.current = crypto.randomUUID()
              setPicked(e.target.checked ? [...picked, p.id] : picked.filter(v => v !== p.id))
            }} /> {p.name} {p.department} {p.number}
        </label> : <button key={p.id} data-peer={p.id} data-avatar={Array.from(p.name)[0]} onClick={() => session.enter(p.id)}>
          {p.name}{p.department && <small> · {p.department} · {p.number}</small>}
        </button>)}
    </nav>
    {results.more && <button onClick={() => search(department, results.people.length)}>더 보기</button>}
  </>
}
