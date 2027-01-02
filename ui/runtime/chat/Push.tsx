import { clearDrafts } from './drafts'
import { savePending } from './api'
import { useEffect, useState } from 'react'
import { request, type Home } from './api'

type Settings = { publicKey: string; enabled: boolean }

export function Push({ home }: { home: Home }) {
  const [settings, set] = useState<Settings>()
  const [error, failed] = useState(false)
  const [busy, lock] = useState(false)
  useEffect(() => {
    let current = true
    void request<Settings>(home, 'push').then(value => {
      if (current) set(value)
    }).catch(() => { /* 제공자가 없어도 대화는 계속한다. */ })
    return () => { current = false }
  }, [home.actor.company])

  async function toggle() {
    if (!settings || busy) return
    lock(true)
    failed(false)
    try {
      if (settings.enabled) {
        set(await request<Settings>(home, 'push', { endpoint: '' }))
        const worker = await navigator.serviceWorker.getRegistration('./')
        await (await worker?.pushManager.getSubscription())?.unsubscribe()
      } else {
        if (await Notification.requestPermission() !== 'granted') throw Error()
        await navigator.serviceWorker.register('./chat-push.js')
        const worker = await navigator.serviceWorker.ready
        const subscription = await worker.pushManager.subscribe({ userVisibleOnly: true, applicationServerKey: settings.publicKey })
        set(await request<Settings>(home, 'push', { endpoint: subscription.endpoint, expires: subscription.expirationTime }))
      }
    } catch { failed(true) } finally { lock(false) }
  }

  function logout() {
    clearDrafts(home)
    savePending(home.actor,new Map())
    const form = document.createElement('form')
    form.method = 'post'
    form.action = 'logout'
    const input = document.createElement('input')
    input.name = '_csrf'
    input.value = home.csrf
    form.append(input)
    document.body.append(form)
    form.submit()
  }

  return <>
    {settings?.publicKey && 'PushManager' in window && 'serviceWorker' in navigator &&
      <button id="push" disabled={busy} onClick={toggle}>{settings.enabled ? '알림 해제' : '새 메시지 알림 받기'}</button>}
    {error && <small role="alert">브라우저의 알림 권한과 연결을 확인하세요.</small>}
    <button id="logout" onClick={logout}>로그아웃</button>
  </>
}
