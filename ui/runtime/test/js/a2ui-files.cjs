'use strict'
const assert = require('node:assert/strict')

async function uploadManagedFile(page, origin, grid) {
  const fileName = 'crud.txt'
  const bytes = Buffer.from('now-js CRUD')
  const [response] = await Promise.all([
    page.waitForResponse((r) => r.url() === origin + '/api/upload'),
    grid.locator('[type=file]').setInputFiles({
      name: fileName,
      mimeType: 'text/plain',
      buffer: bytes,
    }),
  ])
  assert.equal(response.status(), 201)
  const { fileOid, itemOid } = await response.json()
  assert.ok(fileOid && itemOid)
  await grid.locator('tr[data-oid="' + fileOid + '"]').getByText(fileName, { exact: true }).waitFor()
  const file = await page.request.get(origin + '/api/files/download/' + fileOid)
  assert.equal(file.status(), 200)
  assert.deepEqual(await file.body(), bytes)
  return fileOid
}

async function attachment(page, origin, recovery = false) {
  const headers = await page.evaluate(() => ({
    [document.querySelector('meta[name=_csrf_header]').content]:
      document.querySelector('meta[name=_csrf]').content,
    'X-Requested-With': 'XMLHttpRequest',
  }))

  // 재시도하는 동안 같은 그룹과 항목 ID를 그대로 사용한다.
  function temporary(key) {
    const multipart = {
      fileOid: 'e2e-group-' + key,
      tempId: 'e2e-item-' + key,
      file: { name: 'temp.txt', mimeType: 'text/plain', buffer: Buffer.from('E2E attachment') },
    }
    const download = origin + '/api/attach/download/' + multipart.tempId
    const remove = origin + '/api/upload/' + multipart.tempId + '?fileOid=' + multipart.fileOid
    return {
      async upload() {
        const response = await page.request.post(origin + '/api/attach', { headers, multipart })
        assert.equal(response.status(), 201)
        assert.deepEqual(await response.json(), { fileOid: multipart.fileOid, itemOid: multipart.tempId })
      },
      async read() {
        const body = await page.request.get(download)
        assert.equal(body.status(), 200)
        assert.deepEqual(await body.body(), multipart.file.buffer)
      },
      async cancel() {
        const response = await page.request.delete(remove, { headers })
        assert.equal(response.status(), 200)
        assert.equal((await page.request.get(download)).status(), 403)
      },
      async rejectLateUpload() {
        const late = await page.request.post(origin + '/api/attach', { headers, multipart })
        assert.equal(late.status(), 409)
        assert.equal((await page.request.get(download)).status(), 403)
      },
    }
  }

  const item = temporary('retry')
  await item.upload()
  await item.upload()
  await item.read()
  await item.cancel()
  console.log('PASS 임시 첨부 재시도, 원본 조회, 취소, 취소 후 접근 거부')

  if (!recovery) return
  const early = temporary('early')
  await early.cancel()
  await early.rejectLateUpload()
  const repeated = temporary('repeated')
  await repeated.upload()
  await repeated.cancel()
  await repeated.cancel()
  const late = temporary('late')
  await late.upload()
  await late.cancel()
  await late.rejectLateUpload()
  console.log('PASS 임시 첨부 선행 취소, 취소 재시도, 취소 후 지연 전송 거절')
}

module.exports = { uploadManagedFile, attachment }
