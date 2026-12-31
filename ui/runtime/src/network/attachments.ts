import { base, request, t } from './api'

export async function uploadAttachment(file: File, fileOid: string, tempId: string, signal?:AbortSignal) {
  const body = new FormData()
  body.set('file', file)
  body.set('fileOid', fileOid)
  body.set('tempId', tempId)
  body.set('category', 'BOARD')
  const result = await request(base + '/api/attach', { method: 'POST', body, signal })
  if (result?.fileOid !== fileOid || result.itemOid !== tempId) {
    throw Error(t('첨부 식별자를 확인할 수 없습니다.', 'Could not verify the attachment identifiers.'))
  }
  return { fileOid, itemOid: tempId }
}
