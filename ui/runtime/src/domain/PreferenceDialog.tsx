import { useId } from 'react'
import { regions } from './preferences'
import { NoticePreferences } from './NoticePreferences'
import { ProfileForm } from './ProfileForm'
import { MessageForm } from './MessageForm'
import { canManageMessages } from '../network/messages'
import { preferenceId, preferences, t } from '../network/api'
import { Button, Modal } from '../ui'
import { mayLeave } from './lifecycle'

export function PreferenceDialog({ close, password }: { close: () => void; password?: string }) {
  const formId = useId()
  const zones = new Set(['UTC', ...Intl.supportedValuesOf('timeZone')])
  return (
    <Modal title={t('환경설정', 'Preferences')} close={close}
      footer={<div className="flex flex-wrap justify-end gap-2">
        <Button onClick={() => {
          if (!mayLeave()) return
          sessionStorage.removeItem(preferenceId)
          location.reload()
        }}>{t('개인 설정 초기화', 'Reset preferences')}</Button>
        <Button form={formId} type="submit" variant="default">{t('적용', 'Apply')}</Button>
      </div>}>
      <form
        id={formId}
        className="grid gap-4"
        onSubmit={(event) => {
          event.preventDefault()
          if (!mayLeave()) return
          sessionStorage.setItem(preferenceId, JSON.stringify(Object.fromEntries(new FormData(event.currentTarget))))
          location.reload()
        }}
      >
        <label>{t('화면 테마', 'Theme')}
          <select name="theme" defaultValue={preferences.theme}>
            <option value="light">{t('밝게', 'Light')}</option>
            <option value="dark">{t('어둡게', 'Dark')}</option>
          </select>
        </label>
        <label>{t('언어', 'Language')}
          <select name="selectedLang" defaultValue={preferences.selectedLang}>
            <option value="">{t('기본 설정', 'Default')}</option>
            <option value="ko">한국어</option>
            <option value="en">English</option>
          </select>
        </label>
        <label>{t('지역 형식', 'Regional format')}
          <select name="region" defaultValue={preferences.region}>
            <option value="">{t('기본 설정', 'Default')}</option>
            {regions.map(region => <option key={region}>{region}</option>)}
          </select>
        </label>
        <label>{t('표시 통화', 'Display currency')}
          <select name="currency" defaultValue={preferences.currency}>
            <option value="">{t('기본 설정', 'Default')}</option>
            {Intl.supportedValuesOf('currency').map(code => <option key={code}>{code}</option>)}
          </select>
        </label>
        <label>{t('시간대', 'Time zone')}
          <select name="userZone" defaultValue={preferences.userZone}>
            <option value="">{t('기본 설정', 'Default')}</option>
            {[...zones].map(zone => <option key={zone}>{zone}</option>)}
          </select>
        </label>
        {password && <a href={password}>{t('비밀번호 변경', 'Change password')}</a>}
        <p>{t('현재 탭에서만 적용됩니다.', 'Changes apply only to this tab.')}</p>
      </form>
      <ProfileForm />
      <NoticePreferences />
      {canManageMessages && <MessageForm />}
    </Modal>
  )
}
