import { useState } from 'react'
import { WorkCard } from './WorkCard'
import { Approval } from './Approval'
import type { MessageProps as Props } from './MessageRow'

// 서버가 등록한 카탈로그의 본문 바인딩과 응답 버튼만 허용한다.
export function Card(props: Props) {
  const { entry: { message }, view, session } = props
  if (!view) return <div>지원하지 않는 카드입니다.</div>
  if (view.type==='MEETING'||view.type==='TASK') return <WorkCard message={message} view={view} session={session} />
  if (view.type === 'APPROVAL') return <Approval message={message} view={view} session={session} />
  return <ResponseCard {...props} view={view} />
}

function ResponseCard({ entry: { message, answer }, mine, view, session }: Props & { view: NonNullable<Props['view']> }) {
  const [busy, setBusy] = useState(false)
  const surface = view.surface.createSurface

  async function respond(value: string) {
    setBusy(true)
    try {
      await session.respond(message.messageId, value)
    } finally {
      setBusy(false)
    }
  }

  return <div data-surface={surface.surfaceId}>
    {surface.components.map(node => {
      const id = node.id
      if (node.component === 'Text' && node.text['@path'] === '/body') {
        return <p key={id}>{message.content.body}</p>
      }
      if (node.component !== 'Button' || node.action.name !== 'respond') return null
      const value = node.action.value
      if (answer) return answer.value === value
        ? <strong key={id} data-answer={value}>응답 · {node.label}</strong> : null
      if (mine) return null
      return <button key={id} data-value={value} disabled={busy}
        onClick={() => respond(value)}>{node.label}</button>
    })}
  </div>
}
