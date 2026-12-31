import { memo, useState } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import type { Row } from '../contracts'
import { execute, readonly, regionalLocale, t, timeZone } from '../network/api'
import { Button, ErrorText, Modal } from '../ui'
import { thumb } from './EditorMedia'
import { useEditGuard } from './lifecycle'
import { value } from './policy'
import { formatInstant } from './preferences'

export function historyRows(rows: Row[], oid: string) {
  return rows.filter(r => r.cntOid === oid && r.oid && r.itemStatus === 'ENABLED')
    .sort((a, b) => Number(b.versionNo) - Number(a.versionNo))
}

// 큰 본문도 선형 시간에 비교하고, 변경 구간 안의 이모지를 쪼개지 않는다.
export function compareText(before: string, after: string) {
  if (before === after) return [before, '', '', '']
  const a = Array.from(before), b = Array.from(after)
  let start = 0, end = 0
  const limit = Math.min(a.length, b.length)
  while (start < limit && a[start] === b[start]) start++
  while (start + end < limit && a[a.length - end - 1] === b[b.length - end - 1]) end++
  return [
    a.slice(0, start).join(''), a.slice(start, a.length - end).join(''),
    b.slice(start, b.length - end).join(''), a.slice(a.length - end).join(''),
  ]
}

function Difference({ label, before, after }: { label: string; before: string; after: string }) {
  const [prefix, removed, inserted, suffix] = compareText(before, after)
  return <div className="grid min-w-0 gap-1">
    <h5 className="font-semibold">{label} · {before === after ? t('동일', 'Unchanged') : t('변경', 'Changed')}</h5>
    <div className="grid grid-cols-1 gap-2 md:grid-cols-2 whitespace-pre-wrap [overflow-wrap:anywhere]">
      <p className="rounded border p-2">{prefix}<del className="bg-red-100 text-red-950">{removed}</del>{suffix}{!before && '—'}</p>
      <p className="rounded border p-2">{prefix}<ins className="bg-emerald-100 text-emerald-950">{inserted}</ins>{suffix}{!after && '—'}</p>
    </div>
  </div>
}

function body(row: Row) {
  const source = value(row.cntBody)
  if (row.bodyFormat !== 'HTML') return source
  // 이전 버전의 스크립트, 링크, 외부 이미지를 실행하거나 불러오지 않는다.
  const template = document.createElement('template')
  template.innerHTML = source
  template.content.querySelectorAll('script,style').forEach(node => node.remove())
  template.content.querySelectorAll('br,p,li,div,h2,h3,tr').forEach(node => node.after('\n'))
  return template.content.textContent?.trim() ?? ''
}

function images(row: Row) {
  return Array.isArray(row.imageOids) ? row.imageOids.map(value) : []
}

function Thumbnail({ id, alt }: { id: string; alt: string }) {
  const [missing, setMissing] = useState(false)
  if (missing || !/^[a-zA-Z0-9_-]{1,50}$/.test(id))
    return <small>{alt} · {t('미리보기 불가','Preview unavailable')}</small>
  return <img loading="lazy" className="h-16 w-20 rounded object-cover" alt={alt} src={thumb(id)} onError={() => setMissing(true)}/>
}

function Pictures({ row }: { row: Row }) {
  const ids = images(row)
  const cover = value(row.ogImageMediaOid)
  return <div className="grid gap-1 content-start">
    {cover && <Thumbnail key={cover} id={cover} alt={t('대표 이미지','Cover')}/>}
    <div className="flex flex-wrap gap-1">{ids.map((id,i) =>
      <Thumbnail key={id+'-'+i} id={id} alt={t('본문 이미지 ','Body image ')+(i+1)}/>)}</div>
    <small>{t('본문 이미지 ','Body images ')}{ids.length} · {cover ? t('대표 이미지 있음','Cover set') : t('대표 이미지 없음','No cover')}
      {' · '}{row.attachmentOid ? t('첨부 있음','File attached') : t('첨부 없음','No attachment')}</small>
  </div>
}

const Comparison = memo(function Comparison({ before, after }: { before: Row; after: Row }) {
  const changed = [
    JSON.stringify(images(before)) !== JSON.stringify(images(after)) && t('본문 이미지 변경','Body images changed'),
    before.ogImageMediaOid !== after.ogImageMediaOid && t('대표 이미지 변경','Cover changed'),
    before.attachmentOid !== after.attachmentOid && t('첨부 변경','Attachment changed'),
  ].filter(Boolean)
  return <div className="grid min-w-0 gap-3">
    <Difference label={t('제목','Title')} before={value(before.cntTitle)} after={value(after.cntTitle)}/>
    <Difference label={t('요약','Summary')} before={value(before.cntSummary)} after={value(after.cntSummary)}/>
    <Difference label={t('본문','Body')} before={body(before)} after={body(after)}/>
    {(before.bodyFormat === 'HTML' || after.bodyFormat === 'HTML') && before.cntBody !== after.cntBody &&
      <details><summary>{t('HTML 원문 비교','Compare HTML source')}</summary>
        <Difference label={t('원문','Source')} before={value(before.cntBody)} after={value(after.cntBody)}/>
      </details>}
    <h5 className="font-semibold">{changed.join(' · ') || t('이미지와 첨부 동일','Images and attachment unchanged')}</h5>
    <div className="grid grid-cols-1 gap-2 md:grid-cols-2"><Pictures row={before}/><Pictures row={after}/></div>
  </div>
})

type Props = { row: Row; canRestore: boolean; dirty: boolean; busy: boolean; done: () => void }

export function VersionHistory({ row, canRestore, dirty, busy, done }: Props) {
  const client = useQueryClient()
  const [base, setBase] = useState('')
  const [selected, select] = useState('')
  const [confirm, setConfirm] = useState<Row>()
  const versions = useQuery({
    queryKey: ['writing-versions', row.oid, row.draftRevOid], gcTime: 0, retry: false, refetchOnWindowFocus: false,
    queryFn: async ({signal}) => {
      const result = await execute('historyCmsContent',{cntOid:row.oid},signal)
      return historyRows((result.revisions ?? []) as Row[], value(row.oid))
    },
  })
  const restore = useMutation({
    retry: false, gcTime: 0,
    mutationFn: async (revisionOid: string) => {
      const result = await execute('restoreCmsContent',{oid:row.oid,revisionOid,draftRevOid:row.draftRevOid})
      const saved = result.item as Row
      if (saved?.oid !== row.oid || !saved.draftRevOid || saved.draftRevOid === row.draftRevOid)
        throw Error(t('새 초안을 확인할 수 없습니다. 목록에서 다시 확인하세요.','Check the new draft in the list.'))
    },
    onSuccess: () => {
      void client.invalidateQueries({ queryKey: ['publication',row.oid] })
      done()
    },
  })
  useEditGuard(restore.isPending)
  if (versions.isError) return <><ErrorText error={versions.error}/>
    <Button onClick={() => versions.refetch()}>{t('다시 조회','Retry')}</Button></>
  if (!versions.data) return <p role="status">{t('버전 불러오는 중…','Loading versions…')}</p>
  const rows = versions.data
  if (!rows.length) return <p>{t('저장한 버전이 없습니다.','No saved versions.')}</p>
  const before = rows.find(r => r.oid === (base || row.draftRevOid)) ?? rows[0]
  const after = rows.find(r => r.oid === selected) ?? rows.find(r => r.oid !== before.oid && r.oid === row.liveRevOid)
    ?? rows.find(r => r.oid !== before.oid) ?? before
  function label(r: Row) {
    return ['v'+value(r.versionNo), r.oid === row.liveRevOid && t('현재 공개본','Published'),
      r.oid === row.draftRevOid && t('작업본','Working copy'),value(r.cntTitle)].filter(Boolean).join(' · ')
  }
  const options = rows.map(r => <option key={value(r.oid)} value={value(r.oid)}>{label(r)}</option>)
  const disabled = !row.draftRevOid || busy || dirty || restore.isPending
  return <section aria-label={t('버전 비교','Compare versions')} className="grid gap-3 min-w-0 text-sm">
    <p>{t('저장한 버전만 비교합니다. 개인 임시 저장본은 편집기 위쪽에서 복원하세요.',
      'Compare saved versions here. Recover personal drafts at the top of the editor.')}</p>
    <ol className="max-h-44 overflow-y-auto divide-y rounded border [overflow-wrap:anywhere]">
      {rows.map(r => <li className="p-2" key={value(r.oid)}>
        <strong>{label(r)}</strong>
        <p>{value(r.authorName) || t('작성자 미상','Unknown author')} · {r.insertTime ? formatInstant(Number(r.insertTime),regionalLocale,timeZone) : t('시각 미상','Unknown time')}
          {' · '}{value(r.changeNote) || t('변경 메모 없음','No change note')}</p>
      </li>)}
    </ol>
    <div className="grid grid-cols-1 gap-2 md:grid-cols-2">
      <label>{t('비교 기준 버전','Base version')}
        <select className="w-full min-w-0" value={value(before.oid)} onChange={e => setBase(e.target.value)}>{options}</select>
      </label>
      <label>{t('선택한 버전','Selected version')}
        <select className="w-full min-w-0" value={value(after.oid)} onChange={e => select(e.target.value)}>{options}</select>
      </label>
    </div>
    <Comparison before={before} after={after}/>
    {canRestore && !readonly && <>
      {dirty && <p role="status">{t('편집한 내용을 먼저 저장하거나 원래대로 되돌리세요.','Save or reset your edits first.')}</p>}
      <Button className="justify-self-start" disabled={disabled} onClick={() => {restore.reset(); setConfirm(after)}}>
        {t('이 버전으로 새 초안 만들기','Create a new draft from this version')}
      </Button>
      {confirm && <Modal title={t('선택한 버전 복원','Restore selected version')} close={() => !restore.isPending && setConfirm(undefined)}>
        <div className="grid gap-3 break-words">
          <strong>{label(confirm)}</strong>
          <p>{t('원본 이력과 현재 공개본은 유지되며 기존 발행 예약은 취소됩니다.',
            'History and the current publication are preserved. Existing publication schedules are cancelled.')}</p>
          <p>{row.cntType === 'POST'
            ? t('새 초안을 다시 게시해야 방문자에게 보입니다.', 'Publish the draft separately to make it visible.')
            : t('새 초안은 검토를 요청해 승인받은 뒤에만 공개됩니다.', 'Submit the draft for review. It can only go live after approval.')}</p>
          <ErrorText error={restore.error}/>
          <div className="flex flex-wrap gap-2">
            <Button disabled={restore.isPending} onClick={() => setConfirm(undefined)}>{t('취소','Cancel')}</Button>
            <Button variant="default" disabled={disabled} onClick={() => restore.mutate(value(confirm.oid))}>
              {t('새 초안 만들기','Create draft')}
            </Button>
          </div>
        </div>
      </Modal>}
    </>}
  </section>
}
