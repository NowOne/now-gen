import { useEffect, useLayoutEffect, useRef, useState } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useForm } from 'react-hook-form'
import { type Row, type Screen, type Widget } from '../contracts'
import { admin, base, execute, load, request, t } from '../network/api'
import { Button, ErrorText } from '../ui'
import { useEditorMedia } from './EditorMedia'
import { BodyEditor } from './BodyEditor'
import { draftPolicy, DraftBar } from './DraftBar'
import { mayLeave, useEditGuard } from './lifecycle'
import { buildInput, editable, label, value } from './policy'
import { Preview } from './Preview'
import { VersionHistory } from './VersionHistory'
import { Publication } from './Publication'

type Props={screen:Screen;widget:Widget;row:Row;close:()=>void;done:()=>void}
type Choice={oid:string;name:string;preferred:boolean}
type Options={boards:Choice[];taxons:Choice[];boardOid?:string;taxonOids:string[]
  canReadVersions?:boolean;canRestore?:boolean;canRoute?:boolean;primaryPath?:string;canSave:boolean;canPublish:boolean;canSubmit:boolean;canReview:boolean;canReadReviews:boolean;attachmentOid?:string;publicFiles?:boolean}
type Intent='SAVE'|'SUBMIT'|'PUBLISH'

function validCanonical(text:string) {
  if(!text) return true
  try {
    const url=new URL(text)
    return /^https?:\/\/[^/]/i.test(text) && !/[\s\\#]/.test(text) && !url.username && !url.password
  } catch {return false}
}

function ids(raw:unknown):string[] {
  try {
    const parsed=JSON.parse(value(raw))
    if(Array.isArray(parsed) && parsed.every(id=>typeof id==='string')) return parsed
  } catch { /* 호환되지 않는 선택값은 제출하지 않는다. */ }
  return []
}

export function Writing(props:Props) {
  const [current,edit]=useState(props.row)
  const [published,show]=useState<Row>()
  const options=useQuery({
    queryKey:['writing',current.oid,current.draftRevOid],
    queryFn:async({signal})=>{
      const result=await execute('editorCmsContent',{oid:current.oid??null},signal)
      if(!result.item) throw Error(t('편집 권한을 확인하세요.','Check edit access.'))
      return result.item as Options
    },
    retry:false,gcTime:0,
  })
  if(published) return <Published oid={value(published.oid)} revision={value(published.liveRevOid)} done={props.done}
    resume={()=>{edit(published);show(undefined)}}/>
  if(options.isError) return <div className="dialog-body"><ErrorText error={options.error}/>
    <Button onClick={()=>options.refetch()}>{t('다시 시도','Retry')}</Button></div>
  if(!options.data) return <div className="dialog-body" role="status">{t('편집 설정 조회 중…','Loading editor…')}</div>
  return <WritingForm {...props} key={value(current.draftRevOid)} row={current} options={options.data} show={show}/>
}

function Published({oid,revision,done,resume}:{oid:string;revision:string;done:()=>void;resume:()=>void}) {
  return <div className="dialog-body grid gap-4">
    <strong role="status">{t('게시했습니다.','Published.')}</strong>
    <PublicLink oid={oid} revision={revision}/>
    <div className="flex gap-2"><Button onClick={done}>{t('목록','List')}</Button>
      <Button variant="default" onClick={resume}>{t('계속 편집','Continue editing')}</Button></div>
  </div>
}

function PublicLink({oid,revision}:{oid:string;revision:string}){
  const link=useQuery({
    queryKey:['published',oid,revision],gcTime:0,
    queryFn:async({signal})=>{
      const result=await request(admin+'/api/cms/preview/published',{method:'POST',body:JSON.stringify({oid}),signal})
      if(!result?.path) return null
      const url=new URL(result.path,location.origin)
      if(url.origin!==location.origin) throw Error(t('주소를 확인하세요.','Check the URL.'))
      return url.href
    },
  })
  const copy=useMutation({mutationFn:async()=>navigator.clipboard.writeText(link.data!)})
  return <>
    {link.data ? <div className="flex flex-wrap items-center gap-3">
      <a className="text-link" href={link.data} rel="noopener" target="_blank">{t('글 보기','View post')}</a>
      <Button onClick={()=>copy.mutate()}>{copy.isSuccess?t('주소 복사 완료','Copied'):t('주소 복사','Copy URL')}</Button>
      {copy.isError && <input readOnly value={link.data} onFocus={e=>e.target.select()}/>}
    </div> : <p>{link.isPending?t('주소 확인 중…','Checking address…'):t('사이트 설정과 게시판의 공개 경로를 확인하세요.','Check the site and board route.')}</p>}
    <ErrorText error={link.error}/>
  </>
}

function WritingForm({row,widget,screen,options,close,done,show}:Props&{options:Options;show:(row:Row)=>void}) {
  const client=useQueryClient()
  const [review,openReview]=useState(false)
  const inputs=editable(screen,widget)
  const policy=draftPolicy(screen.route,widget.entity,[...inputs,
    ...['sitePath','boardOid','taxonOids','bodyMediaOids','attachmentOid','publicFiles'].map(name=>({name,label:name,en:name,type:'InputText'}))])
  const initialBoard=options.boardOid || (!row.oid && (
    options.boards.find(b=>b.oid===row.boardOid) ?? options.boards.find(b=>b.preferred) ?? options.boards[0]
  )?.oid) || ''
  const defaults:Row={...Object.fromEntries(inputs.map(f=>[f.name,f.default??''])),...row,bodyMediaOids:'[]',cntType:row.cntType||'POST',bodyFormat:row.bodyFormat||'HTML',
    sitePath:'',boardOid:initialBoard,taxonOids:JSON.stringify(options.taxonOids),attachmentOid:options.attachmentOid??'', publicFiles:options.publicFiles?'Y':'N'}
  const {register,handleSubmit,control,watch,setValue,getValues,reset,formState:{isDirty,errors}}=useForm<Row>({
    defaultValues:defaults,shouldFocusError:false,
  })
  const media=useEditorMedia(watch(),getValues,(key,text)=>setValue(key,text,{shouldDirty:true,shouldValidate:true}),options.canSave)
  const history=useQuery({
    queryKey:['writing-reviews',row.oid],enabled:!!options.canReadReviews && !!row.oid,gcTime:0,
    queryFn:async({signal})=>(await execute('reviewsCmsContent',{cntOid:row.oid},signal)).reviews as Row[],
  })
  const type=value(watch('cntType'))
  const body=value(watch('cntBody'))
  const format=value(watch('bodyFormat'))
  const post=type==='POST'
  const board=post?value(watch('boardOid')):null
  const slug=value(watch('cntTitle')).normalize('NFC').toLowerCase().replace(/[^\p{L}\p{N}]+/gu,'-').replace(/^-|-$/g,'')
  const proposed=value(watch('sitePath'))||options.primaryPath||'/'+slug
  const changed=proposed!==options.primaryPath
  const verifyAddress=(signal?:AbortSignal)=>request(admin+'/api/cms/navigation/address',{
    method:'POST',signal,body:JSON.stringify({board,path:proposed}),
  }) as Promise<{section:string|null;available:boolean}>
  const address=useQuery({
    queryKey:['site-path',board,proposed],enabled:!!options.canRoute,gcTime:0,retry:false,
    queryFn:async({signal})=>{
      await new Promise(resolve=>setTimeout(resolve,220))
      signal.throwIfAborted()
      return verifyAddress(signal)
    },
    placeholderData:prev=>prev,
  })
  const siteUrl=address.data?.section?location.origin+base+'/site'+address.data.section+proposed:''
  const form=useRef<HTMLFormElement>(null)
  // 공개 주소가 뒤늦게 나타나면 본문이 아래로 밀린다. 초점과 선택 영역은 유지한 채 필요한 만큼만 스크롤한다.
  function revealBody() {
    form.current?.querySelector('#edit-cntBody:focus')?.scrollIntoView({block:'nearest'})
  }
  useLayoutEffect(revealBody,[siteUrl])
  const canonical=value(watch('canonicalUrl')).trim()
  const canonicalValid=validCanonical(canonical)
  const shareTitle=value(watch('seoTitle')).trim()||value(watch('cntTitle')).trim()
  const shareDescription=value(watch('seoDescription')).trim()||value(watch('cntSummary')).trim()
  const invalidPath=!/^(\/[\p{L}\p{N}._~-]+)+$/u.test(proposed)||proposed.split('/').some(p=>p==='.'||p==='..')
  const warning=invalidPath?t('슬래시로 시작하는 주소를 입력하세요.','Enter a path starting with a slash.'):
    t('이미 사용 중인 주소입니다. 다른 주소를 입력하세요.','This address is in use. Enter another path.')
  const selected=ids(watch('taxonOids'))
  useEffect(()=>{
    if(!policy?.fields.includes('bodyMediaOids')) return
    const template=document.createElement('template')
    if(format==='HTML') template.innerHTML=body
    const imageIds=Array.from(template.content.querySelectorAll('img[data-media-oid]'),el=>el.getAttribute('data-media-oid'))
    setValue('bodyMediaOids',JSON.stringify([...new Set(imageIds.filter(Boolean))]))
  },[body,format,policy?.schema,setValue])
  const [expanded,expand]=useState(false)
  const composing=useRef(false)
  const primary=post?options.canPublish:options.canSubmit
  const save=useMutation({
    retry:false,gcTime:0,
    mutationFn:async({values,intent}:{values:Row;intent:Intent})=>{
      if(!canonicalValid) throw Error(t('검색·공유 설정의 정규 URL을 확인하세요.','Check the canonical URL in sharing settings.'))
      const input=buildInput(screen,widget,values,row)
      if(row.oid && widget.operations.get) {
        const latest=(await load(widget.operations.get,{oid:row.oid})).list[0]
        if(!latest || latest.draftRevOid!==row.draftRevOid)
          throw Error(t('원본이 변경되었습니다. 입력을 유지합니다. 최신 글과 비교하세요.','Source changed. Compare with the latest version.'))
      }
      if(values.attachmentOid) input.attachmentOid=values.attachmentOid
      let path=null
      if(options.canRoute && changed) {
        const checked=await verifyAddress()
        if(checked.section) {
          if(!checked.available) throw Error(warning)
          path=proposed
        }
      }
      const result=await execute('composeCmsContent',{input,intent,path,publicFiles:values.publicFiles==='Y',
        boardOid:post && values.boardOid && values.boardOid!==options.boardOid ? values.boardOid:null,
        taxonOids:values.taxonOids!==JSON.stringify(options.taxonOids)?JSON.parse(value(values.taxonOids)):null,
      })
      const saved=result.item as Row
      if(!saved?.oid) throw Error(t('저장 결과를 확인하세요.','Check the save result.'))
      return {...input,...saved,attachmentOid:''}
    },
    onSuccess:(saved,{intent})=>{
      media.confirm()
      void client.invalidateQueries({queryKey:['records',screen.route]})
      if(intent==='PUBLISH') show(saved)
      else done()
    },
  })
  const dirty=isDirty||media.busy
  useEditGuard(dirty||save.isPending)
  const leave=()=>{if(!save.isPending && mayLeave()) close()}
  const locked=!options.canSave || save.isPending || media.busy
  register('cntBody',{validate:raw=>{
    const text=value(raw)
    if(/data\s*:[^,]{0,150};\s*base64\s*,/i.test(text)) return t('본문에서 파일 원본을 제거하세요.','Remove embedded file data.')
    if(format!=='HTML') return !!text.trim()||t('본문을 입력하세요.','Enter the body.')
    const template=document.createElement('template')
    template.innerHTML=text
    return !!template.content.textContent?.trim() || !!template.content.querySelector('img') || t('본문을 입력하세요.','Enter the body.')
  }})
  function submit(intent:Intent) {
    if(composing.current || locked) return
    void handleSubmit(values=>save.mutate({values,intent}),invalid=>{
      const key=invalid.cntTitle?'cntTitle':invalid.cntBody?'cntBody':'boardOid'
      const el=document.getElementById('edit-'+key)
      const details=el?.closest('details')
      if(details) details.open=true
      el?.focus()
    })()
  }
  const reviews=history.data??[]
  const latest=reviews.at(-1)
  const extra=(names:string[])=>inputs.filter(f=>names.includes(f.name)).map(f=>
    <label key={f.name}>{label(f)}{f.type==='Textarea'?<textarea {...register(f.name)}/>:<input {...register(f.name)}/>}</label>)
  const [wide,setWide]=useState(()=>window.matchMedia('(min-width: 820px)').matches)
  useEffect(()=>{
    const size=window.matchMedia('(min-width: 820px)')
    const adjust=()=>setWide(size.matches)
    size.addEventListener('change',adjust)
    return ()=>size.removeEventListener('change',adjust)
  },[])
  return <form ref={form} onFocus={revealBody} className="dialog-form writing" data-cm-crud="CmsContent" noValidate
    onCompositionStart={()=>{composing.current=true}} onCompositionEnd={()=>{composing.current=false}}
    onSubmit={e=>{e.preventDefault();if((e.nativeEvent as SubmitEvent).submitter) submit('SAVE')}}
    onKeyDown={e=>{
      if(e.nativeEvent.isComposing || composing.current || e.keyCode===229) return
      if(e.key==='Enter' && e.target instanceof HTMLInputElement) e.preventDefault()
    }}>
    <div className="writing-actions flex flex-wrap items-center gap-2">
      <Button disabled={save.isPending} onClick={leave}>{t('목록','List')}</Button>
      <Preview values={getValues} oid={row.oid} disabled={save.isPending||media.busy}/>
      {options.canSave && <Button type="submit" disabled={locked}>{save.isPending?t('저장 중…','Saving…'):t('저장','Save')}</Button>}
      {primary && <Button variant="default" disabled={locked} onClick={()=>submit(post?'PUBLISH':'SUBMIT')}>
        {post?t('바로 게시','Publish now'):t('검토 요청','Submit for review')}</Button>}
      {options.canReview && <Button onClick={()=>openReview(true)}>{t('승인·반려','Review')}</Button>}
      {options.canSave && (policy
        ? <DraftBar policy={policy} page={screen.route} row={row} lookup={widget.operations.get}
            control={control} setValue={setValue} held={media.held} dirty={dirty} pending={save.isPending||media.busy}/>
        : <span>{dirty?t('저장되지 않음 · 저장을 이용하세요.','Unsaved · Use Save.'):t('임시 저장 꺼짐','Drafts off')}</span>)}
      {!options.canSave && <span>{t('읽기 전용','Read only')}</span>}
    </div>
    {media.status}
    <ErrorText error={save.error}/>
    <div className="dialog-body">
      <div className="writing-layout">
        <div className="min-w-0">
          {latest?.reviewType==='REJECT' && <p className="notice">{t('반려 의견','Review feedback')} · {value(latest.feedback)}</p>}
          <label>{t('제목','Title')}
            <input id="edit-cntTitle" readOnly={locked} aria-invalid={!!errors.cntTitle}
              aria-describedby={errors.cntTitle?'title-error':undefined}
              {...register('cntTitle',{validate:v=>!value(v).trim()?t('제목을 입력하세요.','Enter a title.'):
                value(v).length<=250 || t('제목을 250자 이내로 줄이세요.','Limit the title to 250 characters.')})}/>
          </label>
          {errors.cntTitle && <p role="alert" id="title-error">{value(errors.cntTitle.message)}</p>}
          {options.canRoute && address.data?.section && <div className="grid gap-1 text-sm">
            <label>{t('대표 주소 경로','Primary path')}
              <input readOnly={locked} maxLength={300} value={proposed}
                onChange={e=>setValue('sitePath',e.target.value,{shouldDirty:true})}/>
            </label>
            <span className="break-all">{siteUrl}</span>
            {changed && !address.isFetching && !address.data.available && <p role="alert">{warning}</p>}
            {options.primaryPath && <span>{t('제목을 바꿔도 주소는 유지됩니다. 새 주소로 저장하면 이전 주소도 계속 연결됩니다.',
              'Changing the title keeps the URL. Saving a new URL keeps the old link working.')}</span>}
          </div>}
          <ErrorText error={address.error}/>
          {options.primaryPath && !!row.liveRevOid && <PublicLink oid={value(row.oid)} revision={value(row.liveRevOid)}/>}
          <BodyEditor toolsExtra={!save.isPending && media.controls} receive={save.isPending?undefined:media.receive} body={body} format={format} locked={locked} invalid={!!errors.cntBody}
            change={text=>setValue('cntBody',text,{shouldDirty:true,shouldValidate:true})}/>
          {!save.isPending && media.details}
          {errors.cntBody && <p role="alert" id="body-error">{value(errors.cntBody.message)}</p>}
        </div>
        <div className="min-w-0">
          <details open={wide}>
            <summary>{t('글 설정','Post settings')}</summary>
            <fieldset disabled={locked}>
              {inputs.filter(f=>['cntType','bodyFormat'].includes(f.name)).map(f=>
                <label key={f.name}>{label(f)}
                  <select id={'edit-'+f.name} {...register(f.name)} disabled={!!row.oid && f.name==='cntType'}>
                    {f.choices?.map(c=><option key={c.value} value={c.value}>{t(c.label,c.en)}</option>)}
                  </select>
                </label>)}
              {post && !!options.boards.length && <label>{t('게시판','Board')}
                <select id="edit-boardOid" {...register('boardOid')}>
                  {!initialBoard && <option value="">{t('선택 안 함','Unassigned')}</option>}
                  {options.boards.map(b=><option key={b.oid} value={b.oid}>{b.name}</option>)}
                </select>
              </label>}
              {!!options.taxons.length && <fieldset>
                <legend>{t('분류','Categories')}</legend>
                {options.taxons.map(c=><label key={c.oid} className="writing-choice">
                  <input type="checkbox" checked={selected.includes(c.oid)} onChange={e=>setValue('taxonOids',
                    JSON.stringify(e.target.checked?[...selected,c.oid]:selected.filter(id=>id!==c.oid)),{shouldDirty:true})}/>{c.name}
                </label>)}
              </fieldset>}
              {media.settings}
              {extra(['cntSummary'])}
            </fieldset>
          </details>
          <details><summary>{t('검색·공유 고급 설정 (SEO)','Advanced search and sharing (SEO)')}</summary>
            <fieldset disabled={locked}>
              <p>{t('비워 두면 글 제목, 요약과 대표 주소를 사용합니다.','Leave blank to use the title, summary and primary URL.')}</p>
              {extra(['seoTitle','seoDescription','canonicalUrl','robots','metaJson'])}
              {!canonicalValid && <p role="alert">{t('http 또는 https 전체 주소를 입력하세요.','Enter a full HTTP or HTTPS URL.')}</p>}
              <section aria-label={t('공유 미리보기','Sharing preview')} className="grid gap-2 rounded border p-3 break-words">
                <h4>{t('공유 미리보기','Sharing preview')}</h4>
                {media.sharing}
                <small className="break-all">{canonicalValid && canonical || siteUrl}</small>
                <strong>{shareTitle}</strong>
                <p>{shareDescription}</p>
              </section>
            </fieldset>
          </details>
        </div>
        <details className="col-span-full min-w-0" onToggle={e=>expand(e.currentTarget.open)}>
          <summary>{t('변경 이력','History')}</summary>
          <fieldset disabled={locked}>{extra(['changeNote'])}</fieldset>
          <ErrorText error={history.error}/>
          {expanded && !!row.oid && options.canReadVersions &&
            <VersionHistory row={row} canRestore={!!options.canRestore}
              dirty={dirty} busy={save.isPending || media.busy} done={done}/>}
          {reviews.map(r=><p key={value(r.oid)}>{value(r.reviewType)} · {value(r.feedback)}</p>)}
        </details>
      </div>
      <div className="flex gap-2 mt-4">
        {dirty && <Button disabled={locked} onClick={()=>{reset();media.reset();save.reset()}}>{t('원래대로','Reset')}</Button>}
        <Button disabled={save.isPending} onClick={leave}>{t('취소','Cancel')}</Button>
      </div>
    </div>
    {review && <Publication oid={value(row.oid)} close={()=>openReview(false)} done={done}/>}
  </form>
}
