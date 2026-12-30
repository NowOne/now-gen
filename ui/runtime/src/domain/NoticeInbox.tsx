import { useEffect, useState } from 'react'
import { Bell } from 'lucide-react'
import { base, request, t } from '../network/api'
import { Button, Modal } from '../ui'

type Notice = { eventId: string; title: string; body: string }

export function NoticeInbox() {
  const [open, setOpen] = useState(false)
  const [items, setItems] = useState<Notice[]>([])
  const [failed, setFailed] = useState(false)
  const title = t('알림함', 'Notifications')
  useEffect(() => {
    const inbox = base + '/adm/api/notices'
    const events = new EventSource(inbox + '/events')
    let pending: AbortController | undefined
    const disconnected = () => {
      pending?.abort()
      setItems([])
      setFailed(true)
    }
    events.addEventListener('error', disconnected)
    events.addEventListener('refresh', async () => {
      pending?.abort()
      pending = new AbortController()
      const { signal } = pending
      try {
        const notices = await request(inbox, { signal })
        if (signal.aborted) return
        if (!Array.isArray(notices)) throw Error('알림함')
        setItems(notices)
        setFailed(false)
      } catch {
        if (!signal.aborted) disconnected()
      }
    })
    return () => {
      events.close()
      pending?.abort()
    }
  }, [])
  return <>
    <Button variant="ghost" aria-label={title} onClick={() => setOpen(true)}>
      <Bell aria-hidden="true" size={18} />
      <span aria-live="polite">{items.length || ''}</span>
    </Button>
    {open && <Modal title={title} close={() => setOpen(false)}>
      {failed ? <p role="status">{t('알림함에 다시 연결하는 중입니다.', 'Reconnecting to notifications.')}</p>
        : items.length ? <ol>{items.map(item =>
          <li key={item.eventId}><strong>{item.title}</strong><p>{item.body}</p></li>
        )}</ol> : <p>{t('받은 알림이 없습니다.', 'No notifications.')}</p>}
    </Modal>}
  </>
}
