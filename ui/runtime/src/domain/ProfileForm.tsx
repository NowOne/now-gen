import { useMutation, useQuery } from '@tanstack/react-query'
import { useState } from 'react'
import { preferenceId, readonly, t } from '../network/api'
import { contact, readProfile, requestAlias, updateProfile } from '../network/profile'
import { Button, ErrorText } from '../ui'

/** 서버가 허용한 본인 항목만 전송한다. 인증 대기 중인 새 주소를 브라우저 저장소에 쓰지 않는다. */
export function ProfileForm() {
  const profile = useQuery({
    queryKey: ['my-profile', preferenceId],
    queryFn: ({ signal }) => readProfile(signal),
    enabled: !readonly,
    retry: false,
    gcTime: 0,
  })
  const [pending, setPending] = useState(false)
  const [message, setMessage] = useState('')
  const change = useMutation({
    mutationFn: async ({ field, value }: { field: string; value: string }) => {
      setMessage('')
      if (field === 'cancel' || field === 'confirm') {
        try {
          await contact(field, field === 'confirm' ? { code: value } : undefined)
        } finally {
          setPending(false)
        }
        if (field === 'cancel') return t('변경을 취소했습니다.', 'Change cancelled.')
      } else if (field === 'userAlias' && profile.data?.aliasApproval) {
        await requestAlias(value)
        return t('별칭 변경을 신청했습니다. 결재함에서 진행 상태를 확인하세요.', 'Alias change submitted. Check your approval inbox for updates.')
      } else if (profile.data?.required.includes(field)) {
        await contact('start', { channel: field === 'userEmail' ? 'EMAIL' : 'MOBILE', value })
        setPending(true)
        return t('5분 내에 인증 코드를 입력하세요.', 'Enter the verification code within five minutes.')
      } else {
        await updateProfile({ [field]: value })
      }
      await profile.refetch()
      return t('프로필을 변경했습니다.', 'Profile updated.')
    },
    onSuccess: setMessage,
  })
  const data = profile.data
  if (!data?.editable?.length) return null
  const fields = [
    ['userName', t('이름', 'Name'), data.userName],
    ['userAlias', t('별칭', 'Alias'), data.userAlias],
    ['userLocale', t('프로필 언어', 'Profile locale'), data.userLocale],
    ['userPicture', t('프로필 이미지 ID', 'Picture ID'), data.userPicture],
    ['userEmail', t('업무 이메일', 'Work email'), data.userEmail],
    ['handPhone', t('휴대전화', 'Mobile'), data.handPhone],
  ] as const
  return (
    <details className="mt-3">
      <summary>{t('내 프로필', 'My profile')}</summary>
      {pending ? (
        <form className="grid gap-2 mt-2" onSubmit={(event) => {
          event.preventDefault()
          change.mutate({ field: 'confirm', value: String(new FormData(event.currentTarget).get('code')) })
        }}>
          <label>{t('인증 코드', 'Verification code')}
            <input name="code" autoComplete="one-time-code" required />
          </label>
          <Button type="submit" disabled={change.isPending}>{t('인증하고 변경', 'Verify and change')}</Button>
          <Button type="button" disabled={change.isPending} onClick={() => change.mutate({ field: 'cancel', value: '' })}>
            {t('인증 취소', 'Cancel verification')}
          </Button>
        </form>
      ) : fields.filter(([field]) => data.editable.includes(field)).map(([field, label, current]) => {
        const approval = field === 'userAlias' && data.aliasApproval
        const verify = !approval && data.required.includes(field)
        return (
          <form key={field} className="flex items-end gap-2 mt-2" onSubmit={(event) => {
            event.preventDefault()
            change.mutate({ field, value: String(new FormData(event.currentTarget).get('next')) })
            event.currentTarget.reset()
          }}>
            <label className="grow">{label} · {current || '—'}
              <input name="next" type={field === 'userEmail' ? 'email' : 'text'}
                autoComplete="off" maxLength={approval ? 200 : undefined} required disabled={verify && !data.verification} />
            </label>
            <Button type="submit" disabled={change.isPending || (verify && !data.verification)}>
              {approval ? t('결재 신청', 'Request approval') : verify ? t('인증 요청', 'Verify') : t('저장', 'Save')}
            </Button>
          </form>
        )
      })}
      <p role="status">{message}</p>
      <ErrorText error={change.error} />
    </details>
  )
}
