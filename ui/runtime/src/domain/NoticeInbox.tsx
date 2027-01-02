import { useEffect, useState } from 'react'
import { Bell } from 'lucide-react'
import { base, request, t } from '../network/api'
import { Button, Modal } from '../ui'

type Receipt = { ackRequired: boolean; ackDueAt?: number; readAt?: number; ackAt?: number; escalatedAt?: number }
type Notice = { eventId: string; title: string; body: string; receipt: Receipt }
const inbox = base + '/adm/api/notices'
const date = (at: number) => new Date(at).toLocaleString()

function confirmation(r: Receipt) {
  if (!r.ackRequired) return ''
  if (r.ackAt == null) return t('확인 필요', 'Confirmation needed')
  if (r.ackDueAt == null) return t('확인 완료', 'Confirmed')
  return r.ackAt <= r.ackDueAt ? t('기한 내 확인', 'Confirmed on time') : t('기한 후 확인', 'Confirmed late')
}

export function NoticeInbox() {
  const [open, setOpen] = useState(false)
  const [items, setItems] = useState<Notice[]>([])
  const [failed, setFailed] = useState(false)
  const [selected, setSelected] = useState<string>()
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState(false)
  const [pages, setPages] = useState<string[]>([])
  const [revision, refresh] = useState(0)
  const [connected, setConnected] = useState(false)
  const after = pages.at(-1)
  const pending = after !== undefined
  const title = t('알림함', 'Notifications')
  useEffect(() => {
    const events = new EventSource(inbox + '/events')
    events.addEventListener('error', () => {
      setConnected(false)
      setItems([])
      setSelected(undefined)
      setFailed(true)
    })
    events.addEventListener('refresh', () => {
      setConnected(true)
      refresh(n => n + 1)
    })
    return () => events.close()
  }, [])
  useEffect(() => {
    if (!connected) return
    const controller = new AbortController()
    const path = after === undefined ? inbox : inbox + '/pending?' + new URLSearchParams({ after })
    request(path, { signal: controller.signal, cache: 'no-store' }).then(notices => {
      if (controller.signal.aborted) return
      if (!Array.isArray(notices)) throw Error('알림함')
      setItems(notices)
      setFailed(false)
    }).catch(() => {
      if (!controller.signal.aborted) {
        setFailed(true)
        setItems([])
        setSelected(undefined)
      }
    })
    return () => controller.abort()
  }, [connected, after, revision])

  function page(next: string[]) {
    setItems([])
    setSelected(undefined)
    setError(false)
    setPages(next)
  }
  async function change(item: Notice, action: 'read' | 'confirm') {
    if (busy) return
    if (action === 'read' && selected === item.eventId) {
      setSelected(undefined)
      return
    }
    setBusy(true)
    setError(false)
    try {
      const receipt: Receipt = await request(inbox + '/' + action + '?' + new URLSearchParams({ eventId: item.eventId }), { method: 'PUT' })
      setItems(rows => rows.map(row => row.eventId === item.eventId ? { ...row, receipt } : row))
      setSelected(item.eventId)
      refresh(n => n + 1)
    } catch {
      setSelected(undefined)
      setItems([])
      setError(true)
      refresh(n => n + 1)
    } finally {
      setBusy(false)
    }
  }
  return <>
    <Button variant="ghost" aria-label={title} onClick={() => setOpen(true)}>
      <Bell aria-hidden="true" size={18} />
      <span aria-live="polite">{items.slice(0, 50).filter(item => item.receipt.readAt == null).length || ''}</span>
    </Button>
    {open && <Modal title={title} close={() => { setOpen(false); setSelected(undefined); setError(false); if (pending) page([]) }}>
      <div className="flex gap-2 mb-3">
        <Button disabled={busy} variant={pending ? 'outline' : 'default'} aria-pressed={!pending} onClick={() => { if (pending) page([]) }}>{t('최근 알림', 'Recent')}</Button>
        <Button disabled={busy} variant={pending ? 'default' : 'outline'} aria-pressed={pending} onClick={() => { if (!pending || pages.length > 1) page(['']) }}>{t('확인 대기', 'Awaiting confirmation')}</Button>
      </div>
      {error && <p role="alert">{t('처리할 수 없습니다. 알림과 권한을 확인하세요.', 'Unable to update. Check your access.')}</p>}
      {failed ? <p role="status">{t('알림함에 다시 연결하는 중입니다.', 'Reconnecting to notifications.')}</p>
        : items.length ? <ol>{items.slice(0, 50).map(item => {
          const r = item.receipt
          const expanded = selected === item.eventId
          return <li key={item.eventId} className="border-b py-2">
            <button type="button" className="w-full text-left break-words" disabled={busy} aria-expanded={expanded} onClick={() => change(item, 'read')}>
              <strong>{item.title}</strong>
              <span className="block text-sm">{r.readAt == null ? t('안 읽음', 'Unread') : t('읽음', 'Read')} {r.ackRequired && <> · <span>{confirmation(r)}</span></>}</span>
            </button>
            {expanded && <div className="space-y-2 py-2">
              <p className="whitespace-pre-wrap break-words">{item.body}</p>
              {r.readAt != null && <p>{t('읽은 시각', 'Read at')} {date(r.readAt)}</p>}
              {r.ackDueAt != null && <p>{t('확인 기한', 'Confirm by')} {date(r.ackDueAt)}</p>}
              {r.ackAt != null && <p>{t('확인 시각', 'Confirmed at')} {date(r.ackAt)}</p>}
              {r.escalatedAt != null && <p>{t('상위 보고', 'Escalated')} {date(r.escalatedAt)}</p>}
              {r.ackRequired && r.ackAt == null && <>
                <p>{t('알림 수신만 확인합니다. 결재나 업무 처리는 별도로 진행하세요.', 'Confirms receipt only. Complete the task separately.')}</p>
                <Button disabled={busy} onClick={() => change(item, 'confirm')}>{t('확인', 'Confirm')}</Button>
              </>}
            </div>}
          </li>
        })}</ol> : <p>{pending ? t('확인 대기 중인 알림이 없습니다.', 'No pending confirmations.') : t('받은 알림이 없습니다.', 'No notifications.')}</p>}
      {pending && <div className="flex gap-2 mt-3">
        {pages.length > 1 && <Button disabled={busy} variant="outline" onClick={() => page(pages.slice(0, -1))}>{t('이전', 'Previous')}</Button>}
        {items.length > 50 && <Button disabled={busy} variant="outline" onClick={() => page([...pages, items[49].eventId])}>{t('다음', 'Next')}</Button>}
      </div>}
    </Modal>}
  </>
}
