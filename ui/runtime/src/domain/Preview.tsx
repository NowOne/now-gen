import { useRef, useState } from 'react'
import { useMutation } from '@tanstack/react-query'
import type { Row } from '../contracts'
import { admin, readonly, request, t } from '../network/api'
import { Button, ErrorText, Modal } from '../ui'

const post = (action: 'issue' | 'render', data: Row) =>
  request(admin + '/api/cms/preview/' + action, { method: 'POST', cache: 'no-store', body: JSON.stringify(data) })

type Props = { values: () => Row; oid?: unknown; boardOid?: unknown; disabled: boolean }
export function Preview({ values, oid, boardOid, disabled }: Props) {
  const [width, setWidth] = useState(() => window.innerWidth < 768 ? 320 : window.innerWidth < 1280 ? 768 : 1280)
  const input = useRef<HTMLElement | null>(null)
  const preview = useMutation({
    gcTime: 0,
    mutationFn: async () => {
      const { cntTitle: title, cntBody: body, bodyFormat, ogImageMediaOid, attachmentOid } = values()
      if (!String(title ?? '').trim() || !String(body ?? '').trim())
        throw Error(t('제목과 본문을 입력하세요.', 'Enter a title and body.'))
      try {
        const ticket = await post('issue', { oid: oid || null, boardOid: boardOid || null })
        const html = await post('render', { ticket, title, body, format: bodyFormat || 'HTML',cover:ogImageMediaOid||null,attachment:attachmentOid||null })
        if (typeof html !== 'string' || !html.includes('<article>')) throw Error()
        return html
      } catch (error) {
        if (error instanceof Error && /^40[13]/.test(error.message))
          throw Error(t('편집 권한과 로그인 상태를 확인한 뒤 다시 시도하세요.', 'Check your edit access and session, then try again.'))
        throw Error(t('미리보기를 열지 못했습니다. 연결 상태를 확인한 뒤 다시 시도하세요.', 'Could not preview. Check your connection and retry.'))
      }
    },
  })
  function back() {
    preview.reset()
  }
  if (readonly) return null
  return <>
    <ErrorText error={preview.error} />
    <Button disabled={disabled || preview.isPending}
      onFocus={event => {
        const before = event.relatedTarget
        // 준비 중 버튼이 비활성화되면 브라우저가 초점을 잃으므로 열기 전에 복귀 대상을 기억한다.
        input.current = before instanceof HTMLInputElement || before instanceof HTMLTextAreaElement ||
          (before instanceof HTMLElement && before.isContentEditable) ? before : event.currentTarget
      }}
      onClick={() => preview.mutate()}>
      {preview.isPending ? t('준비 중…', 'Preparing…') : t('미리보기', 'Preview')}
    </Button>
    {preview.data && <Modal structured returnFocus={input.current} title={t('미리보기 · 아직 공개되지 않음', 'Preview · Not published')} close={back}>
      <div className="cms-preview">
        <div className="flex flex-wrap justify-center gap-2 p-2">
          {[[1280, 'PC'], [768, t('태블릿','Tablet')], [320, t('모바일','Mobile')]].map(([size, label]) =>
            <Button key={size} aria-pressed={width === size} variant={width === size ? 'default' : 'outline'}
              onClick={() => setWidth(Number(size))}>{label}</Button>)}
          <Button onClick={back}>{t('편집으로 돌아가기', 'Back to editor')}</Button>
        </div>
        <div className="overflow-auto bg-muted">
          <iframe className="mx-auto block border-0" style={{ width, height: '65dvh' }} title={t('사이트 미리보기','Site preview')}
            sandbox="allow-same-origin allow-downloads" referrerPolicy="no-referrer" srcDoc={preview.data} />
        </div>
      </div>
    </Modal>}
  </>
}
