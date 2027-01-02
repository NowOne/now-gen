import { useEffect,useState } from 'react'
import { Star,Pin,ChevronUp,ChevronDown,Trash2 } from 'lucide-react'
import { z } from 'zod'
import { admin,request,t } from '../network/api'
import { Button,Modal } from '../ui'
import type { Screen } from '../contracts'

const state=z.object({
  favorites:z.array(z.object({page:z.string(),pinned:z.boolean()})).max(50),
  recent:z.array(z.string()).max(20),
  recording:z.boolean()
})
async function command(action:string,page?:string,signal?:AbortSignal) {
  const result=await request(admin+'/api/a2ui/favorites',{method:'POST',body:JSON.stringify({action,page}),cache:'no-store',signal})
  return state.parse(result)
}

export function Favorites({route,pages,href,title}:{
  route:string;pages:Screen[];href:(s:Screen)=>string;title:(s:Screen)=>string
}){
  const [open,show]=useState(false)
  const [items,set]=useState<z.infer<typeof state>>()
  const [pending,busy]=useState(false)
  const [error,fail]=useState(false)
  useEffect(()=>{
    const controller=new AbortController()
    void command('VISIT',route,controller.signal).catch(()=>{})
    return ()=>controller.abort()
  },[route])
  async function run(action:string,page?:string){
    if(pending)return
    busy(true)
    fail(false)
    try{set(await command(action,page))}
    catch{set(undefined);fail(true)}
    finally{busy(false)}
  }
  const link=(page:string)=>{
    const screen=pages.find(s=>s.route===page)
    return screen&&<a className="text-link min-w-0 flex-1 truncate" href={href(screen)} data-nav="menu" data-route={page}
      onClick={()=>show(false)}>{title(screen)}</a>
  }
  const list=items?.favorites.filter(item=>pages.some(s=>s.route===item.page))??[]
  const recent=items?.recent.filter(page=>pages.some(s=>s.route===page))??[]
  const added=list.some(item=>item.page===route)
  return <>
    <Button variant="ghost" className="w-full justify-start" onClick={()=>{show(true);set(undefined);void run('LIST')}}>
      <Star size={16}/>{t('즐겨찾기','Favorites')}
    </Button>
    {open&&<Modal title={t('즐겨찾기','Favorites')} close={()=>show(false)}>
      {error&&<p role="alert">{t('접근 권한과 저장 한도를 확인하세요.','Check your permissions and storage limit.')}</p>}
      {pending&&!items&&<p role="status">{t('불러오는 중…','Loading…')}</p>}
      {items&&<fieldset disabled={pending} className="min-w-0">
        {!added&&<Button disabled={list.length>=50} onClick={()=>void run('ADD',route)}>
          <Star size={15}/>{t('현재 화면 추가','Add current page')}
        </Button>}
        <ol className="my-3 divide-y">
          {list.map(({page,pinned},index)=><li key={page} className="flex items-center gap-1 py-1">
            {link(page)}
            <Button variant="ghost" aria-label={pinned?t('고정 해제','Unpin'):t('고정','Pin')} aria-pressed={pinned}
              onClick={()=>void run(pinned?'UNPIN':'PIN',page)}><Pin size={16} fill={pinned?'currentColor':'none'}/></Button>
            <Button variant="ghost" aria-label={t('위로','Move up')} disabled={list[index-1]?.pinned!==pinned}
              onClick={()=>void run('UP',page)}><ChevronUp size={16}/></Button>
            <Button variant="ghost" aria-label={t('아래로','Move down')} disabled={list[index+1]?.pinned!==pinned}
              onClick={()=>void run('DOWN',page)}><ChevronDown size={16}/></Button>
            <Button variant="ghost" aria-label={t('즐겨찾기 삭제','Remove favorite')} onClick={()=>void run('REMOVE',page)}><Trash2 size={16}/></Button>
          </li>)}
        </ol>
        <div className="flex items-center justify-between gap-2 border-t pt-3">
          <strong>{t('최근 방문','Recent pages')}</strong>
          <Button onClick={()=>void run(items.recording?'STOP':'START')}>
            {items.recording?t('방문 기록 끄기','Stop recording'):t('방문 기록 켜기','Record visits')}
          </Button>
        </div>
        {items.recording&&<p className="text-sm my-2">{t('최근 20개 화면을 보관합니다. 끄면 기존 방문 기록도 지웁니다.','Up to 20 pages. Turning this off clears the list.')}</p>}
        <ol className="divide-y">
          {recent.map(page=><li key={page} className="flex items-center py-1">
            {link(page)}
            <Button variant="ghost" aria-label={t('방문 기록 삭제','Forget visit')} onClick={()=>void run('FORGET',page)}><Trash2 size={16}/></Button>
          </li>)}
        </ol>
      </fieldset>}
    </Modal>}
  </>
}
