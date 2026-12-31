import { useEffect, useRef, useState } from 'react'
import { base, request, t } from '../network/api'
import { uploadAttachment } from '../network/attachments'

type Selected = { file: File; group: string; item: string }

// 선택한 파일은 폼 검증 후에만 전송한다. 저장 실패 시 같은 임시 항목으로 다시 시도한다.
export function useAttachment(allowed: boolean) {
  const enabled = allowed && document.documentElement.dataset.attachments === 'true'
  const [selected, select] = useState<Selected>()
  const input = useRef<HTMLInputElement>(null)
  const pending = useRef<Selected | undefined>(undefined)
  useEffect(() => () => {
    if (!selected || pending.current !== selected) return
    pending.current = undefined
    // 연결되지 않은 임시 업로드만 취소된다. 네트워크가 끊어지면 서버 만료 정리가 이어받는다.
    void request(base + '/api/upload/' + selected.item + '?fileOid=' + selected.group,
      { method: 'DELETE', keepalive: true }).catch(() => undefined)
  }, [selected])
  return {
    reference: enabled ? selected?.group : undefined,
    selected: enabled && Boolean(selected),
    async upload() {
      if (!enabled || !selected) throw Error(t('첨부 파일을 확인하세요.', 'Check the attachment.'))
      pending.current = selected
      const result = await uploadAttachment(selected.file, selected.group, selected.item)
      return result.fileOid
    },
    confirm() { pending.current = undefined },
    reset() {
      select(undefined)
      if (input.current) input.current.value = ''
    },
    field: (disabled: boolean) => enabled && (
      <label className="span">
        {t('첨부 파일', 'Attachment')}
        <input type="file" ref={input} disabled={disabled} onChange={event => {
          const file = event.target.files?.[0]
          select(file ? { file, group: crypto.randomUUID(), item: crypto.randomUUID() } : undefined)
        }} />
      </label>
    ),
  }
}
