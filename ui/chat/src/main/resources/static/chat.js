const $ = selector => document.querySelector(selector)
const me = $('#me'), timeline = $('#timeline'), form = $('form'), input = $('#body')
let actor, room
const pending = new Map()
function compose() {
  const draft = pending.get(room)
  input.value = draft?.content.body || ''
  input.readOnly = !!draft
  $('#send').disabled = false
  $('#send').textContent = draft ? '재시도' : '보내기'
  $('#notice').textContent = draft ? '전송 결과를 확인하지 못했습니다.' : ''
}
async function api(route, body) {
  const response = await fetch('api/' + route, {
    method: body ? 'POST' : 'GET', redirect: 'manual',
    headers: {'Content-Type': 'application/json', 'X-CSRF-TOKEN': me.dataset.csrf || ''},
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
  me.textContent = actor.company + ' · ' + actor.user
  me.dataset.csrf = data.csrf
  $('#peers').replaceChildren(...data.peers.map(peer => {
    const button = element('button', peer)
    button.dataset.peer = peer
    button.onclick = async () => {
      try {
        const opened = await api('open', {peer})
        await home()
        await enter(opened.roomId, peer)
      } catch { error() }
    }
    return button
  }))
  $('#rooms').replaceChildren(...data.rooms.map(({roomId, members}) => {
    const label = members.filter(user => user !== actor.user).join(', ')
    const button = element('button', label)
    button.dataset.room = roomId
    button.onclick = () => enter(roomId, label).catch(error)
    return button
  }))
}
function row({message, answer}) {
  const item = element('article', '')
  item.dataset.id = message.messageId
  item.dataset.seq = message.messageSeq
  const mine = message.sender === actor.user
  if (mine) item.className = 'mine'
  item.append(element('small', mine ? '나' : message.sender), element('p', message.content.body))
  return item
}
let view = 0, loading = false, oldest = 0
timeline.onscroll = async () => {
  if (timeline.scrollTop > 10 || loading || oldest <= 1) return
  const stamp = view
  loading = true
  try {
    const {entries} = await api('history?roomId='+encodeURIComponent(room)+'&before='+oldest)
    if (stamp !== view) return
    const height = timeline.scrollHeight
    timeline.prepend(...entries.map(row))
    oldest = entries[0]?.message.messageSeq || 0
    timeline.scrollTop += timeline.scrollHeight - height
  } catch { if (stamp === view) error() }
  finally { if (stamp === view) loading = false }
}
function appendEntries(entries) {
  const follow = timeline.scrollHeight - timeline.scrollTop - timeline.clientHeight < 30
  timeline.append(...entries.map(row))
  if (follow) timeline.scrollTop = timeline.scrollHeight
}
async function enter(id, label) {
  const stamp = ++view
  loading = false
  oldest = 0
  room = id
  form.hidden = true
  timeline.replaceChildren()
  const history = await api('history?roomId=' + encodeURIComponent(id))
  if (stamp !== view) return
  oldest = history.entries[0]?.message.messageSeq || 0
  $('#title').textContent = label
  for (const item of document.querySelectorAll('[data-room]')) item.classList.toggle('active', item.dataset.room === room)
  $('#notice').textContent = ''
  compose()
  form.hidden = false
  timeline.replaceChildren(...history.entries.map(row))
  timeline.scrollTop = timeline.scrollHeight
  input.focus()
}
form.onsubmit = async event => {
  event.preventDefault()
  const id = room
  if (!input.value.trim()) {
    $('#notice').textContent = '내용을 입력하세요.'
    return
  }
  const command = pending.get(id) || {roomId:id, requestId:crypto.randomUUID(), content:{type:'TEXT', version:1, body:input.value}}
  pending.set(id, command)
  $('#send').disabled = true
  input.readOnly = true
  try {
    const message = await api('send', command)
    pending.delete(id)
    if (room !== id) return
    const last = Number(timeline.lastElementChild?.dataset.seq || 0)
    if (message.messageSeq > last) {
      const {entries} = await api('history?roomId='+encodeURIComponent(id)+'&after='+last)
      if (room === id) appendEntries(entries)
    }
    compose()
  } catch (failure) {
    if (room !== id) return
    compose()
    if ([400,403,409].includes(failure.status)) {
      pending.delete(id)
      compose()
      input.value = command.content.body
      $('#notice').textContent = '전송이 거절됐습니다. 내용을 확인하세요.'
    }
  }
}
home().catch(error)
