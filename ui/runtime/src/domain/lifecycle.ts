import { useLayoutEffect } from 'react'
import { t } from '../network/api'

const edits = new Set<symbol>()
let locked = false

function warn(event: BeforeUnloadEvent) {
  if (locked || !edits.size) return
  event.preventDefault()
  event.returnValue = true
}

// 각 폼이 자신의 수명 동안만 이탈 확인을 요청한다. 입력값은 복사하거나 저장하지 않는다.
export function useEditGuard(changed: boolean) {
  useLayoutEffect(() => {
    if (!changed || locked) return
    const key = Symbol()
    edits.add(key)
    window.addEventListener('beforeunload', warn)
    return () => {
      edits.delete(key)
      if (!edits.size) window.removeEventListener('beforeunload', warn)
    }
  }, [changed])
}

export function mayLeave() {
  return locked || !edits.size || confirm(t('수정한 내용을 버릴까요?', 'Discard changes?'))
}

export function lockEdits() {
  locked = true
  edits.clear()
  window.removeEventListener('beforeunload', warn)
}

export function unlockEdits() {
  locked = false
}
