import {z} from 'zod'
const chord=z.enum(['','Mod+K','?','/','j','m','g','l'])
export const keys=chord.options
export const shortcuts=z.strictObject({find:chord.optional(),help:chord.optional(),focus:chord.optional()})
export type Bindings=Required<z.infer<typeof shortcuts>>
export const defaults:Bindings={find:'Mod+K',help:'?',focus:'/'}
export function conflict(bindings:Bindings){
  const used=Object.values(bindings).filter(Boolean)
  return new Set(used).size!==used.length
}
export function combine(base:Bindings,raw:unknown){
  const checked=shortcuts.safeParse(raw)
  const next={...base,...checked.data}
  return conflict(next)?base:next
}
export function loadKeys(key:string,base:Bindings) {
  try{return combine(base,JSON.parse(sessionStorage.getItem(key)??'{}'))}catch{return base}
}
export function displayKey(key:string){
  return key.replace('Mod+',/Mac|iPad|iPhone/.test(navigator.platform)?'⌘':'Ctrl+')
}

/** 창까지 전달된 키만 처리한다. 편집기와 대화상자가 키를 사용하지 않아도 배경에는 넘기지 않는다. */
export function dispatchKey(e:KeyboardEvent,map:Bindings,handlers:{find:()=>void;help:()=>void;escape:()=>void}){
  if(e.isComposing||e.defaultPrevented||e.keyCode===229||e.repeat||e.altKey||e.getModifierState('AltGraph'))return
  const target=e.target instanceof Element?e.target:null
  if(target?.closest('input,textarea,select,[contenteditable]:not([contenteditable=false]),[role=textbox],[role=combobox]')||
    document.querySelector('[role=dialog],[role=alertdialog],dialog[open]'))return
  const modified=e.metaKey||e.ctrlKey
  if(modified&&(e.ctrlKey===e.metaKey||e.shiftKey||e.key.toLowerCase()!=='k'))return
  if(!modified&&e.shiftKey&&e.key!=='?')return
  if(e.key==='Escape'){handlers.escape();return}
  const pressed=modified?'Mod+K':e.key
  if(!pressed)return
  if(pressed===map.focus){
    const active=target?.closest('[data-widget]')
    const search=(root:Element|null|undefined)=>Array.from(root?.querySelectorAll<HTMLInputElement>('input[type=search]:enabled')??[]).find(item=>item.getClientRects().length)
    const field=search(active)??search(document.querySelector('article'))
    if(!field)return
    field.focus()
  }else if(pressed===map.find)handlers.find()
  else if(pressed===map.help)handlers.help()
  else return
  e.preventDefault()
}
