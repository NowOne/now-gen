import { MessagesSquare } from 'lucide-react'
import { useEffect, useLayoutEffect, useRef } from 'react'
import { MessageRow } from './MessageRow'
import type { Props } from './props'

export function Timeline({ state, home, session }: Props) {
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
    const observer = new ResizeObserver(() => {
      if (follow.current && !state.target) list.scrollTop = list.scrollHeight
      check()
    })
    observer.observe(list)
    check()
    list.addEventListener('scroll', check)
    document.addEventListener('visibilitychange', check)
    return () => {
      observer.disconnect()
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
    {!state.entries.length && <div className="empty">
      <MessagesSquare size={36} aria-hidden />
      <strong>{state.roomId ? '첫 메시지를 보내세요' : state.status || '대화를 선택하세요'}</strong>
      {!state.roomId && !state.status && <span>직원을 선택하면 새 대화를 시작합니다.</span>}
    </div>}
    {state.entries.map((entry, index) => {
      const { messageId, sender, content } = entry.message
      const view = home.cards.find(v => v.type === content.type && v.version === content.version)
      const previous = state.entries[index - 1]?.message
      const sent = entry.message.sentAt
      const grouped = previous?.sender === sender && !!sent && !!previous.sentAt &&
        Math.abs(sent - previous.sentAt) < 60000 && new Date(sent).toDateString() === new Date(previous.sentAt).toDateString()
      return <MessageRow grouped={grouped} target={state.target === messageId} key={messageId} read={entry.message.messageSeq <= (receipt?.peerReadSeq ?? 0)} entry={entry} mine={sender === home.actor.user} view={view} session={session} />
    })}
  </section>
}
