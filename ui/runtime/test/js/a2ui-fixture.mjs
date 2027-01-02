// 고정된 서버 응답으로 H2 표본이 비어 있는 화면도 동일한 브라우저 검사를 수행한다.
import { chromium } from 'playwright-core'
import { createServer } from 'vite'
import assert from 'node:assert/strict'
import { mkdirSync, rmSync } from 'node:fs'
import { fileURLToPath } from 'node:url'
import routes from '../routes.json' with { type: 'json' }
import screens from '../../src/data/screens.json' with { type: 'json' }
import workflows from './a2ui-workflows.cjs'

// H2의 department.sql과 같은 표본으로 접두 검색과 중간 일치를 구분한다.
const users = [
  { oid: 'e2eLee1', userId: 'leeone', userName: '이서준' },
  { oid: 'e2eLee2', userId: 'leetwo', userName: '이하늘' },
  { oid: 'e2eKim', userId: 'kimlee', userName: '김이안' },
]

function userPage({ columnList = [], size }) {
  const prefix = columnList.find(
    (c) => c.opType === 'LIKE_LAST' && ['userName', 'userId'].includes(c.column),
  )
  const matches = prefix ? users.filter((user) => user[prefix.column].startsWith(prefix.keyword)) : users
  return { list: matches.slice(0, size), totalCount: matches.length }
}

const contents = [1, 2, 3].map((n) => ({
  oid: 'post' + n,
  draftRevOid: 'rev' + n,
  cntTitle: '시험 글 ' + n,
  cntBody: '시험 본문 ' + n,
  cntType: 'PAGE',
  cntStatus: 'DRAFT',
  bodyFormat: 'TEXT',
  itemStatus: 'ENABLED',
}))

function contentPage({ title, size }) {
  const matches = contents.filter((row) => row.cntTitle.includes(title))
  return {
    list: matches.slice(0, size).map(({ oid, draftRevOid, cntTitle, cntType }) => ({
      oid, draftRevOid, cntTitle, cntType,
    })),
    totalCount: matches.length,
    canGet: true,
    canEdit: true,
    canAdd: false,
    canRemove: false,
    canReadTrash: false,
    canRecover: false,
    canPublish: false,
    canReadBoards: false,
    histories: ['CmsContentRevision', 'CmsContentReview', 'CmsContentPubEvent'],
  }
}

const relations = {
  InputGrid_HrUserMeta: ['사용자 속성', 'userOid'],
  InputGrid_HrGroupMeta: ['그룹 속성', 'groupOid'],
  InputGrid_AmPermSubjectCond: ['권한 조건', 'permSubjectOid'],
  InputGrid_ShareIpFilter: ['IP 접근 조건', 'entityOid'],
  GridModal_FlmFileItem: ['첨부 항목', 'fileOid'],
  GridModal_CmsContentRevision: ['버전 목록', 'cntOid'],
  GridModal_CmsContentReview: ['심사 목록', 'cntOid'],
  GridModal_CmsContentPubEvent: ['발행 내역', 'cntOid'],
  GridModal_CmsContentTaxon: ['분류 목록', 'cntOid'],
}

async function relatedDialogs(page, result) {
  const s = screens.find((s) => s.route === result.route)
  for (const id of s.dialogs.filter((id) => /^(InputGrid|GridModal)_/.test(id))) {
    const [title, field] = relations[id]
    const trigger = page
      .locator(field === 'cntOid' ? '[data-widget="Grid_CmsContent"] tbody tr' : 'tbody tr, .branch')
      .getByRole('button', { name: '작업', exact: true })
      .first()
    const parentId = await trigger.evaluate((el) => {
      const row = el.closest('tr, .branch')
      return row.dataset.oid ?? row.querySelector('[data-oid]').dataset.oid
    })
    await trigger.click()
    const operation = s.widgets.find((w) => w.id === id).operations.listWithPage
    const [request] = await Promise.all([
      page.waitForRequest(
        (r) => r.url().endsWith('/graphql') && r.postDataJSON().operationName === operation,
      ),
      page.getByRole('dialog').getByRole('button', { name: title, exact: true }).click(),
    ])
    const cols = request.postDataJSON().variables.searchParam.columnList
    assert.ok(cols.some((c) => c.column === field && c.keyword === parentId))
    const panel = page.getByRole('dialog').locator('[data-widget="' + id + '"]')
    await panel
      .locator('[data-grid-engine=datatables] tbody tr[data-oid], [data-grid-engine=tabulator] .tabulator-row')
      .first()
      .waitFor()
    await page.keyboard.press('Escape')
    await page.getByRole('dialog').waitFor({ state: 'hidden' })
    result.checks.push(id + '/related-dialog')
  }
}
process.chdir(fileURLToPath(new URL('../../', import.meta.url)))
mkdirSync('build', { recursive: true })
const coverage = 'build/a2ui-fixture-coverage.json'
rmSync(coverage, { force: true })
const server = await createServer({
  server: { host: '127.0.0.1', port: 0, hmr: false },
  cacheDir: 'build/vite-coverage',
})
await server.listen()
let browser
try {
  browser = await chromium.launch({ executablePath: process.env.CHROME_PATH })
  const page = await browser.newPage({ locale: 'ko-KR' })
  page.setDefaultTimeout(5000)
  const errors = []
  page.on('pageerror', (e) => errors.push(e.message))
  await page.route('**/api/files/folders', (r) => r.fulfill({ json: [{ oid: 'root', name: '업무' }] }))
  await page.route('**/api/approval/settings/list', r=>r.fulfill({headers:{'cache-control':'no-store'},json:{enabled:true,entries:[{action:'TEST.DOCUMENT',baseVersion:'1',upper:'REQUIRED',choices:['REQUIRED'],defaults:{selected:'REQUIRED',steps:[]},history:[]}]}}))
  await page.route('**/api/approval/list', route=>route.fulfill({
    headers:{'cache-control':'no-store'},
    json:{items:[{receipt:{oid:'req',status:'PENDING',version:0},action:'TEST',requester:'작성자',requestedAt:1,step:1,execution:'NONE',preview:{summary:'문서 검토'}}],more:false,enabled:true}
  }))
  await page.route('**/graphql', (route) => {
    const { operationName, variables } = route.request().postDataJSON()
    const content = (cmsContent) => route.fulfill({ json: { data: { cmsContent } } })
    if (operationName === 'listCmsPosts') return content({ result: contentPage(variables) })
    if (operationName === 'listWithPageByTaxonCmsContent')
      return content({
        result: { list: contents.slice(0, variables.searchParam.size), totalCount: contents.length },
      })
    if (operationName === 'getCmsContent')
      return content({ item: contents.find((row) => row.oid === variables.oid) })
    if (operationName === 'editorCmsContent')
      return content({ item: { canSave: true, boards: [], taxons: [], taxonOids: [] } })
    const size = Math.min(3, variables?.searchParam?.size || 1)
    const list = Array.from({ length: size }, (_, i) => ({
      oid: variables?.oid || 'deptoid000' + (i + 1),
      parentOid: i === 2 ? 'deptoid0001' : '',
      code: 'X' + i,
      codeName: '코드' + i,
      codeType: 'JOB',
      compName: '회사' + i,
      userName: '사용자' + i,
      userId: 'U' + i,
      groupName: '부서' + i,
      groupId: 'D' + i,
      roleName: '역할' + i,
      permOid: 'permission' + i,
      permName: '권한' + i,
      cacheKey: 'sample' + i,
      folderName: '자료' + i,
      boardName: '게시판' + i,
      itemStatus: 'ENABLED',
    }))
    const result = operationName === 'listWithPageHrUser'
      ? userPage(variables.searchParam)
      : { list, totalCount: list.length }
    const record = operationName.startsWith('get')
      ? { item: list[0] }
      : { result }
    return route.fulfill({ json: { data: { records: record } } })
  })
  const results = []
  for (const [route, , operation] of routes) {
    const result = { route, checks: [], empty: [] }
    results.push(result)
    try {
      if (!page.url().startsWith(server.resolvedUrls.local[0]) || results.at(-2)?.failure)
        await page.goto(server.resolvedUrls.local[0] + '?screen=' + route, {
          waitUntil: 'domcontentloaded',
          timeout: 15000,
        })
      else
        await page
          .locator('aside a[href="?screen=' + route + '"]')
          .first()
          .evaluate((el) => el.click())
      await page
        .locator('[data-surface="' + route + '"] [data-widget][aria-busy=false]')
        .first()
        .waitFor()
      result.checks.push('open')
      if (route === 'cms-content') {
        const row = page.locator('.post-list tbody tr').first()
        await row.getByRole('button', { name: '시험 글 1', exact: true }).waitFor()
        await row.getByRole('button', { name: '수정', exact: true }).waitFor()
        result.checks.push('Grid_CmsContent/editable-title')
      }
      await workflows.exercise(page, result, operation)
      assert.deepEqual(result.empty, [])
      await relatedDialogs(page, result)
      console.log('PASS', route, result.checks.length)
    } catch (error) {
      result.failure = error.message.slice(0, 300)
      console.error('FAIL', route, result.failure)
    }
  }
  assert.deepEqual(
    results.filter((r) => r.failure).map((r) => r.route),
    [],
  )
  assert.deepEqual(errors, [])
  workflows.report(results, coverage)
} finally {
  await browser?.close()
  await server.close()
}
