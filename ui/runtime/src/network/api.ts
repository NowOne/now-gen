import { FormatterCatalog } from '../domain/formatters'
import { publicError } from './publicError'
import { companyMessage } from './messages'
import { ProviderRegistry } from './providers'
import { languageFor, preferenceKey, readPreferences, timeZoneFor } from '../domain/preferences'
import { operations, type Row } from '../contracts'
import { invalidateExpiredSession, recordActivity } from './session'
import { envelope } from './envelope'
const meta = (name: string) =>
  document.querySelector<HTMLMetaElement>('meta[name="' + name + '"]')?.content || ''
const server = document.getElementById('server-val-id')?.dataset
export const base = meta('_context_path').replace(/\/$/, '')
export const admin = document.querySelector<HTMLElement>('.now-a2ui')?.dataset.admin || base + '/adm'
export const readonly = document.querySelector<HTMLElement>('.now-a2ui')?.dataset.readOnly === 'true'
const data = document.documentElement.dataset
export const preferenceId = preferenceKey(data.languageOwner ?? '', server?.company ?? '', data.clientOid || admin)
export const preferences = readPreferences(preferenceId)
export const language = languageFor({
  ...data,
  selectedLang: preferences.selectedLang || sessionStorage.selectedLang,
  browserLocale: navigator.language,
}, true)
export const regionalLocale = preferences.region || (navigator.language.split('-')[0]===language ? navigator.language : language)
export const timeZone = timeZoneFor({ ...data, userZone: preferences.userZone || data.userZone })
export const formatters = new FormatterCatalog(language, regionalLocale, timeZone,
  data.companyFormats ?? '', data.clientFormats ?? '', preferences)
export const ko = language === 'ko'
document.documentElement.lang = language
export const t = (kr: string, en: string) => (ko ? kr : en)
export function headers() {
  const headers = new Headers({ 'X-Requested-With': 'XMLHttpRequest' })
  if (meta('_csrf_header') && meta('_csrf')) headers.set(meta('_csrf_header'), meta('_csrf'))
  return headers
}
// 자동 갱신은 키보드나 포인터를 사용한 세션 활동으로 간주하지 않는다.
const backgroundReads=new WeakSet<AbortSignal>()
export function backgroundRead(parent:AbortSignal){
  const signal=AbortSignal.any([parent])
  backgroundReads.add(signal)
  return signal
}
export class AccessError extends Error {}
export async function request(path: string, init: RequestInit = {}) {
  if (!path.startsWith('/') || path.startsWith('//') || path.includes('\\')) throw Error('URL')
  const h = headers()
  if (typeof init.body === 'string') h.set('Content-Type', 'application/json')
  const response = await fetch(path, { ...init, headers: h, credentials: 'same-origin', redirect: 'error' })
  if (response.status === 401) invalidateExpiredSession()
  if (!response.ok) {
    const body = await response.json().catch(() => null)
    const message=body?.message ? publicError(body,companyMessage) : response.status + ' ' + response.statusText
    if(response.status===401||response.status===403)throw new AccessError(message)
    throw Error(message)
  }
  if(!init.signal||!backgroundReads.has(init.signal))recordActivity()
  if (response.status === 204) return null
  return response.headers.get('content-type')?.includes('json') ? response.json() : response.text()
}
export async function execute(name: string, variables: Row = {}, signal?: AbortSignal): Promise<Row> {
  const query = operations[name]
  if (!Object.hasOwn(operations, name)) throw Error('미등록 작업 ' + name)
  if (readonly && query.startsWith('mutation')) throw Error('읽기 전용')
  const data = JSON.stringify({ operationName: name, query, variables })
  const cipher = server?.checkGqlEnc === 'true' ? await envelope(server.spubk!) : null
  const body = cipher
    ? JSON.stringify({
        operationName: 'requestByEncrypt',
        query: 'query requestByEncrypt{result: requestByEncrypt}',
        variables: {
          encData: { enc_d_a: await cipher.seal(data), encsymka: cipher.encsymka, tabId: server?.tabId },
        },
      })
    : data
  let result = await request(base + '/graphql', { method: 'POST', body, signal })
  if (cipher && result.data?.encData) result = JSON.parse(await cipher.open(result.data.encData.enc_d_a))
  signal?.throwIfAborted()
  if (result.errors?.length) throw new AccessError(result.errors.map((e: { message: string }) => publicError(e, companyMessage)).join('\n'))
  const root = Object.values(result.data ?? {})[0]
  if (!root || typeof root !== 'object') throw Error(t('응답 데이터가 없습니다.', 'Missing response data'))
  return root as Row
}
export const providers = new ProviderRegistry(async (name, variables, signal) => {
  const data = await execute(name, variables, signal)
  return data.result ?? data
})
export function registerRestProvider(operation: string, path: string) {
  if (!path.startsWith('/api/') || path.includes('..') || !/^\/api\/[a-zA-Z0-9_-]+(?:\/[a-zA-Z0-9_-]+)*$/.test(path))
    throw Error('허용되지 않은 조회 경로')
  return providers.register(operation, (_name, variables, signal) =>
    request(base + path, { method:'POST', body:JSON.stringify(variables), signal }))
}
export async function load(name: string, variables: Row, signal?: AbortSignal) {
  const {list, totalCount} = await providers.read(name, variables, signal)
  return {list, total:totalCount}
}
