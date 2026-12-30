import './styles/pages.css'
import { createSurface } from './checklist.json'

function checklist(host: HTMLElement) {
  const container = document.createElement('fieldset')
  container.id = 'checklist'
  container.dataset.surface = createSurface.surfaceId
  container.setAttribute('aria-label', 'CMS 발행 체크리스트')
  const components = new Map(createSurface.components.map((node) => [node.id, node]))
  const progress = document.createElement('output')
  const items = components.get('root')?.children ?? []
  const selected = new Set<string>()
  const update = () => {
    progress.value = selected.size + ' / ' + items.length
  }
  for (const id of items) {
    const node = components.get(id)
    if (node?.component !== 'CheckBox' || !node.value || !node.label) continue
    const input = document.createElement('input')
    input.type = 'checkbox'
    input.name = node.value['@path'].slice(1)
    input.onchange = () => {
      if (input.checked) selected.add(input.name)
      else selected.delete(input.name)
      update()
    }
    const label = document.createElement('label')
    label.append(input, node.label)
    container.append(label)
  }
  update()
  container.append(progress)
  host.replaceChildren(container)
}

document.querySelectorAll<HTMLElement>('[data-a2ui-checklist]').forEach(checklist)
for (const button of document.querySelectorAll<HTMLButtonElement>('[aria-controls="navbarCollapse"]')) {
  button.onclick = () => {
    const nav = document.getElementById('navbarCollapse')
    if (nav) button.setAttribute('aria-expanded', String(nav.classList.toggle('open')))
  }
}
const theme = document.querySelector<HTMLInputElement>('#themeChangerSwitch')
if (theme) {
  theme.checked = localStorage.getItem('theme') === 'dark'
  const apply = () => (document.documentElement.style.colorScheme = theme.checked ? 'dark' : 'light')
  theme.onchange = () => {
    localStorage.setItem('theme', theme.checked ? 'dark' : 'light')
    apply()
  }
  apply()
}
for (const lang of document.querySelectorAll<HTMLButtonElement>('.lang-btn')) {
  lang.onclick = () => {
    sessionStorage.selectedLang = lang.dataset.lang
    location.reload()
  }
}

const sidebar = document.querySelector<HTMLElement>('#sidebar')
const toggle = document.querySelector<HTMLButtonElement>('[aria-controls="sidebar"]')
if (sidebar && toggle) {
  toggle.onclick = () => {
    sidebar.hidden = !sidebar.hidden
    toggle.setAttribute('aria-expanded', String(!sidebar.hidden))
  }
}
const cache = document.querySelector<HTMLInputElement>('#cacheEnableSwitch')
if (cache) {
  cache.checked = sessionStorage.cacheEnableSwitch === 'Y'
  cache.onchange = () => {
    sessionStorage.cacheEnableSwitch = cache.checked ? 'Y' : 'N'
  }
}
