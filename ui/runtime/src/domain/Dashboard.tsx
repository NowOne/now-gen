import {mergeLayout,normalize,saveLayout,restoreLayout,type Changes,type DefaultSlot} from './widgetLayout'
import type {CSSProperties} from 'react'
import '../styles/dashboard.css'
import {changeCommon,changeSelection,conditions,emptyFilters,type FilterState} from './widgetFilters'
import type {Row} from '../contracts'
import {useEffect,useState} from 'react'
import {LayoutDashboard} from 'lucide-react'
import {useWidget} from './useWidget'
import {Button,Modal} from '../ui'
import {admin,formatters,readonly,t} from '../network/api'
import {sources} from './widgetCatalog'
import {dashboards,displayLayers,type BoardSpec} from './dashboards'
import {currentScope,type RecoveryScope} from './recovery'
import {createWidgets,widgetKey,type WidgetCatalog,type WidgetTemplate} from './widgetCatalog'
import {widgetGrants,readWidget,type BoardAccess} from './widgetData'

function Card({item,scope,query,selected,select,access}:{access:BoardAccess;item:WidgetTemplate;scope:RecoveryScope;query:string;selected?:Row;select:(row?:Row)=>void}){
  const source=sources[item.dataSource]
  const result=useWidget(scope,item,query,access)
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
        item.id==='chart'?<Distribution rows={data.list}/>:data.list.length?<ul>{data.list.map((row,i)=><li className="truncate" key={i}>
          {item.id==='links'?<a className="text-link" href={admin+'/'+String(row.route)}>{String(row.title)}</a>:
          row.oid==null?<span>{String(row.title)}</span>:<button className="picker" aria-pressed={!!selected&&selected.oid===row.oid}
            onClick={()=>select(selected?.oid===row.oid?undefined:row)}>
            {source.columns.map(k=>display(row[k],k)).join(' · ')}
          </button>}
        </li>)}</ul>:<p>결과 없음</p>}
      {item.action==='open'&&<a href={admin+'/'+source.source} className="text-link">{source.label} 열기</a>}
    </>}
    <footer className="flex items-center gap-2">
      <Button disabled={result.loading} onClick={result.refresh}>새로고침</Button>
      {result.last&&<time dateTime={new Date(result.last).toISOString()}>마지막 갱신 {new Date(result.last).toLocaleTimeString()}</time>}
    </footer>
  </section>
}

function Distribution({rows}:{rows:Row[]}){
  const groups=new Map<string,number>()
  for(const row of rows){
    const label=String(row.cntStatus??'기타')
    groups.set(label,(groups.get(label)??0)+1)
  }
  return groups.size?<figure>
    <figcaption>최근 {rows.length}건</figcaption>
    {[...groups].map(([status,count])=><div key={status}>
      {status} <meter min={0} max={rows.length} value={count} aria-label={status}/> {count}건
    </div>)}
  </figure>:<p>결과 없음</p>
}

const standard=createWidgets()
export function Dashboard({catalog=standard}:{catalog?:WidgetCatalog}){
  const [open,show]=useState(false)
  return <>
    <Button variant="ghost" className="w-full justify-start" onClick={()=>show(true)}>
      <LayoutDashboard size={16}/>{t('대시보드','Dashboard')}
    </Button>
    {open&&<Modal title={t('대시보드','Dashboard')} close={()=>show(false)}><Workspace catalog={catalog}/></Modal>}
  </>
}

function Workspace({catalog}:{catalog:WidgetCatalog}){
  const [board,select]=useState('')
  return <Board key={board} catalog={catalog} active={board} select={select}/>
}

function Board({catalog,active,select}:{catalog:WidgetCatalog;active:string;select:(id:string)=>void}){
  const [boards,list]=useState<BoardSpec[]>([])
  const board=boards.find(entry=>entry.id===active)??boards[0]
  const [scope]=useState(()=>currentScope(document))
  const [lifetime]=useState(()=>new AbortController())
  const [choices,offer]=useState<WidgetTemplate[]>()
  const [delta,set]=useState<Changes>({})
  const [editing,edit]=useState<Changes>()
  const [error,fail]=useState(false)
  const [pending,busy]=useState(false)
  const defaults=board?.slots??[]
  const layout=mergeLayout(defaults,delta)
  const items=layout.map(slot=>choices!.find(w=>w.id===slot.id)!)
  useEffect(()=>{
    widgetGrants(scope,lifetime.signal).then(grants=>{
      const available=catalog.available(grants)
      const entries=dashboards(available,displayLayers())
      const current=entries.find(entry=>entry.id===active)??entries[0]
      if(!current)throw Error()
      const stored=sessionStorage.getItem(widgetKey(scope,current.id))
      const personal=stored?JSON.parse(stored):{}
      const raw=Array.isArray(personal)?Object.fromEntries(available.map(({id})=>[id,{hidden:!personal.includes(id)}])):personal
      const normalized=normalize(current.slots,raw)
      list(entries)
      set(normalized)
      offer(current.slots.map(slot=>available.find(w=>w.id===slot.id)!))
    }).catch(()=>fail(true))
    return ()=>lifetime.abort()
  },[catalog,scope,lifetime,active])
  function expire(){
    lifetime.abort()
    set({})
    edit(undefined)
    offer(undefined)
    list([])
    fail(true)
  }
  async function save(){
    if(!choices||!editing||pending)return
    busy(true)
    try{
      const grants=await widgetGrants(scope,lifetime.signal)
      if(choices.some(w=>!grants.has(w.dataSource)))throw Error()
      // HTML의 초기 메뉴만으로는 결재함과 알림함의 현재 권한을 확인할 수 없다.
      for(const item of choices){
        if(item.dataSource==='inbox'||item.dataSource==='alerts')
          await readWidget(scope,item,lifetime.signal,{})
      }
      lifetime.signal.throwIfAborted()
      const next=saveLayout(catalog,defaults,scope,currentScope(document),editing,grants,
        {set:(key,data)=>sessionStorage.setItem(key,data)},board.id)
      set(next)
      edit(undefined)
      fail(false)
    }catch{expire()}
    finally{busy(false)}
  }
  return <div data-dashboard className="space-y-3">
    {error&&<p role="alert">권한과 위젯 설정을 확인하세요.</p>}
    {choices&&<div className="flex gap-2 flex-wrap" aria-label="대시보드 선택">
      {boards.map(d=><Button key={d.id} variant={board.id===d.id?'default':'outline'} aria-pressed={board.id===d.id}
        disabled={pending||!!editing} onClick={()=>{if(board.id!==d.id)select(d.id)}}>{d.title}</Button>)}
    </div>}
    {choices&&!readonly&&!editing&&<Button onClick={()=>edit(delta)}>위젯 편집</Button>}
    {choices&&editing&&<fieldset disabled={pending} className="space-y-2">
      <legend>A2UI Studio</legend>
      {defaults.map((slot,i)=>{
        const {id,mode}=slot
        const fixed=mode==='FIXED'
        const patch=editing[id]??{}
        const update=(part:Changes[string])=>edit({...editing,[id]:{...patch,...part}})
        const name=choices[i].title
        return <div className="widget-config" key={id}>
          <label><input type="checkbox" disabled={fixed||mode==='REQUIRED'} checked={!(patch.hidden??(mode==='OPTIONAL'))}
            onChange={e=>update({hidden:!e.target.checked})}/>{name}</label>
          <span>{{FIXED:'고정',REQUIRED:'필수',DEFAULT:'기본',OPTIONAL:'선택'}[mode]}</span>
          <label>위치 <input aria-label={name+' 위치'} disabled={fixed} type="number" min="1" max="72"
            value={(patch.position??slot.position)+1} onChange={e=>update({position:Math.min(71,Math.max(0,Number(e.target.value)-1))})}/></label>
          <label>너비 <select disabled={fixed} aria-label={name+' 너비'} value={patch.width??slot.width}
            onChange={e=>update({width:Number(e.target.value)})}>
            {[1,2,3].map(n=><option key={n} value={n}>{n}칸</option>)}
          </select></label>
          <Button aria-label={name+' 복원'} disabled={fixed} onClick={()=>edit(restoreLayout(editing,id))}>복원</Button>
        </div>
      })}
      <Button onClick={()=>edit(restoreLayout(editing))}>전체 복원</Button>
      <Button onClick={save}>배치 저장</Button><Button onClick={()=>edit(undefined)}>취소</Button>
    </fieldset>}
    {choices&&!items.length&&<p>표시할 위젯이 없습니다.</p>}
    {choices&&<Connected key={JSON.stringify(items.map(item=>item.id))} items={items} scope={scope} layout={layout} expire={expire}/>}
  </div>
}

function Connected({items,scope,layout,expire}:{layout:DefaultSlot[];items:WidgetTemplate[];scope:RecoveryScope;expire:()=>void}){
  const [filters,apply]=useState<FilterState>(emptyFilters)
  const [revoked,block]=useState(new Set<string>())
  const [access]=useState<BoardAccess>(()=>({
    expire,
    ancestors(item){
      const parents:WidgetTemplate[]=[]
      let cursor:WidgetTemplate|undefined=item
      while(cursor?.binding){
        const id:string=cursor.binding.source
        cursor=items.find(w=>w.id===id)
        if(!cursor)throw Error('상위 위젯 누락')
        parents.unshift(cursor)
      }
      return parents
    },
    revoke(id){
      block(previous=>new Set([...previous,id]))
      apply(previous=>changeSelection(items,previous,id))
    },
  }))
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
    <div className="widget-grid">{items.map((item,i)=>{
      if(revoked.has(item.id)||access.ancestors(item).some(parent=>revoked.has(parent.id)))return null
      const params=conditions(item,filters)
      const query=JSON.stringify(params)
      const {position,width}=layout[i]
      const style={'--start':position%3+1,'--width':width,'--line':Math.floor(position/3)+1} as CSSProperties
      return <div key={item.id} style={style} data-position={position}>
        {!params?<p>{item.title} · 상위 항목을 선택하세요.</p>:<Card key={item.id+query} item={item} scope={scope} query={query} access={access}
        selected={filters.selected[item.id]}
        select={row=>apply(previous=>changeSelection(items,previous,item.id,row))}/>}
      </div>
    })}</div>
  </div>
}
