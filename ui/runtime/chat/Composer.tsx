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
  return <form onPaste={event => {
    const files = event.clipboardData.files
    if (!files?.length) return
    event.preventDefault()
    if (!locked && !file) setFile({ file: files[0], requestId: crypto.randomUUID() })
  }} onSubmit={event => {
    event.preventDefault()
    if (composing.current || file) return
    const version = home.cards.find(v => v.type === type)?.version ?? 1
    void session.send({ type, version, body })
  }}>
    <Upload key={state.roomId} roomId={state.roomId!} home={home} disabled={locked} draft={file} setDraft={setFile} />
    <select id="kind" aria-label="메시지 유형" value={type} onChange={e => setType(e.target.value)} disabled={locked}>
      <option value="TEXT">메시지</option>
      {home.cards.filter(v => v.type !== 'APPROVAL' ||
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
