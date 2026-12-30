import { readFileSync, readdirSync } from 'node:fs'
import { resolve } from 'node:path'
import { test, expect } from 'vitest'

const templates = resolve('../../ui/components/src/main/resources/templates')
const html = (path: string) => readFileSync(resolve(templates, path), 'utf8')

test('서버 템플릿은 새 관리자, 인증, 공용 번들만 요청한다', () => {
  const assets = new Set<string>()
  const invalid: string[] = []
  for (const file of readdirSync(templates, { recursive: true, encoding: 'utf8' })) {
    if (!file.endsWith('.html')) continue
    const page = html(file)
    if (/\/(?:base\/(?:css|js)|webjars\/(?:jquery|font-awesome))\//i.test(page)) invalid.push(file)
    for (const [_, path] of page.matchAll(/\/webjars\/nowjs\/[^/]+\/([^(" ]+)/g)) assets.add(path)
  }
  expect(invalid).toEqual([])
  expect([...assets].sort()).toEqual(
    ['auth', 'nowjs', 'pages'].flatMap((name) =>
      ['css', 'js'].map((type) => 'dist/vite/' + name + '.min.' + type),
    ),
  )
})
test('인증과 이차 인증, 체크리스트의 진입점을 유지한다', () => {
  for (const file of [
    'cm/loginForm.html',
    'admin/loginForm.html',
    'fragments/layout.html',
    'fragments/layoutEmpty.html',
  ])
    expect(html(file)).toContain('auth.min.js')
  expect(html('sso/twoFactorForm.html')).toContain('id="two-factor-form"')
  expect(html('a2ui/test.html')).toContain('data-a2ui-checklist')
  expect(html('fragments/a2ui-classic.html')).toContain('pages.min.js')
})

if (process.env.NOWJS_ASSET_DIR) {
  test('Chrome에서 공용 화면 배포 파일로 체크리스트와 인증 입력을 처리한다', async () => {
    const { chromium } = await import('playwright-core')
    const { generateKeyPairSync } = await import('node:crypto')
    const { publicKey } = generateKeyPairSync('rsa', { modulusLength: 2048 })
    const spki = publicKey.export({ type: 'spki', format: 'der' }).toString('base64')
    const dir = resolve(process.env.NOWJS_ASSET_DIR!)
    const browser = await chromium.launch({ executablePath: process.env.CHROME_PATH })
    try {
      const page = await browser.newPage()
      page.setDefaultTimeout(3500)
      const errors: string[] = []
      page.on('pageerror', (error) => errors.push(error.message))
      await page.route('**/*', async (route) => {
        const file = new URL(route.request().url()).pathname.slice(1)
        if (/^(?:assets\/)?[a-zA-Z0-9_.-]+\.(js|css)$/.test(file)) {
          await route.fulfill({ path: resolve(dir, file) })
          return
        }
        if (!/^(?:a2ui|sso|cm|admin)\/[A-Za-z]+\.html$/.test(file)) return route.abort()
        const content = html(file)
        const js = file === 'a2ui/test.html' ? 'pages' : 'auth'
        await route.fulfill({
          contentType: 'text/html',
          body: content.replace(
            '</head>',
            '<script type="module" src="/' +
              js +
              '.min.js"></script><link rel="stylesheet" href="/' +
              js +
              '.min.css"></head>',
          ),
        })
      })
      const base = 'http://127.0.0.1/'
      await page.goto(base + 'a2ui/test.html')
      const checks = page.locator('#checklist input')
      expect(await checks.count()).toBe(3)
      for (const box of await checks.all()) await box.check()
      expect(await page.locator('#checklist output').textContent()).toBe('3 / 3')
      await checks.first().uncheck()
      expect(await page.locator('#checklist output').textContent()).toBe('2 / 3')
      for (const file of [
        'sso/twoFactorForm.html',
        'sso/loginForm.html',
        'cm/loginForm.html',
        'admin/loginForm.html',
        'sso/changePasswordForm.html',
        'admin/adminLoginForm.html',
        'admin/changePasswordForm.html',
      ]) {
        await page.goto(base + file)
        await page.evaluate((key) => {
          document.querySelector<HTMLInputElement>('#public-key')!.value = key
          const form = document.querySelector('form')!
          form.submit = () => {
            form.dataset.submitted = 'true'
          }
          for (const input of form.querySelectorAll<HTMLInputElement>('input[required]'))
            input.value = 'test-value'
          form.requestSubmit()
        }, spki)
        await page.locator('form[data-submitted=true]').waitFor()
        const results = await page.evaluate(() =>
          Array.from(document.querySelectorAll<HTMLInputElement>('input[id$="-enc"]'), (encrypted) => {
            const input = document.getElementById(encrypted.id.slice(0, -4)) as HTMLInputElement
            return (
              input.value === '' && encrypted.value.length > 10 && !encrypted.value.includes('test-value')
            )
          }),
        )
        expect(results.length, file).toBeGreaterThan(0)
        expect(results.every(Boolean), file).toBe(true)
        expect(await page.locator('#input-encsymka').inputValue()).not.toBe('')
      }
      expect(errors).toEqual([])
    } finally {
      await browser.close()
    }
  }, 30000)
}

test('모든 화면 스타일시트는 src/styles에서 관리한다', () => {
  const files = readdirSync('src', { recursive: true, encoding: 'utf8' }).filter((p) => p.endsWith('.css'))
  expect(
    files.map((path) => path.replaceAll('\\', '/')).filter((path) => !path.startsWith('styles/')),
  ).toEqual([])
  expect(readdirSync('src/styles')).toEqual(expect.arrayContaining(['nowjs.css', 'auth.css', 'pages.css']))
})
