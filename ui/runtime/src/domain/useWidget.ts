import {keepUntil,retention} from './widgetFailure'
import {WidgetDenied,ScopeChanged,type BoardAccess} from './widgetData'
import {AccessError,backgroundRead} from '../network/api'
import {useEffect,useRef,useState} from 'react'
import {RefreshClock,refreshPlan} from './widgetRefresh'
import {readWidget} from './widgetData'
import type {RecoveryScope} from './recovery'
import type {WidgetTemplate} from './widgetCatalog'

type Data=Awaited<ReturnType<typeof readWidget>>
type State={data?:Data;last?:number;error?:boolean;paused?:boolean;loading?:boolean}
export function useWidget(scope:RecoveryScope,item:WidgetTemplate,query:string,access:BoardAccess){
  const container=useRef<HTMLElement>(null)
  const [state,update]=useState<State>({})
  const manual=useRef(()=>{})
  useEffect(()=>{
    const clock=new RefreshClock(item.refresh??refreshPlan.parse({}))
    const controller=new AbortController()
    const {signal}=controller
    let timer:number|undefined
    let expiry:number|undefined
    let visible=false
    let manualPending=false
    function schedule(){
      clearTimeout(timer)
      const delay=clock.due(Date.now())
      if(delay!==undefined)timer=window.setTimeout(()=>void run('period'),delay)
    }
    async function run(reason:Parameters<RefreshClock['request']>[0]){
      if(reason==='manual'&&clock.active)manualPending=true
      if(!clock.request(reason,Date.now())){schedule();return}
      clearTimeout(timer)
      update(previous=>({...previous,loading:true}))
      try{
        // 최소 간격 뒤 실행하더라도 수동 요청의 출처를 보존한다.
        const requestSignal=manualPending?signal:backgroundRead(signal)
        manualPending=false
        const data=await readWidget(scope,item,requestSignal,JSON.parse(query),access)
        if(signal.aborted)return
        clearTimeout(expiry)
        clock.finish(Date.now())
        update({data,last:clock.lastSuccess})
      }catch(error){
        if(signal.aborted)return
        if(error instanceof ScopeChanged){access.expire();return}
        const denied=error instanceof WidgetDenied||error instanceof AccessError
        const now=Date.now()
        clock.finish(now,false,denied)
        const policy=item.retention??retention.parse({mode:'CLEAR'})
        const until=keepUntil(policy,clock.lastSuccess,denied,item.expiration)
        clearTimeout(expiry)
        update(previous=>({error:true,last:clock.lastSuccess,paused:clock.retry.paused,
          data:until>now?previous.data:undefined}))
        if(until>now&&Number.isFinite(until))
          expiry=window.setTimeout(()=>update(previous=>({...previous,data:undefined})),until-now)
      }
      schedule()
    }
    function changed(){
      const active=visible&&!document.hidden
      if(clock.active===active)return
      clock.active=active
      if(active)void run('visible')
      else clearTimeout(timer)
    }
    const observer=new IntersectionObserver(([entry])=>{visible=entry.isIntersecting;changed()})
    observer.observe(container.current!)
    document.addEventListener('visibilitychange',changed,{signal})
    if(clock.plan.event)window.addEventListener('now:widget-refresh',e=>{
      if((e as CustomEvent).detail===clock.plan.event)void run('event')
    },{signal})
    manual.current=()=>void run('manual')
    return ()=>{controller.abort();clearTimeout(expiry);observer.disconnect();clearTimeout(timer)}
  },[scope,item,query,access])
  return {...state,container,refresh:()=>manual.current()}
}
