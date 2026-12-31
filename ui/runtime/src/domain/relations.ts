import { operations, type Screen, type Widget } from '../contracts'

// Only expose dialogs registered for the selected master and the current page.
const relations: Record<string, [string[], string, string, boolean]> = {
  HrUserMeta: [['HrUser'], 'userOid', '사용자 속성', true],
  HrGroupMeta: [['HrGroup'], 'groupOid', '그룹 속성', true],
  AmPermSubjectCond: [['AmPermSubject'], 'permSubjectOid', '권한 조건', true],
  ShareIpFilter: [['LoginUserInfo', 'HrUser'], 'entityOid', 'IP 접근 조건', true],
  FlmFileItem: [['FlmAttach'], 'fileOid', '첨부 항목', false],
  CmsContentRevision: [['CmsContent'], 'cntOid', '버전 목록', false],
  CmsContentPubEvent: [['CmsContent'], 'cntOid', '발행 내역', false],
  CmsContentReview: [['CmsContent'], 'cntOid', '심사 목록', false],
  CmsContentTaxon: [['CmsContent'], 'cntOid', '분류 목록', false],
}
export function childPanels(s: Screen, master: Widget) {
  return s.widgets.flatMap((w) => {
    const config = relations[w.entity]
    if (
      !config ||
      !config[0].includes(master.entity) ||
      !s.dialogs.includes(w.id) ||
      !['InputGrid', 'GridModal'].includes(w.kind)
    )
      return []
    const [, key, title, write] = config
    const ops = { ...w.operations }
    if (write)
      for (const [mode, prefix] of Object.entries({ create: 'add', update: 'edit', delete: 'remove' })) {
        if (Object.hasOwn(operations, prefix + w.entity)) ops[mode] = prefix + w.entity
      }
    const widget: Widget = {
      ...w,
      operations: ops,
      binding: { source: master.id, event: 'select', filter: { oid: key }, edit: { oid: key } },
    }
    return [{ title, widget }]
  })
}
