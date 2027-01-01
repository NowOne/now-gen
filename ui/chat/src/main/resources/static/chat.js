import {card} from './card.js'
let views = []
const entriesById = new Map()
const $ = selector => document.querySelector(selector)
const me = $('#me'), timeline = $('#timeline'), form = $('form'), input = $('#body')
const syncInterval = 3000
let actor, room
let pending = new Map()
function pendingKey() {
  return JSON.stringify(['now.chat.pending',location.pathname,actor.company,actor.user])
}
function restorePending() {
  pending = new Map()
  try {
    for (const cmd of JSON.parse(sessionStorage.getItem(pendingKey()) || '[]')) {
      if (cmd?.roomId && cmd.requestId && typeof cmd.content?.body === 'string') pending.set(cmd.roomId,cmd)
    }
  } catch { /* 저장소를 사용할 수 없으면 현재 화면에서만 재시도한다. */ }
}
function savePending() {
  try {
    if (pending.size) sessionStorage.setItem(pendingKey(),JSON.stringify([...pending.values()]))
    else sessionStorage.removeItem(pendingKey())
  } catch { /* 저장 실패가 전송을 막지 않게 한다. */ }
}
function compose() {
  const draft = pending.get(room)
  input.value = draft?.content.body || ''
  input.readOnly = !!draft
  $('#kind').disabled = !!draft
  $('#kind').value = draft?.content.type || 'TEXT'
  $('#send').disabled = false
  $('#send').textContent = draft ? '재시도' : '보내기'
  $('#notice').textContent = draft ? '전송 결과를 확인하지 못했습니다.' : ''
}
async function api(route, body) {
  const response = await fetch('api/' + route, {
    method: body ? 'POST' : 'GET', redirect: 'manual',
    headers: {'Content-Type': 'application/json', 'X-Chat-Company': actor?.company || '', 'X-CSRF-TOKEN': me.dataset.csrf || ''},
    body: JSON.stringify(body)
  })
  if (!response.ok) throw Object.assign(Error('요청 실패'), {status:response.status})
  return response.json()
}
function element(tag, text) {
  const node = document.createElement(tag)
  node.textContent = text
  return node
}
function error() { $('#notice').textContent = '대화를 불러오지 못했습니다. 다시 시도하세요.' }
async function home() {
  const data = await api('home')
  actor = data.actor
  restorePending()
  views = data.cards
  $('#kind').replaceChildren(new Option('메시지','TEXT'), ...views.map(v=>new Option(v.label,v.type)))
  me.textContent = actor.company + ' · ' + actor.user
  me.dataset.csrf = data.csrf
  me.dataset.company = actor.company
  const company = $('#company')
  company.replaceChildren(...data.companies.map(name=>new Option(name,name)))
  company.hidden = data.companies.length < 2
  company.value = actor.company
  company.onchange = async () => {
    const target = company.value
    stop()
    ++view
    room = null
    pending.clear()
    savePending()
    entriesById.clear()
    timeline.replaceChildren()
    $('#rooms').replaceChildren()
    $('#peers').replaceChildren()
    $('#title').textContent = '대화를 선택하세요'
    $('#state').textContent = ''
    $('#notice').textContent = ''
    input.value = ''
    form.hidden = true
    company.disabled = true
    try {
      await api('company',{company:target})
      await home()
    } catch { denied() }
    finally { company.disabled = false }
  }
  $('#peers').replaceChildren(...data.peers.map(peer => {
    const button = element('button', peer)
    button.dataset.peer = peer
    button.onclick = () => enter(null,peer)
    return button
  }))
  showRooms(data.rooms)
}
function showRooms(rooms) {
  const items = $('#rooms').children
  if (items.length === rooms.length && rooms.every(({roomId},i)=>roomId === items[i].dataset.room)) return
  $('#rooms').replaceChildren(...rooms.map(({roomId, members}) => {
    const label = members.filter(user => user !== actor.user).join(', ')
    const button = element('button', label)
    button.dataset.room = roomId
    button.classList.toggle('active', roomId === room)
    button.onclick = () => enter(roomId,label)
    return button
  }))
}
let roomRequest
async function refreshRooms(opened = false) {
  const company = $('#company')
  if (!actor || !company || company.disabled) return
  if (!opened && (roomRequest?.view === view || document.hidden)) return
  const request = {view}
  roomRequest = request
  const current = () => roomRequest === request && request.view === view
  try {
    const data = await api('home')
    if (!current()) return
    if (data.actor.company !== actor.company || data.actor.user !== actor.user) return denied()
    showRooms(data.rooms)
  } catch (failure) {
    if (current() && [0,401,403].includes(failure.status)) denied()
  } finally { if (roomRequest === request) roomRequest = null }
}
function row({message, answer}) {
  const item = element('article', '')
  item.dataset.id = message.messageId
  item.dataset.seq = message.messageSeq
  const mine = message.sender === actor.user
  if (mine) item.className = 'mine'
  entriesById.set(message.messageId, {message,answer,item})
  item.append(element('small', mine ? '나' : message.sender))
  if (message.content.type === 'TEXT') item.append(element('p',message.content.body))
  else {
    const definition = views.find(v=>v.type===message.content.type && v.version===message.content.version)
    item.append(card({message,answer},definition,mine,async value=>{
      const stream = active
      try {
        await api('respond',{roomId:message.roomId,messageId:message.messageId,value})
        if (stream===active) $('#notice').textContent = ''
      } catch (failure) {
        if (stream===active) $('#notice').textContent = failure.status===409 ? '먼저 저장된 답을 표시합니다.' : '응답을 저장하지 못했습니다.'
      }
      await reconcile(stream)
    }))
  }
  return item
}
let view = 0, pageAnswers, oldest = 0, historyRetry
timeline.onscroll = async () => {
  if (timeline.scrollTop > 10 || pageAnswers || oldest <= 1) return
  const stamp = view
  // 과거 페이지를 기다리는 동안 수신한 답은 해당 페이지와 합친 후 버린다.
  const answers = new Map()
  pageAnswers = answers
  try {
    const {entries} = await api('history?roomId='+encodeURIComponent(room)+'&before='+oldest)
    if (stamp !== view) return
    const height = timeline.scrollHeight
    timeline.prepend(...entries.map(({message,answer})=>row({message,answer:answer || answers.get(message.messageId)})))
    oldest = entries[0]?.message.messageSeq || 0
    timeline.scrollTop += timeline.scrollHeight - height
  } catch { if (stamp === view) error() }
  finally { if (stamp === view) pageAnswers = null }
}
function appendEntries(entries) {
  const follow = timeline.scrollHeight - timeline.scrollTop - timeline.clientHeight < 30
  timeline.append(...entries.map(row))
  if (follow) timeline.scrollTop = timeline.scrollHeight
}
let active
function stop() {
  clearTimeout(historyRetry)
  if (!active) return
  clearInterval(active.timer)
  clearTimeout(active.retry)
  active.socket?.close()
  active = null
}
function denied() {
  stop()
  ++view
  entriesById.clear()
  pending.clear()
  savePending()
  document.body.replaceChildren(element('p','접근 권한이 없습니다. 다시 로그인하세요.'))
  const link = element('a','로그인')
  link.href = 'login'
  document.body.append(link)
}
function apply(item) {
  if (item.messageSeq) {
    appendEntries([{message:item}])
    if (!oldest) oldest = item.messageSeq
  } else {
    const entry = entriesById.get(item.messageId)
    if (!entry) pageAnswers?.set(item.messageId,item)
    else if (!entry.answer) entry.item.replaceWith(row({message:entry.message,answer:item}))
  }
}
async function reconcile(stream = active) {
  if (!stream || stream !== active) return
  if (stream.busy) { stream.repeat = true; return }
  stream.busy = true
  try {
    let through
    do {
      const page = await api('changes?roomId='+encodeURIComponent(room)+'&after='+stream.cursor+
        (through === undefined ? '' : '&through='+through))
      if (stream !== active) return
      through = page.through
      for (const item of page.items) {
        if (item.changeSeq !== stream.cursor+1) throw Error('변경 순번 오류')
        apply(item)
        stream.cursor = item.changeSeq
      }
      if (!page.items.length && through !== stream.cursor) throw Error('불완전한 복구 구간')
    } while (stream.cursor < through)
    if (stream.ready) $('#state').textContent = '연결됨'
  } catch (failure) {
    if (stream !== active) return
    if ([0,401,403].includes(failure.status)) return denied()
    $('#state').textContent = '복구 재시도 중'
  } finally {
    stream.busy = false
    if (stream.repeat) { stream.repeat = false; void reconcile(stream) }
  }
}
function connect(stream) {
  if (active !== stream) return
  const url = new URL('signal/'+encodeURIComponent(actor.company)+'/'+encodeURIComponent(room),location.href)
  url.protocol = location.protocol === 'https:' ? 'wss:' : 'ws:'
  const socket = stream.socket = new WebSocket(url)
  socket.onmessage = async event => {
    if (active !== stream) return
    if (event.data === 'ready') {
      try {
        const fresh = await api('home')
        if (active !== stream) return
        if (fresh.actor.company !== actor.company || fresh.actor.user !== actor.user) return denied()
        me.dataset.csrf = fresh.csrf
        stream.ready = true
      } catch { socket.close(); return }
    }
    void reconcile(stream)
  }
  socket.onclose = event => {
    if (active !== stream) return
    if (event.code === 1008) return denied()
    stream.ready = false
    $('#state').textContent = '연결 재시도 중'
    stream.retry = setTimeout(async () => {
      try {
        const data = await api('home')
        if (active !== stream) return
        if (actor.company !== data.actor.company || actor.user !== data.actor.user) return denied()
        me.dataset.csrf = data.csrf
      } catch (failure) {
        if (active !== stream) return
        if ([0,401,403].includes(failure.status)) return denied()
      }
      connect(stream)
    },1200)
  }
}
window.addEventListener('online',()=>reconcile())
window.addEventListener('pageshow',()=>reconcile())
document.addEventListener('visibilitychange',()=>{ if (!document.hidden) void reconcile() })
async function enter(id, label) {
  stop()
  const stamp = ++view
  pageAnswers = null
  oldest = 0
  room = null
  form.hidden = true
  entriesById.clear()
  timeline.replaceChildren()
  $('#notice').textContent = ''
  $('#title').textContent = label
  $('#state').textContent = '대화 불러오는 중'
  for (const item of document.querySelectorAll('[data-room]')) item.classList.remove('active')
  if (!id) {
    try {
      const opened = await api('open', {peer:label})
      if (stamp !== view) return
      id = opened.roomId
    } catch (failure) {
      if (stamp !== view) return
      if ([0,401].includes(failure.status)) return denied()
      $('#state').textContent = '대화 열기 실패'
      return error()
    }
    await refreshRooms(true)
    if (stamp !== view) return
  }
  room = id
  await loadHistory(id,stamp)
}
async function loadHistory(id,stamp) {
  if (stamp !== view) return
  let history
  try {
    history = await api('history?roomId=' + encodeURIComponent(id))
  } catch (failure) {
    if (stamp !== view) return
    if ([0,401,403].includes(failure.status)) return denied()
    if (failure.status >= 400 && failure.status < 500) {
      $('#state').textContent = '조회 실패'
      return error()
    }
    $('#state').textContent = '복구 재시도 중'
    $('#notice').textContent = '대화를 불러오지 못했습니다. 자동으로 다시 시도합니다.'
    historyRetry = setTimeout(()=>loadHistory(id,stamp),syncInterval)
    return
  }
  if (stamp !== view) return
  oldest = history.entries[0]?.message.messageSeq || 0
  for (const item of document.querySelectorAll('[data-room]')) item.classList.toggle('active', item.dataset.room === room)
  $('#notice').textContent = ''
  compose()
  form.hidden = false
  timeline.replaceChildren(...history.entries.map(row))
  timeline.scrollTop = timeline.scrollHeight
  input.focus()
  $('#state').textContent = '연결 중'
  const stream = active = {cursor:history.snapshot.changeSeq}
  stream.timer = setInterval(()=>reconcile(stream),syncInterval)
  connect(stream)
  void reconcile(stream)
}
form.onsubmit = async event => {
  event.preventDefault()
  const id = room
  if (!input.value.trim()) {
    $('#notice').textContent = '내용을 입력하세요.'
    return
  }
  const type = $('#kind').value
  const version = views.find(v=>v.type===type)?.version || 1
  const command = pending.get(id) || {roomId:id, requestId:crypto.randomUUID(), content:{type,version,body:input.value}}
  $('#kind').disabled = true
  pending.set(id, command)
  savePending()
  $('#send').disabled = true
  input.readOnly = true
  try {
    if ($('#send').textContent === '재시도') {
      const fresh = await api('home')
      if (pending.get(id) !== command) return
      if (fresh.actor.company !== actor.company || fresh.actor.user !== actor.user) return denied()
      me.dataset.csrf = fresh.csrf
    }
    await api('send', command)
    if (pending.get(id) !== command) return
    pending.delete(id)
    savePending()
    if (room !== id) return
    await reconcile()
    if (room === id && active) compose()
  } catch (failure) {
    if (pending.get(id) !== command) return
    const rejected = [400,403,409].includes(failure.status)
    if (rejected) {
      pending.delete(id)
      savePending()
    }
    if (room !== id) return
    compose()
    if (rejected) {
      input.value = command.content.body
      $('#notice').textContent = '전송이 거절됐습니다. 내용을 확인하세요.'
    }
  }
}
setInterval(refreshRooms,syncInterval)
home().catch(error)
