import assert from 'node:assert/strict'

// 시간대·권한·실패 상태의 화면 동작은 고정 응답으로 재현한다. 실제 저장 결과는 관리자 통합 시험에서 확인한다.
export async function publication(server, browser) {
  const page = await browser.newPage({ locale: 'ko-KR', timezoneId: 'Asia/Seoul', viewport: { width: 320, height: 740 } })
  page.setDefaultTimeout(4500)
  const errors = []
  const writes = []
  const state = {
    oid: 'post', cntTitle: '예약 공지', cntStatus: 'DRAFT', cntType: 'POST', draftVersion: 3, draftRevOid: 'draft',
    liveRevOid: 'live', liveVersion: 1, canManage: true, canPublish: true, canStop: true,
  }
  page.on('pageerror', error => errors.push(error))
  await page.route('**/graphql', route => {
    const { operationName, variables } = route.request().postDataJSON()
    if (operationName.startsWith('list')) return route.fulfill({ json: {
      data: { cmsContent: { result: { list: [state], totalCount: 1 } } },
    } })
    if (operationName !== 'publicationCmsContent') {
      writes.push({ operationName, variables })
      if (operationName === 'scheduleCmsContentPubEvent') {
        state.canCancel = true
        state.event = { oid: 'event', revOid: state.draftRevOid, pubStatus: 'SCHEDULED', scheduledTime: variables.scheduledTime }
        state.eventVersion = state.draftVersion
      } else if (operationName === 'cancelCmsContentPubEvent') state.event = null
      else if (operationName === 'requeueCmsContentPubEvent') state.event.pubStatus = 'SCHEDULED'
      else if (operationName === 'stopPublicationCmsContent') state.liveRevOid = state.liveVersion = null
    }
    return route.fulfill({ json: { data: { cmsContent: { item: state } } } })
  })
  const dialog = page.getByRole('dialog')
  const button = name => dialog.getByRole('button', { name, exact: true })
  try {
    await page.goto(server.resolvedUrls.local[0] + '?screen=cms-content')
    await page.locator('tbody tr').first().getByRole('button', { name: '작업' }).click()
    await button('발행 관리').click()
    await dialog.getByText(/예약 처리가 꺼져/).waitFor()
    assert.equal(await button('검토 요청').count(), 0)
    assert.equal(await button('예약하기').count(), 0)
    state.scheduleEnabled = true
    await button('상태 새로고침').click()
    await dialog.getByLabel('예약 일시').fill('2099-01-01T10:30')
    await button('예약하기').click()
    assert.match(await dialog.innerText(), /버전 3 · .*Asia\/Seoul/)
    assert.equal(writes.length, 0)
    await button('예약 확정').click()
    await button('예약 취소').waitFor()
    assert.deepEqual(writes[0], {
      operationName: 'scheduleCmsContentPubEvent',
      variables: { cntOid: 'post', draftRevOid: 'draft', scheduledTime: Date.UTC(2099, 0, 1, 1, 30) },
    })
    assert.equal(await button('지금 게시').count(), 0)
    state.draftVersion = 4
    state.draftRevOid = 'next'
    state.event.pubStatus = 'FAILED'
    state.event.errorCode = 'CLAIM_TIMEOUT'
    state.canRetry = true
    await button('상태 새로고침').click()
    await dialog.getByText(/기존 예약을 취소/).waitFor()
    assert.match(await dialog.getByRole('alert').innerText(), /15분.*다시 시도/)
    state.event.errorCode = 'CONTENT_STATUS_INVALID'
    await button('상태 새로고침').click()
    await dialog.getByText(/게시할 수 없는 상태/).waitFor()
    await button('다시 시도').click()
    await button('다시 시도').waitFor({ state: 'hidden' })
    await button('예약 취소').click()
    await button('게시 중단').click()
    await button('중단 확정').click()
    await dialog.getByText('게시를 중단했습니다.').waitFor()
    assert.deepEqual(writes.slice(1), [
      { operationName: 'requeueCmsContentPubEvent', variables: { oid: 'event' } },
      { operationName: 'cancelCmsContentPubEvent', variables: { oid: 'event' } },
      { operationName: 'stopPublicationCmsContent', variables: { oid: 'post', liveRevOid: 'live' } },
    ])
    Object.assign(state, { cntType: 'PAGE', cntStatus: 'REVIEW', canReview: true, canPublish: false, canManage: false })
    await button('상태 새로고침').click()
    await button('승인').waitFor()
    assert.equal(await button('예약하기').count(), 0)
    assert.ok(await button('반려').isDisabled())
    state.event = { oid: 'review', revOid: 'next', pubStatus: 'WAITING' }
    await button('상태 새로고침').click()
    await dialog.getByText(/수정하려면 승인/).waitFor()
    Object.assign(state, { cntStatus: 'DRAFT', canSubmit: true, canReview: false })
    await button('상태 새로고침').click()
    await dialog.getByText(/검토 요청이 필요합니다/).waitFor()
    assert.equal(await dialog.getByText(/검토 승인을 기다리고/).count(), 0)
    Object.assign(state, { cntStatus: 'REVIEW', canSubmit: false, canReview: true })
    await button('상태 새로고침').click()
    await button('승인').waitFor()
    state.draftRevOid = 'someone-else-edited'
    await button('승인').click()
    await dialog.getByText(/글이 변경되었습니다/).waitFor()
    assert.equal(writes.length, 4)
    assert.ok(await dialog.locator('.dialog-body').evaluate(e => e.scrollWidth <= e.clientWidth + 1))
    assert.deepEqual(errors, [])
  } finally {
    await page.close()
  }
}
