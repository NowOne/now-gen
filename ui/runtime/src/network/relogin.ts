import { captureInput, currentScope, memory, sameScope } from '../domain/recovery'

let previousGeneration: string|undefined
let expiry: number|undefined

// 토큰은 보관하지 않는다. 재로그인 판별에는 서버가 내려준 공개 세대 식별자만 사용한다.
export function rememberGeneration(generation:string) {
  previousGeneration=generation
}
export function suspendInput() {
  memory.clear()
  if (!previousGeneration) return
  window.dispatchEvent(new Event(captureInput))
  clearTimeout(expiry)
  if (memory.pending()) expiry=window.setTimeout(()=>memory.clear(),300000)
}

function menu(doc:Document) {
  return JSON.stringify([...doc.querySelectorAll('#allowed a[href]')].map(a=>a.getAttribute('href')).sort())
}
const checkedProperties=['companyFormats','clientFormats','solutionViews','companyViews','clientViews','roleViews','draftPolicy','attachments','notices','studioAi']
const metadata=['_csrf','_csrf_header']

// 기존 탭이 다시 인증된 경우에도 화면 권한과 정책이 그대로인지 서버의 최신 응답으로 확인한다.
export async function confirmLogin(admin:string,route:string,view:string) {
  if(!previousGeneration || memory.pending()!==route || !/^[a-zA-Z0-9_-]+$/.test(route)) return false
  const init:RequestInit={credentials:'same-origin',cache:'no-store',redirect:'error',signal:AbortSignal.timeout(10000)}
  const check=async()=>{
    const response=await fetch(admin+'/api/session?page='+encodeURIComponent(route),{
      ...init,headers:{'X-Requested-With':'XMLHttpRequest'},
    })
    if(!response.ok) return
    const {owner,clientOid,generation}=await response.json()
    const scope=currentScope(document)
    const prefix=scope.user+':'+scope.company+':'
    if (!generation || previousGeneration===generation) return
    if (typeof owner!=='string'||!owner.startsWith(prefix)||!/^\d+$/.test(owner.slice(prefix.length))||clientOid!==scope.client) {
      memory.clear()
      return
    }
    return generation
  }
  const generation=await check()
  if(!generation) return false
  const source=await fetch(admin+'/'+route,init)
  if(!source.ok || !source.headers.get('Content-Type')?.includes('text/html')) return false
  const live=new DOMParser().parseFromString(await source.text(),'text/html')
  const mount=live.querySelector<HTMLElement>('.now-a2ui')
  const scope=currentScope(live)
  const server=document.getElementById('server-val-id')
  const current=live.getElementById('server-val-id')
  if (!sameScope(scope,currentScope(document)) || !server || !current ||
    mount?.dataset.view!==view || mount.dataset.readOnly==='true' || mount.dataset.savedPage ||
    current.dataset.checkGqlEnc!==server.dataset.checkGqlEnc ||
    menu(document)!==menu(live) ||
    checkedProperties.some(key=>live.documentElement.dataset[key]!==document.documentElement.dataset[key])) {
    memory.clear()
    return false
  }
  const tokens=metadata.map(name=>{
    const selector='meta[name="'+name+'"]'
    return {meta:document.querySelector<HTMLMetaElement>(selector),fresh:live.querySelector<HTMLMetaElement>(selector)?.content}
  })
  if(tokens.some(pair=>!pair.meta||!pair.fresh) || await check()!==generation || !memory.authorize(scope)) return false
  for(const {meta,fresh} of tokens) meta!.content=fresh!
  for(const key of ['tabId','user','spubk']) {
    if (current.dataset[key]===undefined) delete server.dataset[key]
    else server.dataset[key]=current.dataset[key]
  }
  rememberGeneration(generation)
  return true
}
