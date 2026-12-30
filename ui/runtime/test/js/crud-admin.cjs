'use strict'
const assert = require('node:assert/strict')

// 독립된 H2의 기본 회사, 사용자, 클라이언트, 권한을 참조한다.
const cases = [
  ['corp-schema', 'schemaTitle', { schemaId: 'e2e_schema' }],
  ['share-ipfilter', 'ipTitle', { entityType: 'USER', entityOid: 'testoid', ipValue: '192.0.2.10' }],
  [
    'share-authcode',
    'sid',
    {
      userOid: 'testoid',
      userId: 'test',
      clientOid: 'client0001',
      clientId: 'sso_client',
      expired: 'Y',
      maxExpiredTime: '2020-01-01',
    },
  ],
  [
    'am-entity-hash',
    'entityTitle',
    {
      oid: 'crudEntity',
      entityType: 'RESOURCE',
      permHashOid: 'perm_hash_0001',
    },
  ],
  [
    'login-alk',
    'alkNote',
    {
      alkType: 'SNS',
      alkSite: 'test',
      alkId: 'crud-local-id',
      userOid: 'testoid',
      userId: 'test',
    },
  ],
]

module.exports = async ({ page, open, add, remove, grid, check, attempt }) => {
  async function chooseCompany() {
    await page.locator('#edit-compOid + button').click()
    await page.getByRole('dialog').last().locator('table.records tbody tr').filter({ hasText: '회사 B' }).click()
    assert.equal(await page.locator('#edit-compOid').inputValue(), 'corpcompany0002')
  }
  for (const [route, key, values] of cases) {
    const created = 'new-' + route
    const updated = 'edit-' + route
    await attempt(route, () =>
      grid(route, {
        values: { ...values, [key]: created },
        created,
        changes: { [key]: updated },
        updated,
        prepare: route === 'corp-schema' ? chooseCompany : undefined,
      }),
    )
  }

  for (const route of ['am-menu-perm', 'am-resource-perm'])
    await attempt(route, async () => {
      const parent = await open(route)
      const oid = await parent.locator('[data-oid]').first().getAttribute('data-oid')
      assert.ok(oid)
      async function permissions(names) {
        const grid = await open(route, oid)
        assert.equal(await grid.locator('tbody tr').count(), names.length)
        for (const name of names) await grid.getByText(name, { exact: true }).waitFor()
        return grid
      }
      const grid = await permissions([])
      await grid.getByRole('button', { name:'등록', exact:true }).click()
      await page.locator('#edit-permOid + button').click()
      const dialog = page.getByRole('dialog').last()
      const permission = id => dialog.locator('tbody tr[data-oid="' + id + '"] input[type=checkbox]')
      await permission('permoid0001').check()
      await permission('permoid0002').check()
      await dialog.getByRole('button', { name: /선택 완료.*2/ }).waitFor()
      await permission('permoid0002').uncheck()
      await dialog.getByRole('button', { name: /선택 완료.*1/ }).click()
      assert.equal(await page.locator('#edit-permOid').inputValue(), 'permoid0001')
      await dialog.locator('[type=submit]').click()
      await dialog.waitFor({state:'hidden'})
      assert.deepEqual(await page.getByRole('alert').allTextContents(), [])
      await permissions(['메뉴 읽기'])
      await add(grid, { permOid: 'permoid0002' })
      await permissions(['메뉴 읽기', '메뉴 쓰기'])
      await remove(grid.locator('tr').filter({ hasText: '메뉴 읽기' }))
      await permissions(['메뉴 쓰기'])
      await remove(grid.locator('tr').filter({ hasText: '메뉴 쓰기' }))
      await permissions([])
      check(route, '같은 자원의 권한 0→1→2→1→0 및 남은 권한 대조')
    })
}
