import { Attachment } from './Attachment'
import { MessageActions, Reference, type Actions } from './Interactions'
import { memo } from 'react'
import { Card } from './Card'
import type { CardView, Entry } from './api'
import type { ChatSession } from './session'

export type MessageProps = {
  entry: Entry
  mine: boolean
  target: boolean
  read: boolean
  grouped: boolean
  view?: CardView
  session: ChatSession
}

export const MessageRow = memo(function MessageRow(props: MessageProps & Actions) {
  const { message } = props.entry
  const sent = message.sentAt == null ? null : new Date(message.sentAt)
  return <article data-grouped={props.grouped || undefined} data-target={props.target || undefined} data-id={message.messageId} data-seq={message.messageSeq} className={props.mine ? 'mine' : undefined}>
    <small className="sender">{props.mine ? '나' : message.sender}</small>
    {sent && <time dateTime={sent.toISOString()} title={sent.toLocaleString('ko-KR')}>
      {sent.toLocaleTimeString('ko-KR', { hour: '2-digit', minute: '2-digit' })}
    </time>}
    {props.mine && props.read && <small data-read> · 읽음</small>}
    {message.content.type === 'TEXT' && message.content.version > 1 && <small> · 수정됨</small>}
    {message.content.type === 'DELETED' ? <p>삭제된 메시지</p> : <>
    <Reference info={props.info} message={message} session={props.session} />
    {message.content.type === 'TEXT' ? <p>{message.content.body}</p> : message.content.type === 'FILE'
      ? <Attachment message={message} company={props.session.snapshot().home!.actor.company} />
      : <Card {...props} />}
    <MessageActions key={message.changeSeq} message={message} info={props.info} session={props.session} react={props.react} />
    </>}
  </article>
})
