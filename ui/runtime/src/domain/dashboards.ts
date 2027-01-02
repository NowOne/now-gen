import {z} from 'zod'
import {slot,standardSlots,mergeLayout,type DefaultSlot} from './widgetLayout'
import {widgetId,type WidgetTemplate} from './widgetCatalog'

const title=z.string().trim().min(1).max(60)
const definition=z.strictObject({id:widgetId,title:title.optional(),slots:z.array(slot).max(24).optional()})
const bulletin=z.string().trim().min(1).max(160)
const layer=z.object({
  dashboards:z.array(definition).max(10).optional(),
  announcements:z.array(bulletin).max(12).optional(),
  agenda:z.array(z.strictObject({date:z.iso.date(),title})).max(60).optional(),
})
export function displayLayers(){
  const {solutionViews,companyViews,clientViews,roleViews}=document.documentElement.dataset
  return [solutionViews,companyViews,clientViews,roleViews]
}
function parse(json?:string){return layer.parse(JSON.parse(json||'{}'))}
export function messages(layers:(string|undefined)[]){
  const definitions=layers.map(parse)
  return {
    announcements:definitions.flatMap(x=>x.announcements??[]),
    agenda:definitions.flatMap(x=>x.agenda??[]).sort((a,b)=>a.date.localeCompare(b.date)),
  }
}
export type BoardSpec={id:string;title:string;slots:DefaultSlot[]}
export function dashboards(choices:WidgetTemplate[],layers:(string|undefined)[]){
  const work=['links','announcements','notices','approval','agenda','chart','assistant']
  const main=standardSlots(choices.filter(w=>!work.includes(w.id)))
  const overview:DefaultSlot[]=work.map((id,position)=>({id,position,width:1,mode:position===0?'FIXED':'DEFAULT'}))
  const entries=new Map<string,BoardSpec>([
    ['main',{id:'main',title:'업무 현황',slots:main.length?main:overview}],
    ['work',{id:'work',title:'나의 업무',slots:overview}],
  ])
  for(const json of layers){
    const ids=new Set<string>()
    for(const patch of parse(json).dashboards??[]){
      if(ids.has(patch.id))throw Error('대시보드 중복')
      ids.add(patch.id)
      const before=entries.get(patch.id)
      const slots=patch.slots??before?.slots
      const name=patch.title??before?.title
      if(!slots||!name)throw Error('배치와 이름이 필요합니다.')
      mergeLayout(slots,{})
      entries.set(patch.id,{id:patch.id,title:name,slots})
    }
  }
  return [...entries.values()].map(board=>{
    const allowed=(id:string):boolean=>{
      const widget=choices.find(w=>w.id===id)
      return !!widget&&(!widget.binding||board.slots.some(s=>s.id===widget.binding?.source&&allowed(s.id)))
    }
    return {...board,slots:board.slots.filter(slot=>allowed(slot.id))}
  }).filter(board=>board.slots.length>0)
}
