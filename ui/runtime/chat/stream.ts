import { request, unauthorized, type Changes, type Home } from './api'

export const syncInterval = 3000

type Events = {
  home: () => Home
  refresh: () => Promise<boolean>
  apply: (items: Changes['items']) => void
  status: (label: string) => void
  denied: () => void
}

// 한 방의 조회 순번, 구독과 재접속 수명은 함께 끝난다.
export function subscribe(roomId: string, cursor: number, events: Events) {
  let closed = false
  let ready = false
  let busy = false
  let repeat = false
  let socket: WebSocket
  let retry: number | undefined

  async function reconcile() {
    if (closed) return
    if (busy) {
      repeat = true
      return
    }
    busy = true
    try {
      if (!ready && (!await events.refresh() || closed)) return
      let through: number | undefined
      do {
        const route = 'changes?roomId=' + encodeURIComponent(roomId) + '&after=' + cursor +
          (through === undefined ? '' : '&through=' + through)
        const page: Changes = await request<Changes>(events.home(), route)
        if (closed) return
        through = page.through
        if (page.items.some((item, i) => item.changeSeq !== cursor + i + 1)) throw Error('변경 순번 오류')
        if (!page.items.length && through !== cursor) throw Error('불완전한 복구 구간')
        if (page.items.length) events.apply(page.items)
        cursor += page.items.length
      } while (cursor < through)
      if (ready) events.status('연결됨')
    } catch (error) {
      if (closed) return
      if (unauthorized(error)) return events.denied()
      events.status('복구 재시도 중')
    } finally {
      busy = false
      if (repeat) {
        repeat = false
        void reconcile()
      }
    }
  }

  async function resume() {
    if (closed) return
    try {
      if (await events.refresh() && !closed) connect()
    } catch (error) {
      if (closed) return
      if (unauthorized(error)) return events.denied()
      retry = window.setTimeout(resume, 1200)
    }
  }

  function connect() {
    if (closed) return
    const company = events.home().actor.company
    const url = new URL('signal/' + encodeURIComponent(company) + '/' + encodeURIComponent(roomId), location.href)
    url.protocol = location.protocol === 'https:' ? 'wss:' : 'ws:'
    const current = new WebSocket(url)
    socket = current
    current.onmessage = async event => {
      if (closed || current !== socket) return
      if (event.data === 'ready') {
        try {
          if (!await events.refresh() || closed || current.readyState !== WebSocket.OPEN) return
          ready = true
        } catch {
          current.close()
          return
        }
      }
      void reconcile()
    }
    current.onclose = event => {
      if (closed || current !== socket) return
      if (event.code === 1008) return events.denied()
      ready = false
      events.status('연결 재시도 중')
      retry = window.setTimeout(resume, 1200)
    }
  }

  const visible = () => { if (!document.hidden) void reconcile() }
  const timer = window.setInterval(reconcile, syncInterval)
  window.addEventListener('online', reconcile)
  window.addEventListener('pageshow', reconcile)
  document.addEventListener('visibilitychange', visible)
  connect()
  void reconcile()
  return {
    reconcile,
    close() {
      closed = true
      clearInterval(timer)
      clearTimeout(retry)
      socket.close()
      window.removeEventListener('online', reconcile)
      window.removeEventListener('pageshow', reconcile)
      document.removeEventListener('visibilitychange', visible)
    },
  }
}
