import {z} from 'zod'

export const retention=z.strictObject({
  mode:z.enum(['CLEAR','KEEP_LAST','KEEP_UNTIL_EXPIRED','CUSTOM']),
  ttl:z.number().int().min(1).max(86400000).default(60000),
})
export type Expiration=(lastSuccess:number)=>number
export function keepUntil(policy:z.infer<typeof retention>,last:number|undefined,denied:boolean,custom?:Expiration){
  if(denied||last===undefined)return 0
  switch(policy.mode){
    case 'CLEAR':return 0
    case 'KEEP_LAST':return Infinity
    case 'KEEP_UNTIL_EXPIRED':return last+policy.ttl
    case 'CUSTOM':{
      try{
        const ttl=custom?.(last)??0
        return Number.isFinite(ttl)&&ttl>0?last+Math.min(ttl,86400000):0
      }catch{return 0}
    }
  }
}
export class RetryState {
  private count=0
  get paused(){return this.count>3}
  fail(denied=false){
    this.count=denied?4:this.count+1
    if(!this.paused)return 2000*2**(this.count-1)
  }
  recover(){this.count=0}
}
