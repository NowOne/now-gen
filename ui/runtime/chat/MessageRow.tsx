import { Approval } from './Approval'
import { Attachment } from './Attachment'
import { memo, useState } from 'react'
import type { CardView, Entry } from './api'
import type { ChatSession } from './session'

type Props = {
  entry: Entry
  mine: boolean
  target: boolean
  read: boolean
  view?: CardView
  session: ChatSession
}

// 서버가 등록한 카탈로그의 본문 바인딩과 응답 버튼만 허용한다.
function Card({ entry: { message, answer }, mine, view, session }: Props) {
  const [busy, setBusy] = useState(false)
  const surface = view?.surface.createSurface
  const nodes = new Map(surface?.components.map(node => [node.id, node]))
  const root = nodes.get('root')
  if (view?.surface.version !== '1.0' || surface?.catalogId !== 'urn:nowone:a2ui:chat:1.0' ||
      root?.component !== 'Column') {
    return <div>지원하지 않는 카드입니다.</div>
  }

  async function respond(value: string) {
    setBusy(true)
    try {
      await session.respond(message.messageId, value)
    } finally {
      setBusy(false)
    }
  }

  return <div data-surface={surface.surfaceId}>
    {root.children.map(id => {
      const node = nodes.get(id)
      if (node?.component === 'Text' && node.text['@path'] === '/body') {
        return <p key={id}>{message.content.body}</p>
      }
      if (node?.component !== 'Button' || node.action.name !== 'respond') return null
      const value = node.action.value
      if (answer) return answer.value === value
        ? <strong key={id} data-answer={value}>응답 · {node.label}</strong> : null
      if (mine) return null
      return <button key={id} data-value={value} disabled={busy}
        onClick={() => respond(value)}>{node.label}</button>
    })}
  </div>
}

export const MessageRow = memo(function MessageRow(props: Props) {
  const { message } = props.entry
  return <article data-target={props.target || undefined} data-id={message.messageId} data-seq={message.messageSeq} className={props.mine ? 'mine' : undefined}>
    <small>{props.mine ? '나' : message.sender}</small>
    {props.mine && props.read && <small data-read> · 읽음</small>}
    {message.content.type === 'TEXT' ? <p>{message.content.body}</p> : message.content.type === 'FILE'
      ? <Attachment message={message} company={props.session.snapshot().home!.actor.company} />
      : message.content.type === 'APPROVAL' && props.view
        ? <Approval message={message} view={props.view} session={props.session} />
        : <Card {...props} />}
  </article>
})
