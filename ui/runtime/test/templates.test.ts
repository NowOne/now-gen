import { createElement } from 'react'
import { renderToStaticMarkup } from 'react-dom/server'
import { afterEach, expect, test, vi } from 'vitest'
import operations from '../src/data/operations.json'

afterEach(() => {
  vi.unstubAllGlobals()
  vi.resetModules()
})

function page(selectedLang: string, readOnly = false) {
  const heading = { textContent: '' }
  const submit = { textContent: '' }
  const documentElement = { lang: '', dataset: {} }
  const form = { onsubmit: null }
  vi.stubGlobal('document', {
    documentElement,
    getElementById: () => null,
    querySelectorAll: () => [],
    querySelector(selector: string) {
      if (selector === '.now-a2ui') return { dataset: { readOnly: String(readOnly) } }
      if (selector === '[data-signin-heading]') return heading
      if (selector === '[data-signin-submit]') return submit
      if (selector.startsWith('#signin-form,')) return form
      return null
    },
  })
  vi.stubGlobal('sessionStorage', { selectedLang })
  return { heading, submit, documentElement, form }
}

test.each([
  ['ko', '로그인'],
  ['en', 'Sign in'],
])('별도 언어 버튼이 없어도 %s 로그인 문구와 제출 동작을 연결한다', async (lang, title) => {
  const { heading, submit, documentElement, form } = page(lang)
  await import('../src/auth')
  expect(documentElement.lang).toBe(lang)
  expect(heading.textContent).toBe(title)
  expect(submit.textContent).toBe(title)
  expect(form.onsubmit).toBeTypeOf('function')
})

test('공통 버튼과 오류는 사용자 입력을 HTML로 실행하지 않고 0과 빈 값을 구별한다', async () => {
  page('ko')
  const { Button, ErrorText } = await import('../src/ui')
  const input = 'a/b "<이름>" & 값'
  const escaped = 'a/b &quot;&lt;이름&gt;&quot; &amp; 값'
  const button = renderToStaticMarkup(createElement(Button, { title: input }, input, 0, false))
  expect(button).toContain('title="' + escaped + '"')
  expect(button).toContain('>' + escaped + '0</button>')
  expect(renderToStaticMarkup(createElement(ErrorText, { error: Error(input) }))).toContain(escaped)
  expect(renderToStaticMarkup(createElement(ErrorText, { error: null }))).toBe('')
})

test('읽기 전용 상세 화면은 모든 등록 변경 요청을 전송 전에 거부하고 조회는 허용한다', async () => {
  page('ko', true)
  const send = vi.fn(async () => Response.json({ data: { corpCompany: { item: { oid: 'corp' } } } }))
  vi.stubGlobal('fetch', send)
  const { execute } = await import('../src/network/api')
  const writes = Object.entries(operations).filter(([, query]) => /^\s*mutation\b/.test(query))
  expect(writes.length).toBeGreaterThan(0)
  for (const [name] of writes) await expect(execute(name)).rejects.toThrow('읽기 전용')
  expect(send).not.toHaveBeenCalled()
  await expect(execute('getCorpCompany', { oid: 'corp' })).resolves.toEqual({ item: { oid: 'corp' } })
  expect(send).toHaveBeenCalledTimes(1)
})
