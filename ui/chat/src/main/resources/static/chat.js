const $ = selector => document.querySelector(selector)
const me = $('#me'), timeline = $('#timeline'), form = $('form'), input = $('#body')
let actor, room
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
async function enter(id, label) {
  room = id
  form.hidden = true
  timeline.replaceChildren()
  const history = await api('history?roomId=' + encodeURIComponent(id))
  if (room !== id) return
  $('#title').textContent = label
  for (const item of document.querySelectorAll('[data-room]')) item.classList.toggle('active', item.dataset.room === room)
  $('#notice').textContent = ''
  form.hidden = false
  timeline.replaceChildren(...history.entries.map(row))
  timeline.scrollTop = timeline.scrollHeight
  input.focus()
}
form.onsubmit = async event => {
  event.preventDefault()
  const id = room
  const command = {roomId:id, requestId:crypto.randomUUID(), content:{type:'TEXT', version:1, body:input.value}}
  try {
    const message = await api('send', command)
    if (room !== id) return
    timeline.append(row({message}))
    timeline.scrollTop = timeline.scrollHeight
    input.value = ''
  } catch { error() }
}
home().catch(error)
