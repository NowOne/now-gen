import { useEffect, useRef, useState } from 'react'
import type { Home, Message } from './api'

export type FileDraft = { file: File; requestId: string }
type UploadProps = {
  home: Home
  roomId: string
  disabled: boolean
  draft?: FileDraft
  setDraft: (file?: FileDraft) => void
}

export function Upload({ home, roomId, disabled, draft, setDraft }: UploadProps) {
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  async function upload() {
    if (!draft || busy) return
    setBusy(true)
    const { file, requestId } = draft
    try {
      const response = await fetch('api/attachment?' + new URLSearchParams({ roomId, requestId, name: file.name }), {
        method: 'POST', redirect: 'manual', body: file,
        headers: { 'Content-Type': 'application/octet-stream', 'X-Chat-Company': home.actor.company, 'X-CSRF-TOKEN': home.csrf },
      })
      if (!response.ok) {
        if (response.status === 413) return setError('크기 제한 · 최대 1 MiB')
        if (response.status === 422) return setError('파일 검사 거절')
        if (response.status === 400) return setError('파일 이름 또는 유형 오류 · TXT, PNG, JPEG')
        throw Error()
      }
      await response.json()
      setDraft(undefined)
      setError('')
    } catch {
      setError('업로드 결과를 확인할 수 없습니다.')
    } finally {
      setBusy(false)
    }
  }
  return draft ? <div className="file">
    {draft.file.name} · {draft.file.size} B
    {error && <span role="alert">{error}</span>}
    <button type="button" id="send-file" disabled={busy} onClick={upload}>{error ? '재시도' : '파일 전송'}</button>
    <button type="button" id="cancel-file" disabled={busy} onClick={() => { setDraft(undefined); setError('') }}>취소</button>
  </div> : <label className="attach" title="파일을 하나씩 붙여넣거나 여기를 눌러 선택하세요">첨부
    <input id="attachment" type="file" disabled={disabled} accept=".txt,.jpg,.jpeg,.png" onChange={event => {
      const file = event.target.files?.[0]
      if (file) setDraft({ file, requestId: crypto.randomUUID() })
    }} />
  </label>
}

function ImageViewer({ src, name }: { src: string; name: string }) {
  const dialog = useRef<HTMLDialogElement>(null)
  const [zoom, setZoom] = useState(100)
  return <>
    <button type="button" data-zoom aria-label={name + ' 크게 보기'} onClick={() => {
      setZoom(100)
      dialog.current?.showModal()
    }}>
      <img src={src} alt={name} />
    </button>
    <dialog ref={dialog} className="viewer" aria-label={name} onKeyDown={event => {
      if (event.key === '+' || event.key === '=') setZoom(z => Math.min(400, z + 25))
      if (event.key === '-') setZoom(z => Math.max(25, z - 25))
    }}>
      <div>
        <button aria-label="축소" onClick={() => setZoom(zoom - 25)} disabled={zoom <= 25}>−</button>
        <output>{zoom}%</output>
        <button aria-label="확대" onClick={() => setZoom(zoom + 25)} disabled={zoom >= 400}>+</button>
        <button aria-label="닫기" onClick={() => dialog.current?.close()}>닫기</button>
      </div>
      <section><img style={{width:zoom + '%'}} src={src} alt={name} /></section>
    </dialog>
  </>
}

export function Attachment({ message, company }: { message: Message; company: string }) {
  const { roomId, messageId, content } = message
  const [image, setImage] = useState('')
  const [failed, setFailed] = useState(false)
  const [size, name] = content.body.split(':')
  async function load(preview: boolean) {
    const response = await fetch('api/attachment?' + new URLSearchParams({ roomId, messageId, preview: String(preview) }),
      { redirect: 'manual', headers: { 'X-Chat-Company': company } })
    if (!response.ok) throw Error()
    return URL.createObjectURL(await response.blob())
  }
  useEffect(() => {
    if (!/\.(png|jpe?g)$/i.test(name)) return
    let disposed = false
    let src = ''
    void load(true).then(url => {
      if (disposed) URL.revokeObjectURL(url)
      else { src = url; setImage(url) }
    }).catch(() => setFailed(true))
    return () => { disposed = true; if (src) URL.revokeObjectURL(src) }
  }, [company, messageId])
  async function download() {
    try {
      const link = document.createElement('a')
      link.href = await load(false)
      link.download = name
      link.click()
      setTimeout(() => URL.revokeObjectURL(link.href), 1000)
      setFailed(false)
    } catch { setFailed(true) }
  }
  return <div className="file">
    {image && <ImageViewer src={image} name={name} />}
    <button data-download onClick={download}>{name} · {size} B 내려받기</button>
    {failed && <span role="alert">첨부 조회 실패</span>}
  </div>
}
