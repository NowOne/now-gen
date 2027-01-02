import { useRef, useState } from 'react'
import { useQuery } from '@tanstack/react-query'
import {
  Check,
  ChevronLeft,
  ChevronRight,
  Clock3,
  ExternalLink,
  History,
  Inbox,
  RotateCw,
  Send,
  X,
} from 'lucide-react'
import { admin, base, readonly, regionalLocale, request, t, timeZone } from '../network/api'
import { registerCommand } from './palette'
import { Button, Modal } from '../ui'
import '../styles/approval.css'

const boxes = [
  ['WAITING', t('결재 대기', 'Awaiting me'), Inbox],
  ['SUBMITTED', t('내 신청', 'Submitted'), Send],
  ['PROCESSED', t('처리 이력', 'Reviewed'), History],
] as const
type Box = (typeof boxes)[number][0]
const commands = {
  APPROVE: t('승인', 'Approve'),
  REJECT: t('반려', 'Reject'),
  WITHDRAW: t('신청 회수', 'Withdraw'),
  REVOKE: t('승인 철회', 'Revoke approval'),
  CANCEL: t('반영 취소', 'Cancel execution'),
  EXECUTE: t('지금 반영', 'Execute'),
  COMPENSATE: t('반영 되돌리기', 'Reverse execution'),
}
type Command = keyof typeof commands
type Item = {
  receipt: { oid: string; version: number; status: string }
  action: string
  requester: string
  requestedAt: number
  step: number
  execution: string
  preview?: { summary: string; preview?: string; link?: string }
}
type Rows = { items: Item[]; more: boolean; enabled: boolean }
type Detail = {
  item: Item
  commands: Command[]
  mode: string
  scheduledAt?: number
  ruleVersion: string
  evidence?: string
  steps: {
    number: number
    state: string
    due?: number
    decisions: { actor: string; status: string; time: number; reason?: string }[]
  }[]
  attempts: {
    number: number
    status: string
    ref?: string
    error?: string
    started?: number
    finished?: number
  }[]
  history: { sequence: number; type: string; actor?: string; time: number; reason?: string }[]
}
const names: Record<string, string> = {
  APPROVED: t('승인', 'Approved'),
  REJECTED: t('반려', 'Rejected'),
  WITHDRAWN: t('회수', 'Withdrawn'),
  REVOKED: t('승인 철회', 'Revoked'),
  EXPIRED: t('만료', 'Expired'),
  PENDING: t('대기', 'Pending'),
  WAITING: t('예정', 'Upcoming'),
  SKIPPED: t('건너뜀', 'Skipped'),
  CLOSED: t('종료', 'Closed'),
  RUNNING: t('반영 중', 'Running'),
  FAILED: t('반영 실패', 'Failed'),
  BLOCKED: t('반영 차단', 'Blocked'),
  CANCELLED: t('반영 취소', 'Cancelled'),
  SUCCEEDED: t('반영 완료', 'Applied'),
  COMPENSATED: t('반영 복구', 'Reversed'),
  REQUESTED: t('신청', 'Submitted'),
  APPLIED: t('반영 완료', 'Applied'),
  NOT_REQUIRED: t('승인 생략', 'Not required'),
  STARTED: t('반영 시작', 'Started'),
  NOTIFIED: t('알림 전송', 'Notified'),
  NOTICE_SKIPPED: t('알림 생략', 'Notice skipped'),
  DUE_NOTIFY: t('기한 알림', 'Reminder'),
  DUE_REASSIGN: t('재배정', 'Reassigned'),
  DUE_ESCALATE: t('상위 보고', 'Escalated'),
  MANUAL: t('수동', 'Manual'),
  SCHEDULED: t('예약', 'Scheduled'),
  EXTERNAL: t('업무 예약', 'Business schedule'),
  IMMEDIATE: t('즉시', 'Immediate'),
  ASYNC: t('비동기', 'Asynchronous'),
  CUSTOM: t('업무 지정', 'Custom'),
}
const date = (ms?: number) =>
  ms == null
    ? '—'
    : new Intl.DateTimeFormat(regionalLocale, { dateStyle: 'medium', timeStyle: 'short', timeZone }).format(
        ms,
      )
const subject = (row: Item) => row.preview?.summary || row.action
const call = <T,>(path: string, data: unknown, signal?: AbortSignal): Promise<T> =>
  request(admin + '/api/approval/' + path, {
    method: 'POST',
    body: JSON.stringify(data),
    signal,
    cache: 'no-store',
  })
function errorText(error: unknown) {
  const status = error instanceof Error ? error.message : ''
  if (status.startsWith('403'))
    return t(
      '접근 권한 또는 결재 상태가 변경되었습니다. 목록을 새로고침하세요.',
      'Access or approval status changed. Refresh the inbox.',
    )
  if (status.startsWith('409'))
    return t(
      '다른 사용자가 먼저 처리했습니다. 목록을 새로고침하세요.',
      'This request changed. Refresh the inbox.',
    )
  if (status.startsWith('503'))
    return t('전자결재 모듈이 설치되지 않았습니다.', 'The approval service is unavailable.')
  return t(
    '처리 결과를 확인할 수 없습니다. 목록을 새로고침하세요.',
    'Unable to verify the result. Refresh the inbox.',
  )
}
function Badge({ state, execution = false }: { state: string; execution?: boolean }) {
  return (
    <span className="ap-badge" data-state={state}>
      {state === 'PENDING'
        ? execution
          ? t('반영 대기', 'Queued')
          : t('결재 대기', 'Pending')
        : (names[state] ?? state)}
    </span>
  )
}
export function ApprovalInbox({ size, widget }: { size: number; widget: string }) {
  const [box, setBox] = useState<Box>('WAITING')
  const [page, setPage] = useState(0)
  const [selected, setSelected] = useState<Item>()
  const [notice, setNotice] = useState('')
  const limit = Math.min(size, 99)
  const rows = useQuery({
    queryKey: ['approval', box, page, limit],
    queryFn: ({ signal }) => call<Rows>('list', { box, offset: page * limit, size: limit }, signal),
  })
  function reload() {
    setNotice('')
    setSelected(undefined)
    void rows.refetch()
  }
  return (
    <section className="panel ap-inbox" data-widget={widget} aria-busy={rows.isFetching}>
      <div className="ap-bar">
        <nav aria-label={t('결재함 구분', 'Inboxes')}>
          {boxes.map(([id, title, Icon]) => (
            <button
              key={id}
              type="button"
              aria-pressed={box === id}
              onClick={() => {
                if (box === id) return
                setNotice('')
                setSelected(undefined)
                setPage(0)
                setBox(id)
              }}
            >
              <Icon size={16} aria-hidden />
              {title}
            </button>
          ))}
        </nav>
        <Button
          variant="ghost"
          aria-label={t('목록 새로고침', 'Refresh inbox')}
          disabled={rows.isFetching}
          onClick={reload}
        >
          <RotateCw size={16} />
        </Button>
      </div>
      {notice && (
        <p className="ap-notice" role="status">
          {notice}
        </p>
      )}
      {rows.isError ? (
        <p className="ap-message" role="alert">
          {errorText(rows.error)}
        </p>
      ) : rows.isPending ? (
        <p className="ap-message" role="status">
          {t('결재함을 불러오는 중입니다.', 'Loading inbox…')}
        </p>
      ) : !rows.data.items.length ? (
        <div className="ap-message">
          <Inbox size={32} aria-hidden />
          {rows.data.enabled === false
            ? t(
                '이 서버에 전자결재 모듈이 설치되지 않았습니다.',
                'Approvals are not installed on this server.',
              )
            : page
              ? t('이 페이지에 남은 요청이 없습니다.', 'No more requests on this page.')
              : box === 'WAITING'
                ? t('결재할 요청이 없습니다.', 'No pending requests.')
                : box === 'SUBMITTED'
                  ? t('신청한 내역이 없습니다.', 'No submitted requests.')
                  : t('처리한 내역이 없습니다.', 'No reviewed requests.')}
        </div>
      ) : (
        <div>
          <div className="ap-row ap-head" aria-hidden>
            <span>{t('제목 · 업무', 'Subject · Action')}</span>
            <span>{t('신청자', 'Requester')}</span>
            <span>{t('신청 일시', 'Submitted')}</span>
            <span>{t('진행 상태', 'Progress')}</span>
          </div>
          {rows.data.items.map((row) => (
            <button
              type="button"
              key={row.receipt.oid}
              ref={registerCommand('INBOX',t('결재 검토','Review request')+' · '+subject(row))}
              className="ap-row ap-item"
              onClick={() => setSelected(row)}
            >
              <span>
                <strong>{subject(row)}</strong>
                <small>
                  {row.action}
                  {row.step > 0 ? ' · ' + row.step + t('단계', ' step') : ''}
                </small>
              </span>
              <span>{row.requester}</span>
              <span className="ap-time">{date(row.requestedAt)}</span>
              <span className="ap-tags">
                <Badge state={row.receipt.status} />
                {row.execution !== 'NONE' && <Badge state={row.execution} execution />}
              </span>
              <ChevronRight size={16} aria-hidden />
            </button>
          ))}
        </div>
      )}
      <div className="ap-pages">
        <Button
          variant="ghost"
          aria-label={t('이전 페이지', 'Previous page')}
          disabled={!page || rows.isFetching}
          onClick={() => setPage(page - 1)}
        >
          <ChevronLeft size={16} />
        </Button>
        <span>{page + 1}</span>
        <Button
          variant="ghost"
          aria-label={t('다음 페이지', 'Next page')}
          disabled={!rows.data?.more || rows.isFetching || rows.isError}
          onClick={() => setPage(page + 1)}
        >
          <ChevronRight size={16} />
        </Button>
      </div>
      {selected && (
        <RequestDetail
          row={selected}
          close={() => setSelected(undefined)}
          done={() => {
            setSelected(undefined)
            setNotice(t('처리 요청을 접수했습니다.', 'Request received.'))
            if (page && rows.data?.items.length === 1) setPage(page - 1)
            else void rows.refetch()
          }}
        />
      )}
    </section>
  )
}

function RequestDetail({ row, close, done }: { row: Item; close: () => void; done: () => void }) {
  const target = { oid: row.receipt.oid, action: row.action }
  const result = useQuery({
    queryKey: ['approval-detail', target],
    queryFn: ({ signal }) => call<Detail>('detail', target, signal),
  })
  const [reason, setReason] = useState('')
  const [choice, setChoice] = useState<Command>()
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const submitting = useRef(false)
  const data = result.data
  const item = data?.item
  const required = choice && choice !== 'APPROVE' && choice !== 'EXECUTE'
  async function submit() {
    if (!choice || !item || readonly || submitting.current || error || (required && !reason.trim())) return
    submitting.current = true
    setBusy(true)
    try {
      await call('command', {
        ...target,
        command: choice,
        version: item.receipt.version,
        reason: reason.trim() || null,
        key: Array.from(crypto.getRandomValues(new Uint32Array(4))).join('-'),
      })
      done()
    } catch (e) {
      setError(errorText(e))
      setBusy(false)
    }
  }
  function label(key: Command) {
    return key === 'EXECUTE' && item?.execution === 'FAILED' ? t('재시도', 'Retry') : commands[key]
  }
  const link = item?.preview?.link
  const safeLink =
    link &&
    /^\/(?!\/)/.test(link) &&
    !/[\\\x00-\x1f]/.test(link) &&
    new URL(base + link, location.origin).origin === location.origin
  return (
    <Modal
      title={t('결재 상세', 'Request details')}
      close={() => {
        if (!busy) close()
      }}
      footer={
        <div className="ap-actions">
          {error ? (
            <Button onClick={close}>{t('닫기', 'Close')}</Button>
          ) : choice ? (
            <>
              <Button
                disabled={busy}
                onClick={() => {
                  setReason('')
                  setChoice(undefined)
                }}
              >
                {t('뒤로', 'Back')}
              </Button>
              <Button
                variant={choice === 'APPROVE' || choice === 'EXECUTE' ? 'default' : 'danger'}
                disabled={busy || (!!required && !reason.trim())}
                onClick={submit}
              >
                {busy ? t('처리 중…', 'Processing…') : label(choice) + t(' 확인', ' · Confirm')}
              </Button>
            </>
          ) : !readonly && data?.commands?.length ? (
            data.commands.map((key) => (
              <Button
                key={key}
                variant={key === 'APPROVE' || key === 'EXECUTE' ? 'default' : 'danger'}
                onClick={() => setChoice(key)}
              >
                {key === 'APPROVE' ? <Check size={16} /> : key === 'REJECT' ? <X size={16} /> : null}
                {label(key)}
              </Button>
            ))
          ) : (
            <Button onClick={close}>{t('닫기', 'Close')}</Button>
          )}
        </div>
      }
    >
      {result.isError ? (
        <p role="alert">{errorText(result.error)}</p>
      ) : !data || !item ? (
        <p role="status">{t('불러오는 중…', 'Loading…')}</p>
      ) : (
        <div className="ap-detail">
          <div className="ap-tags">
            <Badge state={item.receipt.status} />
            {item.execution !== 'NONE' && <Badge state={item.execution} execution />}
          </div>
          <h2>{subject(item)}</h2>
          <p className="ap-time">
            {item.action} · {item.requester} · {date(item.requestedAt)}
          </p>
          {item.preview?.preview && <p className="ap-preview">{item.preview.preview}</p>}
          {safeLink && (
            <a href={base + link} target="_blank" rel="noopener noreferrer">
              {t('업무 상세 열기', 'Open source')} <ExternalLink size={14} />
            </a>
          )}
          {choice && !error && (
            <label className="ap-confirm">
              {label(choice)}
              {choice !== 'EXECUTE' &&
                (required
                  ? t(' · 사유 필수', ' · Reason required')
                  : t(' · 의견 선택', ' · Optional comment'))}
              {choice === 'EXECUTE' ? (
                <span>{t('이 요청을 지금 반영할까요?', 'Execute this request now?')}</span>
              ) : (
                <textarea
                  autoFocus
                  disabled={busy}
                  required={!!required}
                  value={reason}
                  onChange={(event) => setReason(event.target.value)}
                  maxLength={500}
                  rows={3}
                  placeholder={t('500자 이내로 입력하세요.', 'Up to 500 characters')}
                />
              )}
            </label>
          )}
          {error && <p role="alert">{error}</p>}
          {!!data.steps?.length && (
            <section>
              <h3>{t('결재선', 'Review steps')}</h3>
              {data.steps.map((step) => (
                <div key={step.number} className="ap-step">
                  <div className="ap-tags">
                    <strong>
                      {step.number}
                      {t('단계', ' · Step')}
                    </strong>
                    <Badge state={step.state} />
                    {step.due && (
                      <span className="ap-time">
                        {t('기한', 'Due')} {date(step.due)}
                      </span>
                    )}
                  </div>
                  {step.decisions?.map((d) => (
                    <div key={d.actor}>
                      <b>{d.actor}</b> · {names[d.status]} · {date(d.time)}
                      {d.reason && <p>{d.reason}</p>}
                    </div>
                  ))}
                </div>
              ))}
            </section>
          )}
          <section>
            <h3>
              {t('업무 반영', 'Execution')} · {names[data.mode] ?? data.mode}
            </h3>
            {data.scheduledAt && <span className="ap-time">{date(data.scheduledAt)}</span>}
            {data.attempts?.map((a) => (
              <p key={a.number}>
                #{a.number} · <Badge state={a.status} execution /> {a.ref} {a.error}{' '}
                {a.finished && date(a.finished)}
              </p>
            ))}
          </section>
          {data.evidence && (
            <details>
              <summary>{t('증빙 보기', 'Evidence')}</summary>
              <p className="ap-preview">{data.evidence}</p>
            </details>
          )}
          <details>
            <summary>
              {t('처리 이력', 'History')} · {data.history?.length ?? 0}
            </summary>
            {data.history?.map((event) => (
              <div className="ap-event" key={event.sequence}>
                <Clock3 size={14} aria-hidden />
                {names[event.type] ?? event.type} {event.actor} · {date(event.time)}
                {event.reason && <p>{event.reason}</p>}
              </div>
            ))}
            <small>
              {t('요청 번호', 'Request ID')} {item.receipt.oid} · {t('규칙 버전', 'Rule version')}{' '}
              {data.ruleVersion}
            </small>
          </details>
        </div>
      )}
    </Modal>
  )
}
