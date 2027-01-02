import { Approval } from './Approval'
import { Attachment } from './Attachment'
import { memo } from 'react'
import { Card } from './Card'
import type { CardView, Entry } from './api'
import type { ChatSession } from './session'

export type MessageProps = {
  entry: Entry
  mine: boolean
  target: boolean
  read: boolean
  view?: CardView
  session: ChatSession
}

export const MessageRow = memo(function MessageRow(props: MessageProps) {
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
