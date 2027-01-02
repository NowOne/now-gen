import { readDraft, writeDraft } from './drafts'
import { Send } from 'lucide-react'
import { useRef, useState } from 'react'
import { Upload, type FileDraft } from './Attachment'
import type { Props } from './props'

export function Composer({ state, session, home }: Props) {
  const draft = state.pending?.content ?? state.rejected
  const [body, change] = useState(()=>draft?.body ?? readDraft(home,state.roomId!))
  const [volatile,warn]=useState(false)
  function setBody(text:string) {
    change(text)
    if (type==='TEXT'||state.reply) warn(!writeDraft(home,state.roomId!,text))
  }
  const [type, setType] = useState(draft?.type ?? 'TEXT')
  const [file, setFile] = useState<FileDraft>()
  const [tags,setTags] = useState<string[]>(state.pending?.mentions??[])
  const [index,point] = useState(0)
  const [dismissed,dismiss] = useState(false)
  const query = !dismissed && type==='TEXT' ? body.match(/(?:^|\s)@([^\s@]*)$/)?.[1] : undefined
  const choices = query===undefined ? [] : home.rooms.find(r=>r.roomId===state.roomId)?.members
    .filter(id=>id!==home.actor.user && !tags.includes(id) && id.toLowerCase().includes(query.toLowerCase())).slice(0,10)??[]
  function pick(id:string) {
    setTags([...tags,id])
    setBody(body.slice(0,body.lastIndexOf('@'))+'@'+id+' ')
    dismiss(true)
    document.getElementById('body')?.focus()
  }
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
    void session.send(state.reply ? {type:'TEXT',version:1,body} : { type, version, body }, (state.reply||type==='TEXT') && tags.length ? tags : undefined)
  }}>
    {type==='TEXT' && !!(choices.length||tags.length) && <div className="replying">
      {tags.map(id=><button key={id} data-tag={id} type="button" disabled={locked}
        onClick={()=>setTags(tags.filter(t=>t!==id))}>@{id} ×</button>)}
      {!locked && choices.map((id,i)=><button type="button" key={id} data-pick-tag={id}
        aria-pressed={i===index} onClick={()=>pick(id)}>@{id}</button>)}
    </div>}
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
        if (choices.length && !locked && !composing.current && !e.nativeEvent.isComposing && e.keyCode!==229) {
          if (e.key==='Escape') dismiss(true)
          if (e.key==='ArrowDown'||e.key==='ArrowUp') {
            e.preventDefault()
            point((index+choices.length+(e.key==='ArrowDown'?1:-1))%choices.length)
          }
          if (e.key==='Enter') { e.preventDefault(); pick(choices[index]??choices[0]); return }
        }
        if (e.key === 'Enter' && (composing.current || e.nativeEvent.isComposing || e.keyCode === 229)) e.preventDefault()
      }}
      autoFocus required readOnly={locked} value={body} onChange={e => { setBody(e.target.value); point(0); dismiss(false) }} />
    {volatile && <small role="status">새로고침하면 초안을 잃을 수 있습니다.</small>}
    {!!body && !locked && type==='TEXT' && <button id="discard" type="button" onClick={()=>{setBody('');setTags([])}}>폐기</button>}
    <button id="send" type="submit" disabled={state.sending || !!file}><Send size={16} aria-hidden />{state.pending ? '재시도' : '보내기'}</button>
  </form>
}
