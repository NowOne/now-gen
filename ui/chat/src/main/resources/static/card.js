// 호스트가 등록한 A2UI 1.0 정의만 해석한다. 본문에서 동작이나 주소를 읽지 않는다.
export function card(entry, view, mine, respond) {
  const box = document.createElement('div')
  const surface = view?.surface?.createSurface
  if (!surface || view.surface.version !== '1.0' || surface.catalogId !== 'urn:nowone:a2ui:chat:1.0') {
    box.textContent = '지원하지 않는 카드입니다.'
    return box
  }
  box.dataset.surface = surface.surfaceId
  const nodes = new Map(surface.components.map(n=>[n.id,n]))
  for (const id of nodes.get('root').children) {
    const node = nodes.get(id)
    if (node.component === 'Text' && node.text['@path'] === '/body') {
      const p = document.createElement('p')
      p.textContent = entry.message.content.body
      box.append(p)
    }
    if (node.component !== 'Button' || node.action.name !== 'respond') continue
    if (entry.answer) {
      if (entry.answer.value === node.action.value) {
        const result = document.createElement('strong')
        result.dataset.answer = entry.answer.value
        result.textContent = '응답 · ' + node.label
        box.append(result)
      }
    } else if (!mine) {
      const button = document.createElement('button')
      button.dataset.value = node.action.value
      button.textContent = node.label
      button.onclick = async () => {
        const buttons = box.querySelectorAll('button')
        buttons.forEach(b=>b.disabled=true)
        try { await respond(node.action.value) }
        finally { buttons.forEach(b=>b.disabled=false) }
      }
      box.append(button)
    }
  }
  return box
}
