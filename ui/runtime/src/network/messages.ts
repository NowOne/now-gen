import ko from '../../../components/src/main/resources/META-INF/now/messages/ko.json'
import en from '../../../components/src/main/resources/META-INF/now/messages/en.json'
import { admin, language, readonly, request } from './api'

const originals = { ko, en }
const changes = new Map<string, string>()
export let canManageMessages = false

export function message(key: keyof typeof ko) {
  return changes.get(key) ?? originals[language][key]
}

export function fieldMessage(name: string, fallback: string) {
  const key = 'field.' + name
  return changes.get(key) ?? (Object.hasOwn(ko, key) ? message(key as keyof typeof ko) : fallback)
}

export function messageKeys() {
  return [...changes.keys()].sort()
}

// 변경분은 현재 문서의 메모리에만 보관하고 다른 회사의 응답은 적용하지 않는다.
export async function loadMessages(company: string) {
  changes.clear()
  canManageMessages = false
  const labels = await request(admin + '/api/messages/' + language, {
    cache: 'no-store',
    signal: AbortSignal.timeout(5000),
  })
  if (!company || labels?.company !== company || !labels.messages) return
  for (const [key, label] of Object.entries(labels.messages)) {
    if (typeof label === 'string') changes.set(key, label)
  }
  canManageMessages = labels.canManage === true && !readonly
}

export function companyMessage(key: string) {
  const custom=changes.get(key)
  if(custom) return custom
  switch(key) {
    case 'error.draftRevisionConflict': return language==='ko'?'다른 사용자가 변경했습니다. 목록을 새로 고친 뒤 다시 확인하세요.':'The post changed. Refresh the list before trying again.'
    case 'error.recoveryRouteConflict': return language==='ko'?'대표 주소를 사용할 수 없습니다. 콘텐츠 경로에서 중복되거나 비활성화된 주소를 확인하세요.':'Check for conflicting or disabled primary routes before recovery.'
    case 'error.recoveryMediaUnavailable': return language==='ko'?'이미지나 첨부를 사용할 수 없습니다. 파일과 열람 권한을 확인한 뒤 다시 시도하세요.':'An image or attachment is unavailable. Check file access before trying again.'
    default: return ''
  }
}

export function changeMessage(key: string, value: string) {
  return request(admin + '/api/messages/' + language, {
    method: 'PUT', body: JSON.stringify({ key, value }),
  })
}
