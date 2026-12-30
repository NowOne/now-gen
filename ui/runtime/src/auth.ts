import { languageFor } from './domain/preferences'
import { envelope } from './network/envelope'
import './styles/auth.css'
const input = (id: string) => document.getElementById('input-' + id) as HTMLInputElement | null
const en = languageFor({
  ...document.documentElement.dataset,
  selectedLang: sessionStorage.selectedLang,
  browserLocale: navigator.language,
}, false) === 'en'
document.documentElement.lang = en ? 'en' : 'ko'
for (const [key, text] of Object.entries({
  heading: en ? 'Sign in' : '로그인',
  title: en ? 'Admin' : '관리자',
  submit: en ? 'Sign in' : '로그인',
  remember: en ? 'Remember ID' : '아이디 저장',
})) {
  const el = document.querySelector('[data-signin-' + key + ']')
  if (el) el.textContent = text
}
for (const el of document.querySelectorAll<HTMLElement>('.lang-btn'))
  el.onclick = () => {
    sessionStorage.selectedLang = el.dataset.lang
    location.reload()
  }
const form = document.querySelector<HTMLFormElement>(
  '#signin-form,#two-factor-form,form:has(#input-newPassword),form:has(#input-new-password)',
)
if (form) {
  const delay = document.getElementById('delay_pw_btn')
  if (delay)
    delay.onclick = () => {
      ;(document.getElementById('delay_input') as HTMLInputElement).value = 'Y'
      for (const p of form.querySelectorAll<HTMLInputElement>('[type=password]')) p.value = ''
      form.submit()
    }
  const remember = document.querySelector<HTMLInputElement>('#remember-me')
  if (remember && input('userId') && localStorage.rememberLogin) {
    remember.checked = true
    input('userId')!.value = localStorage.rememberLogin
  }
  form.onsubmit = async (event) => {
    event.preventDefault()
    if (form.dataset.busy) return
    form.dataset.busy = 'true'
    try {
      if (input('confirm-password') && input('new-password')?.value !== input('confirm-password')?.value)
        throw Error('새 비밀번호를 확인하세요.')
      const id = input('userId')?.value
      if (remember && id) {
        if (remember.checked) localStorage.rememberLogin = id
        else localStorage.removeItem('rememberLogin')
      }
      if (input('tabId')) input('tabId')!.value = crypto.randomUUID()
      const publicKey = document.querySelector<HTMLInputElement>('#public-key')?.value
      if (publicKey) {
        const box = await envelope(publicKey)
        const data = new Map<HTMLInputElement, string>()
        for (const output of form.querySelectorAll<HTMLInputElement>('input[id$="-enc"]')) {
          const source = document.getElementById(output.id.slice(0, -4)) as HTMLInputElement | null
          if (source?.value) data.set(source, await box.seal(source.value))
        }
        if (!data.size || !input('encsymka')) throw Error('로그인 양식 오류')
        if (input('confirm-password')) input('confirm-password')!.value = ''
        input('encsymka')!.value = box.encsymka
        for (const [field, encrypted] of data) {
          ;(document.getElementById(field.id + '-enc') as HTMLInputElement).value = encrypted
          field.value = ''
        }
      }
      form.submit()
    } catch (error) {
      delete form.dataset.busy
      alert(String(error))
    }
  }
}
