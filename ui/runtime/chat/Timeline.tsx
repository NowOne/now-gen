import { useInteractions } from './Interactions'
import { MessagesSquare } from 'lucide-react'
import { useVirtualizer, defaultRangeExtractor } from '@tanstack/react-virtual'
import { useCallback, useEffect, useLayoutEffect, useMemo, useRef, useState } from 'react'
import { MessageRow } from './MessageRow'
import type { Props } from './props'

export function Timeline({ state, home, session }: Props) {
  const timeline = useRef<HTMLElement>(null)
  const follow = useRef(true)
  const entries = state.entries
  const [focus, setFocus] = useState<string>()
  const focused = focus ? entries.findIndex(e => e.message.messageId === focus) : -1
  const virtual = useVirtualizer({
    count: entries.length,
    getScrollElement: () => timeline.current,
    getItemKey: useCallback((index: number) => entries[index].message.messageId, [entries]),
    estimateSize: () => 86,
    anchorTo: 'end',
    followOnAppend: !state.target,
    scrollEndThreshold: 30,
    overscan: 6,
    rangeExtractor: range => {
      const rows = defaultRangeExtractor(range)
      return focused < 0 || rows.includes(focused) ? rows : [...rows, focused].sort((a,b) => a-b)
    },
  })

  // 위로 스크롤하는 중에도 화면 위쪽 첨부의 늦은 높이 변화를 보정한다.
  useLayoutEffect(() => {
    virtual.shouldAdjustScrollPositionOnItemSizeChange = (row, _delta, list) =>
      row.end <= (list.scrollOffset ?? 0)
    return () => { virtual.shouldAdjustScrollPositionOnItemSizeChange = undefined }
  }, [virtual])

  useLayoutEffect(() => {
    if (!entries.length) return
    const target = entries.findIndex(e => e.message.messageId === state.target)
    follow.current = target < 0
    if (target >= 0) virtual.scrollToIndex(target, { align: 'center' })
    else virtual.scrollToEnd()
  }, [virtual, state.target, state.roomId])

  const rows = virtual.getVirtualItems()
  const {items,react} = useInteractions(home,state.roomId,rows.map(row=>entries[row.index].message.messageId))
  const receipt = home.receipts.find(r => r.roomId === state.roomId)
  // 미확인 건수에는 내 메시지가 없다. 첫 항목을 아직 불러오지 않았다면 경계를 추측하지 않는다.
  const unread = useMemo(() => {
    if (!receipt?.unread || state.target) return
    let remaining = receipt.unread
    const floor = Math.max(receipt.readSeq, receipt.visibleAfter)
    for (let i = entries.length - 1; i >= 0; i--) {
      const { messageSeq, sender } = entries[i].message
      if (messageSeq <= floor) break
      if (sender !== home.actor.user && --remaining === 0) return messageSeq
    }
  }, [entries, home.actor.user, receipt, state.target])
  const last = state.entries.at(-1)?.message.messageSeq
  useEffect(() => {
    const list = timeline.current!
    const check = () => {
      if (!state.target && last && list.clientHeight && list.scrollHeight - list.scrollTop - list.clientHeight < 2) {
        void session.markRead(last)
      }
    }
    const observer = new ResizeObserver(() => {
      if (follow.current && !state.target) virtual.scrollToEnd()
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
  }, [last, receipt, session, state.target, virtual])

  function scroll() {
    const list = timeline.current!
    follow.current = list.scrollHeight - list.scrollTop - list.clientHeight < 30
    if (list.scrollTop <= 10 && entries.length && state.entries[0].message.messageSeq > (receipt?.visibleAfter ?? 0) + 1) {
      void session.older()
    }
  }

  return <section id="timeline" aria-label="대화 기록" ref={timeline} tabIndex={0}
    data-count={entries.length} data-first={entries[0]?.message.messageSeq}
    data-last={last}
    onKeyDown={event => {
      if (event.target !== timeline.current || !entries.length) return
      if (event.key === 'End' || event.key === 'Home') {
        event.preventDefault()
        if (event.key === 'End') virtual.scrollToEnd()
        else virtual.scrollToIndex(0, { align:'start' })
      }
    }} onScroll={scroll}>
    {!state.entries.length && <div className="empty">
      <MessagesSquare size={36} aria-hidden />
      <strong>{state.roomId ? '첫 메시지를 보내세요' : state.status || '대화를 선택하세요'}</strong>
      {!state.roomId && !state.status && <span>직원을 선택하면 새 대화를 시작합니다.</span>}
    </div>}
    <div style={{height:virtual.getTotalSize(), position:'relative'}}>
    {rows.map(item => {
      const index = item.index
      const entry = entries[index]
      const { messageId, sender, content } = entry.message
      const view = home.cards.find(v => v.type === content.type && v.version === content.version)
      const previous = state.entries[index - 1]?.message
      const sent = entry.message.sentAt
      const day = sent == null ? null : new Date(sent)
      const newDay = day && (previous?.sentAt == null || new Date(previous.sentAt).toDateString() !== day.toDateString())
      const boundary = unread === entry.message.messageSeq
      const grouped = !newDay && !boundary && previous?.sender === sender && !!sent && !!previous.sentAt &&
        Math.abs(sent - previous.sentAt) < 60000
      return <div key={messageId} data-index={index} ref={virtual.measureElement}
        onFocus={() => setFocus(messageId)} onBlur={() => setFocus(undefined)}
        style={{position:'absolute', top:0, width:'100%', display:'flow-root', transform:'translateY(' + item.start + 'px)'}}>
        {newDay && <div className="separator" data-day={day.toDateString()}>
          {day.toLocaleDateString('ko-KR', { dateStyle:'full' })}
        </div>}
        {boundary && <div className="separator" data-unread-start={unread}>여기부터 읽지 않은 메시지</div>}
        <MessageRow info={items.get(messageId)} react={react} grouped={grouped} target={state.target === messageId} read={entry.message.messageSeq <= (receipt?.peerReadSeq ?? 0)} entry={entry} mine={sender === home.actor.user} view={view} session={session} />
      </div>
    })}
    </div>
  </section>
}
