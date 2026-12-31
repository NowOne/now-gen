import { useLayoutEffect, useRef, useState } from 'react'
import {thumb} from './EditorMedia'
import { Button } from '../ui'
import { t } from '../network/api'

// 원본 문자열은 실제 편집 전까지 폼에 그대로 둔다. 편집 DOM에는 허용한 요소만 새로 만든다.
const allowed = new Set('h2 h3 p div br strong b i em u s ol ul li a blockquote aside table thead tbody tr th td figure figcaption hr pre code span img'.split(' '))
const safeLink = /^(https?:\/\/[^\s\\]+|\/(?!\/)[^\s\\]*)$/i
function display(html:string) {
  const inert=document.createElement('template')
  inert.innerHTML=html
  function copy(source:Node):Node {
    if(source.nodeType===Node.TEXT_NODE) return document.createTextNode(source.textContent??'')
    const name=source.nodeName.toLowerCase()
    if(['script','style','iframe','object','svg','math'].includes(name)) return document.createDocumentFragment()
    const node=allowed.has(name)?document.createElement(name):document.createDocumentFragment()
    if(node instanceof HTMLAnchorElement) {
      const href=(source as Element).getAttribute('href')??''
      if(safeLink.test(href)) node.setAttribute('href',href)
    }
    if(node instanceof HTMLImageElement) {
      const original=source as Element
      const src=original.getAttribute('src')??''
      if(/^data:image\/(png|jpeg|webp);base64,[a-z0-9+/=]+$/i.test(src)) node.src=src
      for(const key of ['alt','data-media-oid','width']) if(original.hasAttribute(key)) node.setAttribute(key,original.getAttribute(key)!)
      if(node.dataset.mediaOid && /^[a-zA-Z0-9_-]{1,50}$/.test(node.dataset.mediaOid)) node.src=thumb(node.dataset.mediaOid)
      if(original.classList.contains('cover')) node.className='cover'
    }
    for(const child of source.childNodes) node.appendChild(copy(child))
    return node
  }
  return copy(inert.content)
}

function sourceHtml(el:HTMLElement) {
  const copy=el.cloneNode(true) as HTMLElement
  copy.querySelectorAll('img[data-media-oid]').forEach(img=>img.removeAttribute('src'))
  return copy.innerHTML
}

export function BodyEditor({format,body,change,invalid,locked,toolsExtra,receive}:{
  toolsExtra?:React.ReactNode;receive?:(files:File[])=>void
  format:string;body:string;change:(text:string)=>void;invalid:boolean;locked:boolean
}) {
  const [source,setSource]=useState(false)
  const [warning,warn]=useState('')
  const area=useRef<HTMLDivElement>(null)
  const rich=format==='HTML' && !source
  useLayoutEffect(()=>{
    const el=area.current
    if(el && sourceHtml(el)!==body) el.replaceChildren(display(body))
  },[rich,body])
  function command(name:string,arg?:string) {
    const el=area.current
    if(!el || locked) return
    el.focus()
    if(name==='createLink') {
      const href=prompt(t('링크 주소 (https:// 또는 /로 시작)','Link URL'))?.trim()
      if(!href) return
      if(!safeLink.test(href)) return warn(t('웹 주소 또는 사이트 경로를 입력하세요.','Enter a web address or site path.'))
      if(window.getSelection()?.isCollapsed) return warn(t('연결할 문구를 먼저 선택하세요.','Select text first.'))
      warn('')
      document.execCommand(name,false,href)
      return
    }
    warn('')
    document.execCommand(name,false,arg)
  }
  const tools=[
    [t('소제목','Heading'),'formatBlock','h2'],[t('문단','Paragraph'),'formatBlock','p'],
    [t('강조','Bold'),'bold'],[t('글머리 기호 목록','Bulleted list'),'insertUnorderedList'],[t('번호 목록','Numbered list'),'insertOrderedList'],
    [t('링크','Link'),'createLink'],[t('표','Table'),'insertHTML','<table><tbody><tr><td><br></td><td><br></td></tr><tr><td><br></td><td><br></td></tr></tbody></table><p><br></p>'],
    [t('구분선','Divider'),'insertHorizontalRule'],[t('실행 취소','Undo'),'undo'],[t('다시 실행','Redo'),'redo'],
  ]
  return <div className="writing-body">
    <div className="flex flex-wrap items-center gap-1">
      <strong id="body-label">{t('본문','Body')}</strong>
      {rich && !locked && tools.map(([label,name,arg])=>
        <Button key={label} variant="ghost" onMouseDown={e=>e.preventDefault()} onClick={()=>command(name,arg)}>{label}</Button>)}
      {toolsExtra}
      {format==='HTML' && <Button className="ml-auto" onClick={()=>setSource(!source)}>
        {source?t('서식 편집','Visual editor'):t('HTML 원문','HTML source')}
      </Button>}
    </div>
    {warning && <p role="alert">{warning}</p>}
    {rich ? <div ref={area} id="edit-cntBody" role="textbox" aria-multiline="true" aria-labelledby="body-label"
      aria-invalid={invalid} aria-describedby={invalid?'body-error':undefined} contentEditable={!locked}
      onDragOver={e=>e.preventDefault()} onDrop={e=>{e.preventDefault();if(!locked)receive?.(Array.from(e.dataTransfer.files))}} onPaste={e=>{
        e.preventDefault()
        if(e.clipboardData.files.length) {
          if(!locked)receive?.(Array.from(e.clipboardData.files))
          return
        }
        document.execCommand('insertText',false,e.clipboardData.getData('text/plain'))
      }} onInput={e=>change(sourceHtml(e.currentTarget))}/>
      : <textarea id="edit-cntBody" aria-labelledby="body-label" aria-invalid={invalid} aria-describedby={invalid?'body-error':undefined}
        readOnly={locked} value={body} onChange={e=>change(e.target.value)}/>}
  </div>
}
