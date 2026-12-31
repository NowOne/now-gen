const root = '/staff/boards'
const $ = selector => document.querySelector(selector)

export function boardFor(menu, requested) {
  return requested === null ? menu[0] : menu.find(board => board.oid === requested)
}

export function listUrl(board, q, page, selected) {
  const params = new URLSearchParams({board, q, page})
  return root + '?' + params + (selected ? '#post-' + encodeURIComponent(selected) : '')
}

export function changed(post, title, body, attached, detached) {
  return attached || detached || title !== (post?.title ?? '') || body !== (post?.body ?? '')
}

export function submitOnce(action) {
  let busy = false
  return async () => {
    if (busy) return
    busy = true
    try { await action() }
    finally { busy = false }
  }
}

async function api(path, query = {}, data) {
  const options = {cache:'no-store', redirect:'error'}
  if (data) {
    const csrf = await api('csrf')
    const form = data instanceof FormData
    options.method = 'POST'
    options.headers = {[csrf.headerName]:csrf.token}
    if (!form) options.headers['Content-Type'] = 'application/json'
    options.body = form ? data : JSON.stringify(data)
  }
  const search = new URLSearchParams(query).toString()
  const res = await fetch(root + '/' + path + (search ? '?' + search : ''), options)
  if (res.status === 204) return
  const result = await res.json().catch(() => null)
  if (!res.ok || !result) {
    const error = Error(result?.message || '요청을 처리하지 못했습니다. 로그인 상태를 확인하세요.')
    error.status = res.status
    throw error
  }
  return result
}

function showError(error, hint = '') {
  const alert = $('#error')
  alert.textContent = (error.status ? error.message : '요청을 완료하지 못했습니다. 네트워크와 로그인 상태를 확인하세요.') + ' ' + hint
  alert.hidden = false
  alert.focus()
}

function link(text, href) {
  const anchor = document.createElement('a')
  anchor.textContent = text
  anchor.href = href
  return anchor
}

function date(time, full = false) {
  const element = document.createElement('time')
  const date = new Date(time)
  element.dateTime = date.toISOString()
  element.textContent = date.toLocaleString('ko-KR', {
    dateStyle:'medium', timeStyle:full ? 'short' : undefined, timeZone:'Asia/Seoul'
  })
  return element
}

async function list(board, q, page, url) {
  const {items, total} = await api('list', {board:board.oid, q, page})
  const pages = Math.ceil(total / 15)
  if (page && page >= pages) {
    location.replace(listUrl(board.oid, q, Math.max(0, pages - 1)))
    return
  }
  $('#search').value = q
  $('#filters').onsubmit = event => {
    event.preventDefault()
    location.assign(listUrl(board.oid, $('#search').value.trim(), 0))
  }
  $('#compose').hidden = !board.write
  $('#compose').onclick = () => location.assign(url + '&edit=1')
  $('#total').textContent = (q ? '검색 결과 ' : '전체 ') + total.toLocaleString('ko-KR') + '건'
  $('#reset').hidden = !q
  $('#reset').href = listUrl(board.oid, '', 0)
  for (const item of items) {
    const row = document.createElement('li')
    row.className = 'columns'
    row.id = 'post-' + item.oid
    const author = document.createElement('span')
    author.textContent = item.author
    row.append(link(item.title, url + '&oid=' + encodeURIComponent(item.oid)), author, date(item.time))
    $('#posts').append(row)
  }
  $('#empty').hidden = !!items.length
  $('#empty').textContent = q ? '검색 결과가 없습니다. 다른 제목으로 검색해 보세요.'
    : board.write ? '아직 글이 없습니다. 첫 글을 남겨 보세요.' : '아직 등록된 글이 없습니다.'
  if (page) $('#pages').append(link('이전', listUrl(board.oid, q, page - 1)))
  if (pages > 1) $('#pages').append((page + 1) + ' / ' + pages)
  if (page + 1 < pages) $('#pages').append(link('다음', listUrl(board.oid, q, page + 1)))
  $('#list').hidden = false
  if (location.hash) document.getElementById(decodeURIComponent(location.hash.slice(1)))?.querySelector('a')?.focus()
}

function detail(board, post, url) {
  const {oid, revision, title, author, time, body, fileOid, fileName} = post
  document.title = title + ' · ' + board.name
  $('#subject').textContent = title
  $('#author').textContent = author
  $('article time').replaceWith(date(time, true))
  $('#content').textContent = body
  if (fileOid) {
    $('#download').textContent = '첨부 파일 · ' + fileName
    $('#download').href = root + '/file?' + new URLSearchParams({board:board.oid, oid, file:fileOid})
    $('#download').hidden = false
  }
  $('#back').onclick = () => location.assign(url + '#post-' + encodeURIComponent(oid))
  $('article').hidden = false
  if (!board.write || !post.mine) return
  $('#modify').hidden = $('#remove').hidden = false
  $('#modify').onclick = () => location.assign(url + '&oid=' + encodeURIComponent(oid) + '&edit=1')
  $('#remove').onclick = () => {
    $('#target').textContent = title
    $('dialog').showModal()
  }
  $('#keep').onclick = () => $('dialog').close()
  $('#confirmDelete').onclick = submitOnce(async () => {
    $('dialog').close()
    $('#remove').disabled = $('#modify').disabled = true
    try {
      await api('remove', {}, {board:board.oid, oid, revision})
      location.replace(url)
    } catch (error) {
      if ([401,403,404].includes(error.status)) $('article').hidden = true
      showError(error, '게시판에서 글의 현재 상태를 확인하세요.')
      $('#remove').disabled = $('#modify').disabled = false
    }
  })
}

function editor(board, post, url) {
  const form = $('#editor')
  const title = $('#title'), body = $('#body'), file = $('#file'), detach = $('#detach')
  title.value = post?.title ?? ''
  body.value = post?.body ?? ''
  const original = {title:title.value, body:body.value}
  const previous = post ? url + '&oid=' + encodeURIComponent(post.oid) : url
  $('#mode').textContent = post ? '글 수정' : '글쓰기'
  $('#submit').textContent = post ? '저장' : '등록'
  $('#cancel').onclick = () => location.assign(previous)
  if (post?.fileOid) {
    $('#existing').hidden = false
    $('#existing span').textContent = post.fileName + ' 삭제'
  }
  let upload
  let requestId = crypto.randomUUID()
  function guard(event) {
    if (!changed(original, title.value, body.value, !!file.files.length, detach.checked)) return
    event.preventDefault()
    event.returnValue = true
  }
  window.addEventListener('beforeunload', guard)
  form.oninput = event => {
    requestId = crypto.randomUUID()
    event.target.removeAttribute('aria-invalid')
    if (event.target === file) {
      upload = undefined
      detach.checked = false
      detach.disabled = !!file.files.length
    }
  }
  const save = submitOnce(async () => {
    $('#error').hidden = true
    for (const field of [title, body]) {
      if (field.value.trim()) continue
      field.setAttribute('aria-invalid', 'true')
      field.setAttribute('aria-describedby', 'error')
      $('#error').textContent = field === title ? '제목을 입력하세요.' : '본문을 입력하세요.'
      $('#error').hidden = false
      field.focus()
      return
    }
    $('fieldset').disabled = $('#submit').disabled = $('#cancel').disabled = true
    try {
      if (file.files.length && !upload) {
        const data = new FormData()
        data.append('board', board.oid)
        data.append('file', file.files[0])
        upload = await api('upload', {}, data)
      }
      const saved = await api('save', {}, {
        board:board.oid, oid:post?.oid ?? null, revision:post?.revision ?? null,
        title:title.value.trim(), body:body.value, fileOid:upload?.oid ?? (detach.checked ? null : post?.fileOid ?? null),
        requestId
      })
      window.removeEventListener('beforeunload', guard)
      location.replace(url + '&oid=' + encodeURIComponent(saved.oid))
    } catch (error) {
      $('fieldset').disabled = $('#submit').disabled = $('#cancel').disabled = false
      if ([401,403].includes(error.status)) $('#submit').disabled = true
      showError(error, '입력 내용은 남아 있습니다. 내용을 복사해 두고 게시판 권한이나 최신 글을 확인하세요.')
      if (post) {
        const current = link('최신 글을 새 창에서 확인', previous)
        current.target = '_blank'
        current.rel = 'noopener'
        $('#error').append(current)
      }
    }
  })
  form.onsubmit = event => {
    event.preventDefault()
    void save()
  }
  form.hidden = false
  title.focus()
}

async function start() {
  const params = new URLSearchParams(location.search)
  const menu = await api('menu')
  const direct = params.has('oid') || params.has('edit')
  const board = boardFor(menu, params.get('board') ?? (direct ? '' : null))
  for (const entry of menu) {
    const item = link(entry.name, listUrl(entry.oid, '', 0))
    if (entry === board) item.setAttribute('aria-current', 'page')
    $('aside nav').append(item)
  }
  if (!board) {
    $('#error').textContent = direct || params.has('board') ? '이 게시판을 열 수 없습니다. 소속과 권한을 확인하세요.' : '현재 이용할 수 있는 게시판이 없습니다.'
    $('#error').hidden = false
    return
  }
  $('h1').textContent = board.name
  document.title = board.name + ' · 사내 게시판'
  $('#audience').textContent = board.audience
  $('#readonly').hidden = !!board.write
  $('#heading').hidden = false
  const q = params.get('q') ?? ''
  const page = Math.max(0, parseInt(params.get('page'), 10) || 0)
  const url = listUrl(board.oid, q, page)
  const oid = params.get('oid')
  const post = oid ? await api('post', {board:board.oid, oid}) : null
  if (params.get('edit') === '1') {
    if (board.write && (!post || post.mine)) editor(board, post, url)
    else {
      $('#error').textContent = '이 게시판에 글을 쓰거나 해당 글을 수정할 권한이 없습니다.'
      $('#error').hidden = false
      $('#error').append(link('목록', url))
    }
  } else if (post) detail(board, post, url)
  else await list(board, q, page, url)
}

if (typeof document !== 'undefined') {
  // 뒤로 가기에서도 이전 권한으로 받은 글이나 첨부를 다시 표시하지 않는다.
  window.addEventListener('pageshow', event => {
    if (event.persisted) location.reload()
  })
  $('#logout').onsubmit = async event => {
    event.preventDefault()
    const form = event.currentTarget
    try {
      const {token} = await api('csrf')
      const field = document.createElement('input')
      field.type = 'hidden'
      field.name = '_csrf'
      field.value = token
      form.querySelector('input')?.remove()
      form.append(field)
      form.submit()
    } catch (error) { showError(error, '로그아웃을 다시 시도하세요.') }
  }
  start().catch(error => {
    showError(error)
    $('#error').append(link('다시 시도', location.href))
  }).finally(() => {
    $('#loading').hidden = true
    $('#main').setAttribute('aria-busy', 'false')
  })
}
