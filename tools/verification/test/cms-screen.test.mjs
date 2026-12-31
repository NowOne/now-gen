// 현재 CMS의 화면 선언과 관리자 앱에서 실제 사용하는 GraphQL 문서를 대조한다.
import assert from 'node:assert/strict';
import { execFileSync } from 'node:child_process';
import { readFileSync } from 'node:fs';
import test from 'node:test';
import { fileURLToPath } from 'node:url';

const read = path => readFileSync(new URL(path, import.meta.url), 'utf8');
const catalog = name => JSON.parse(read('../../../ui/runtime/src/data/' + name + '.json'));

test('CMS 화면 매핑은 같은 경로의 A2UI 페이지와 엔티티를 가리킨다', () => {
    const screens = catalog('screens').filter(page => page.route.startsWith('cms-'));
    const fields = catalog('fields');
    const operations = catalog('operations');
    const mappings = read('../../../components/content/starter/src/main/resources/config/optional/cfg.template.mappings.xml');
    const mapped = [...mappings.matchAll(/<entry key="ttpl\.admin\.(cms-[\w-]+)">(admin\/\w+)<\/entry>/g)];
    assert.equal(screens.length, 13);
    assert.deepEqual(mapped.map(([, , view]) => view).sort(), screens.map(page => page.view).sort());
    for (const [, route, view] of mapped) {
        const page = screens.find(item => item.view === view);
        assert.equal(page.route, route);
        assert.ok(page.widgets.some(part => part.entity === view.slice('admin/admin'.length)), route);
        if (['cms-board', 'cms-taxon'].includes(route)) {
            assert.equal(page.widgets.find(widget => widget.id === page.primary).kind, 'Tree');
        }
        for (const widget of page.widgets) {
            assert.ok(fields[widget.entity]?.length, widget.entity);
            for (const name of Object.values(widget.operations)) assert.ok(operations[name], name);
        }
    }
    for (const [entity, items] of Object.entries(fields).filter(([name]) => name.startsWith('Cms'))) {
        const company = items.find(field => field.name === 'compOid');
        assert.equal(company?.type, 'Hidden', entity);
        assert.ok(!company.header && !company.filter, entity);
    }
});

test('콘텐츠 저장은 CmsContentInput을 사용하고 리비전 목록과 페이지 조회를 구분한다', () => {
    const exporter = fileURLToPath(new URL('../export-cms-queries.cjs', import.meta.url));
    const output = execFileSync(process.execPath, [exporter], { encoding: 'utf8' });
    const queries = new Map(output.trim().split('\n').map(line => {
        const [key, encoded] = line.split('\t');
        return [key, Buffer.from(encoded, 'base64').toString()];
    }));
    for (const action of ['add', 'edit']) {
        const mutation = queries.get(action + 'CmsContent');
        assert.match(mutation, /\$input:\s*CmsContentInput!/);
        assert.ok(mutation.includes(action + '(input: $input)'));
        assert.equal(queries.has(action + 'WithRevisionCmsContent'), false);
    }
    assert.match(queries.get('revisionsCmsContent'), /revisions\(cntOid: \$cntOid\)\s*\{[^}]*\bcntBody\b/);
    assert.match(queries.get('listWithPageCmsContentRevision'), /listWithPage\(searchParam: \$searchParam\)\s*\{\s*list\s*\{[^}]*cntBody[^}]*\}\s*totalCount size page/);
    for (const action of ['add', 'edit', 'remove']) assert.equal(queries.has(action + 'CmsContentRevision'), false);
});
