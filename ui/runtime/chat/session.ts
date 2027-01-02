import { clearDrafts, writeDraft } from './drafts'
import {
  HttpError, loadCatalog, request, restorePending, savePending, unauthorized,
  type WorkInput, type Message, type Answer, type Changes, type Command, type Content, type Entry, type History, type Home,
} from './api'
import { subscribe, syncInterval } from './stream'

type State = {
  home?: Home
  denied: boolean
  selected?: string
  roomId?: string
  title: string
  status: string
  notice: string
  target?: string
  entries: Entry[]
  pending?: Command
  sending: boolean
  revision: number
  reply?: Message
  rejected?: Content
}

const idle = {
  reply: undefined, selected: undefined, title: '대화를 선택하세요', status: '', notice: '', entries: [], roomId: undefined,
  target: undefined, pending: undefined, sending: false, revision: 0, rejected: undefined,
}
const loadError = '대화를 불러오지 못했습니다. 다시 시도하세요.'
const retryNotice = '전송 결과를 확인하지 못했습니다.'

// React가 구독하는 스냅샷과 현재 탭의 요청·구독 수명을 한 세션에서 관리한다.
export class ChatSession {
  private state: State = { ...idle, denied: false }
  private listeners = new Set<() => void>()
  private view = 0
  private pending = new Map<string, Command>()
  private stream?: ReturnType<typeof subscribe>
  private liveFrom = 0
  private readonly pages = new Map<'before' | 'after', { edits: Map<string, Message>; answers: Map<string, Answer> }>()
  private homeRetry?: number
  private freshHome?: Promise<Home>
  private roomRequest?: object
  private historyRetry?: number
  private poll?: number

  snapshot = () => this.state
  listen = (notify: () => void) => {
    this.listeners.add(notify)
    return () => { this.listeners.delete(notify) }
  }

  private update(patch: Partial<State>) {
    this.state = { ...this.state, ...patch }
    this.listeners.forEach(notify => notify())
  }

  start = () => {
    void this.loadHome()
    this.poll = window.setInterval(() => {
      if (!document.hidden && !this.roomRequest && this.state.home) void this.refreshRooms()
    }, syncInterval)
    return () => this.stop()
  }

  private leave() {
    this.view++
    clearTimeout(this.historyRetry)
    this.stream?.close()
    this.stream = undefined
    this.pages.clear()
    clearTimeout(this.homeRetry)
    this.freshHome = undefined
    this.roomRequest = undefined
  }

  private stop() {
    this.leave()
    clearInterval(this.poll)
  }

  private clearPending() {
    this.pending.clear()
    if (this.state.home) savePending(this.state.home.actor, this.pending)
  }

  private deny = () => {
    this.stop()
    if (this.state.home) clearDrafts(this.state.home)
    this.clearPending()
    this.update({ ...idle, denied: true, home: undefined })
  }

  retryHome = () => {
    if (this.state.home || this.state.denied || !this.state.notice) return
    clearTimeout(this.homeRetry)
    this.update({ notice: '' })
    void this.loadHome()
  }

  private async loadHome(company?: string) {
    const stamp = this.view
    try {
      const home = await loadCatalog()
      if (stamp !== this.view) return
      if (company && home.actor.company !== company) return this.deny()
      clearDrafts(home,true)
      this.pending = restorePending(home.actor)
      for (const [room,cmd] of this.pending) {
        if (!cmd.joinedAt || cmd.joinedAt!==home.receipts.find(r=>r.roomId===room)?.joinedAt) this.pending.delete(room)
      }
      savePending(home.actor,this.pending)
      this.update({ home })
      const query = new URLSearchParams(location.search)
      const room = query.get('chatRoom')
      if (room) {
        history.replaceState(null, '', location.pathname)
        const target = home.rooms.find(r => r.roomId === room)
        if (target && query.get('chatCompany') === home.actor.company) await this.enter(target.members.join(', '), room)
        else this.update({ notice: '대화를 열 수 없습니다.' })
      }
    } catch (error) {
      if (stamp !== this.view) return
      if (company || unauthorized(error)) return this.deny()
      this.update({ notice: loadError })
      if (!(error instanceof HttpError) || error.status >= 500) {
        this.homeRetry = window.setTimeout(this.retryHome, syncInterval)
      }
    }
  }

  async changeCompany(company: string) {
    const home = this.state.home
    if (!home) return
    this.leave()
    this.clearPending()
    this.update({ ...idle, home: undefined })
    const stamp = this.view
    try {
      await request(home, 'company', { company })
      if (stamp === this.view) await this.loadHome(company)
    } catch {
      if (stamp === this.view) this.deny()
    }
  }

  private async refreshRooms() {
    const token = {}
    this.roomRequest = token
    try {
      await this.refresh(() => this.roomRequest === token, true)
    } catch (error) {
      if (this.roomRequest === token && unauthorized(error)) this.deny()
    } finally {
      if (this.roomRequest === token) this.roomRequest = undefined
    }
  }

  private async refresh(current: () => boolean, rooms = false) {
    // 목록 갱신과 복구가 동시에 시작돼도 로그인 세션은 한 번만 복원한다.
    const flight = this.freshHome ??= loadCatalog(this.state.home)
    let fresh: Home
    try {
      fresh = await flight
    } finally {
      if (flight === this.freshHome) this.freshHome = undefined
    }
    const home = this.state.home
    if (!current() || !home) return false
    if (fresh.actor.company !== home.actor.company || fresh.actor.user !== home.actor.user) {
      this.deny()
      return false
    }
    if (rooms) {
      clearDrafts(fresh,true)
      for (const [room,cmd] of this.pending) if (cmd.joinedAt!==fresh.receipts.find(r=>r.roomId===room)?.joinedAt) this.pending.delete(room)
      savePending(home.actor,this.pending)
    }
    const id = this.state.roomId
    if (rooms && id && home.receipts.find(r => r.roomId === id)?.joinedAt !== fresh.receipts.find(r => r.roomId === id)?.joinedAt) {
      this.leave()
      this.pending.delete(id)
      savePending(home.actor, this.pending)
      this.update({ ...idle, home: fresh })
      return false
    }
    this.update({ home: { ...home, alerts:fresh.alerts, cards: fresh.cards, csrf: fresh.csrf, rooms: rooms ? fresh.rooms : home.rooms, receipts: rooms ? fresh.receipts : home.receipts } })
    return true
  }

  async configure(mode:string, roomId?:string) {
    const {home}=this.state
    await request(home,'alerts',{mode,roomId})
    await this.refreshRooms()
  }

  async group(action: 'groups' | 'invite' | 'leave', members: string[], requestId: string) {
    const stamp = this.view
    const { home, roomId } = this.state
    if (!home) return false
    try {
      const result = await request<{ roomId: string }>(home, action, { roomId, members, requestId })
      if (stamp !== this.view) return false
      if (action === 'leave') {
        this.leave()
        writeDraft(home,result.roomId,'')
        this.pending.delete(result.roomId)
        savePending(home.actor, this.pending)
        this.update(idle)
      }
      await this.refreshRooms()
      if (action === 'groups' && stamp === this.view) await this.enter('그룹 대화', result.roomId)
      return true
    } catch {
      if (stamp === this.view) this.update({ notice: '그룹 변경 실패 · 참여 자격과 직원 목록을 확인하세요.' })
      return false
    }
  }

  showList() {
    this.leave()
    this.update({ ...idle, selected: this.state.roomId })
    void this.refreshRooms()
  }

  async enter(title: string, id?: string) {
    this.leave()
    const stamp = this.view
    this.update({ ...idle, title, status: '대화 불러오는 중' })
    if (!id) {
      try {
        const opened = await request<{ roomId: string }>(this.state.home, 'open', { peer: title })
        if (stamp !== this.view) return
        id = opened.roomId
        await this.refreshRooms()
      } catch (error) {
        if (stamp !== this.view) return
        if (unauthorized(error)) return this.deny()
        this.update({ status: '대화 열기 실패', notice: loadError })
        return
      }
    }
    await this.loadHistory(id, stamp)
  }

  private async loadHistory(roomId: string, stamp: number) {
    if (stamp !== this.view) return
    let history: History
    try {
      history = await request<History>(this.state.home, 'history?roomId=' + encodeURIComponent(roomId))
    } catch (error) {
      if (stamp !== this.view) return
      if (unauthorized(error)) return this.deny()
      if (error instanceof HttpError && error.status < 500) {
        this.update({ status: '조회 실패', notice: loadError })
        return
      }
      this.update({ status: '복구 재시도 중', notice: '대화를 불러오지 못했습니다. 자동으로 다시 시도합니다.' })
      this.historyRetry = window.setTimeout(() => this.loadHistory(roomId, stamp), syncInterval)
      return
    }
    if (stamp !== this.view) return
    const pending = this.pending.get(roomId)
    this.update({ roomId, pending, entries: history.entries, status: '연결 중', notice: pending ? retryNotice : '' })
    this.liveFrom = history.entries[0]?.message.messageSeq ?? 0
    this.follow(roomId, history.snapshot.changeSeq, stamp)
  }

  private follow(roomId:string, cursor:number, stamp:number) {
    this.stream = subscribe(roomId, cursor, {
      home: () => this.state.home!,
      refresh: () => this.refresh(() => stamp === this.view),
      apply: items => this.apply(items),
      status: status => this.update({ status }),
      denied: this.deny,
    })
  }

  private apply(items: Changes['items']) {
    const entries = this.state.entries.slice()
    for (const item of items) {
      if ('skipped' in item) continue
      if ('messageSeq' in item) {
        const index = entries.findIndex(e => e.message.messageId === item.messageId)
        if (index >= 0) entries[index] = { message: item }
        else if (!this.state.target && item.messageSeq >= this.liveFrom) {
          entries.push({ message: item })
        } else {
          for (const page of this.pages.values()) page.edits.set(item.messageId, item)
        }
      } else {
        const index = entries.findIndex(entry => entry.message.messageId === item.messageId)
        if (index < 0) {
          for (const page of this.pages.values()) page.answers.set(item.messageId, item)
        } else if (!entries[index].answer) entries[index] = { ...entries[index], answer: item }
      }
    }
    entries.sort((a,b)=>a.message.messageSeq-b.message.messageSeq)
    const reply = entries.find(e=>e.message.messageId===this.state.reply?.messageId)?.message
    this.update({ entries, reply:reply?.content.type==='DELETED'?undefined:reply })
  }

  private reading?: string

  async markRead(seq: number) {
    const { home, roomId } = this.state
    if (!roomId || !home || document.hidden || this.reading === roomId) return
    const receipt = home.receipts.find(r => r.roomId === roomId)
    if (receipt && receipt.readSeq >= seq) return
    this.reading = roomId
    const stamp = this.view
    try {
      try {
        await request(home, 'read', { roomId, seq })
      } catch (error) {
        if (stamp !== this.view || !(error instanceof HttpError) || error.status !== 403) throw error
        // 서버 재기동 뒤 복구한 원문이 새 CSRF 토큰보다 먼저 도착할 수 있다.
        // 같은 사용자와 회사, 현재 참여 기간을 확인한 경우에 한 번만 재시도한다.
        if (!await this.refresh(() => stamp === this.view, true)) return
        const current = this.state.home
        const member = current?.receipts.find(r => r.roomId === roomId)
        if (!member || member.joinedAt !== receipt?.joinedAt || seq <= member.visibleAfter) return
        if (seq > member.readSeq && !document.hidden && stamp === this.view) {
          await request(current, 'read', { roomId, seq })
        }
      }
      if (stamp === this.view) await this.refreshRooms()
    } catch (error) {
      if (stamp === this.view && unauthorized(error)) this.deny()
    } finally {
      if (this.reading === roomId) this.reading = undefined
    }
  }

  async jump(hit: Pick<Message,'messageId'|'messageSeq'|'roomId'>, title: string) {
    this.leave()
    const stamp = this.view
    this.update({ ...idle, title, status: '원문 확인 중' })
    try {
      const params = new URLSearchParams({ roomId: hit.roomId, before: String(hit.messageSeq + 25) })
      const page = await request<History>(this.state.home, 'history?' + params)
      if (stamp !== this.view) return
      if (!page.entries.some(e => e.message.messageId === hit.messageId)) throw Error()
      this.update({ roomId: hit.roomId, entries: page.entries, target: hit.messageId, status: '검색한 대화' })
      this.follow(hit.roomId, page.snapshot.changeSeq, stamp)
    } catch {
      if (stamp === this.view) this.update({ ...idle, notice: '원문을 열 수 없습니다.' })
    }
  }

  later() {
    return this.loadPage('after')
  }

  older() {
    return this.loadPage('before')
  }

  private async loadPage(direction: 'before' | 'after') {
    const { roomId, entries, target, home } = this.state
    const earlier = direction === 'before'
    const edge = entries.at(earlier ? 0 : -1)?.message.messageSeq
    if (!roomId || !edge || (earlier ? edge <= 1 : !target) || this.pages.has(direction)) return
    // 양방향 조회가 겹쳐도 각 요청의 스냅샷 이후 도착한 변경을 따로 보존한다.
    const pending = { edits: new Map<string, Message>(), answers: new Map<string, Answer>() }
    this.pages.set(direction, pending)
    try {
      const params = new URLSearchParams({ roomId, [direction]: String(edge) })
      const page = await request<History>(home, 'history?' + params)
      if (this.pages.get(direction) !== pending) return
      const rows = page.entries.map(({ message, answer }) => {
        const edit = pending.edits.get(message.messageId)
        return {
          message: edit && edit.changeSeq > message.changeSeq ? edit : message,
          answer: answer ?? pending.answers.get(message.messageId),
        }
      })
      const current = this.state.entries
      if (earlier) this.update({ entries: [...rows, ...current] })
      else this.update({ entries: [...current, ...rows], notice: rows.length ? '' : '마지막 기록입니다.' })
    } catch (error) {
      if (this.pages.get(direction) !== pending) return
      if (unauthorized(error)) return this.deny()
      this.update({ notice: loadError })
    } finally {
      if (this.pages.get(direction) === pending) this.pages.delete(direction)
    }
  }

  async revise(m:Message, body?:string) {
    const stream = this.stream
    if (!stream) return
    try {
      await request(this.state.home,'revise',{roomId:m.roomId,messageId:m.messageId,
        expected:m.changeSeq,requestId:crypto.randomUUID(),action:body===undefined?'DELETE':'EDIT',body})
      if (stream === this.stream) this.update({notice:''})
    } catch (e) {
      if (stream===this.stream) this.update({notice:e instanceof HttpError && e.status===409 ?
        '다른 변경이 먼저 저장됐습니다. 최신 내용을 확인하세요.' : '변경 결과를 확인하지 못했습니다.'})
    }
    await stream.reconcile()
  }

  async respond(messageId: string, value: string) {
    const { roomId, home } = this.state
    const stream = this.stream
    if (!roomId || !stream) return
    try {
      await request(home, 'respond', { roomId, messageId, value })
      if (stream === this.stream) this.update({ notice: '' })
    } catch (error) {
      if (stream !== this.stream) return
      const conflict = error instanceof HttpError && error.status === 409
      this.update({ notice: conflict ? '먼저 저장된 답을 표시합니다.' : '응답을 저장하지 못했습니다.' })
    }
    await stream.reconcile()
  }

  reply(message?:Message) {
    if (message && message.roomId !== this.state.roomId) return
    this.update({reply:message})
    document.getElementById('body')?.focus()
  }

  forwarded(roomId:string) {
    if (this.state.roomId === roomId) this.update({notice:'메시지를 전달했습니다.'})
  }

  async send(content: Content, mentions?:string[], work?:WorkInput, keepDraft?:boolean) {
    const { roomId, home, pending, sending } = this.state
    if (!roomId || !home || sending) return
    if (!content.body.trim()) return this.update({ notice: '내용을 입력하세요.' })
    const cmd = pending ?? { roomId, joinedAt:home.receipts.find(r=>r.roomId===roomId)?.joinedAt, requestId: crypto.randomUUID(), content, mentions, work, keepDraft, replyTo:this.state.reply?.messageId }
    const current = () => this.pending.get(roomId) === cmd
    this.pending.set(roomId, cmd)
    savePending(home.actor, this.pending)
    this.update({ sending: true, notice: '' })
    try {
      if (pending && !await this.refresh(current)) return
      const { joinedAt, keepDraft: preserved, ...payload } = cmd
      if(cmd.work) await request(this.state.home,'work',{...cmd.work,roomId,requestId:cmd.requestId,type:cmd.content.type,title:cmd.content.body})
      else await request(this.state.home, cmd.content.type === 'APPROVAL' ? 'approval' : 'send', payload)
    } catch (error) {
      if (!current()) return
      const rejected = error instanceof HttpError && [400, 403, 409].includes(error.status)
      if (rejected) {
        this.pending.delete(roomId)
        savePending(home.actor, this.pending)
      }
      if (roomId !== this.state.roomId) return
      this.update({
        sending: false, pending: rejected ? undefined : cmd, rejected: rejected ? cmd.content : undefined,
        notice: rejected ? '전송이 거절됐습니다. 내용을 확인하세요.' : retryNotice,
      })
      return
    }
    if (!current()) return
    if (!cmd.keepDraft) writeDraft(home,roomId,'')
    this.pending.delete(roomId)
    savePending(home.actor, this.pending)
    if (roomId !== this.state.roomId) return
    this.update({ reply: undefined, sending: false, pending: undefined, rejected: undefined, revision: this.state.revision + 1, notice: '' })
    await this.stream?.reconcile()
  }
}
