import { fieldValue, type Changes } from './input'
import { fieldMessage } from '../network/messages'
import { fields, operations, type Screen, type Row, type Widget, type Field } from '../contracts'
import { t, regionalLocale, timeZone } from '../network/api'
import { formatCount, formatInstant } from './preferences'
export function label(f: Field) {
  return fieldMessage(f.name, t(f.label, f.en))
}
export const value = (x: unknown) => (x == null ? '' : typeof x === 'object' ? JSON.stringify(x) : String(x))
export function format(row: Row, f: Field) {
  const raw = value(row[f.name])
  const choice = f.choices?.find((c) => c.value === raw)
  if (choice) return t(choice.label, choice.en)
  if (/Time$/.test(f.name) && /^\d{13}$/.test(raw)) return formatInstant(Number(raw), regionalLocale, timeZone)
  if (f.numeric) return formatCount(raw, regionalLocale)
  return raw
}
export function caption(entity: string, row: Row) {
  const main = fields[entity]?.find((x) => x.header && row[x.name])
  return value(
    row.groupName ??
      row.folderName ??
      row.userName ??
      row.compName ??
      row.resName ??
      row.cntTitle ??
      row.boardName ??
      row.taxonName ??
      row.codeName ??
      row[main?.name ?? ''] ??
      row.oid,
  )
}
export const isTree = (w: Widget) => /Tree|Folder/.test(w.kind)
export function fixed(s: Screen, w: Widget) {
  const filters: Record<string, string> = {}
  if (w.entity === 'HrGroup') {
    if ((s.origin ?? s.route).includes('vugroup')) filters.groupType = 'VG'
    if ((s.origin ?? s.route).includes('dept')) filters.groupType = 'DEPT'
    if (s.flow === 'membership') filters.itemStatus = 'ENABLED'
  }
  if (w.entity === 'ShareIpFilter' && w.kind === 'InputGrid') filters.entityType = 'USER'
  if (w.entity === 'ShareGroup')
    filters.groupType =
      s.flow === 'share-config'
        ? 'CONFIG'
        : s.flow.startsWith('am-role')
          ? 'ROLE'
          : s.flow === 'am-perm-subject'
            ? 'PERM'
            : ''
  if (w.entity === 'CorpGroup' && s.flow === 'corp-company') filters.groupType = 'COMPANY'
  if (w.entity === 'AmResource' && ['am-menu', 'am-menu-perm', 'explore'].includes(s.flow))
    filters.resType = 'MENU'
  if (
    (['List', 'Folder'].includes(w.kind) && s.flow !== 'select-company') ||
    (s.flow === 'share-config' && w.kind === 'SimpleTree')
  )
    filters.itemStatus = 'ENABLED'
  return Object.fromEntries(Object.entries(filters).filter(([, v]) => v))
}
export function bind(w: Widget, parent: Row | undefined, mode: 'filter' | 'edit') {
  return Object.fromEntries(
    Object.entries(w.binding?.[mode] ?? {})
      .filter(([, key]) => !key.endsWith('-title'))
      .map(([from, to]) => [to, parent?.[from]]),
  )
}
export function search(
  s: Screen,
  w: Widget,
  parent: Row | undefined,
  filter: Row,
  page: number,
  size: number,
  sort: { id: string; desc: boolean }[],
) {
  const all = { ...filter, ...fixed(s, w), ...bind(w, parent, 'filter') }
  // 캐시 키는 서버의 바이너리 컬럼이므로 문자열 조건을 직접 전달하지 않는다.
  const cacheKey = ['ShareSolidCache','ShareDbCache'].includes(w.entity) ? value(all.cacheKey) : ''
  if(cacheKey)delete all.cacheKey
  if (s.flow === 'cms-content-taxon' && w.kind === 'Grid') {
    all.taxonOid = parent?.oid
    all.itemStatus = 'ENABLED'
  }
  const columnList = Object.entries(all)
    .filter(([, v]) => value(v) !== '')
    .map(([column, v]) => ({
      column,
      keyword: value(v),
      opType: fields[w.entity].find((f) => f.name === column)?.op || 'EQUAL',
    }))
  const tree = isTree(w)
  const searchParam = {
    columnList,
    page: tree ? 0 : page,
    size: tree ? 10000 : size,
    needPage: !tree,
    sortList: sort.map((x) => ({ column: x.id, order: x.desc ? 'DESC' : 'ASC' })),
  }
  if(cacheKey)return { searchParam, cacheKey }
  return w.entity === 'AmPermHashList' ? { oid: parent?.oid, searchParam } : { searchParam }
}
export const reference: Record<string, string> = {
  userOid: 'HrUser',
  roleOid: 'AmRole',
  groupOid: 'HrGroup',
  jobOid: 'ShareCode',
  positionOid: 'ShareCode',
  gradeOid: 'ShareCode',
  dutyOid: 'ShareCode',
  permOid: 'AmPerm',
  boardOid: 'CmsBoard',
  taxonOid: 'CmsTaxon',
  compOid: 'CorpCompany',
  folderOid: 'FlmFileFolder',
  cntOid: 'CmsContent',
  resOid: 'AmResource',
  clientOid: 'CtClient',
}
export const isImmutable = (w: Widget) =>
  ['CmsContentReview', 'CmsContentRevision', 'CmsContentPubEvent', 'ShareHistory'].includes(w.entity)
export function editable(s: Screen, w: Widget) {
  if (w.entity === 'AmPermHashList')
    return [
      { name: 'permOid', type: 'ModalSelect', label: '권한', en: 'Permission', required: true },
    ] as Field[]
  return fields[w.entity].filter(
    (f) =>
      f.type &&
      !(
        s.flow === 'membership' &&
        (s.origin ?? s.route) !== 'hr-dept-user' &&
        ['jobOid', 'orgYn'].includes(f.name)
      ),
  )
}
// 날짜 입력은 UTC 일자만 표시한다. 다른 필드를 고칠 때 원래 시각과 밀리초를 보존한다.
export function dateInput(raw: unknown) {
  const time = new Date(Number(raw))
  return /^\d+$/.test(value(raw)) && Number.isFinite(time.getTime()) ? time.toISOString().slice(0, 10) : value(raw)
}
export function buildInput(s: Screen, w: Widget, values: Row, current: Row, parent?: Row, changes: Changes = {}) {
  const input: Row = {}
  for (const f of editable(s, w)) {
    const v = fieldValue(w.entity, f, current, values, changes)
    if (v == null) continue
    if (v === '' && (!current.oid || f.type === 'Hidden' || f.type === 'DataPicker' || f.numeric)) continue
    if (f.type === 'DataPicker') {
      const previous = current[f.name]
      input[f.name] = /^\d+$/.test(value(v))
        ? Number(v)
        : v === dateInput(previous) && /^\d+$/.test(value(previous))
          ? Number(previous)
          : Date.parse(value(v))
    } else input[f.name] = f.numeric ? Number(v) : v
  }
  if (current.oid) input.oid = current.oid
  if (w.entity === 'ShareCode' && current.oid) {
    if (changes.codeNote === 'CLEAR') {
      delete input.codeNote
      input.clearCodeNote = true
    }
    if (changes.sortOrder === 'DEFAULT') {
      delete input.sortOrder
      input.defaultSortOrder = true
    }
    if (current.updateTime != null) input.updateTime = current.updateTime
  }
  if (w.entity === 'ShareIpFilter' && w.kind === 'InputGrid') input.entityType = 'USER'
  if (w.entity === 'CmsContentBoard' && current.cntOid) input.cntOid = current.cntOid
  if (w.entity === 'HrGroupUser' && (s.origin ?? s.route) === 'hr-group-user') input.orgYn = 'Y'
  if (w.entity === 'HrGroupUser' && current.oid) input.userOid = current.userOid
  if (w.entity === 'HrGroup') input.groupType = current.groupType ?? fixed(s, w).groupType ?? values.groupType
  return { ...input, ...bind(w, parent, 'edit') }
}
export function mutation(w: Widget, mode: string, input: Row, parent?: Row) {
  const name = w.operations[mode]
  if (!name || !operations[name]) throw Error('허용되지 않은 작업')
  const vars = mode === 'delete' ? { oid: input.oid } : { input }
  if (w.entity === 'AmPermHashList')
    return {
      name,
      vars:
        mode === 'delete'
          ? { oid: parent?.oid, permOid: input.permOid }
          : {
              oid: parent?.oid,
              permList: [
                ...new Set(
                  value(input.permOid)
                    .split(',')
                    .map((id) => id.trim())
                    .filter(Boolean),
                ),
              ],
            },
    }
  if (name === 'addCmsContentTaxon')
    return { name, vars: { input: { taxonOid: parent?.oid, sortOrder: 0, cmsContent: input } } }
  if (w.entity === 'CmsContentBoard') {
    const { cntOid, boardOid, cntTitle, cntBody, cntSummary, primaryYn } = input
    return {
      name,
      vars: {
        input:
          mode === 'delete'
            ? { cntOid, boardOid }
            : {
                boardOid,
                cntTitle,
                cntBody,
                cntSummary,
                ...(mode === 'create' ? { primaryYn: primaryYn || 'N' } : { cntOid }),
              },
      },
    }
  }
  return { name, vars }
}

// 게시판 연결은 저장할 때만 사용한다. 읽기와 충돌 확인은 같은 콘텐츠 원본을 대상으로 한다.
export function recordSource(widget:Widget,row:Row) {
  const post=widget.entity==='CmsContentBoard' && Boolean(row.cntOid)
  return {post,lookup:post?'getCmsContent':widget.operations.get,oid:post?row.cntOid:row.oid}
}
