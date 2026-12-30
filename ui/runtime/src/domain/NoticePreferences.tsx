import { useMutation, useQuery } from '@tanstack/react-query'
import { admin, preferenceId, readonly, request, t } from '../network/api'
import { ErrorText } from '../ui'

const endpoint = admin + '/api/notices/preferences'
const levels = ['NORMAL', 'OPTIONAL', 'REQUIRED', 'CRITICAL'] as const
type Level = typeof levels[number]

// 제공자가 없는 솔루션에서는 나머지 개인 설정의 저장을 막지 않는다.
export function NoticePreferences() {
  const current = useQuery({
    queryKey: ['notice-preferences', preferenceId],
    queryFn: async ({signal}) => {
      const response = await request(endpoint, { signal, cache: 'no-store' })
      if (!levels.every(level => typeof response?.[level] === 'boolean')) return null
      return response as Record<Level, boolean>
    },
    retry: false, gcTime: 0, enabled: !readonly && document.documentElement.dataset.notices === 'true',
  })
  const change = useMutation({
    mutationFn: ({level, enabled}: {level: 'NORMAL' | 'OPTIONAL'; enabled: boolean}) =>
      request(endpoint + '?' + new URLSearchParams({ level, enabled:String(enabled) }), {method:'PUT'}),
    onSuccess: async () => { await current.refetch() },
  })
  if (!current.data) return null
  const labels = {
    NORMAL: t('일반 알림','Normal notifications'),
    OPTIONAL: t('선택 알림','Optional notifications'),
    REQUIRED: t('필수 알림','Required notifications'),
    CRITICAL: t('긴급 알림','Critical notifications'),
  }
  return (
    <details className="mt-3">
      <summary>{t('알림 설정','Notification preferences')}</summary>
      {levels.map(level => {
        const fixed = level === 'REQUIRED' || level === 'CRITICAL'
        return (
          <label key={level} className="flex gap-2 mt-2">
            <input type="checkbox" checked={fixed || (change.isPending && change.variables?.level === level ? change.variables.enabled : current.data![level])} disabled={fixed || change.isPending}
              onChange={event => {
                if (!fixed) change.mutate({level, enabled:event.target.checked})
              }} />
            {labels[level]}
          </label>
        )
      })}
      {change.isSuccess && <p role="status">{t('알림 설정을 저장했습니다.','Notification preferences saved.')}</p>}
      <ErrorText error={change.error} />
    </details>
  )
}
