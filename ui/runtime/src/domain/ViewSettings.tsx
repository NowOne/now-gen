import { useState, type ReactNode } from 'react'
import { type Screen } from '../contracts'
import { preferenceId, t } from '../network/api'
import { Button, ErrorText } from '../ui'
import { composeView, displayLayer, personalViewKey } from './views'
import { mayLeave } from './lifecycle'

export function ViewSettings({screen, render}: {screen:Screen; render:(s:Screen)=>ReactNode}) {
  const key = personalViewKey(preferenceId,screen.route)
  const data = document.documentElement.dataset
  const [personal,save] = useState(() => displayLayer(sessionStorage[key],screen.route))
  const [mode,select] = useState('personal')
  const [error,fail]=useState('')
  const layers = [displayLayer(data.solutionViews,screen.route),displayLayer(data.companyViews,screen.route),
    displayLayer(data.roleViews,screen.route),personal]
  const count = {standard:0,shared:2,role:3,personal:4}[mode] ?? 4
  let view = screen
  let blocked = false
  try {
    view = composeView(screen,layers.slice(0,count))
  } catch {
    blocked = true
  }
  return (
    <>
      <details className="mb-3" data-view-settings>
        <summary>{t('보기 설정','View settings')}</summary>
        <div className="flex items-end flex-wrap gap-2 mt-2">
          <label>{t('현재 보기','Current view')}
            <select value={mode} onChange={e=>{ if(mayLeave()) select(e.target.value) }}>
              <option value="standard">{t('표준','Standard')}</option>
              <option value="shared">{t('공유','Shared')}</option>
              <option value="role">{t('역할','Role')}</option>
              <option value="personal">{t('개인','Personal')}</option>
            </select>
          </label>
          {mode==='personal' && <form className="flex flex-wrap gap-2 items-end" key={key+JSON.stringify(personal)} onSubmit={e=>{
            e.preventDefault()
            if (!mayLeave()) return
            const form = new FormData(e.currentTarget)
            const change = {title:String(form.get('title')),pageSize:Number(form.get('size'))}
            try {
              composeView(screen,[...layers.slice(0,3),change])
              sessionStorage.setItem(key,JSON.stringify({[screen.route]:change}))
              save(change)
              fail('')
            } catch {fail(t('보기 값을 확인하세요.','Check the view settings.'))}
          }}>
            <label>{t('개인 보기 이름','Personal title')}<input name="title" required maxLength={100} defaultValue={view.title}/></label>
            <label>{t('목록 행 수','Rows per page')}<input name="size" required type="number" min="1" max="1000" defaultValue={view.pageSize}/></label>
            <Button type="submit">{t('개인 보기 저장','Save view')}</Button>
            <Button onClick={()=>{ if(mayLeave()){ sessionStorage.removeItem(key); save({}); fail('') } }}>
              {t('개인 보기 초기화','Reset view')}
            </Button>
          </form>}
        </div>
        <ErrorText error={error}/>
      </details>
      {blocked ? <ErrorText error="보기 설정에서 허용된 필드를 확인하세요."/> : render(view)}
    </>
  )
}
