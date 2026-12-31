import { useQuery } from '@tanstack/react-query'
import type { Row } from '../contracts'
import { execute, t } from '../network/api'
import { Button } from '../ui'

type Department = { oid: string; name: string }

export function boardScope(type: unknown) {
  const code = String(type ?? '').trim().toUpperCase()
  return code === 'STAFF' || code === 'STAFF_DEPT' ? code : 'PUBLIC'
}

export function isPublicBoard(row: Row) {
  return boardScope(row.boardType) === 'PUBLIC'
}

export function useDepartments(scope: unknown) {
  return useQuery({
    queryKey: ['departmentsCmsBoard'],
    enabled: scope === 'STAFF_DEPT',
    queryFn: async ({ signal }) => {
      const result = await execute('departmentsCmsBoard', {}, signal)
      return (result.departments as Department[]).filter(d => d.oid && d.name?.trim())
    },
    gcTime: 0,
    retry: false,
  })
}

export function accessSummary(values: Row, departments: Department[]) {
  const readers = values.boardScope === 'STAFF' ? t('같은 회사 재직 직원', 'Current company employees')
    : departments.find(d => d.oid === values.deptOid)?.name
  if (!readers) return ''
  return [
    readers + t('만 읽기', ' only can read'),
    values.writeYn === 'Y' ? t('글쓰기 가능', 'Posting allowed') : t('글쓰기 불가', 'Posting disabled'),
    values.commentYn === 'Y' ? t('댓글과 답글 가능', 'Comments and replies allowed') : t('댓글과 답글 불가', 'Comments and replies disabled'),
  ].join(' · ')
}

export function boardInput(input: Row, row: Row, values: Row, departments: Department[]) {
  const staff = values.boardScope !== 'PUBLIC'
  if ((row.oid && staff !== (boardScope(row.boardType) !== 'PUBLIC')) ||
      (!staff && boardScope(input.boardType) !== 'PUBLIC')) {
    throw Error(t('공개 게시판과 사내 게시판은 서로 전환할 수 없습니다.', 'Public and staff boards cannot be interchanged.'))
  }
  if (!staff) return input
  if (!accessSummary(values, departments)) throw Error(t('읽을 부서를 선택하세요.', 'Select a department.'))
  return {
    oid: input.oid, boardName: input.boardName, boardType: values.boardScope,
    parentOid: null, defaultYn: 'N',
    deptOid: values.boardScope === 'STAFF_DEPT' ? values.deptOid : null,
    writeYn: values.writeYn === 'Y' ? 'Y' : 'N',
    commentYn: values.commentYn === 'Y' ? 'Y' : 'N',
  }
}

type Props = {
  values: Row
  editing: boolean
  set: (name: string, value: string) => void
  departments: Department[]
  lookup: ReturnType<typeof useDepartments>
}

export function BoardAccess({ values, editing, set, departments, lookup }: Props) {
  const staff = values.boardScope !== 'PUBLIC'
  return <>
    <div>
      <label htmlFor="edit-boardScope">{t('게시판 유형', 'Board type')}</label>
      <select id="edit-boardScope" value={String(values.boardScope)} disabled={editing && !staff}
        onChange={e => set('boardScope', e.target.value)}>
        {(!editing || !staff) && <option value="PUBLIC">{t('공개 게시판', 'Public board')}</option>}
        {(!editing || staff) && <>
          <option value="STAFF">{t('자유게시판', 'Company board')}</option>
          <option value="STAFF_DEPT">{t('부서 게시판', 'Department board')}</option>
        </>}
      </select>
    </div>
    {staff && <>
      <div>
        {values.boardScope === 'STAFF' ? <>
          <div>{t('읽는 사람', 'Readers')}</div>
          <p>{t('같은 회사 재직 직원', 'Current company employees')}</p>
        </> : <>
          <label htmlFor="edit-deptOid">{t('읽는 사람', 'Readers')}</label>
          <select id="edit-deptOid" value={String(values.deptOid ?? '')} required
            disabled={!departments.length} onChange={e => set('deptOid', e.target.value)}>
            <option value="">{t('부서 선택', 'Select department')}</option>
            {departments.map(d => <option key={d.oid} value={d.oid}>{d.name}</option>)}
          </select>
          {lookup.isError && <Button onClick={() => void lookup.refetch()}>{t('부서 다시 조회', 'Retry department lookup')}</Button>}
        </>}
      </div>
      <div className="span flex gap-4 flex-wrap">
        {['writeYn', 'commentYn'].map(key => <label key={key}>
          <input type="checkbox" checked={values[key] === 'Y'} onChange={e => set(key, e.target.checked ? 'Y' : 'N')} />
          {key === 'writeYn' ? t('글쓰기 허용', 'Allow posts') : t('댓글·답글 허용', 'Allow comments and replies')}
        </label>)}
      </div>
      <div className="span">
        <p role="status">{accessSummary(values, departments) || (lookup.isFetching
          ? t('부서를 조회하고 있습니다.', 'Loading departments…')
          : departments.length ? t('읽을 부서를 선택하세요.', 'Select a department.')
          : t('부서를 확인할 수 없어 저장할 수 없습니다.', 'Cannot save without a verified department.'))}</p>
        <small>{editing ? t('담당자만 수정할 수 있습니다.', 'Only the board manager can make changes.')
          : t('저장하면 선택한 직원에게 게시판이 보입니다.', 'The board becomes visible to these employees when saved.')}</small>
      </div>
    </>}
  </>
}
