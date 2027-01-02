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
