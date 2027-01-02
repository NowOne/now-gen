import { mayLeave, useEditGuard } from './lifecycle'
import { useState } from 'react'
import { useMutation, useQuery } from '@tanstack/react-query'
import { operations, type Row } from '../contracts'
import { uploadAttachment } from '../network/attachments'
import { execute, request, base, t, readonly } from '../network/api'
import { Modal, Button, ErrorText } from '../ui'
import { value } from './policy'
const verbs: Record<string, string> = {
  changeParentOrder: '위치 이동',
  changeUseYn: '사용 변경',
  enable: '활성화',
  disable: '비활성화',
  move: '이동',
  initPassword: '비밀번호 초기화',
  unlock: '잠금 해제',
  expire: '만료',
  rollback: '이력 복구',
  connect: '연결',
  unlink: '연결 해제',
  changeFolder: '폴더 변경',
  setPrimary: '대표 지정',
  setDefault: '기본 지정',
  connectAndPublish: '연결 및 게시',
  reorder: '순서 변경',
  schedule: '예약',
  publishNow: '게시',
  unpublish: '게시 취소',
  requeue: '다시 대기',
  issue: '발급',
  revoke: '폐기',
  cancel: '취소',
  resolve: '경로 확인',
  retry: '재시도',
  reviews: '검토 내역',
  revisions: '버전 내역',
}
// 일괄 명령은 기존 쓰기 경로를 사용하고 성공 응답만으로 완료를 추정하지 않는다.
const batchActions = new Map([['addPermListAmResource','listPermsAmResource']])
export async function executeAction(name:string, vars:Row) {
  const list=batchActions.get(name)
  if(!list) return execute(name,vars)
  const ids=vars.permList
  if(!Array.isArray(ids)||!ids.length||!vars.oid) throw Error(t('대상을 선택하세요.','Select records.'))
  const result=await execute(name,vars)
  const current=await execute(list,{oid:vars.oid})
  const stored=new Set(Array.isArray(current.list)?current.list.map(item=>item.permOid):[])
  if(ids.some(id=>!stored.has(id)))
    throw Error(t('권한 반영 결과가 다릅니다. 목록을 다시 확인하세요.','Refresh and check the assigned permissions.'))
  return result
}

export function commands(entity: string) {
  return Object.keys(verbs)
    .filter((v) => Object.hasOwn(operations, v + entity))
    .map((v) => ({ name: v + entity, label: t(verbs[v], v) }))
}
export function Command({
  name,
  row,
  close,
  done,
}: {
  name: string
  row: Row
  close: () => void
  done: () => void
}) {
  const [changed, setChanged] = useState(false)
  const fileMove = name === 'changeFolderFlmFile'
  const destination = useQuery({
    queryKey: ['folders'],
    enabled: fileMove,
    queryFn: async ({ signal }) => {
      const data = await request(base + '/api/files/folders', { signal })
      if (!Array.isArray(data)) throw Error('폴더 응답 형식 오류')
      return data as Row[]
    },
  })
  const vars = [...operations[name].matchAll(/\$(\w+)\s*:\s*([\w[\]!]+)/g)]
  const exec = useMutation({ mutationFn: (v: Row) => execute(name, v), onSuccess: () => done() })
  useEditGuard(!exec.isSuccess && (changed || exec.isPending))
  return (
    <Modal title={name} close={() => mayLeave() && close()}>
      <form
        onChange={(event) => setChanged(Array.from(event.currentTarget.elements).some((field) =>
          field instanceof HTMLInputElement ? field.defaultValue !== field.value :
          field instanceof HTMLSelectElement && field.selectedIndex > 0,
        ))}
        onSubmit={(e) => {
          e.preventDefault()
          const data = new FormData(e.currentTarget),
            params: Row = {}
          for (const [, key, type] of vars) {
            const raw = /password/i.test(key) ? value(data.get(key)) : value(data.get(key)).trim()
            if (key === 'request') {
              params.request = { cntOid: row.oid, feedback: raw || null }
              continue
            }
            if (raw)
              params[key] = type.includes('Long')
                ? Number(raw)
                : type.includes('[')
                  ? raw
                      .split(',')
                      .map((id) => id.trim())
                      .filter(Boolean)
                  : raw
          }
          exec.mutate(params)
        }}
      >
        {vars.map(([, key, type]) => (
          <label key={key}>
            {key === 'request' ? t('검토 의견', 'Feedback') : key}
            {fileMove && key === 'type' ? (
              <select name={key}>
                <option value="copy">복사</option>
                <option value="move">이동</option>
              </select>
            ) : fileMove && key === 'folderOid' ? (
              <select name={key} required>
                <option value="">대상 폴더 선택</option>
                {destination.data
                  ?.filter((item) => item.oid !== row.folderOid)
                  .map((item) => (
                    <option key={value(item.oid)} value={value(item.oid)}>
                      {value(item.name)}
                    </option>
                  ))}
              </select>
            ) : (
              <input
                name={key}
                readOnly={key === 'oid' || key === 'fileIdList'}
                type={/password/i.test(key) ? 'password' : type.includes('Long') ? 'number' : 'text'}
                defaultValue={value(
                  row[key] ?? (key === 'cntOid' ? row.oid : key === 'fileIdList' ? row.oid : ''),
                )}
                required={key === 'request' ? name.startsWith('reject') : type.endsWith('!')}
              />
            )}
          </label>
        ))}
        <ErrorText error={exec.error ?? destination.error} />
        {exec.data ? (
          <pre>
            {operations[name].startsWith('query') || name === 'issueCmsPreviewToken'
              ? JSON.stringify(exec.data, null, 2)
              : t('변경을 반영했습니다.', 'Changes saved.')}
          </pre>
        ) : (
          <Button type="submit" className="mt-4" disabled={exec.isPending}>
            {t('실행', 'Run')}
          </Button>
        )}
      </form>
    </Modal>
  )
}
export function Upload({ entity, parent, done }: { entity: string; parent?: Row; done: () => void }) {
  const [folder, setFolder] = useState('')
  const folders = useQuery({
    queryKey: ['folders'],
    queryFn: async ({ signal }) => {
      const data = await request(base + '/api/files/folders', { signal })
      if (!Array.isArray(data)) throw Error('폴더 응답 형식 오류')
      return data
    },
    enabled: entity === 'Dashboard',
  })
  const upload = useMutation({
    mutationFn: async (files: File[]) => {
      const results = []
      let attachmentId = value(parent?.oid ?? crypto.randomUUID())
      for (const file of files) {
        if (entity === 'FlmAttach') {
          const result = await uploadAttachment(file, attachmentId, crypto.randomUUID())
          attachmentId = result.fileOid
          results.push(result)
          continue
        }
        const data = new FormData()
        data.set('file', file)
        if (parent || folder) data.set('folderOid', value(parent?.oid ?? folder))
        data.set('category', 'BOARD')
        const result = await request(base + '/api/upload', {
          method: 'POST',
          body: data,
        })
        results.push(result)
      }
      return results
    },
    onSettled: done,
  })
  useEditGuard(upload.isPending || upload.isError)
  if (readonly) return null
  return (
    <div className="upload">
      {entity === 'Dashboard' && (
        <select aria-label="폴더 ID" value={folder} onChange={(e) => setFolder(e.target.value)}>
          <option value="">폴더 선택</option>
          {folders.data?.map((f: Row) => (
            <option value={value(f.oid)} key={value(f.oid)}>
              {value(f.name)}
            </option>
          ))}
        </select>
      )}
      <label>
        {t('파일 업로드', 'Upload files')}
        <input
          type="file"
          multiple
          disabled={upload.isPending || (entity === 'Dashboard' && !folder)}
          onChange={(e) => {
            if (e.target.files?.length) upload.mutate([...e.target.files])
          }}
        />
      </label>
      <ErrorText error={upload.error ?? folders.error} />
      {upload.data && <pre>{JSON.stringify(upload.data, null, 2)}</pre>}
    </div>
  )
}
