'use strict'
const assert = require('node:assert/strict')
const { randomBytes } = require('node:crypto')

module.exports = async ({ page, open, add, edit, remove, action, check, fileOid, attempt, grid }) => {
  const id = process.env.A2UI_CMS_ID
  assert.ok(id)
  const dialog = page.getByRole('dialog').last()
  const rowById = (p, oid) => p.locator(`[data-oid="${oid}"]`)
  const cell = (row, text) => row.getByText(text, { exact: true })
  const byText = (p, text) => p.locator('tbody tr').filter({ has: cell(page, text) })
  const branch = (p, text) => p.getByRole('button', { name: text, exact: true })
  const oidOf = async (row) => {
    const oid = await row.getAttribute('data-oid')
    assert.ok(oid)
    return oid
  }
  async function tree(route, field, linked) {
    const p = await open(route)
    const title = field + '-' + id
    await add(p, { [field]: title })
    const oid = await oidOf(branch(p, title))
    const row = rowById(p, oid)
    await edit(row, { [field]: title + '-2' })
    await branch(p, title + '-2').waitFor()
    if (linked) await linked(oid)
    await open(route)
    assert.equal(await oidOf(branch(p, title + '-2')), oid)
    await remove(row)
    await open(route)
    assert.equal(await row.count(), 0)
    check(route, '트리 등록·이름 수정·삭제 후 재조회')
  }

  const content = { cntType: 'PAGE', bodyFormat: 'HTML', cntBody: '<p>검토 초안</p>', cntTitle: id }
  const contents = await open('cms-content')
  const click = (scope, name) => scope.getByRole('button', { name, exact: true }).click()
  await click(contents, '새 글 쓰기')
  await dialog.locator('#edit-cntType').selectOption(content.cntType)
  await dialog.locator('#edit-cntTitle').fill(id)
  await click(dialog, 'HTML 원문')
  await dialog.locator('#edit-cntBody').fill(content.cntBody)
  await click(dialog, '저장')
  const target = byText(contents, id)
  const cntOid = await oidOf(target)
  const saved = rowById(contents, cntOid)

  // 전용 글 목록은 리비전 ID를 노출하지 않아 실제 저장된 작업본을 조회한다.
  const { graphql } = require('../../../../tools/verification/test/support.cjs')
  const restore = require('node:fs').readFileSync(require.resolve('../../../../tools/verification/test/restore-cms.graphql'), 'utf8')
  const headers = await page.evaluate(() => ({
    [document.querySelector('meta[name=_csrf_header]').content]: document.querySelector('meta[name=_csrf]').content,
  }))
  async function draft(title) {
    await cell(saved, title).waitFor()
    const query = 'query($oid:String!){cmsContent{get(oid:$oid){cntTitle draftRevOid liveRevOid}}}'
    const { cmsContent } = await graphql(page.request, process.env.A2UI_ORIGIN, query, { oid: cntOid }, headers)
    assert.equal(cmsContent.get.cntTitle, title)
    assert.equal(cmsContent.get.liveRevOid, null)
    assert.ok(cmsContent.get.draftRevOid)
    return cmsContent.get.draftRevOid
  }
  const firstRevision = await draft(id)
  await click(saved, '수정')
  await dialog.locator('#edit-cntTitle').fill(id + '-edited')
  await click(dialog, '저장')
  const current = await draft(id + '-edited')
  assert.notEqual(current, firstRevision)
  const request = version => graphql(page.request, process.env.A2UI_ORIGIN, restore,
    { oid: cntOid, revision: firstRevision, current: version }, headers)
  await assert.rejects(request(firstRevision), /GRAPHQL/)
  const restored = (await request(current)).cmsContent.restore
  const revOid = restored.draftRevOid
  assert.ok(revOid && revOid !== current && revOid !== firstRevision)
  assert.equal(restored.cntTitle, id)
  assert.equal(restored.liveRevOid, null)
  await open('cms-content')
  assert.equal(await oidOf(target), cntOid)

  // 검토는 추가 전용 이력이다. 변경 명령은 검토 화면이 아니라 원본 콘텐츠에서 실행한다.
  const operations = require('../../src/data/operations.json')
  await click(saved, '예약·발행 관리')
  await dialog.getByRole('button', { name: '검토 요청', exact: true }).click()
  await dialog.getByText('검토를 요청했습니다.', { exact: true }).waitFor()
  assert.equal(await dialog.getByRole('button', { name: /^(지금 게시|승인|반려)$/ }).count(), 0)
  const feedback = '반려-' + id
  await assert.rejects(graphql(page.request, process.env.A2UI_ORIGIN, operations.rejectReviewCmsContent,
    { request: { cntOid, feedback } }, headers), /GRAPHQL/)
  await page.keyboard.press('Escape')
  await dialog.waitFor({ state: 'hidden' })
  const review = await open('cms-content-review')
  const submitted = byText(review, '리뷰 요청')
  const reviewOid = await oidOf(submitted)
  assert.deepEqual((await submitted.locator('td').allInnerTexts()).slice(3, 5), ['기안', '리뷰'])
  assert.equal(await byText(review, feedback).count(), 0)
  assert.equal(await review.getByRole('button', { name: /^(등록|수정|삭제|작업)$/ }).count(), 0)

  assert.ok(fileOid, '실제 업로드한 미디어 ID 필요')
  await attempt('cms-content-media-ref', () =>
    grid('cms-content-media-ref', {
      values: { cntOid, revOid, mediaOid: fileOid, fieldKey: 'body-' + id, sortOrder: '0' },
      created: 'body-' + id,
      changes: { fieldKey: 'cover-' + id },
      updated: 'cover-' + id,
      status: '비활성',
    }),
  )

  const expireTime = new Date(Date.now() + 7 * 86400000).toISOString().slice(0, 10)
  await attempt('cms-content-pub-event', async () => {
    const history = await open('cms-content-pub-event')
    assert.equal(await history.getByRole('button', { name: /^(등록|수정|삭제|작업|예약)$/ }).count(), 0)
    const scheduledTime = Date.parse(expireTime)
    const input = { cntOid, revOid, pubStatus: 'SCHEDULED', scheduledTime, schedKey: cntOid + ':' + scheduledTime }
    await assert.rejects(graphql(page.request, process.env.A2UI_ORIGIN, operations.addCmsContentPubEvent,
      { input }, headers), /GRAPHQL/)
    check('cms-content-pub-event', '발행 이력 화면의 직접 편집 미노출 및 서버 직접 등록 거부')
  })
  await attempt('cms-preview-token', () =>
    grid('cms-preview-token', {
      values: {
        cntOid,
        cntLocale: 'ko',
        cntPath: '/' + id,
        tokenHash: randomBytes(32).toString('hex'),
        expireTime,
      },
      created: '/' + id,
      changes: { cntPath: '/' + id + '-2' },
      updated: '/' + id + '-2',
    }),
  )

  async function trash(oid) {
    const row = rowById(await open('cms-content'), oid)
    await click(row, '휴지통으로 이동')
    await click(dialog, '이동 확정')
    await row.waitFor({ state: 'hidden' })
    await open('cms-content')
    assert.equal(await row.count(), 0)
  }
  await trash(cntOid)
  check('cms-content', '새 글 저장·수정, 이전 리비전 복원 및 휴지통 이동 후 재조회')
  await open('cms-content-review')
  assert.equal(await oidOf(submitted), reviewOid)
  check('cms-content-review', '심사 요청 후 본인 반려 거부, 편집 동작 미노출, 원본 삭제 후 이력 보존')

  await attempt('cms-board', () =>
    tree('cms-board', 'boardName', (parent) =>
      grid('cms-content-board', {
        parent,
        values: { cntTitle: '글-' + id, cntBody: '<p>게시판 본문</p>' },
        created: '글-' + id,
        changes: { cntTitle: '수정글-' + id, cntBody: '<p>수정한 본문</p>' },
        updated: '수정글-' + id,
        status: '비활성',
      }),
    ),
  )

  await attempt('cms-taxon', () => tree('cms-taxon', 'taxonName'))
  await attempt('cms-content-taxon', async () => {
    const taxons = await open('cms-taxon')
    const title = '연결-' + id
    await add(taxons, { taxonName: title })
    const parent = await oidOf(branch(taxons, title))
    await grid('cms-content-taxon', {
      parent,
      values: { ...content, cntTitle: '분류-' + id },
      created: '분류-' + id,
      changes: { cntTitle: '수정분류-' + id },
      updated: '수정분류-' + id,
      async removeRow(linked) {
        // 휴지통의 글은 분류 목록에서 숨겨지므로 연결을 먼저 해제한다.
        const oid = await oidOf(linked)
        await action(linked, '연결 해제')
        await dialog.locator('[type=submit]').click()
        await dialog.locator('pre').waitFor()
        await page.keyboard.press('Escape')
        await open('cms-content-taxon', parent)
        assert.equal(await linked.count(), 0)
        await trash(oid)
      },
      async afterDelete() {
        await open('cms-taxon')
        await action(rowById(taxons, parent), '삭제')
        await dialog.locator('[type=submit]').click()
        assert.equal(
          await dialog.getByRole('alert').innerText(),
          '연결된 항목이나 이력이 있어 삭제할 수 없습니다.',
        )
        await page.keyboard.press('Escape')
        await open('cms-taxon')
        assert.equal(await oidOf(branch(taxons, title)), parent)
        return ', 연결 해제 후 참조된 분류 삭제 거절 및 보존'
      },
    })
  })

  // 비활성 수신처와 종료된 이벤트를 사용해 외부로 전송하지 않는다.
  await attempt('cms-webhook', () =>
    grid('cms-webhook', {
      values: {
        webhookName: id,
        webhookUrl: 'https://example.invalid/' + id,
        itemStatus: 'DISABLED',
        retryCount: '0',
        timeoutMs: '3000',
      },
      created: id,
      changes: { webhookName: id + '-2' },
      updated: id + '-2',
      status: '삭제됨',
      linked: (webhookOid) =>
        grid('cms-webhook-event', {
          values: {
            webhookOid,
            eventType: 'CONTENT_CREATED',
            status: 'SUCCESS',
            payload: JSON.stringify({ cntOid }),
          },
          created: webhookOid,
          changes: { responseBody: '응답-' + id, responseStatusCode: '200' },
          updated: '응답-' + id,
        }),
    }),
  )
}
