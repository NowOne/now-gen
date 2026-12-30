import assert from 'node:assert/strict'
import { createRequire } from 'node:module'

// 브라우저에서 실행한 가상 화면 읽기 엔진의 발화 기록이다. OS 설정과 음성 출력은 변경하지 않는다.
export async function readInvalidForm(page) {
  const require = createRequire(import.meta.url)
  const path = require.resolve('@guidepup/virtual-screen-reader/browser.js')
  const route = '**/test-virtual-reader.mjs'
  await page.route(route, request => request.fulfill({ path, contentType: 'text/javascript' }))
  try {
    const phrases = await page.evaluate(async () => {
      const { virtual } = await import('/test-virtual-reader.mjs')
      await virtual.start({ container: document.querySelector('[role=dialog]') })
      try {
        for (let step = 0; step < 100; step++) {
          if ((await virtual.lastSpokenPhrase()).startsWith('end of dialog')) break
          await virtual.next()
        }
        return [...await virtual.spokenPhraseLog()]
      } finally {
        await virtual.stop()
      }
    })
    for (const label of ['코드', '이름']) {
      const expected = 'textbox, ' + label + ', ' + label + ' · 필수 입력입니다., invalid, required'
      assert.ok(phrases.includes(expected), expected)
      console.log('PASS Guidepup', expected)
    }
    assert.ok(phrases.includes('button, 저장'))
  } finally {
    await page.unroute(route)
  }
}
