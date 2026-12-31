import {useEffect,useRef,useState} from 'react'
import {useQuery} from '@tanstack/react-query'
import type {Row} from '../contracts'
import {admin,base,request,t} from '../network/api'
import {uploadAttachment} from '../network/attachments'
import {Button,ErrorText} from '../ui'
import {value} from './policy'

const endpoint=admin+'/api/cms/media'
export const thumb=(id:string)=>endpoint+'/'+encodeURIComponent(id)+'/thumb'
type Info={id:string;name:string;size:number;image:boolean;temporary:boolean}
type Target='body'|'cover'|'file'|number
type Job={file:File;group:string;item:string;target:Target}
const size=(bytes:number)=>bytes.toLocaleString()+' B'
const accept='image/png,image/jpeg,image/gif,image/webp'
const valid=(id:string)=>/^[a-zA-Z0-9_-]{1,50}$/.test(id)

function fragment(html:string) {
  const template=document.createElement('template')
  template.innerHTML=html
  return template
}
function images(template:HTMLTemplateElement) {
  return Array.from(template.content.querySelectorAll<HTMLImageElement>('img[data-media-oid]'))
}
function Selected({id}:{id:string}) {
  const info=useQuery<Info>({queryKey:['selected-media',id],gcTime:0,retry:false,
    queryFn:({signal})=>request(endpoint+'/'+encodeURIComponent(id),{signal,cache:'no-store'})})
  if(info.isError) return <span role="alert">{t('파일 권한을 확인하거나 다시 선택하세요.','Check access or reselect the file.')}</span>
  return info.data?<span>{info.data.name} · {size(info.data.size)} · {info.data.temporary?t('업로드 완료','Uploaded'):t('연결됨','Linked')}</span>:<span>{t('파일 확인 중…','Checking file…')}</span>
}

export function useEditorMedia(current:Row, get:()=>Row, change:(key:string,text:string)=>void, allowed:boolean) {
  const enabled=allowed && document.documentElement.dataset.attachments==='true'
  const [job,setJob]=useState<Job>()
  const [failure,error]=useState('')
  const [library,browse]=useState(false)
  const [name,search]=useState('')
  const [target,choose]=useState<Target>('body')
  const picker=useRef<HTMLInputElement>(null)
  const attachment=useRef<HTMLInputElement>(null)
  const abort=useRef<AbortController|null>(null)
  const retry=useRef<Job[]>([])
  const pending=useRef(new Map<string,Job>())
  const selection=useQuery<Info[]>({queryKey:['editor-images',name],enabled:enabled&&library,gcTime:0,retry:false,
    queryFn:({signal})=>request(endpoint+'?name='+encodeURIComponent(name),{signal,cache:'no-store'})})
  const cover=value(current.ogImageMediaOid)
  const file=value(current.attachmentOid)
  const html=current.bodyFormat==='HTML'
  const pictures=enabled && html ? images(fragment(value(current.cntBody))) : []
  function clean() {
    abort.current?.abort()
    abort.current=null
    for(const entry of pending.current.values()) {
      void request(base+'/api/upload/'+entry.item+'?fileOid='+entry.group,{method:'DELETE',keepalive:true}).catch(()=>undefined)
    }
    pending.current.clear()
    retry.current=[]
  }
  useEffect(()=>clean,[])
  function reset() {
    clean()
    setJob(undefined)
    error('')
    browse(false)
    if(attachment.current) attachment.current.value=''
  }
  function edit(index:number,fn:(image:HTMLImageElement)=>void) {
    const template=fragment(value(get().cntBody))
    const image=images(template)[index]
    if(image) {
      fn(image)
      change('cntBody',template.innerHTML)
    }
  }
  function insert(where:Target,id:string,label:string) {
    if(!valid(id)) throw Error('Invalid file reference')
    if(where==='cover') change('ogImageMediaOid',id)
    else if(where==='file') change('attachmentOid',id)
    else if(typeof where==='number') edit(where,img=>{img.dataset.mediaOid=id;img.removeAttribute('src')})
    else {
      const image=document.createElement('img')
      image.dataset.mediaOid=id
      image.alt=label
      image.width=640
      change('cntBody',value(get().cntBody)+'<p>'+image.outerHTML+'</p><p><br></p>')
    }
  }
  async function upload(jobs:Job[]) {
    if(!enabled || abort.current) return
    const controller=new AbortController()
    abort.current=controller
    error('')
    for(const entry of jobs) {
      setJob(entry)
      pending.current.set(entry.group,entry)
      try {
        await uploadAttachment(entry.file,entry.group,entry.item,controller.signal)
        const info:Info=await request(endpoint+'/'+entry.group,{signal:controller.signal})
        if(controller.signal.aborted) return
        if(entry.target!=='file' && !info.image) throw Error(t('지원되는 이미지 파일을 선택하세요.','Select a supported image.'))
        insert(entry.target,entry.group,info.name)
      } catch(e) {
        if(!controller.signal.aborted) {
          retry.current=jobs.slice(jobs.indexOf(entry))
          abort.current=null
          error(e instanceof Error?e.message:t('업로드 실패','Upload failed'))
        }
        return
      }
    }
    abort.current=null
    retry.current=[]
    setJob(undefined)
  }
  function pick(where:Target,files:File[]) {
    if(!files.length) return
    void upload(files.map(file=>({target:where,file,group:crypto.randomUUID(),item:crypto.randomUUID()})))
  }
  function open(where:Target) {
    choose(where)
    if(picker.current) {
      picker.current.multiple=where==='body'
      picker.current.value=''
      picker.current.click()
    }
  }
  const controls=enabled && <>
    <input hidden ref={picker} type="file" accept={accept} onChange={e=>pick(target,Array.from(e.target.files??[]))}/>
    {html && <Button disabled={!!job} onClick={()=>open('body')}>{t('본문 이미지','Insert images')}</Button>}
    <Button disabled={!!job} onClick={()=>browse(!library)}>{t('기존 이미지','Image library')}</Button>
    {library && <div className="editor-library">
      <label>{t('파일명 검색','Find by name')}<input value={name} onChange={e=>search(e.target.value)}/></label>
      <ErrorText error={selection.error}/>
      {selection.data?.map(item=><div className="editor-image" key={item.id}>
        <img src={thumb(item.id)} alt={item.name}/>
        <span>{item.name}</span>
        {html && <Button onClick={()=>insert('body',item.id,item.name)}>{t('본문에 넣기','Insert')}</Button>}
        <Button onClick={()=>insert('cover',item.id,item.name)}>{t('대표로 지정','Set cover')}</Button>
      </div>)}
    </div>}
  </>
  const status=job && <div role={failure?'alert':'status'}>
    {job.file.name} · {size(job.file.size)} · {failure || t('업로드 중…','Uploading…')}
    {failure && <Button onClick={()=>upload(retry.current)}>{t('업로드 재시도','Retry upload')}</Button>}
    <Button onClick={()=>{abort.current?.abort();abort.current=null;retry.current=[];setJob(undefined);error('')
      if(job.target==='file' && attachment.current) attachment.current.value=''
      void request(base+'/api/upload/'+job.item+'?fileOid='+job.group,{method:'DELETE'}).catch(()=>undefined)
      pending.current.delete(job.group)
    }}>{t('업로드 취소','Cancel upload')}</Button>
  </div>
  const settings=enabled && <>
    <Button disabled={!!job} onClick={()=>open('cover')}>{cover?t('대표 이미지 교체','Replace cover'):t('대표 이미지 선택','Choose cover')}</Button>
    {cover && valid(cover) && <div className="editor-image">
      <img src={thumb(cover)} alt={t('대표 이미지','Cover')}/><Selected id={cover}/>
      <Button onClick={()=>change('ogImageMediaOid','')}>{t('대표 이미지 제거','Remove cover')}</Button>
    </div>}
    <label>{t('첨부 파일','Attachment')}<input type="file" ref={attachment} disabled={!!job}
      onChange={e=>pick('file',Array.from(e.target.files??[]))}/></label>
    {file && valid(file) && <div><Selected id={file}/>
      <Button onClick={()=>{change('attachmentOid','');if(attachment.current) attachment.current.value=''}}>{t('첨부 제거','Remove attachment')}</Button></div>}
    {(file || cover || pictures.length>0) && <small>
      {t('글이나 초안에서 사용하는 원본은 삭제할 수 없습니다. 제거하면 이 글에서만 연결이 해제됩니다.',
        'Files used by posts or drafts are protected. Removing a file here only detaches it from this post.')}
    </small>}
    <label className="writing-choice"><input type="checkbox" checked={current.publicFiles==='Y'}
      onChange={e=>change('publicFiles',e.target.checked?'Y':'N')}/>{t('게시 시 이미지와 첨부 공개 허용','Allow public access when published')}</label>
  </>
  const details=pictures.map((img,index)=><div className="editor-image" key={index}>
    <img src={thumb(img.dataset.mediaOid!)} alt=""/>
    <label>{t('대체 텍스트','Alternative text')}<input value={img.alt} onChange={e=>edit(index,i=>{i.alt=e.target.value})}/></label>
    <label>{t('표시 너비(px)','Width (px)')}<input type="number" min={1} max={4096} value={img.getAttribute('width')??''}
      onChange={e=>edit(index,i=>{if(!e.target.value)i.removeAttribute('width');else i.width=Math.max(1,Math.min(4096,+e.target.value))})}/></label>
    <Button disabled={!!job} onClick={()=>open(index)}>{t('이미지 교체','Replace image')}</Button>
    <Button onClick={()=>edit(index,i=>i.remove())}>{t('이미지 제거','Remove image')}</Button>
  </div>)
  const sharing=enabled && <>
    {cover && valid(cover) && current.publicFiles==='Y' && <img className="w-full rounded object-cover" src={thumb(cover)} alt={t('공유 이미지','Sharing image')}/>}
    {cover && current.publicFiles!=='Y' && <small>{t('글 설정에서 공개를 허용해야 공유 이미지가 표시됩니다.','Allow public files in post settings to share this image.')}</small>}
    <Button disabled={!!job} onClick={()=>open('cover')}>{t('공유용 대표 이미지 선택','Choose sharing cover')}</Button>
  </>
  return {controls,status,settings,details,sharing,reset,busy:!!job,receive:enabled && html?(files:File[])=>pick('body',files):undefined,
    held:(values:Record<string,string>)=>{
      for(const id of pending.current.keys()) if(values.attachmentOid===id || values.ogImageMediaOid===id ||
        values.bodyMediaOids?.includes(JSON.stringify(id))) pending.current.delete(id)
    },
    confirm:()=>{for(const key of [cover,file,...pictures.map(i=>i.dataset.mediaOid!)]) pending.current.delete(key)}}
}
