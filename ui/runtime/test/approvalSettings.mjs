import assert from 'node:assert/strict'
import { mkdirSync } from 'node:fs'
export async function approval(server, browser) {
  const page = await browser.newPage({ locale: 'ko-KR', viewport: { width: 1300, height: 850 } })
  page.setDefaultTimeout(7000)
  const step = {
    candidates: [{ kind: 'USER', key: 'reviewer' }],
    quorum: 'ONE',
    threshold: 1,
    rejection: 'ONE',
    rejectCount: 1,
    veto: [],
    timeoutMillis: 0,
    deadline: null,
    replacement: null,
  }
  const entries = ['DOCUMENT.REVIEW', 'EXPENSE.REQUEST'].map((action) => ({
    action,
    baseVersion: '1',
    upper: 'REQUIRED',
    choices: ['REQUIRED', 'CONDITIONAL', 'NONE'],
    defaults: { selected: 'REQUIRED', steps: [step] },
    history: [],
  }))
  let update,
    denied = false
  const open = () => page.goto(server.resolvedUrls.local[0] + '?screen=approval-settings')
  const click = (name) => page.getByRole('button', { name, exact: true }).click()
  try {
    await page.route('**/api/approval/settings/*', async (route) => {
      if (denied) return route.fulfill({ status: 403, json: {} })
      if (route.request().url().endsWith('/list')) return route.fulfill({ json: { enabled: true, entries } })
      update = route.request().postDataJSON()
      return route.fulfill({ status: 409, json: {} })
    })
    await open()
    await page.getByLabel('기한 경과 시').selectOption('REASSIGN')
    await page.getByLabel('후보 식별자').last().fill('alternate')
    await page.getByLabel('처리 기한').fill('45')
    mkdirSync('build', { recursive: true })
    for (const [width, suffix] of [
      [1300, ''],
      [390, '-mobile'],
    ]) {
      await page.setViewportSize({ width, height: 850 })
      assert.ok(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth))
      await page.screenshot({ path: 'build/approval-settings' + suffix + '.png' })
    }
    await click('단계 추가')
    await page.getByLabel('후보 식별자').last().fill('second')
    await page.getByLabel('단계 위로').last().click()
    await click('설정 저장')
    await click('적용 확인')
    await page.getByText(/설정이 변경됐습니다/).waitFor()
    assert.equal(update.expected, 0)
    assert.equal(update.rule.steps[0].candidates[0].key, 'second')
    assert.equal(update.rule.steps[1].timeoutMillis, 2700000)
    assert.equal(update.rule.steps[1].replacement.key, 'alternate')
    denied = true
    await open()
    await page.getByText(/결재 설정을 읽을 수 없습니다/).waitFor()
    assert.equal(await page.getByText('DOCUMENT.REVIEW').count(), 0)
    console.log('PASS approval settings')
  } finally {
    await page.close()
  }
}
