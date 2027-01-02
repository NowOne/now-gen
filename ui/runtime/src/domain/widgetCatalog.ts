import {retention,type Expiration} from './widgetFailure'
import {refreshPlan} from './widgetRefresh'
import { z } from 'zod'
import sources from '../data/sources.json'
import { sameScope, type RecoveryScope } from './recovery'

export const widgetId=z.string().regex(/^[a-z][a-zA-Z0-9-]{0,47}$/)
const template=z.strictObject({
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
  }
  available(grants:ReadonlySet<string>){
    return [...this.entries.values()].filter(item=>grants.has(item.dataSource))
  }
  resolve(input:unknown,grants:ReadonlySet<string>){
    const keys=ids.parse(input)
    if(new Set(keys).size!==keys.length)throw Error('중복 위젯')
    return keys.map(key=>{
      const item=this.entries.get(key)
      if(!item||!grants.has(item.dataSource))throw Error('사용할 수 없는 위젯')
      return item
    })
  }
}

// 개발자 확장은 등록된 원본과 동작만 참조한다. 개인 설정에는 템플릿 키만 둔다.
export function createWidgets(extra:WidgetTemplate[]=[]){
  return new WidgetCatalog([
    {id:'people',retention:{mode:'KEEP_UNTIL_EXPIRED',ttl:60000},refresh:{interval:60000,minimum:2000,event:'people'},title:'사용자 수',component:'A2ViewUI',dataSource:'users',action:'open',formatter:'number'},
    {id:'departments',title:'부서 목록',component:'A2GridUI',dataSource:'departments',action:'open',formatter:'text'},
    {id:'members',title:'소속 사용자',component:'A2GridUI',dataSource:'members',action:'open',formatter:'text'},
    {id:'codes',title:'공통 코드',component:'A2GridUI',dataSource:'codes',action:'open',formatter:'text'},
    {id:'posts',title:'최근 콘텐츠',component:'A2GridUI',dataSource:'posts',action:'refresh',formatter:'text'},
    ...extra,
  ])
}
export const widgetKey=({user,company,client}:RecoveryScope)=>'now.widgets.'+JSON.stringify([user,company,client])
export function saveWidgets(catalog:WidgetCatalog,scope:RecoveryScope,current:RecoveryScope,input:unknown,
  grants:ReadonlySet<string>,store:{set:(key:string,value:string)=>void}){
  if(!sameScope(scope,current))throw Error('소유자 변경')
  const result=catalog.resolve(input,grants)
  store.set(widgetKey(scope),JSON.stringify(result.map(item=>item.id)))
  return result
}
