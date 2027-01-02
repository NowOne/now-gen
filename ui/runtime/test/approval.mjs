import assert from 'node:assert/strict'
import { mkdirSync } from 'node:fs'
export async function approval(server, browser) {
  const page = await browser.newPage({ locale: 'ko-KR', viewport: { width: 1300, height: 820 } })
  page.setDefaultTimeout(6000)
  const errors = [],
    commands = []
  const origin = server.resolvedUrls.local[0]
  const now = Date.UTC(2027, 0, 1, 0)
  const row = (oid, title, user, step = 1) => ({
    receipt: { oid, version: 3, status: 'PENDING' },
    action: 'DOCUMENT.REVIEW',
    requester: user,
    requestedAt: now,
    step,
    execution: 'NONE',
    preview: { summary: title, preview: '변경 내용을 확인해 주세요.', link: '/adm/docs' },
  })
  const items = [
    row('one', '연간 교육 운영 계획', '김하늘', 2),
    row('two', '출장 경비 정산', '이수현'),
    row('three', '사무용품 구매 신청', '박지민'),
  ]
  let denied = false,
    slow = false
  const button = (name) => page.getByRole('button', { name, exact: true })
  const open = () => page.goto(origin + '?screen=approval-inbox')
  page.on('pageerror', (error) => errors.push(error.message))
  await page.route('**/api/approval/*', async (route) => {
    const request = route.request()
    const data = request.postDataJSON()
    assert.equal(request.method(), 'POST')
    if (request.url().endsWith('/list')) {
      if (denied) return route.fulfill({ status: 403 })
      if (data.box === 'SUBMITTED' && slow) await new Promise((resolve) => setTimeout(resolve, 350))
      return route
        .fulfill({ json: { items: data.box === 'WAITING' ? items : [], more: false, enabled: true } })
        .catch(() => {})
    }
    if (request.url().endsWith('/detail')) {
      const item = items.find((i) => i.receipt.oid === data.oid)
      return route.fulfill({
        json: {
          item,
          commands: ['APPROVE', 'REJECT'],
          mode: 'IMMEDIATE',
          ruleVersion: '2',
          steps: [
            {
              number: 1,
              state: 'APPROVED',
              decisions: [{ actor: '홍길동', status: 'APPROVED', time: now, reason: '확인했습니다.' }],
            },
            { number: 2, state: 'PENDING', decisions: [] },
          ],
          evidence: '<b>업무 변경안</b>',
          history: [{ sequence: 1, type: 'REQUESTED', actor: item.requester, time: now }],
          attempts: [],
        },
      })
    }
    commands.push(data)
    if (data.oid === 'three') return route.fulfill({ status: 409 })
    items.splice(
      items.findIndex((i) => i.receipt.oid === data.oid),
      1,
    )
    return route.fulfill({ status: 204 })
  })
  try {
    await open()
    const first = page.locator('.ap-item').getByText('연간 교육 운영 계획', { exact: true })
    await first.waitFor()
    mkdirSync('build', { recursive: true })
    await page.screenshot({ path: 'build/approval-inbox.png' })
    await first.click()
    await page.getByText('결재선', { exact: true }).waitFor()
    await page.getByText('증빙 보기').click()
    await page.getByText('<b>업무 변경안</b>', { exact: true }).waitFor()
    await button('반려').click()
    assert.ok(await button('반려 확인').isDisabled())
    await page.locator('textarea').fill('근거를 보완해 주세요.')
    await page.screenshot({ path: 'build/approval-detail.png' })
    await button('반려 확인').click()
    await first.waitFor({ state: 'detached' })
    assert.equal(commands[0].reason, '근거를 보완해 주세요.')
    await page.route('**/api/a2ui/commands*',route=>route.fulfill({json:['INBOX']}))
    await page.keyboard.press('Control+k')
    await page.getByRole('dialog').locator('input').fill('출장 경비 정산')
    await page.locator('[data-palette]').filter({hasText:'출장 경비 정산'}).click()
    await button('승인').waitFor()
    assert.equal(commands.length,1)
    await button('승인').click()
    await button('승인 확인').click()
    await page.locator('.ap-item').getByText('출장 경비 정산', { exact: true }).waitFor({ state: 'detached' })
    assert.deepEqual(
      commands.map((x) => [x.oid, x.version, x.command]),
      [
        ['one', 3, 'REJECT'],
        ['two', 3, 'APPROVE'],
      ],
    )
    slow = true
    await button('내 신청').click()
    await button('처리 이력').click()
    await page.getByText('처리한 내역이 없습니다.').waitFor()
    await page.waitForTimeout(420)
    await page.getByText('처리한 내역이 없습니다.').waitFor()
    denied = true
    await button('결재 대기').click()
    await page.getByRole('alert').waitFor()
    assert.equal(await page.locator('.ap-item').count(), 0)
    denied = false
    await open()
    await page.locator('.ap-item').getByText('사무용품 구매 신청', { exact: true }).waitFor()
    await page.setViewportSize({ width: 375, height: 790 })
    await page.screenshot({ path: 'build/approval-mobile.png' })
    assert.equal(await page.evaluate(() => document.documentElement.scrollWidth > innerWidth), false)
    await page.locator('.ap-item').getByText('사무용품 구매 신청', { exact: true }).click()
    await button('승인').click()
    await button('승인 확인').click()
    await page.getByRole('alert').filter({ hasText: '다른 사용자가 먼저 처리했습니다' }).waitFor()
    assert.equal(commands.length, 3)
    assert.equal(await button('승인 확인').count(), 0)
    assert.deepEqual(errors, [])
    console.log('PASS approval inbox')
  } finally {
    await page.close()
  }
}
