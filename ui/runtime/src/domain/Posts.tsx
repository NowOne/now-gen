import { isPublicBoard } from './BoardAccess'
import { useState, type ReactNode } from 'react'
import { useMutation, useQuery } from '@tanstack/react-query'
import { CmGrid } from '../Grid'
import type { Row, Widget } from '../contracts'
import { execute, load, regionalLocale, timeZone, t } from '../network/api'
import { Button, ErrorText, Modal } from '../ui'
import { formatInstant } from './preferences'
import { value } from './policy'
import type { State } from './Publication'

type Page = {
  list: Row[]
  totalCount: number
  canAdd: boolean
  canEdit: boolean
  canGet: boolean
  canRemove: boolean
  canReadTrash: boolean
  canRecover: boolean
  canPublish: boolean
  canReadBoards: boolean
  histories: string[]
}
export async function posts(filters: Row, page: number, size: number, signal: AbortSignal) {
  const {title='',board='',view='',kind=''} = filters
  const { result } = await execute('listCmsPosts',{ title,board,view,kind,page,size },signal)
  const data = result as Page
  return {list:data.list,total:Number(data.totalCount),rights:data}
}

const views = [
  ['', '전체','All'], ['DRAFT','작성 중','Drafts'], ['REVIEW','검토 중','In review'],
  ['SCHEDULED','예약','Scheduled'], ['PUBLISHED','발행','Published'], ['TRASH','휴지통','Trash'],
]
type Props = {
  draft: Row
  setDraft: (row:Row)=>void
  apply: (row:Row)=>void
  rights?: Page
}
export function PostFilters({draft,setDraft,apply,rights}:Props) {
  const boards = useQuery({
    queryKey:['picker','postBoards'],
    enabled: !!rights?.canReadBoards,
    queryFn:({signal})=>load('listCmsBoard', {searchParam:{columnList:[{column:'itemStatus',keyword:'ENABLED',opType:'EQUAL'}]}},signal),
  })
  function filter(next:Row) {
    setDraft(next)
    apply(next)
  }
  return <>
    <form className="filters" onSubmit={e=>{e.preventDefault();apply(draft)}}>
      <label>{t('제목','Title')}<input type="search" maxLength={500} value={value(draft.title)}
        onChange={e=>setDraft({...draft,title:e.target.value})}/></label>
      {rights?.canReadBoards && <label>{t('게시판','Board')}
        <select value={value(draft.board)} onChange={e=>filter({...draft,board:e.target.value})}>
          <option value="">{t('전체','All')}</option>
          {boards.data?.list.filter(isPublicBoard).map(b=><option key={value(b.oid)} value={value(b.oid)}>{value(b.boardName)}</option>)}
        </select>
      </label>}
      <label>{t('종류','Type')}
        <select value={value(draft.kind)} onChange={e=>filter({...draft,kind:e.target.value})}>
          <option value="">{t('전체','All')}</option>
          <option value="POST">{t('글','Posts')}</option>
          <option value="PAGE">{t('페이지','Pages')}</option>
          <option value="DOC">{t('문서','Documents')}</option>
        </select>
      </label>
      <Button type="submit">{t('검색','Search')}</Button>
      <Button onClick={()=>filter({})}>{t('초기화','Reset')}</Button>
    </form>
    <ErrorText error={boards.error}/>
    <div className="flex flex-wrap gap-2 p-3" role="group" aria-label={t('발행 상태','Publication status')}>
      {views.map(([key,ko,en])=>{
        if (key==='TRASH' && !rights?.canReadTrash) return null
        if (!rights?.canPublish && ['PUBLISHED','SCHEDULED'].includes(key)) return null
        const active = value(draft.view)===key
        return <Button key={key} aria-pressed={active} variant={active?'default':'outline'}
          onClick={()=>filter({...draft,view:key})}>{t(ko,en)}</Button>
      })}
    </div>
  </>
}

const date = (time:unknown) => time ? formatInstant(Number(time),regionalLocale,timeZone) : '—'
function Status({state,trash}:{state?:State;trash:boolean}) {
  if(trash) return <span>{t('휴지통','Trash')}</span>
  if(!state) return '—'
  const live = state.liveRevOid
  const review = state.cntStatus==='REVIEW'
  const event = state.event
  return <div className="grid gap-1">
    {live && <strong style={{color:'var(--positive)'}}>
      {live!==state.draftRevOid ? t('발행됨 · 수정본 있음','Published · Changes pending') : t('발행됨','Published')}
    </strong>}
    {review ? <strong className="text-accent">{t('검토 중','In review')}</strong>
      : !live && <strong className="text-accent">{t('작성 중','Draft')}</strong>}
    {event && <span className="text-accent">{t('예약','Scheduled')} · {date(event.scheduledTime)} ({timeZone})</span>}
    {event?.errorMessage && <span role="alert">{event.errorMessage}</span>}
  </div>
}

type GridProps = {
  rows:Row[]
  widget:Widget
  route:string
  edit:(row:Row)=>void
  publication:(row:Row)=>void
  tools:(row:Row)=>ReactNode
  trash:boolean
  writable:boolean
  rights?:Page
  done:(message:string)=>void
}
export function PostGrid({rows,widget,route,edit,publication,tools,trash,writable,rights,done}:GridProps) {
  const [confirm,ask] = useState<{row:Row;mode:'stop'|'trash'|'recover'}>()
  const action = useMutation({
    mutationFn:async ({name,vars,message}:{name:string;vars:Row;message:string})=>{
      if (!(await execute(name,vars)).item) throw Error(t('처리 결과를 확인하세요.','Check the result.'))
      return message
    },
    onSuccess:message=>{ask(undefined);done(message)},
  })
  const labels = [t('제목','Title'),t('작성자','Author'),t('게시판','Board'),t('발행 상태','Status'),t('수정일','Modified'),t('작업','Actions')]
  const canEdit = writable && rights?.canEdit && !trash
  return <div className="post-list">
    {!confirm && <ErrorText error={action.error}/>}
    <CmGrid route={route} kind={widget.kind} columns={labels.map(label=>({title:label,label}))}
      rows={rows.map(row=>{
        const state = row.publication as State | undefined
        const title = value(row.cntTitle) || t('제목 없음','Untitled')
        const oid = value(row.oid)
        return {oid,open:()=>{},cells:[
          canEdit ? <button className="text-link" onClick={()=>edit(row)}>{title}</button> : title,
          value(row.authorName)||t('이름 없음','Unknown'),
          (row.boardNames as string[]|undefined)?.join(', ') || '—',
          <Status state={state} trash={trash}/>,
          date(row.updateTime),
          <fieldset className="flex flex-wrap gap-1" disabled={action.isPending}>
            {canEdit && <Button onClick={()=>edit(row)}>{t('수정','Edit')}</Button>}
            {writable && !trash && <>
              {rights?.canPublish && state?.draftRevOid && state.draftRevOid!==state.liveRevOid && !state.event &&
                <Button onClick={()=>publication(row)}>{t('예약·발행 관리','Schedule and publish')}</Button>}
              {state?.canRetry && <Button onClick={()=>action.mutate({name:'requeueCmsContentPubEvent',vars:{oid:state.event?.oid},
                message:t('예약 발행을 다시 요청했습니다.','Retry queued.')})}>{t('다시 시도','Retry')}</Button>}
              {state?.canCancel && <Button title={t('예약만 취소하고 현재 공개본은 유지합니다.','Keep the current publication.')} onClick={()=>action.mutate({name:'cancelCmsContentPubEvent',vars:{oid:state.event?.oid},
                message:t('예약을 취소했습니다. 현재 공개본은 유지됩니다.','Schedule canceled. Publication unchanged.')})}>{t('예약 취소','Cancel schedule')}</Button>}
              {state?.canStop && <Button onClick={()=>ask({row,mode:'stop'})}>{t('게시 중단','Unpublish')}</Button>}
              {rights?.canRemove && <Button onClick={()=>ask({row,mode:'trash'})}>{t('휴지통으로 이동','Move to trash')}</Button>}
            </>}
            {trash && writable && rights?.canRecover && <Button onClick={()=>ask({row,mode:'recover'})}>{t('비공개로 복구','Recover privately')}</Button>}
            {!trash && tools(row)}
          </fieldset>
        ]}
      })}/>
    {confirm && <Modal title={value(confirm.row.cntTitle)} close={()=>{if(!action.isPending){action.reset();ask(undefined)}}}>
      <p>{confirm.mode==='stop' ? t('공개 접근을 차단하고 작업본과 이력은 유지합니다.','Remove public access and keep drafts and history.')
        : confirm.mode==='recover' ? t('비공개 초안으로 복구합니다. 이전 예약은 재개되지 않습니다. 방문자에게 보이려면 별도로 게시하거나 검토를 요청하세요.','Restore a private draft without resuming schedules. Publish or submit it for review separately.')
        : t('게시가 중단되고 목록·검색·기존 주소에서 사라집니다. 발행 예약은 취소되며 이력은 휴지통에 보관됩니다.','Publication stops. The post leaves lists, search and direct URLs. Schedules are cancelled and history is kept.')}</p>
      {confirm.mode==='stop' && (confirm.row.publication as State).event &&
        <p>{t('기존 예약은 유지됩니다. 다음 발행도 막으려면 예약을 별도로 취소하세요.', 'Cancel the next schedule separately.')}</p>}
      <ErrorText error={action.error}/>
      <Button variant={confirm.mode==='recover'?'default':'danger'} disabled={action.isPending} onClick={()=>{
        const {oid,draftRevOid,updateTime}=confirm.row
        if(confirm.mode==='stop') action.mutate({name:'stopPublicationCmsContent',vars:{oid,liveRevOid:(confirm.row.publication as State).liveRevOid},message:t('게시를 중단했습니다.','Unpublished.')})
        else if(confirm.mode==='trash') action.mutate({name:'trashCmsContent',vars:{oid,draftRevOid,updateTime},message:t('휴지통으로 이동했습니다.','Moved to trash.')})
        else action.mutate({name:'recoverCmsContent',vars:{oid,draftRevOid,updateTime},message:t('비공개 초안으로 복구했습니다. 작성 중에서 확인하세요.','Private draft restored. See Drafts.')})
      }}>
        {confirm.mode==='stop'?t('중단 확정','Confirm'):confirm.mode==='recover'?t('복구 확정','Confirm recovery'):t('이동 확정','Confirm')}
      </Button>
    </Modal>}
  </div>
}

export async function copyPost(oid:unknown) {
  const {item} = await execute('getCmsContent',{oid})
  if (!item) throw Error(t('원본을 찾을 수 없습니다.','Source unavailable.'))
  const {cntTitle,cntSummary,cntType,bodyFormat,cntBody} = item as Row
  return {cntTitle,cntSummary,cntType,bodyFormat,cntBody}
}
