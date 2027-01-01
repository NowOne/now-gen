import { useState } from 'react'
import { useQuery } from '@tanstack/react-query'
import { ArrowDown, ArrowUp, Plus, RotateCw, Trash2, Settings2 } from 'lucide-react'
import { admin, request, readonly, t, regionalLocale, timeZone } from '../network/api'
import { Button, Modal } from '../ui'
import '../styles/approval-settings.css'

const requirements = {
  REQUIRED: t('승인 필요', 'Required'),
  MANDATORY: t('필수 승인', 'Mandatory'),
  NONE: t('승인 생략', 'None'),
  CONDITIONAL: t('업무 조건에 따라', 'Conditional'),
  CUSTOM: t('사용자 정의', 'Custom'),
}
const kinds = {
  USER: t('사용자', 'User'),
  ROLE: t('역할', 'Role'),
  GROUP: t('그룹', 'Group'),
  MANAGER: t('관리자', 'Manager'),
}
const quorums = {
  ONE: t('한 명', 'One'),
  ALL: t('전원', 'All'),
  COUNT: t('지정 인원', 'Count'),
  GROUP: t('그룹별', 'Per group'),
  PERCENT: t('비율', 'Percentage'),
  CUSTOM: t('업무 지정', 'Custom'),
}
const rejections = {
  ONE: t('한 명 반려', 'Any rejection'),
  IMPOSSIBLE: t('승인 불가 시', 'Impossible to approve'),
  COUNT: t('지정 인원', 'Count'),
  VETO: t('거부권', 'Veto'),
  CUSTOM: t('업무 지정', 'Custom'),
}
const deadlines = {
  EXPIRE: t('만료', 'Expire'),
  NOTIFY: t('알림', 'Notify'),
  ESCALATE: t('상위 보고', 'Escalate'),
  REASSIGN: t('재배정', 'Reassign'),
}
type Candidate = { kind: keyof typeof kinds; key: string }
type Step = {
  candidates: Candidate[]
  quorum: keyof typeof quorums
  threshold: number
  rejection: keyof typeof rejections
  rejectCount: number
  veto: string[]
  timeoutMillis: number
  deadline: keyof typeof deadlines | null
  replacement: Candidate | null
}
type Rule = { selected: keyof typeof requirements; steps: Step[] }
type Revision = { number: number; rule?: Rule; editor: string; changedAt: number; baseVersion: string }
type Settings = {
  action: string
  baseVersion: string
  upper: Rule['selected']
  choices: Rule['selected'][]
  defaults: Rule
  latest?: Revision
  history: Revision[]
}
type Catalog = { enabled: boolean; entries: Settings[] }
const empty = (): Candidate => ({ kind: 'USER', key: '' })
const newStep = (): Step => ({
  candidates: [empty()],
  quorum: 'ONE',
  threshold: 1,
  rejection: 'ONE',
  rejectCount: 1,
  veto: [],
  timeoutMillis: 0,
  deadline: null,
  replacement: null,
})
const options = (map: Record<string, string>) =>
  Object.entries(map).map(([value, title]) => (
    <option key={value} value={value}>
      {title}
    </option>
  ))
const api = admin + '/api/approval/settings'
function Person({ candidate, update }: { candidate: Candidate; update: (value: Candidate) => void }) {
  return (
    <div className="ar-person">
      <select
        aria-label={t('후보 유형', 'Candidate type')}
        value={candidate.kind}
        onChange={(e) => update({ ...candidate, kind: e.target.value as Candidate['kind'] })}
      >
        {options(kinds)}
      </select>
      <input
        aria-label={t('후보 식별자', 'Candidate ID')}
        required
        maxLength={80}
        placeholder={t('식별자 입력', 'Enter ID')}
        value={candidate.key}
        onChange={(e) => update({ ...candidate, key: e.target.value })}
      />
    </div>
  )
}
function StepEditor({ step, update }: { step: Step; update: (partial: Partial<Step>) => void }) {
  const people = step.candidates
  const [veto, setVeto] = useState(step.veto.join(', '))
  return (
    <>
      <div className="ar-persons">
        {people.map((candidate, index) => (
          <div key={index} className="ar-person-row">
            <Person
              candidate={candidate}
              update={(value) => update({ candidates: people.map((p, i) => (i === index ? value : p)) })}
            />
            <Button
              aria-label={t('후보 삭제', 'Remove candidate')}
              disabled={people.length === 1}
              variant="ghost"
              onClick={() => update({ candidates: people.filter((_, i) => i !== index) })}
            >
              <Trash2 size={15} />
            </Button>
          </div>
        ))}
        <Button
          disabled={people.length >= 100}
          variant="ghost"
          onClick={() => update({ candidates: [...people, empty()] })}
        >
          <Plus size={15} />
          {t('후보 추가', 'Add candidate')}
        </Button>
      </div>
      <div className="ar-grid">
        <label>
          {t('승인 조건', 'Approval')}
          <select
            value={step.quorum}
            onChange={(e) => update({ quorum: e.target.value as Step['quorum'], threshold: 1 })}
          >
            {options(quorums)}
          </select>
        </label>
        {(step.quorum === 'COUNT' || step.quorum === 'PERCENT') && (
          <label>
            {step.quorum === 'COUNT' ? t('승인 인원', 'Approvals') : t('승인 비율 (%)', 'Percentage')}
            <input
              required
              type="number"
              min={1}
              max={step.quorum === 'PERCENT' ? 100 : undefined}
              value={step.threshold || ''}
              onChange={(e) => update({ threshold: Number(e.target.value) })}
            />
          </label>
        )}
        <label>
          {t('반려 조건', 'Rejection')}
          <select
            value={step.rejection}
            onChange={(e) => {
              setVeto('')
              update({ rejection: e.target.value as Step['rejection'], rejectCount: 1, veto: [] })
            }}
          >
            {options(rejections)}
          </select>
        </label>
        {step.rejection === 'COUNT' && (
          <label>
            {t('반려 인원', 'Rejections')}
            <input
              type="number"
              min={1}
              required
              value={step.rejectCount || ''}
              onChange={(e) => update({ rejectCount: Number(e.target.value) })}
            />
          </label>
        )}
        {step.rejection === 'VETO' && (
          <label>
            {t('거부권자 ID (쉼표 구분)', 'Veto user IDs (comma separated)')}
            <input
              required
              value={veto}
              onChange={(e) => {
                setVeto(e.target.value)
                update({
                  veto: e.target.value
                    .split(',')
                    .map((x) => x.trim())
                    .filter(Boolean),
                })
              }}
            />
          </label>
        )}
        <label>
          {t('기한 경과 시', 'On timeout')}
          <select
            value={step.deadline ?? ''}
            onChange={(e) => {
              const deadline = (e.target.value || null) as Step['deadline']
              update({
                deadline,
                timeoutMillis: deadline ? step.timeoutMillis || 86400000 : 0,
                replacement: deadline === 'REASSIGN' ? empty() : null,
              })
            }}
          >
            <option value="">{t('기한 없음', 'No deadline')}</option>
            {options(deadlines)}
          </select>
        </label>
        {step.deadline && (
          <label>
            {t('처리 기한 (분)', 'Timeout (minutes)')}
            <input
              required
              min={1 / 60000}
              step="any"
              max={525600}
              type="number"
              value={step.timeoutMillis / 60000 || ''}
              onChange={(e) => update({ timeoutMillis: Math.round(Number(e.target.value) * 60000) })}
            />
          </label>
        )}
      </div>
      {step.deadline === 'REASSIGN' && step.replacement && (
        <div className="ar-sub">
          {t('대체 결재자', 'Replacement')}
          <Person candidate={step.replacement} update={(replacement) => update({ replacement })} />
        </div>
      )}
    </>
  )
}

function Editor({ entry, save }: { entry: Settings; save: (value: Settings) => void }) {
  const initial = entry.latest?.rule ?? entry.defaults
  const [draft, setDraft] = useState(initial)
  const [busy, setBusy] = useState(false)
  const [confirm, setConfirm] = useState<'save' | 'reset'>()
  const [failure, setFailure] = useState('')
  const [generation, bump] = useState(0)
  const steps = draft.steps
  function replace(rule: Rule) {
    setDraft(rule)
    bump((i) => i + 1)
    setFailure('')
  }
  function move(index: number, by: number) {
    const list = steps.slice()
    const [item] = list.splice(index, 1)
    list.splice(index + by, 0, item)
    replace({ ...draft, steps: list })
  }
  async function submit() {
    if (busy || !confirm || readonly) return
    setBusy(true)
    setFailure('')
    try {
      const rule = confirm === 'reset' ? null : draft
      const next = await request(api + '/save', {
        method: 'POST',
        body: JSON.stringify({
          action: entry.action,
          baseVersion: entry.baseVersion,
          expected: entry.latest?.number ?? 0,
          rule,
        }),
      })
      save(next)
    } catch (e) {
      const message = e instanceof Error ? e.message : ''
      setFailure(
        message.startsWith('409')
          ? t('설정이 변경됐습니다. 새로고침 후 다시 확인하세요.', 'Settings changed. Refresh and try again.')
          : t(
              '저장에 실패했습니다. 권한과 결재 조건을 확인하세요.',
              'Unable to save. Check access and approval conditions.',
            ),
      )
    } finally {
      setBusy(false)
      setConfirm(undefined)
    }
  }
  return (
    <form
      className="ar-editor"
      onSubmit={(e) => {
        e.preventDefault()
        setConfirm('save')
      }}
    >
      <header>
        <h2>{entry.action}</h2>
        <span>
          {t('기준 버전', 'Base')} {entry.baseVersion} · {t('변경 차수', 'Revision')}{' '}
          {entry.latest?.number ?? 0}
        </span>
      </header>
      {entry.latest?.rule && entry.latest.baseVersion !== entry.baseVersion && (
        <p role="alert">
          {t(
            '업무 기준이 변경됐습니다. 설정을 검토한 뒤 다시 저장하거나 기본값으로 복원하세요.',
            'The base rules have changed. Review and save or restore defaults.',
          )}
        </p>
      )}
      <fieldset disabled={busy || readonly}>
        <div className="ar-grid">
          <label>
            {t('상위 승인 기준', 'Base requirement')}
            <strong>{requirements[entry.upper]}</strong>
          </label>
          <label>
            {t('승인 적용', 'Requirement')}
            <select
              value={draft.selected}
              onChange={(e) =>
                setDraft({
                  selected: e.target.value as Rule['selected'],
                  steps: steps.length ? steps : [newStep()],
                })
              }
            >
              {entry.choices.map((key) => (
                <option key={key} value={key}>
                  {requirements[key]}
                </option>
              ))}
            </select>
          </label>
        </div>
        {draft.selected === 'NONE' ? (
          <p className="ar-warning">
            {t(
              '신규 신청은 결재를 거치지 않고 업무 반영 절차를 시작합니다.',
              'New requests will proceed without review.',
            )}
          </p>
        ) : (
          <>
            <div className="ar-line-title">
              <h3>
                {t('결재선', 'Approval steps')} · {steps.length}
              </h3>
              <Button
                disabled={steps.length >= 30}
                onClick={() => setDraft({ ...draft, steps: [...steps, newStep()] })}
              >
                <Plus size={15} />
                {t('단계 추가', 'Add step')}
              </Button>
            </div>
            <p>
              {t(
                '단계는 순서대로 열립니다. 같은 단계의 후보는 병렬로 결재합니다.',
                'Steps open in order. Candidates within each step review in parallel.',
              )}
            </p>
            {steps.map((step, index) => (
              <section className="ar-step" key={generation + '-' + index}>
                <header>
                  <strong>
                    {index + 1}
                    {t('단계', ' · Step')}
                  </strong>
                  <Button
                    disabled={!index}
                    variant="ghost"
                    aria-label={t('단계 위로', 'Move up')}
                    onClick={() => move(index, -1)}
                  >
                    <ArrowUp size={16} />
                  </Button>
                  <Button
                    disabled={index === steps.length - 1}
                    variant="ghost"
                    aria-label={t('단계 아래로', 'Move down')}
                    onClick={() => move(index, 1)}
                  >
                    <ArrowDown size={16} />
                  </Button>
                  <Button
                    disabled={steps.length === 1}
                    variant="ghost"
                    aria-label={t('단계 삭제', 'Remove step')}
                    onClick={() => replace({ ...draft, steps: steps.filter((_, i) => i !== index) })}
                  >
                    <Trash2 size={16} />
                  </Button>
                </header>
                <StepEditor
                  step={step}
                  update={(partial) =>
                    setDraft({
                      ...draft,
                      steps: steps.map((x, i) => (index === i ? { ...step, ...partial } : x)),
                    })
                  }
                />
              </section>
            ))}
          </>
        )}
        {failure && <p role="alert">{failure}</p>}
        <footer>
          <Button disabled={!entry.latest?.rule} onClick={() => setConfirm('reset')}>
            {t('업무 기본값 복원', 'Restore defaults')}
          </Button>
          <Button onClick={() => replace(initial)}>{t('변경 취소', 'Discard changes')}</Button>
          <Button
            type="submit"
            variant="default"
            disabled={
              JSON.stringify(draft) === JSON.stringify(initial) &&
              (!entry.latest?.rule || entry.latest.baseVersion === entry.baseVersion)
            }
          >
            {t('설정 저장', 'Save settings')}
          </Button>
        </footer>
      </fieldset>
      <details>
        <summary>
          {t('최근 변경 이력', 'Recent revisions')} · {entry.history?.length ?? 0}
        </summary>
        {entry.history?.map((r) => (
          <div key={r.number} className="ar-history">
            <span>
              #{r.number} · {r.editor} · {new Date(r.changedAt).toLocaleString(regionalLocale, { timeZone })}
            </span>
            <span>
              {r.rule
                ? requirements[r.rule.selected] + ' · ' + r.rule.steps.length + t('단계', ' steps')
                : t('기본값 복원', 'Defaults restored')}
            </span>
            <Button
              disabled={busy || readonly || !r.rule || !entry.choices.includes(r.rule.selected)}
              onClick={() => r.rule && replace(r.rule)}
            >
              {t('불러오기', 'Load')}
            </Button>
          </div>
        ))}
      </details>
      {confirm && (
        <Modal
          title={
            confirm === 'save' ? t('결재 설정 저장', 'Save settings') : t('기본값 복원', 'Restore defaults')
          }
          close={() => !busy && setConfirm(undefined)}
          footer={
            <>
              <Button disabled={busy} onClick={() => setConfirm(undefined)}>
                {t('취소', 'Cancel')}
              </Button>
              <Button disabled={busy} variant="default" onClick={submit}>
                {t('적용 확인', 'Confirm')}
              </Button>
            </>
          }
        >
          <strong>{entry.action}</strong>
          <p>
            {t(
              '새 신청부터 적용합니다. 이미 진행 중인 건은 원래 결재선을 유지하며, 반영 시점에 재승인이 필요할 수 있습니다.',
              'Applies to new requests. Pending requests retain their steps and may require renewed approval.',
            )}
          </p>
        </Modal>
      )}
    </form>
  )
}

export function ApprovalSettings({ widget }: { widget: string }) {
  const [selected, setSelected] = useState('')
  const [saved, setSaved] = useState('')
  const catalog = useQuery<Catalog>({
    queryKey: ['approval-settings'],
    queryFn: ({ signal }) => request(api + '/list', { method: 'POST', signal, cache: 'no-store' }),
  })
  const entries = catalog.data?.entries ?? []
  const current = entries.find((x) => x.action === selected) ?? entries[0]
  const [revision, setRevision] = useState(0)
  function refresh() {
    setSaved('')
    setRevision((x) => x + 1)
    void catalog.refetch()
  }
  return (
    <section className="panel ar-settings" data-widget={widget} aria-busy={catalog.isFetching}>
      <div className="ar-bar">
        <Settings2 size={18} />
        <h2>{t('업무별 승인 조건', 'Approval requirements')}</h2>
        <Button
          disabled={catalog.isFetching}
          variant="ghost"
          aria-label={t('설정 새로고침', 'Refresh settings')}
          onClick={refresh}
        >
          <RotateCw size={16} />
        </Button>
      </div>
      {catalog.isError ? (
        <p role="alert">
          {t('결재 설정을 읽을 수 없습니다. 접근 권한을 확인하세요.', 'Cannot load settings. Check access.')}
        </p>
      ) : catalog.isPending ? (
        <p role="status">{t('불러오는 중…', 'Loading…')}</p>
      ) : !current ? (
        <p>
          {catalog.data.enabled
            ? t('관리할 수 있는 업무가 없습니다.', 'No configurable actions.')
            : t('전자결재 모듈이 설치되지 않았습니다.', 'Approval module not installed.')}
        </p>
      ) : (
        <div className="ar-split">
          <nav aria-label={t('결재 업무', 'Actions')}>
            {entries.map((entry) => (
              <button
                type="button"
                key={entry.action}
                aria-pressed={entry === current}
                onClick={() => {
                  setSaved('')
                  setSelected(entry.action)
                }}
              >
                {entry.action}
                <small>{requirements[(entry.latest?.rule ?? entry.defaults).selected]}</small>
              </button>
            ))}
          </nav>
          <div>
            {saved && (
              <p className="ap-notice" role="status">
                {saved}
              </p>
            )}
            <Editor
              key={current.action + '-' + revision + '-' + (current.latest?.number ?? 0)}
              entry={current}
              save={(next) => {
                setSaved(t('저장했습니다. 변경 차수 ', 'Saved revision ') + next.latest?.number)
                void catalog.refetch()
              }}
            />
          </div>
        </div>
      )}
    </section>
  )
}
