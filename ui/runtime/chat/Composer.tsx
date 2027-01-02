import { Assistant,current,type Range } from './Assistant'
import { readDraft, writeDraft } from './drafts'
import { Send } from 'lucide-react'
import { useRef, useState } from 'react'
import { Upload, type FileDraft } from './Attachment'
import type { Props } from './props'

export function Composer({ state, session, home }: Props) {
  const draft = state.pending?.content ?? state.rejected
  const [body, change] = useState(()=>draft?.body ?? readDraft(home,state.roomId!))
  const [proposal,propose]=useState<{original:string;range:Range}>()
  const stale=!!proposal&&!current(state.entries,proposal.range)
  const [volatile,warn]=useState(false)
  function setBody(text:string) {
    change(text)
    if (!proposal && (type==='TEXT'||state.reply)) warn(!writeDraft(home,state.roomId!,text))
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
  const [people,choose]=useState<string[]>(state.pending?.work?.people??[])
  const [due,when]=useState('')
  const isWork = !state.reply && (type==='TASK'||type==='MEETING')
  const members = home.rooms.find(r=>r.roomId===state.roomId)?.members??[]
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
    if(stale)return
    if(proposal && type==='TEXT' && !confirm(state.title+' · 다음 메시지를 보낼까요?\n'+body))return
    const selected = cards.find(v => v.type === type)
    if (!state.reply && type !== 'TEXT' && !selected && !state.pending) return
    const version = selected?.version ?? 1
    if (!state.pending && isWork) {
      const time=new Date(due)
      if (!people.length || !Number.isFinite(time.getTime())) return
      if(window.confirm([state.title,selected?.label,body,people.join(', '),time.toLocaleString()].join('\n')))
        void session.send({type,version,body},undefined,{people,due:time.getTime()},!!proposal)
      return
    }
    if (!state.pending && !state.reply && type==='APPROVAL' && !confirm(state.title+' · 공지 게시 결재를 요청할까요?\n'+body)) return
    void session.send(state.reply ? {type:'TEXT',version:1,body} : { type, version, body }, (state.reply||type==='TEXT') && tags.length && !proposal ? tags : undefined,undefined,!!proposal)
  }}>
    {home.assist && !locked && !state.reply && !file && type==='TEXT' && !proposal && !!state.entries.length &&
      <Assistant entries={state.entries} home={home} roomId={state.roomId!} apply={(text,kind,range)=>{
        propose({original:body,range}); change(text); setType(kind); choose([]); when('')
      }} />}
    {proposal && <div className="replying">{stale?'원문 변경 · 다시 확인하세요':'제안 검토 중'}
      <button id="cancel-suggestion" type="button" disabled={locked} onClick={()=>{
        change(proposal.original);propose(undefined);setType('TEXT')
      }}>제안 취소</button>
    </div>}
    {isWork && !state.pending && <div className="replying">
      <label>{type==='TASK'?'기한':'시작'}<input required id="work-due" type="datetime-local" value={due} onChange={e=>when(e.target.value)} /></label>
      {type==='TASK'?'담당자':'참여자'}
      {members.map(id=><label key={id}><input type={type==='TASK'?'radio':'checkbox'} data-work-user={id} name="people"
        checked={people.includes(id)} onChange={e=>choose(type==='TASK'?[id]:e.target.checked?[...people,id]:people.filter(p=>p!==id))} />{id}</label>)}
    </div>}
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
    <select id="kind" aria-label="메시지 유형" value={state.reply ? 'TEXT' : type} onChange={e => {choose([]);setType(e.target.value)}} disabled={locked || !!state.reply || !!proposal}>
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
    {!!body && !locked && !proposal && type==='TEXT' && <button id="discard" type="button" onClick={()=>{setBody('');setTags([])}}>폐기</button>}
    <button id="send" type="submit" disabled={stale || state.sending || !!file || (isWork && !people.length)}><Send size={16} aria-hidden />{state.pending ? '재시도' : '보내기'}</button>
  </form>
}
