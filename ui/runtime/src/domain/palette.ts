import { operations } from '../contracts'
import { admin,request } from '../network/api'
import { currentScope } from './recovery'

const entries=new WeakMap<HTMLButtonElement,{access:string;label:string}>()
export type Choice={button:HTMLButtonElement;access:string;label:string}
export function registerCommand(operation:string,label:string) {
  // 번들에 등록한 단일 작업에서만 실제 GraphQL 접근 경로를 얻는다.
  const match=operations[operation]?.match(/^(query|mutation)\s+\w+[^{]*\{\s*(\w+)\s*\{\s*(?:\w+\s*:\s*)?(\w+)/)
  const path=match?'GQL:'+match[2][0].toUpperCase()+match[2].slice(1)+(match[1]==='query'?'Query':'Mutation')+'.'+match[3]:''
  const access=operation==='INBOX'?'INBOX':path
  return (button:HTMLButtonElement|null)=>{
    if(button&&access){
      entries.set(button,{access,label})
      return ()=>{entries.delete(button)}
    }
  }
}

function eligible() {
  return Array.from(document.querySelectorAll<HTMLButtonElement>('article button:enabled')).flatMap(button=>{
    const entry=entries.get(button)
    return entry&&button.getClientRects().length&&!button.closest('[aria-busy=true]')?[{button,...entry}]:[]
  })
}

export async function commandsFor(route:string,owner:string,signal:AbortSignal) {
  const options=eligible()
  if(!options.length||!route)return []
  const body=new URLSearchParams({path:route==='index'?'/adm':'/adm/'+route})
  for(const access of new Set(options.map(item=>item.access)))body.append('access',access)
  const grants=await request(admin+'/api/a2ui/commands',{method:'POST',body,cache:'no-store',signal})
  signal.throwIfAborted()
  if(!Array.isArray(grants)||JSON.stringify(currentScope(document))!==owner)return []
  return options.filter(option=>grants.includes(option.access)&&option.button.isConnected&&!option.button.disabled)
}
