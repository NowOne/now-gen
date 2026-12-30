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
  return changes.get(key) ?? ''
}

export function changeMessage(key: string, value: string) {
  return request(admin + '/api/messages/' + language, {
    method: 'PUT', body: JSON.stringify({ key, value }),
  })
}
