import { readFileSync, writeFileSync, realpathSync } from 'node:fs'
import { resolve, relative } from 'node:path'
import { pathToFileURL } from 'node:url'
import assert from 'node:assert/strict'

// 비교용 사본에서만 직접 작성한 두 화면을 재생한다. 추론과 화면 변경 CLI를 사용하지 않는다.
export async function applyDirect(test) {
  const moduleURL = (name) => pathToFileURL(resolve(test, name)).href
  const base = resolve(import.meta.dirname, '../build')
  assert.match(relative(base, realpathSync(test)).replaceAll('\\', '/'), /^inference-[\w-]+\/ui\/runtime$/)
  const { validate, xml, config, root, mappingFiles } = await import(moduleURL('tools/verify.mjs'))
  const { screenSchema } = await import(moduleURL('src/schema.ts'))
  const load = (path) => JSON.parse(readFileSync(root + path, 'utf8'))
  const save = (path, data) => writeFileSync(root + path, JSON.stringify(data, null, 2) + '\n')
  const screens = load('src/data/screens.json').map((s) => screenSchema.parse(s))
  const department = screens.find((s) => s.route === 'hr-dept-user')
  const user = screens.find((s) => s.route === 'hr-user')
  const review = {
    ...screenSchema.parse({
      ...department,
      title: '부서별 검토',
      direction: 'Column',
      pageSize: 20,
      columns: ['userName', 'jobOid', 'itemStatus'],
      search: ['userName', 'itemStatus'],
    }),
    origin: department.route,
    route: 'dept-review',
    view: 'admin/adminDeptReview',
  }
  screens.push(review)
  Object.assign(user, {
    pageSize: 30,
    columns: ['userName', 'userEmail', 'itemStatus'],
    search: ['userEmail', 'itemStatus'],
  })

  const mapping = xml().replace(
    '</properties>',
    '    <entry key="ttpl.admin.dept-review">admin/adminDeptReview</entry>\n</properties>',
  )
  const surfaces = validate(screens, mapping + mappingFiles.slice(1).map(xml).join(''))
  const catalog = load('../catalog/a2ui-admin.catalog.json')
  catalog.pages['dept-review'] = structuredClone(catalog.pages['hr-dept-user'])
  catalog.pages['dept-review'].title = review.title
  for (const { route, pageSize } of [review, user])
    catalog.pages[route].widgets.find((widget) => widget.kind === 'Grid').pageSize = pageSize
  const templates = Object.fromEntries(
    Object.entries(catalog.pages).map(([id, { title, layout, widgets }]) => [id, { title, layout, widgets }]),
  )
  writeFileSync(config + 'cfg.template.mappings.xml', mapping)
  save('src/data/screens.json', screens)
  save('src/data/templates.json', templates)
  save('src/data/surfaces.json', surfaces)
  save('../catalog/a2ui-admin.catalog.json', catalog)
  writeFileSync(config + '../a2ui/a2ui-admin.catalog.json', JSON.stringify(catalog, null, 2) + '\n')
}
