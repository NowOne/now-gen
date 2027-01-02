import {useState} from 'react'
import {keys,displayKey,conflict,type Bindings} from './shortcuts'
import {Button,Modal} from '../ui'
import {t} from '../network/api'

export function ShortcutHelp({bindings,base,close,apply}:{
  bindings:Bindings;base:Bindings;close:()=>void;apply:(value:Bindings)=>void
}){
  const [next,set]=useState(bindings)
  const labels={find:t('메뉴 검색','Find a menu'),help:t('단축키 도움말','Shortcut help'),focus:t('검색 입력으로 이동','Focus search')}
  return <Modal title={t('이 화면의 단축키','Page shortcuts')} close={close}>
    <p className="mb-4">{t('입력 중에는 편집기의 단축키가 우선합니다.','Editor shortcuts take priority while typing.')}</p>
    {(Object.keys(labels) as (keyof Bindings)[]).map(action=><label key={action} className="flex items-center justify-between gap-4 mb-3">
      {labels[action]}
      <select value={next[action]} onChange={event=>set({...next,[action]:event.target.value})}>
        {keys.map(key=><option key={key} value={key}>{key?displayKey(key):t('사용 안 함','Off')}</option>)}
      </select>
    </label>)}
    {conflict(next)&&<p role="alert">{t('단축키가 중복됩니다.','Shortcut already assigned.')}</p>}
    <div className="flex justify-end gap-2 mt-4">
      <Button variant="outline" onClick={()=>set(base)}>{t('업무 기본값','Page defaults')}</Button>
      <Button disabled={conflict(next)} onClick={()=>apply(next)}>{t('저장','Save')}</Button>
    </div>
  </Modal>
}
