import { rememberGeneration, suspendInput } from './relogin'
import { memory } from '../domain/recovery'
// 같은 출처·배포 경로의 다른 탭에는 상태 변경 사실만 전달한다. 재인증 후에는 서버에서 새 페이지를 받는다.
const invalidated = 'now:session-invalidated'
const renewed = 'now:session-renewed'
const changed = 'now:session-changed'
const timedOut = 'now:session-expired'
const recheck = 'now:session-recheck'
const extending = 'now:session-extend'
const active = 'now:session-active'
export function extendSession() { window.dispatchEvent(new Event(extending)) }
export function recordActivity() { globalThis.window?.dispatchEvent(new Event(active)) }
export function invalidateExpiredSession() {
  suspendInput()
  window.dispatchEvent(new Event(timedOut))
}
export function invalidateSession() {
  memory.clear()
  window.dispatchEvent(new Event(invalidated))
}

export function watchSession(base: string, lock: () => void) {
  const topic = 'now:session' + base
  const channel = typeof BroadcastChannel === 'function' ? new BroadcastChannel(topic) : undefined
  let locked = false
  function expire() {
    if (locked) return
    locked = true
    lock()
  }
  function publish() {
    if (locked) return
    expire()
    notify('expired')
  }
  function announce() { if (!locked) notify('renewed') }
  function requestReview() { if (!locked) notify('changed') }
  function timeout() {
    requestReview()
    expire()
  }
  function notify(event: 'renewed' | 'expired' | 'changed') {
    if (channel) channel.postMessage(event)
    else {
      localStorage.setItem(topic, event)
      localStorage.removeItem(topic)
    }
  }
  function receive(event: unknown) {
    if (event === 'expired') { memory.clear(); expire() }
    if (!locked && (event === 'renewed' || event === 'changed')) window.dispatchEvent(new Event(recheck))
  }
  function storage(e: StorageEvent) {
    if (e.key === topic) receive(e.newValue)
  }
  function restored(e: PageTransitionEvent) {
    if (e.persisted && !locked) location.reload()
  }
  if (channel) channel.onmessage = (e) => receive(e.data)
  window.addEventListener(renewed, announce)
  window.addEventListener(changed, requestReview)
  window.addEventListener(timedOut, timeout)
  window.addEventListener(invalidated, publish)
  window.addEventListener('storage', storage)
  window.addEventListener('pageshow', restored)
  return () => {
    channel?.close()
    window.removeEventListener(renewed, announce)
    window.removeEventListener(changed, requestReview)
    window.removeEventListener(timedOut, timeout)
    window.removeEventListener(invalidated, publish)
    window.removeEventListener('storage', storage)
    window.removeEventListener('pageshow', restored)
  }
}

// 서버 검증 응답은 현재 페이지의 메모리에만 둔다. 유휴 세션을 살려 두는 주기적인 폴링은 하지 않는다.
export type ClientDisplay = { clientOid?: string; theme?: string; layout?: string }
export function verifyOnReturn(admin: string, route: string, lock: () => void, display: (settings:ClientDisplay) => void, warn: (visible:boolean) => void) {
  const checkPage = route !== 'index' && /^[a-zA-Z0-9_-]+$/.test(route)
  const target = admin + '/api/session' + (checkPage ? '?page=' + encodeURIComponent(route) : '')
  let first: { owner: string; generation: string } | undefined
  const controller = new AbortController()
  let pending = false
  let again: 'peer' | 'local' | undefined
  let seconds = 0
  let warning: number | undefined
  let expiry: number | undefined
  function stop(preserve: boolean, source: 'peer' | 'local') {
    if (controller.signal.aborted) return
    controller.abort()
    clearTimeout(warning)
    clearTimeout(expiry)
    if (preserve) suspendInput()
    else memory.clear()
    // 한 화면에서 권한이 회수돼도 다른 화면의 접근 여부는 그 화면이 직접 판정한다.
    if (source === 'local') window.dispatchEvent(new Event(changed))
    lock()
  }
  function reset() {
    clearTimeout(warning)
    clearTimeout(expiry)
    warn(false)
    if (seconds > 0 && seconds < 2147483) {
      warning = window.setTimeout(() => warn(true), 1000 * (seconds - Math.min(60, seconds / 4)))
      expiry = window.setTimeout(() => stop(true, 'local'), 1000 * seconds)
    }
  }
  let announce = false
  function extend() { announce = true; void check() }
  function checkLocal() { void check('local') }
  function checkPeer() { void check('peer') }
  async function check(source: 'peer' | 'local' = 'local') {
    if (controller.signal.aborted) return
    if (pending) {
      // 대기 중 여러 신호는 한 번만 다시 확인한다. 수신 신호는 다른 탭에 되돌려 보내지 않는다.
      if (again !== 'local') again = source
      return
    }
    pending = true
    try {
      const response = await fetch(target, {
        headers: { 'X-Requested-With': 'XMLHttpRequest' },
        cache: 'no-store',
        credentials: 'same-origin',
        redirect: 'manual',
        signal: controller.signal,
      })
      if (controller.signal.aborted) return
      if ([401, 403].includes(response.status) || response.type === 'opaqueredirect') {
        stop(response.status !== 403, source)
        return
      }
      if (!response.ok) return
      const { generation, owner, clientOid, theme, layout, expiresInSeconds } = await response.json()
      if (controller.signal.aborted) return
      if (!generation || !owner || (first && (owner !== first.owner || generation !== first.generation))) {
        stop(false, source)
        return
      }
      const client = document.documentElement.dataset.clientOid
      if (client && clientOid && client !== clientOid) { stop(false, source); return }
      const initial = !first
      rememberGeneration(generation)
      display({clientOid,theme,layout})
      first = { owner, generation }
      seconds = Number.isInteger(expiresInSeconds) ? expiresInSeconds : 0
      reset()
      if (announce) {
        announce = false
        window.dispatchEvent(new Event(renewed))
      } else if (initial && source === 'local') {
        window.dispatchEvent(new Event(changed))
      }
    } catch {
      // 연결 오류를 로그아웃으로 취급해 작성 중인 입력을 폐기하지 않는다.
    } finally {
      pending = false
      if (again && !controller.signal.aborted) {
        const next = again
        again = undefined
        void check(next)
      }
    }
  }
  void check()
  window.addEventListener('focus', checkLocal)
  window.addEventListener(recheck, checkPeer)
  window.addEventListener(extending, extend)
  window.addEventListener(active, reset)
  return () => {
    controller.abort()
    clearTimeout(warning)
    clearTimeout(expiry)
    window.removeEventListener(recheck, checkPeer)
    window.removeEventListener(extending, extend)
    window.removeEventListener(active, reset)
    window.removeEventListener('focus', checkLocal)
  }
}
