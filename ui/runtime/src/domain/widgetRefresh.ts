import {z} from 'zod'

export const refreshPlan=z.strictObject({
  minimum:z.number().int().min(1000).max(3600000).default(5000),
  interval:z.number().int().min(1000).max(86400000).optional(),
  event:z.string().regex(/^[a-zA-Z0-9.-]{1,64}$/).optional(),
})
type Reason='visible'|'manual'|'period'|'event'
export function refreshWidgets(topic:string){
  window.dispatchEvent(new CustomEvent('now:widget-refresh',{detail:topic}))
}

// 한 번에 하나만 실행하고 대기 중인 여러 신호는 다음 조회 한 번으로 합친다.
export class RefreshClock {
  active=false
  lastSuccess?:number
  private completed?:number
  private pending=false
  private running=false
  constructor(readonly plan:z.infer<typeof refreshPlan>){}
  due(now:number){
    if(!this.active||this.running)return
    if(this.completed===undefined)return 0
    const delay=this.pending?0:this.plan.interval
    if(delay!==undefined)return Math.max(0,this.completed+Math.max(delay,this.plan.minimum)-now)
  }
  request(reason:Reason,now:number){
    if(!this.active||this.running)return false
    if(reason!=='period')this.pending=true
    if(this.due(now)!==0)return false
    this.pending=false
    this.running=true
    return true
  }
  finish(now:number,success=true){
    this.running=false
    this.completed=now
    if(success)this.lastSuccess=now
  }
}
