import {checkBindings} from './widgetFilters'
import {retention,type Expiration} from './widgetFailure'
import {refreshPlan} from './widgetRefresh'
import { z } from 'zod'
import registered from '../data/sources.json'
const business={label:'내 업무',source:'index',entity:'Dashboard',columns:['title'],searchable:[] as string[],fixedFilters:{}}
export const sources={...registered,home:business,alerts:business,inbox:{...business,source:'approval-inbox',label:'결재함'},
  assistant:business}

import { type RecoveryScope } from './recovery'

export const widgetId=z.string().regex(/^[a-z][a-zA-Z0-9-]{0,47}$/)
const template=z.strictObject({
  common:z.record(widgetId,widgetId).optional(),
  binding:z.strictObject({source:widgetId,filter:z.record(widgetId,widgetId)}).optional(),
  retention:retention.optional(),
  expiration:z.custom<Expiration>(v=>typeof v==='function').optional(),
  refresh:refreshPlan.optional(),
  id:widgetId,title:z.string().trim().min(1).max(60),
  component:z.enum(['A2ViewUI','A2GridUI']),
  dataSource:z.enum(Object.keys(sources) as [keyof typeof sources,...(keyof typeof sources)[]]),
  action:z.enum(['open','refresh']),
  formatter:z.enum(['number','text','currency','date','custom']),
})
export type WidgetTemplate=z.infer<typeof template>
const ids=z.array(widgetId).max(24)
export class WidgetCatalog {
  private readonly entries=new Map<string,WidgetTemplate>()
  constructor(items:readonly unknown[]){
    for(const raw of items){
      const item=template.parse(raw)
      if(item.retention?.mode==='CUSTOM'&&!item.expiration)throw Error('만료 함수 누락')
      if(this.entries.has(item.id))throw Error('중복 위젯')
      this.entries.set(item.id,Object.freeze(item))
    }
    checkBindings(this.entries)
  }
  available(grants:ReadonlySet<string>){
    const permitted=(item:WidgetTemplate):boolean=>grants.has(item.dataSource)&&
      (!item.binding||permitted(this.entries.get(item.binding.source)!))
    return [...this.entries.values()].filter(permitted)
  }
  resolve(input:unknown,grants:ReadonlySet<string>){
    const keys=ids.parse(input)
    if(new Set(keys).size!==keys.length)throw Error('중복 위젯')
    const available=new Set(this.available(grants))
    return keys.map(key=>{
      const item=this.entries.get(key)
      if(!item||!available.has(item)||(item.binding&&!keys.includes(item.binding.source)))throw Error('사용할 수 없는 위젯')
      return item
    })
  }
}

// 개발자 확장은 등록된 원본과 동작만 참조한다. 개인 배치는 키와 변경분만 둔다.
export function createWidgets(extra:WidgetTemplate[]=[]){
  return new WidgetCatalog([
    {id:'people',common:{name:'userName'},retention:{mode:'KEEP_UNTIL_EXPIRED',ttl:60000},refresh:{interval:60000,minimum:2000,event:'people'},title:'사용자 수',component:'A2ViewUI',dataSource:'users',action:'open',formatter:'number'},
    {id:'departments',title:'부서 목록',component:'A2GridUI',dataSource:'departments',action:'open',formatter:'text'},
    {id:'members',common:{name:'userName'},binding:{source:'departments',filter:{groupOid:'oid'}},title:'소속 사용자',component:'A2GridUI',dataSource:'members',action:'open',formatter:'text'},
    {id:'codes',title:'공통 코드',component:'A2GridUI',dataSource:'codes',action:'open',formatter:'text'},
    {id:'posts',title:'최근 콘텐츠',component:'A2GridUI',dataSource:'posts',action:'refresh',formatter:'text'},
    {id:'links',title:'바로가기',component:'A2GridUI',dataSource:'home',action:'refresh',formatter:'text'},
    {id:'announcements',title:'공지',component:'A2GridUI',dataSource:'home',action:'refresh',formatter:'text'},
    {id:'agenda',title:'일정',component:'A2GridUI',dataSource:'home',action:'refresh',formatter:'text'},
    {id:'notices',title:'최근 알림',component:'A2GridUI',dataSource:'alerts',action:'refresh',formatter:'text',
      refresh:{interval:60000,event:'notice'}},
    {id:'approval',title:'결재 대기',component:'A2GridUI',dataSource:'inbox',action:'open',formatter:'text'},
    {id:'chart',title:'최근 콘텐츠 상태',component:'A2GridUI',dataSource:'posts',action:'open',formatter:'text'},
    {id:'assistant',title:'AI 업무 안내',component:'A2GridUI',dataSource:'assistant',action:'refresh',formatter:'text'},
    ...extra,
  ])
}
export const widgetKey=({user,company,client}:RecoveryScope,board='main')=>'now.widgets.'+JSON.stringify([user,company,client,board])
