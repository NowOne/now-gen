import type { Home } from './api'

// 저장소가 막힌 탭은 메모리에서만 복구한다.
const memory=new Map<string,string>()
const scope=(home:Home)=>JSON.stringify(['chat.draft',location.pathname,home.actor.company,home.actor.user])+'/'
function key(home:Home,room:string) {
  const joined=home.receipts.find(r=>r.roomId===room)?.joinedAt
  return joined==null?'':scope(home)+JSON.stringify([room,joined])
}
export function readDraft(home:Home,room:string) {
  const id=key(home,room)
  if (!id) return ''
  try { return memory.get(id)??sessionStorage.getItem(id)??'' }
  catch { return memory.get(id)??'' }
}
export function writeDraft(home:Home,room:string,value:string) {
  const id=key(home,room)
  if (!id) return false
  if (value) memory.set(id,value)
  else memory.delete(id)
  try {
    if (value) sessionStorage.setItem(id,value)
    else sessionStorage.removeItem(id)
    return true
  } catch {
    try { sessionStorage.removeItem(id) } catch { /* 메모리만 유지 */ }
    return false
  }
}
export function clearDrafts(home:Home,keepRooms=false) {
  const prefix=scope(home)
  const keep=new Set(keepRooms?home.receipts.map(r=>key(home,r.roomId)):[])
  const purge=(id:string)=>id.startsWith(prefix)&&!keep.has(id)
  for (const id of memory.keys()) if (purge(id)) memory.delete(id)
  try { for(const id of Object.keys(sessionStorage)) if(purge(id)) sessionStorage.removeItem(id) }
  catch { /* 탭 저장소 접근 불가 */ }
}
