export type Actor = { company: string; user: string }
export type Conversation = { roomId: string; members: string[] }
export type Content = { type: string; version: number; body: string }
export type WorkInput = {people:string[];due:number}
export type Command = { keepDraft?:boolean; work?:WorkInput; joinedAt?:number; mentions?: string[]; replyTo?: string; roomId: string; requestId: string; content: Content }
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
  choices: { label: string; value: string }[]
  surface: {
    version: string
    createSurface: { surfaceId: string; catalogId: string; components: Node[] }
  }
}
export type Alerts = { modes:Record<string,string>; incoming:Record<string,number> }
export type Home = {
  assist?:boolean
  retentionAdmin?:boolean
  alerts: Alerts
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

// ChatCardView의 선언을 카탈로그와 대조한다. 일부만 유효한 카드도 전체를 제외한다.
function fields(value: unknown, names: string) {
  if (!value || typeof value !== 'object' || Array.isArray(value)) return false
  const keys = names.split(' ')
  return Object.keys(value).length === keys.length && keys.every(k => Object.prototype.hasOwnProperty.call(value, k))
}

function valid(view: CardView) {
  const { type, version, label, choices, surface } = view
  if (typeof type !== 'string' || !/^[A-Z][A-Z0-9_]{0,63}$/.test(type) || ['FILE', 'TEXT'].includes(type) ||
      typeof label !== 'string' || !label.trim() || !Number.isSafeInteger(version) || version < 1 ||
      (['APPROVAL', 'YES_NO'].includes(type) && version !== 1) ||
      !Array.isArray(choices) || !choices.length || choices.length > 32 ||
      !fields(surface, 'version createSurface') || surface.version !== '1.0') return false
  const spec = surface.createSurface
  if (!fields(spec, 'surfaceId catalogId components') || spec.surfaceId !== type + '-' + version ||
      spec.catalogId !== 'urn:nowone:a2ui:chat:1.0' || !Array.isArray(spec.components) ||
      spec.components.length !== choices.length + 2) return false
  const [root, text, ...buttons] = spec.components
  if (!fields(root, 'id component children') || root.id !== 'root' || root.component !== 'Column' ||
      !Array.isArray(root.children) || root.children.length !== buttons.length + 1 ||
      !fields(text, 'id component text') || text.component !== 'Text' || text.id !== 'question' ||
      root.children[0] !== text.id || !fields(text.text, '@path') || text.text['@path'] !== '/body') return false
  const seen = new Set<string>()
  const approval = type === 'APPROVAL'
  return buttons.every((button, i) => {
    const choice = choices[i]
    if (!fields(choice, 'label value') || typeof choice.label !== 'string' || !choice.label.trim() ||
        typeof choice.value !== 'string' || !choice.value.trim() || choice.value.length > 128 ||
        seen.has(choice.value) || (approval && !['APPROVED', 'REJECTED'].includes(choice.value)) ||
        (type === 'YES_NO' && !['YES', 'NO'].includes(choice.value))) return false
    seen.add(choice.value)
    return fields(button, 'id component label action') && button.component === 'Button' &&
      button.id === 'choice' + (i + 1) && root.children[i + 1] === button.id &&
      button.label === choice.label && fields(button.action, 'name value') &&
      button.action.name === (approval ? 'decide' : 'respond') && button.action.value === choice.value
  })
}

export async function loadCatalog(home?: Home): Promise<Home> {
  const fresh = await request<Home>(home, 'home')
  const cards: CardView[] = Array.isArray(fresh.cards) ? fresh.cards : []
  const registered = cards.filter(view => view && valid(view) &&
    cards.filter(other => other?.type === view.type && other.version === view.version).length === 1)
  return { ...fresh, cards: registered.sort((a, b) => b.version - a.version) }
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
