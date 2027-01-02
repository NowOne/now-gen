import {changeCommon,changeSelection,conditions,emptyFilters,type FilterState} from './widgetFilters'
import type {Row} from '../contracts'
import {useEffect,useState} from 'react'
import {LayoutDashboard} from 'lucide-react'
import {useWidget} from './useWidget'
import {Button,Modal} from '../ui'
import {admin,formatters,readonly,t} from '../network/api'
import sources from '../data/sources.json'
import {currentScope,type RecoveryScope} from './recovery'
import {createWidgets,saveWidgets,widgetKey,type WidgetCatalog,type WidgetTemplate} from './widgetCatalog'
import {widgetGrants} from './widgetData'

function Card({item,scope,query,selected,select}:{item:WidgetTemplate;scope:RecoveryScope;query:string;selected?:Row;select:(row?:Row)=>void}){
  const source=sources[item.dataSource]
  const result=useWidget(scope,item,query)
  const data=result.data
  useEffect(()=>{
    if(selected&&!data?.list.some(row=>row.oid===selected.oid))select()
  },[data,selected,select])
  const display=(value:unknown,key:string)=>formatters.display(String(value??''),source.source,source.entity+'.'+key,item.formatter)
  return <section ref={result.container} className="rounded-lg border p-3 min-w-0" data-widget={item.id}>
    <h3 className="font-bold">{item.title}</h3>
    {result.error&&<p role="alert">
      {data?'조회 실패 · 이전 결과입니다.':'조회할 수 없습니다.'}
      {result.paused?' 자동 갱신 중단 · 새로고침으로 복구하세요.':' 다시 시도합니다.'}
    </p>}
    {!data?(!result.error&&<p>불러오는 중…</p>):<>
      {item.component==='A2ViewUI'?<strong className="text-2xl">{display(data.total,'totalCount')}</strong>:
        data.list.length?<ul>{data.list.map((row,i)=><li className="truncate" key={i}>
          <button className="picker" aria-pressed={!!selected&&selected.oid===row.oid}
            onClick={()=>select(selected?.oid===row.oid?undefined:row)}>
            {source.columns.map(k=>display(row[k],k)).join(' · ')}
          </button>
        </li>)}</ul>:<p>결과 없음</p>}
      {item.action==='open'&&<a href={admin+'/'+source.source} className="text-link">{source.label} 열기</a>}
    </>}
    <footer className="flex items-center gap-2">
      <Button disabled={result.loading} onClick={result.refresh}>새로고침</Button>
      {result.last&&<time dateTime={new Date(result.last).toISOString()}>마지막 갱신 {new Date(result.last).toLocaleTimeString()}</time>}
    </footer>
  </section>
}

const standard=createWidgets()
export function Dashboard({catalog=standard}:{catalog?:WidgetCatalog}){
  const [open,show]=useState(false)
  return <>
    <Button variant="ghost" className="w-full justify-start" onClick={()=>show(true)}>
      <LayoutDashboard size={16}/>{t('대시보드','Dashboard')}
    </Button>
    {open&&<Modal title={t('대시보드','Dashboard')} close={()=>show(false)}><Board catalog={catalog}/></Modal>}
  </>
}

function Board({catalog}:{catalog:WidgetCatalog}){
  const [scope]=useState(()=>currentScope(document))
  const [lifetime]=useState(()=>new AbortController())
  const [items,set]=useState<WidgetTemplate[]>()
  const [choices,offer]=useState<WidgetTemplate[]>([])
  const [editing,edit]=useState<string[]>()
  const [error,fail]=useState(false)
  const [pending,busy]=useState(false)
  useEffect(()=>{
    widgetGrants(scope,lifetime.signal).then(grants=>{
      const available=catalog.available(grants)
      const stored=sessionStorage.getItem(widgetKey(scope))
      const saved=stored?JSON.parse(stored):available.slice(0,3).map(item=>item.id)
      const ids=Array.isArray(saved)?saved.filter(id=>available.some(w=>w.id===id)):[]
      set(catalog.resolve(ids,grants))
      offer(available)
    }).catch(()=>fail(true))
    return ()=>lifetime.abort()
  },[catalog,scope,lifetime])
  async function save(){
    busy(true)
    try{
      const grants=await widgetGrants(scope,lifetime.signal)
      const next=saveWidgets(catalog,scope,currentScope(document),editing,grants,{set:(key,data)=>sessionStorage.setItem(key,data)})
      offer(catalog.available(grants))
      set(next)
      edit(undefined)
      fail(false)
    }catch{set(undefined);edit(undefined);offer([]);fail(true)}
    finally{busy(false)}
  }
  return <div data-dashboard className="space-y-3">
    {error&&<p role="alert">권한과 위젯 설정을 확인하세요.</p>}
    {items&&!readonly&&<Button onClick={()=>edit(items.map(w=>w.id))}>위젯 편집</Button>}
    {editing&&<fieldset disabled={pending} className="space-y-2">
      <legend>A2UI Studio</legend>
      {choices.map(w=><label className="block" key={w.id}>
        <input type="checkbox" checked={editing.includes(w.id)} onChange={e=>edit(e.target.checked?[...editing,w.id]:editing.filter(id=>id!==w.id))}/>
        {w.title}
      </label>)}
      <Button onClick={save}>배치 저장</Button><Button onClick={()=>edit(undefined)}>취소</Button>
    </fieldset>}
    {items?.length===0&&<p>표시할 위젯이 없습니다.</p>}
    {items&&<Connected key={JSON.stringify(items.map(item=>item.id))} items={items} scope={scope}/>}
  </div>
}

function Connected({items,scope}:{items:WidgetTemplate[];scope:RecoveryScope}){
  const [filters,apply]=useState<FilterState>(emptyFilters)
  const names=[...new Set(items.flatMap(item=>Object.keys(item.common??{})))]
  return <div className="space-y-3">
    {names.length>0&&<form className="flex flex-wrap gap-2" onSubmit={event=>{
      event.preventDefault()
      const data=new FormData(event.currentTarget)
      const common=Object.fromEntries(names.map(name=>[name,String(data.get(name)??'').trim()]))
      apply(previous=>changeCommon(items,previous,common))
    }}>
      {names.map(name=><label key={name}>{name==='name'?'사용자 이름':name}
        <input name={name} maxLength={100} className="border rounded px-2"/>
      </label>)}
      <Button type="submit">조건 적용</Button>
    </form>}
    {items.map(item=>{
      const params=conditions(item,filters)
      if(!params)return <p key={item.id}>{item.title} · 상위 항목을 선택하세요.</p>
      const query=JSON.stringify(params)
      return <Card key={item.id+query} item={item} scope={scope} query={query}
        selected={filters.selected[item.id]}
        select={row=>apply(previous=>changeSelection(items,previous,item.id,row))}/>
    })}
  </div>
}
