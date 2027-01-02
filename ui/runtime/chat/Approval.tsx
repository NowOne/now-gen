import { useEffect, useRef, useState } from 'react'
import { request, type CardView, type Message } from './api'
import type { ChatSession } from './session'
import { syncInterval } from './stream'

type Detail = { summary: string; status: string; commands: string[]; version: number }
const labels: Record<string, string> = { PENDING: '대기', APPROVED: '승인', REJECTED: '반려', WITHDRAWN: '회수' }

export function Approval({ message, view, session }: { message: Message; view: CardView; session: ChatSession }) {
  const [detail, setDetail] = useState<Detail>()
  const [choice, setChoice] = useState<{ status: string; label: string; version: number; key: string }>()
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const dialog = useRef<HTMLDialogElement>(null)
  const generation = useRef(0)
  const ref = { roomId: message.roomId, messageId: message.messageId }
  async function refresh() {
    const stamp = ++generation.current
    try {
      const fresh = await request<Detail>(session.snapshot().home, 'approval?' + new URLSearchParams(ref))
      if (stamp !== generation.current) return
      setDetail(fresh)
      setChoice(old => old?.version === fresh.version && fresh.status === 'PENDING' ? old : undefined)
    } catch {
      if (stamp === generation.current) { setDetail(undefined); setChoice(undefined) }
    }
  }
  useEffect(() => {
    void refresh()
    const timer = setInterval(() => { if (!document.hidden) void refresh() }, syncInterval)
    return () => { clearInterval(timer); generation.current++ }
  }, [message.messageId])

  async function decide() {
    if (!choice || busy) return
    setBusy(true)
    setError('')
    try {
      const { status, key, version } = choice
      await request(session.snapshot().home, 'approval/decision', { ...ref, status, key, version })
    } catch {
      setError('처리 응답을 확인하지 못해 원본을 다시 조회했습니다.')
    } finally {
      await refresh()
      setBusy(false)
    }
  }

  const surface = view.surface.createSurface
  if (!detail) return <div>결재 내용을 확인할 수 없습니다.</div>
  const content = <>
    <strong data-status={detail.status}>{view.label} · {labels[detail.status] ?? detail.status}</strong>
    {surface.components.map(node => {
      if (node.component === 'Text' && node.text['@path'] === '/body') return <p key={node.id}>{detail.summary}</p>
      if (node.component !== 'Button' || node.action.name !== 'decide' || choice || session.snapshot().target) return null
      const status = node.action.value
      const command = status === 'APPROVED' ? 'APPROVE' : status === 'REJECTED' ? 'REJECT' : ''
      return detail.commands.includes(command) && <button key={node.id} disabled={busy} data-decision={status}
        onClick={() => setChoice({ status, label: node.label, version: detail.version, key: crypto.randomUUID() })}>{node.label}</button>
    })}
    {!choice && !session.snapshot().target && detail.commands.includes('WITHDRAW') &&
      <button data-withdraw disabled={busy} onClick={()=>setChoice({status:'WITHDRAWN',label:'회수',version:detail.version,key:crypto.randomUUID()})}>신청 회수</button>}
    {choice && <div>{choice.label}하시겠습니까?
      <button data-confirm disabled={busy} onClick={decide}>확인</button>
      <button disabled={busy} onClick={() => setChoice(undefined)}>취소</button>
    </div>}
    {error && <p role="alert">{error}</p>}
  </>
  return <div data-surface={surface.surfaceId}>
    {content}
    <button data-detail onClick={() => { void refresh(); dialog.current?.showModal() }}>결재 상세</button>
    <dialog aria-label="공지 게시 결재" ref={dialog} onClose={() => setChoice(undefined)}>
      {content}
      <button onClick={() => dialog.current?.close()}>닫기</button>
    </dialog>
  </div>
}
