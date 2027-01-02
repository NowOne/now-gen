import {useEffect,useRef,useState} from 'react'
import {RefreshClock,refreshPlan} from './widgetRefresh'
import {readWidget} from './widgetData'
import type {RecoveryScope} from './recovery'
import type {WidgetTemplate} from './widgetCatalog'

type Data=Awaited<ReturnType<typeof readWidget>>
type State={data?:Data;last?:number;error?:boolean;loading?:boolean}
export function useWidget(scope:RecoveryScope,item:WidgetTemplate){
  const container=useRef<HTMLElement>(null)
  const [state,update]=useState<State>({})
  const manual=useRef(()=>{})
  useEffect(()=>{
    const clock=new RefreshClock(item.refresh??refreshPlan.parse({}))
    const controller=new AbortController()
    const {signal}=controller
    let timer:number|undefined
    let visible=false
    function schedule(){
      clearTimeout(timer)
      const delay=clock.due(Date.now())
      if(delay!==undefined)timer=window.setTimeout(()=>void run('period'),delay)
    }
    async function run(reason:Parameters<RefreshClock['request']>[0]){
      if(!clock.request(reason,Date.now())){schedule();return}
      clearTimeout(timer)
      update(previous=>({...previous,loading:true}))
      try{
        const data=await readWidget(scope,item,signal)
        if(signal.aborted)return
        clock.finish(Date.now())
        update({data,last:clock.lastSuccess})
      }catch{
        if(signal.aborted)return
        clock.finish(Date.now(),false)
        update({error:true,last:clock.lastSuccess})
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
    return ()=>{controller.abort();observer.disconnect();clearTimeout(timer)}
  },[scope,item])
  return {...state,container,refresh:()=>manual.current()}
}
