export type Actor = { company: string; user: string }
export type Conversation = { roomId: string; members: string[] }
export type Content = { type: string; version: number; body: string }
export type Command = { replyTo?: string; roomId: string; requestId: string; content: Content }
type Change = { roomId: string; messageId: string; changeSeq: number }
export type Message = Change & { sender: string; sentAt?: number | null; messageSeq: number; content: Content }
export type Answer = Change & { value: string }
export type Entry = { message: Message; answer?: Answer | null }
export type History = { snapshot: { changeSeq: number }; entries: Entry[] }
export type Changes = { through: number; items: (Message | Answer | (Change & { skipped: true }))[] }

type Node = { id: string } & (
  | { component: 'Column'; children: string[] }
  | { component: 'Text'; text: { '@path': string } }
  | { component: 'Button'; label: string; action: { name: string; value: string } }
)
export type CardView = {
  type: string
  version: number
  label: string
  surface: {
    version: string
    createSurface: { surfaceId: string; catalogId: string; components: Node[] }
  }
}
export type Home = {
  actor: Actor
  csrf: string
  peers: string[]
  companies: string[]
  rooms: Conversation[]
  receipts: { roomId: string; readSeq: number; unread: number; peerReadSeq: number; roomType: string; visibleAfter: number; joinedAt: number }[]
  brand?: string
  cards: CardView[]
}

export class HttpError extends Error {
  constructor(readonly status: number) { super('요청 실패') }
}

export function unauthorized(error: unknown) {
  return error instanceof HttpError && [0, 401, 403].includes(error.status)
}

export async function request<T>(home: Home | undefined, route: string, body?: object): Promise<T> {
  const response = await fetch('api/' + route, {
    method: body ? 'POST' : 'GET',
    redirect: 'manual',
    headers: {
      'Content-Type': 'application/json',
      'X-Chat-Company': home?.actor.company ?? '',
      'X-CSRF-TOKEN': home?.csrf ?? '',
    },
    body: JSON.stringify(body),
  })
  if (!response.ok) throw new HttpError(response.status)
  return response.json()
}

function pendingKey(actor: Actor) {
  return JSON.stringify(['now.chat.pending', location.pathname, actor.company, actor.user])
}

export function restorePending(actor: Actor) {
  const pending = new Map<string, Command>()
  try {
    const commands: Command[] = JSON.parse(sessionStorage.getItem(pendingKey(actor)) ?? '[]')
    for (const cmd of commands) {
      if (cmd?.roomId && cmd.requestId && typeof cmd.content?.body === 'string') pending.set(cmd.roomId, cmd)
    }
  } catch { /* 탭 저장소가 없으면 현재 화면에서만 재시도한다. */ }
  return pending
}

export function savePending(actor: Actor, pending: Map<string, Command>) {
  try {
    if (pending.size) sessionStorage.setItem(pendingKey(actor), JSON.stringify([...pending.values()]))
    else sessionStorage.removeItem(pendingKey(actor))
  } catch { /* 저장소 오류가 메시지 전송을 막지 않게 한다. */ }
}
