import { useState } from 'react'
import { useMutation, useQuery } from '@tanstack/react-query'
import { admin, base, request, t } from '../network/api'
import { Button, ErrorText, Modal } from '../ui'
import { mayLeave, useEditGuard } from './lifecycle'

type Item={id:string;parent:string;label:string;target:string;visible:boolean}
type Editor={menu:{revision:number;items:Item[]};targets:Record<string,{name:string;path:string}>}
type Preview={token:string;links:{label:string;path:string;depth:number}[]}
const api=admin+'/api/cms/navigation'

export function SiteMenu(){
  const [open,setOpen]=useState(false)
  const [draft,setDraft]=useState<Item[]>()
  const editor=useQuery({queryKey:['site-menu'],enabled:open,gcTime:0,retry:false,refetchOnReconnect:false,refetchOnWindowFocus:false,
    queryFn:({signal})=>request(api,{signal}) as Promise<Editor>})
  const preview=useMutation({retry:false,mutationFn:(items:Item[])=>request(api+'/preview',{
    method:'POST',body:JSON.stringify({revision:editor.data?.menu.revision,items}),
  }) as Promise<Preview>})
  const apply=useMutation({retry:false,mutationFn:(token:string)=>request(api+'/apply',{
    method:'POST',body:JSON.stringify({token}),
  }),onSuccess:()=>{setDraft(undefined);setOpen(false);preview.reset()}})
  const busy=preview.isPending||apply.isPending||editor.isFetching
  useEditGuard(!!draft)
  const update=(items?:Item[])=>{preview.reset();apply.reset();setDraft(items)}
  const items=draft??editor.data?.menu.items??[]
  const targets=editor.data?.targets??{}
  const hidden=items.filter(item=>!item.visible).map(item=>item.label).join(', ')
  const title=t('사이트 메뉴','Site menu')
  function move(index:number,step:number){
    const next=items.slice()
    const [item]=next.splice(index,1)
    next.splice(index+step,0,item)
    update(next)
  }
  return <>
    <Button onClick={()=>{update();setOpen(true)}}>{title}</Button>
    {apply.isSuccess && <span role="status">{t('메뉴를 적용했습니다.','Menu applied.')}</span>}
    {open && <Modal structured title={title} close={()=>{if(!apply.isPending && (!draft||mayLeave())){update();setOpen(false)}}}>
      <div className="dialog-body grid gap-3">
        <p>{t('메뉴를 숨기면 하위 메뉴도 숨겨지며 공개 주소는 유지됩니다. 직접 접속을 막으려면 글의 게시를 중단하세요.',
          'Hiding a menu hides its children and keeps public links working. Stop publication to block direct access.')}</p>
        <ErrorText error={editor.error}/>
        {editor.data && !editor.isFetching && <fieldset disabled={busy} className="grid gap-3 min-w-0">
          {items.map((item,i)=>{
            const edit=(fields:Partial<Item>)=>update(items.map(entry=>entry===item?{...item,...fields}:entry))
            return <fieldset key={item.id} className="flex flex-wrap items-end gap-2 border-b pb-3 min-w-0">
              <legend>{i+1}</legend>
              <label>{t('메뉴명','Label')}<input maxLength={80} value={item.label} onChange={e=>edit({label:e.target.value})}/></label>
              <label>{t('연결 대상','Destination')}
                <select className="max-w-52" value={item.target} onChange={e=>edit({target:e.target.value})}>
                  <option value="">{item.target&&!targets[item.target]?t('공개 종료 · 다시 선택','Offline · choose again'):t('선택','Select')}</option>
                  {Object.entries(targets).map(([key,target])=><option key={key} value={key}>
                    {key.startsWith('board:')?t('게시판 · ','Board · '):t('페이지 · ','Page · ')}{target.name}
                  </option>)}
                </select>
              </label>
              <label>{t('상위 메뉴','Parent')}
                <select className="max-w-44" value={item.parent} onChange={e=>edit({parent:e.target.value})}>
                  <option value="">{t('최상위','Root')}</option>
                  {items.filter(entry=>entry!==item).map(entry=><option key={entry.id} value={entry.id}>{entry.label}</option>)}
                </select>
              </label>
              <label><input type="checkbox" checked={item.visible} onChange={e=>edit({visible:e.target.checked})}/>{t('메뉴 노출','Show')}</label>
              <Button disabled={!i} onClick={()=>move(i,-1)}>{t('위로','Up')}</Button>
              <Button disabled={i===items.length-1} onClick={()=>move(i,1)}>{t('아래로','Down')}</Button>
              <Button onClick={()=>update(items.filter(entry=>entry!==item).map(entry=>entry.parent===item.id?{...entry,parent:item.parent}:entry))}>{t('삭제','Remove')}</Button>
            </fieldset>
          })}
          <div className="flex flex-wrap gap-2">
            <Button onClick={()=>update([...items,{id:Array.from(crypto.getRandomValues(new Uint32Array(4))).join('-'),parent:'',label:'',target:'',visible:false}])}>{t('메뉴 추가','Add menu')}</Button>
            <Button onClick={()=>preview.mutate(items)}>{t('메뉴 미리보기','Preview menu')}</Button>
          </div>
          {preview.isError && <p role="alert">{t('메뉴명과 공개 대상을 선택하고 상위 메뉴가 순환하지 않는지 확인하세요.','Check labels, live targets and parent cycles.')}</p>}
          {preview.data && <section className="grid gap-2">
            <h3>{t('방문자 메뉴','Visitor navigation')}</h3>
            {hidden && <p role="status" className="break-words">
              {t('숨긴 메뉴: ','Hidden menus: ')}{hidden}
              <br/>{t('방문자에게 표시하려면 해당 메뉴와 상위 메뉴의 ‘메뉴 노출’을 선택하세요.',
                'To show a menu to visitors, select Show for the menu and its parents.')}
            </p>}
            <nav className="flex flex-wrap gap-3">
              <a href={base+'/site'} target="_blank" rel="noopener">{t('홈','Home')}</a>
              {preview.data.links.map((link,i)=><a key={i} href={base+'/site'+link.path} target="_blank" rel="noopener">
                {'↳ '.repeat(link.depth)}{link.label}
              </a>)}
            </nav>
            <Button variant="default" onClick={()=>apply.mutate(preview.data.token)}>{t('메뉴 적용','Apply menu')}</Button>
          </section>}
          {apply.isError && <p role="alert">{t('적용하지 못했습니다. 메뉴와 공개 상태를 다시 확인하세요.','Check the current menu and publication status.')}</p>}
        </fieldset>}
      </div>
    </Modal>}
  </>
}
