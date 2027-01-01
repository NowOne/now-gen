import { useState } from 'react'
import { useMutation, useQuery } from '@tanstack/react-query'
import type { Row } from '../contracts'
import { execute, regionalLocale, t, timeZone } from '../network/api'
import { Button, ErrorText, Modal } from '../ui'
import { mayLeave, useEditGuard } from './lifecycle'
import { formatInstant, scheduleInstant } from './preferences'

export type State = {
  cntTitle: string
  cntType: string
  cntStatus: string
  draftRevOid: string
  draftVersion: number
  liveRevOid?: string
  liveVersion?: number
  canPublish: boolean
  canSubmit: boolean
  canReview: boolean
  reviewTarget?: { approvalOid: string; draftRevOid: string; version: number } | null
  canManage: boolean
  canCancel: boolean
  canRetry: boolean
  canStop: boolean
  scheduleEnabled: boolean
  eventVersion?: number
  event?: { oid: string; revOid: string; pubStatus: string; scheduledTime?: number; errorCode?: string; errorMessage?: string }
}

type Props = { oid: string; close: () => void; done: () => void }
type Action = { name: string; vars: Row; message: string }
const version = (number?: number) => number ? t('버전 ', 'Version ') + number : t('없음', 'None')
const when = (epoch: number) => formatInstant(Number(epoch), regionalLocale, timeZone) + ' (' + timeZone + ')'

function failure(code?: string) {
  switch (code) {
    case 'CLAIM_TIMEOUT': return t('예약 처리가 15분 동안 완료되지 않았습니다. 발행 상태를 확인하고 다시 시도하세요.', 'Publication timed out after 15 minutes. Check the status and retry.')
    case 'CONTENT_STATUS_INVALID': return t('게시할 수 없는 상태입니다. 글과 검토 상태를 확인한 뒤 다시 시도하세요.', 'Check the content and review status before retrying.')
    case 'REVISION_NOT_FOUND': return t('예약한 버전을 찾을 수 없습니다. 예약을 취소하고 작업본을 다시 예약하세요.', 'Scheduled version missing. Cancel and schedule the current draft.')
    default: return t('예약 발행 중 오류가 발생했습니다. 공개본을 확인한 뒤 다시 시도하세요.', 'Publication failed. Check the published version before retrying.')
  }
}

async function readState(cntOid: string, signal?: AbortSignal) {
  const result = await execute('publicationCmsContent', { cntOid }, signal)
  if (!result.item) throw Error(t('발행 상태를 확인할 수 없습니다.', 'Publication status unavailable.'))
  return result.item as State
}

export function Publication({ oid, close, done }: Props) {
  const state = useQuery({
    queryKey: ['publication', oid],
    queryFn: ({ signal }) => readState(oid, signal),
    gcTime: 0,
    refetchOnWindowFocus: false,
    refetchOnReconnect: false,
    retry: false,
  })
  const [local, setLocal] = useState('')
  const [feedback, setFeedback] = useState('')
  const [confirm, setConfirm] = useState<'schedule' | 'stop'>()
  const data = state.data
  const save = useMutation({
    mutationFn: async ({ name, vars, message }: Action) => {
      if (name.endsWith('ReviewCmsContent')) {
        const latest = await readState(oid)
        if (latest.draftRevOid !== data?.draftRevOid || latest.cntStatus !== data.cntStatus ||
            latest.reviewTarget?.approvalOid !== data.reviewTarget?.approvalOid ||
            latest.reviewTarget?.draftRevOid !== data.reviewTarget?.draftRevOid ||
            latest.reviewTarget?.version !== data.reviewTarget?.version ||
            (name !== 'submitReviewCmsContent' && !latest.canReview))
          throw Error(t('글이 변경되었습니다. 다시 열어 버전을 확인하세요.', 'Content changed. Reopen to check the version.'))
      }
      const result = await execute(name, vars)
      if (!result.item) throw Error(t('변경 결과를 확인할 수 없습니다.', 'No change was confirmed.'))
      return message
    },
    onSuccess: async () => {
      setLocal('')
      setFeedback('')
      setConfirm(undefined)
      done()
      await state.refetch()
    },
  })
  useEditGuard(Boolean(local || feedback || save.isPending))
  const event = data?.event
  const active = event && ['WAITING', 'SCHEDULED', 'APPROVED', 'RUNNING', 'FAILED'].includes(event.pubStatus)
  const instant = scheduleInstant(local, timeZone)
  const valid = instant !== null && instant > Date.now()
  const draftRevOid = data?.draftRevOid
  const modified = draftRevOid && draftRevOid !== data?.liveRevOid
  const post = data?.cntType === 'POST'
  function review(action: 'submit' | 'approve' | 'reject') {
    save.mutate({
      name: action + 'ReviewCmsContent',
      vars: { request: {
        cntOid: oid,
        feedback: feedback.trim() || null,
        ...(action !== 'submit' && data?.reviewTarget ? { reviewTarget: data.reviewTarget } : {}),
      } },
      message: {
        submit: t('검토를 요청했습니다.', 'Review requested.'),
        approve: t('승인했습니다.', 'Approved.'),
        reject: t('반려했습니다.', 'Rejected.'),
      }[action],
    })
  }
  return (
    <Modal title={t('발행 관리', 'Publication')} close={() => !save.isPending && mayLeave() && close()}>
      {state.isPending && <p role="status">{t('발행 상태 확인 중…', 'Loading publication status…')}</p>}
      <ErrorText error={state.error} />
      {state.isError && <Button onClick={() => state.refetch()}>{t('다시 조회', 'Reload')}</Button>}
      {save.isSuccess && <p role="status" className="mb-3 text-[color:var(--positive)]">{save.data}</p>}
      {data && !state.isError && (
        <fieldset className="grid min-w-0 gap-4" disabled={save.isPending || state.isFetching}>
          <h3 className="font-semibold break-words">{data.cntTitle}</h3>
          <dl className="details">
            <div><dt>{t('현재 공개본', 'Published')}</dt><dd>{version(data.liveVersion)}</dd></div>
            <div><dt>{t('작업본', 'Working copy')}</dt><dd>{version(data.draftVersion)}
              {modified && data.liveRevOid && t(' · 수정본 있음', ' · Unpublished changes')}
              {data.cntStatus === 'REVIEW' && t(' · 검토 중', ' · In review')}
            </dd></div>
          </dl>
          {confirm === 'stop' ? (
            <div className="grid gap-3">
              <p>{version(data.liveVersion)}{t('의 공개를 중단합니다. 이력과 작업본은 유지됩니다.', ' will no longer be public. History and drafts are retained.')}</p>
              {active && <p>{t('기존 예약은 유지됩니다. 다음 발행도 막으려면 예약을 별도로 취소하세요.', 'The next publication remains scheduled. Cancel it separately if needed.')}</p>}
              <div className="flex flex-wrap gap-2">
                <Button variant="danger" onClick={() => save.mutate({
                  name: 'stopPublicationCmsContent', vars: { oid, liveRevOid: data.liveRevOid },
                  message: t('게시를 중단했습니다.', 'Publication stopped.'),
                })}>{t('중단 확정', 'Confirm stop')}</Button>
                <Button onClick={() => setConfirm(undefined)}>{t('돌아가기', 'Back')}</Button>
              </div>
            </div>
          ) : confirm === 'schedule' && instant !== null ? (
            <div className="grid gap-3">
              <p>{version(data.draftVersion)} · {when(instant)}</p>
              <p>{post ? t('이 버전을 예약하시겠습니까?', 'Schedule this version?') :
                t('검토 승인을 받아야 예약 시각 이후에 공개됩니다.', 'This version requires approval and cannot go live before its scheduled time.')}</p>
              <div className="flex flex-wrap gap-2">
                <Button variant="default" onClick={() => {
                  if (instant <= Date.now()) return setConfirm(undefined)
                  save.mutate({
                    name: 'scheduleCmsContentPubEvent', vars: { cntOid: oid, draftRevOid, scheduledTime: instant },
                    message: t('발행을 예약했습니다.', 'Publication scheduled.'),
                  })
                }}>{t('예약 확정', 'Confirm schedule')}</Button>
                <Button onClick={() => setConfirm(undefined)}>{t('돌아가기', 'Back')}</Button>
              </div>
            </div>
          ) : (
            <>
              {active && (
                <section className="grid gap-2 rounded bg-muted p-3">
                  <h4 className="font-semibold">{t('예약 대상', 'Scheduled')} · {version(data.eventVersion)}</h4>
                  {event.scheduledTime && <p>{when(event.scheduledTime)}</p>}
                  {event.pubStatus === 'WAITING' && data.cntStatus === 'DRAFT' && (
                    <p>{t('검토 요청이 필요합니다. 다른 담당자가 승인해야 예약한 버전이 공개됩니다.', 'Request a review. Another reviewer must approve the scheduled version.')}</p>
                  )}
                  {event.pubStatus === 'WAITING' && data.cntStatus === 'REVIEW' && (
                    <>
                      <p>{t('검토 승인을 기다리고 있어 공개되지 않습니다.', 'Waiting for approval before publication.')}</p>
                      <p>{t('수정하려면 승인 또는 반려를 기다리거나 예약을 취소하세요.', 'To edit, wait for approval or rejection, or cancel the schedule.')}</p>
                    </>
                  )}
                  {event.pubStatus === 'APPROVED' && <p>{t('승인 완료 · 예약 발행 대기', 'Approved · Awaiting publication')}</p>}
                  {event.pubStatus === 'RUNNING' && <p>{t('발행 처리 중입니다.', 'Publishing…')}</p>}
                  {event.pubStatus === 'FAILED' && <p role="alert">{failure(event.errorCode)}</p>}
                  {event.revOid !== draftRevOid && <p>{t('수정본으로 바꾸려면 기존 예약을 취소하고 다시 예약하세요.', 'To use the new draft, cancel and schedule it again.')}</p>}
                  <div className="flex flex-wrap gap-2">
                    {data.canRetry && data.scheduleEnabled && event.pubStatus === 'FAILED' && (
                      <Button onClick={() => save.mutate({
                        name: 'requeueCmsContentPubEvent', vars: { oid: event.oid }, message: t('재시도를 요청했습니다.', 'Retry requested.'),
                      })}>{t('다시 시도', 'Retry')}</Button>
                    )}
                    {data.canCancel && event.pubStatus !== 'RUNNING' && (
                      <Button onClick={() => save.mutate({
                        name: 'cancelCmsContentPubEvent', vars: { oid: event.oid },
                        message: t('예약을 취소했습니다. 현재 공개본은 유지됩니다.', 'Schedule cancelled. Current publication retained.'),
                      })}>{t('예약 취소', 'Cancel schedule')}</Button>
                    )}
                  </div>
                </section>
              )}
              {data.canReview && (
                <label>{t('검토 의견 · 반려 시 필수', 'Review note · Required to reject')}
                  <textarea name="request" rows={2} value={feedback} onChange={(e) => setFeedback(e.target.value)} />
                </label>
              )}
              <div className="flex flex-wrap gap-2">
                {data.canPublish && post && !active && (
                  <Button variant="default" onClick={() => save.mutate({
                    name: 'publishImmediatelyCmsContent', vars: { oid, draftRevOid }, message: t('지금 게시했습니다.', 'Published.'),
                  })}>{t('지금 게시', 'Publish now')}</Button>
                )}
                {data.canSubmit && !post && <Button variant="default" onClick={() => review('submit')}>{t('검토 요청', 'Request review')}</Button>}
                {data.canReview && !post && (
                  <>
                    <Button variant="default" onClick={() => review('approve')}>{t('승인', 'Approve')}</Button>
                    <Button disabled={!feedback.trim()} onClick={() => review('reject')}>{t('반려', 'Reject')}</Button>
                  </>
                )}
                {data.canStop && data.liveRevOid && <Button variant="danger" onClick={() => setConfirm('stop')}>{t('게시 중단', 'Stop publication')}</Button>}
                <Button variant="ghost" onClick={() => { setFeedback(''); save.reset(); void state.refetch() }}>{t('상태 새로고침', 'Refresh status')}</Button>
              </div>
              {!data.scheduleEnabled && (data.canManage || active) && <p>{t('이 회사는 예약 처리가 꺼져 있어 발행을 예약할 수 없습니다.', 'Scheduled publishing is disabled for this company.')}</p>}
              {data.canManage && data.scheduleEnabled && !active && modified && (
                <div className="flex flex-wrap items-end gap-2 border-t border-line pt-3">
                  <label className="min-w-0 grow">{t('예약 일시', 'Schedule time')} ({timeZone})
                    <input name="scheduledTime" type="datetime-local" value={local} onChange={(e) => setLocal(e.target.value)} />
                  </label>
                  <Button disabled={!valid} onClick={() => setConfirm('schedule')}>{t('예약하기', 'Schedule')}</Button>
                  {local && !valid && <p role="alert">{t('선택한 시간대에서 유효한 미래 시각을 입력하세요.', 'Choose a valid future time in this time zone.')}</p>}
                </div>
              )}
            </>
          )}
          {save.isPending && <p role="status">{t('적용 중…', 'Saving…')}</p>}
          <ErrorText error={save.error} />
        </fieldset>
      )}
    </Modal>
  )
}
