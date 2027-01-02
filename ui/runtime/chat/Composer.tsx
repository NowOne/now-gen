import { Send } from 'lucide-react'
import { useRef, useState } from 'react'
import { Upload, type FileDraft } from './Attachment'
import type { Props } from './props'

export function Composer({ state, session, home }: Props) {
  const draft = state.pending?.content ?? state.rejected
  const [body, setBody] = useState(draft?.body ?? '')
  const [type, setType] = useState(draft?.type ?? 'TEXT')
  const [file, setFile] = useState<FileDraft>()
  const composing = useRef(false)
  const locked = state.sending || !!state.pending
  const cards = home.cards.filter((view, index, all) => all.findIndex(v => v.type === view.type) === index)
  return <form onPaste={event => {
    const files = event.clipboardData.files
    if (!files?.length) return
    event.preventDefault()
    if (!locked && !file && !state.reply) setFile({ file: files[0], requestId: crypto.randomUUID() })
  }} onSubmit={event => {
    event.preventDefault()
    if (composing.current || file) return
    const selected = cards.find(v => v.type === type)
    if (!state.reply && type !== 'TEXT' && !selected && !state.pending) return
    const version = selected?.version ?? 1
    void session.send(state.reply ? {type:'TEXT',version:1,body} : { type, version, body })
  }}>
    {state.reply && <div className="replying">
      <span>{state.reply.sender}에게 답장 · {state.reply.content.type === 'TEXT' ? state.reply.content.body.slice(0,80) : '메시지'}</span>
      <button type="button" disabled={locked} onClick={()=>session.reply()}>답장 취소</button>
    </div>}
    {!state.reply && <Upload key={state.roomId} roomId={state.roomId!} home={home} disabled={locked} draft={file} setDraft={setFile} />}
    <select id="kind" aria-label="메시지 유형" value={state.reply ? 'TEXT' : type} onChange={e => setType(e.target.value)} disabled={locked || !!state.reply}>
      <option value="TEXT">메시지</option>
      {type !== 'TEXT' && !cards.some(v => v.type === type) && <option value={type} disabled>지원하지 않는 카드</option>}
      {cards.filter(v => v.type !== 'APPROVAL' ||
        home.receipts.some(r => r.roomId === state.roomId && r.roomType === 'GROUP')).map(v => <option key={v.type} value={v.type}>{v.label}</option>)}
    </select>
    <input id="body" maxLength={4000} aria-label="메시지" placeholder="메시지 입력" autoComplete="off"
      onCompositionStart={() => { composing.current = true }}
      onCompositionEnd={() => { composing.current = false }}
      onKeyDown={e => {
        if (e.key === 'Enter' && (composing.current || e.nativeEvent.isComposing || e.keyCode === 229)) e.preventDefault()
      }}
      autoFocus required readOnly={locked} value={body} onChange={e => setBody(e.target.value)} />
    <button id="send" type="submit" disabled={state.sending || !!file}><Send size={16} aria-hidden />{state.pending ? '재시도' : '보내기'}</button>
  </form>
}
