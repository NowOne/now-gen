// 서비스 워커는 알림 본문을 수신하지 않는다. 같은 로그인 세션에서 열 수 있는 대화만 확인한다.
async function post(route, body) {
  const response = await fetch('api/home', { redirect: 'error', cache: 'no-store' })
  if (!response.ok) return
  const { actor, csrf } = await response.json()
  const result = await fetch('api/' + route, {
    method: 'POST', redirect: 'error',
    headers: { 'Content-Type': 'application/json', 'X-Chat-Company': actor.company, 'X-CSRF-TOKEN': csrf },
    body: JSON.stringify(body),
  })
  if (result.ok) return { company: actor.company, result: await result.json() }
}

self.addEventListener('pushsubscriptionchange', event => event.waitUntil((async () => {
  if (!event.oldSubscription) return
  const next = event.newSubscription || await self.registration.pushManager.subscribe(event.oldSubscription.options)
  await post('push', { previous: event.oldSubscription.endpoint, endpoint: next.endpoint, expires: next.expirationTime })
})()))

self.addEventListener('push', event => event.waitUntil((async () => {
  const subscription = await self.registration.pushManager.getSubscription()
  if (!subscription) return
  const data = await post('push/open', { endpoint: subscription.endpoint })
  for (const target of data?.result ?? []) await self.registration.showNotification('새 대화가 있습니다', {
    tag: target.topic, data: { chatRoom: target.roomId, chatCompany: data.company },
  })
})()))

self.addEventListener('notificationclick', event => {
  event.notification.close()
  const url = new URL(self.registration.scope)
  url.search = new URLSearchParams(event.notification.data).toString()
  event.waitUntil(self.clients.openWindow(url.href))
})
