// 외부 패키지 없이 실행하는 CMS 화면 계약 회귀 테스트.
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const vm = require('node:vm');
const test = require('node:test');
// 과거 동작 비교용 WebJar는 테스트 전용 임시 경로에서만 읽는다.
const classicBase = require('./test/nowjs-classic.cjs');
function load(gql, jquery = {}) {
    const nowJS = {ui: {}, gql, msg: (key, fallback) => fallback};
    const context = vm.createContext({window: {nowJS, location: {href: 'http://cms.test/'}}, URL, jQuery: jquery});
    vm.runInContext(fs.readFileSync(path.join(classicBase(), 'ui/cm/cm.cms.js'), 'utf8'), context);
    return nowJS.ui.CmsPage;
}
test('콘텐츠 검토 버튼은 상태에 따라 분기한다', () => {
    const {actions} = load();
    assert.deepEqual(Array.from(actions('CmsContent', {cntStatus: 'DRAFT'})), ['submitReview', 'revisions', 'reviews']);
    assert.deepEqual(Array.from(actions('CmsContent', {cntStatus: 'REVIEW'})), ['approveReview', 'rejectReview', 'revisions', 'reviews']);
    assert.deepEqual(Array.from(actions('CmsContent', {cntStatus: 'PUBLISHED'})), ['revisions', 'reviews']);
});
test('이력과 워커 진행 중인 이벤트를 편집/재시도하지 않는다', () => {
    const page = load();
    for (const entity of ['CmsContentRevision', 'CmsContentReview', 'CmsWebhookEvent', 'CmsContentPubEvent']) assert.equal(page.fields[entity], undefined);
    assert.equal(page.actions('CmsWebhookEvent', {status: 'DELIVERING'}).includes('retry'), false);
    assert.equal(page.actions('CmsWebhookEvent', {status: 'FAILED'}).includes('retry'), true);
    assert.equal(page.actions('CmsContentPubEvent', {pubStatus: 'RUNNING'}).length, 0);
    assert.equal(page.actions('CmsContentPubEvent', {pubStatus: 'FAILED'}).includes('requeue'), true);
    assert.equal(page.actions('CmsContentPubEvent', {pubStatus: 'CANCELED'}).includes('requeue'), false);
    assert.equal(page.actions('CmsContentPubEvent', {pubStatus: 'SCHEDULED'}).includes('publishNow'), true);
});
test('활성화/폐기 및 매핑 액션은 상태에 따라 분기한다', () => {
    const page = load();
    assert.equal(page.actions('CmsWebhook', {itemStatus: 'ENABLED'}).includes('disable'), true);
    assert.equal(page.actions('CmsWebhook', {itemStatus: 'DISABLED'}).includes('enable'), true);
    assert.equal(page.actions('CmsPreviewToken', {itemStatus: 'DISABLED'}).includes('revoke'), false);
    assert.equal(page.actions('CmsContentBoard', {itemStatus: 'ENABLED'}).includes('setPrimary'), true);
    assert.equal(page.actions('CmsContentTaxon', {itemStatus: 'DISABLED'}).includes('unlink'), false);
});
test('tenant가 없으면 UI 또는 요청을 생성하지 않는다', () => {
    assert.throws(() => load().enhance({}, 'CmsContent', null), /tenant/);
});
test('Tree는 존재하지 않는 Grid 검색 폼을 초기화하지 않는다', () => {
    const element = new Proxy({}, {get: () => () => element});
    const jquery = () => element;
    const ui = {selector: '#tree-CmsBoard-cont-wrap', uiInfo: {filter: true, itemsInfo: [{name: 'insertTime', filter: {type: 'datepicker'}}]}, destroy() {}};
    load(undefined, jquery).enhance(ui, 'CmsBoard', 'company-one', true);
    assert.equal(ui.uiInfo.filter, false);
    assert.equal(ui.uiInfo.itemsInfo.every(item => !item.filter), true);
    assert.equal(ui.uiInfo.toolbar.compShow.add, false);
});
test('조회·명령은 기존 공통 GraphQL 전송 경로를 사용한다', async () => {
    let received;
    const page = load({getQuery: key => ({operationName: key, query: 'query Test { isAlive }'}), getQueryUrl: () => '/graphql', call: params => { received = params; params.gqlSuccessCallback({item: {oid: 'one'}}); }});
    const response = await page.request('retryCmsWebhookEvent', {oid: 'one'}, 'CmsWebhookEvent');
    assert.equal(received.varEntityName, 'cmsWebhookEvent');
    assert.equal(received.gqlQuery.variables.oid, 'one');
    assert.equal(response.item.oid, 'one');
});
test('GraphQL 오류와 전송 오류를 성공으로 처리하지 않는다', async () => {
    const gql = {getQuery: () => ({}), getQueryUrl: () => '/graphql', call: params => params.gqlErrorCallback([{message: 'ACCESS_DENIED'}])};
    await assert.rejects(load(gql).request('test', {}, 'CmsContent'), /ACCESS_DENIED/);
    gql.call = params => params.errorCallback();
    await assert.rejects(load(gql).request('test', {}, 'CmsContent'), /요청에 실패/);
    gql.call = async () => { throw new Error('ENCRYPTION_FAILED'); };
    await assert.rejects(load(gql).request('test', {}, 'CmsContent'), /ENCRYPTION_FAILED/);
});

async function receiveEncryptedResponse(decryptAES) {
    const keyInfo = {};
    const removedKeys = [];
    const callbacks = [];
    const nowJS = {
        getTabId: () => 'test',
        webCrypto: {
            getKeyInfo: () => keyInfo,
            encryptSymKey: () => 'wrapped',
            encryptAES: () => 'request',
            decryptAES,
            removeKeyInfo: key => removedKeys.push(key)
        }
    };
    const jquery = () => ({attr: () => undefined});
    const sent = new Promise(resolve => { jquery.ajax = resolve; });
    vm.runInNewContext(fs.readFileSync(path.join(classicBase(), 'gql/gql.cm.js'), 'utf8'), {window: {nowJS}, jQuery: jquery});
    nowJS.gql.call({
        url: '/graphql',
        gqlQuery: {query: '{ isAlive }'},
        isEncripyt: true,
        gqlSuccessCallback: data => callbacks.push(['success', data]),
        gqlErrorCallback: errors => callbacks.push(['graphql', errors]),
        errorCallback: error => callbacks.push(['transport', error])
    });
    const request = await sent;
    await request.success({data: {encData: {enc_d_a: 'response'}}});
    assert.equal(removedKeys.length, 1);
    assert.equal(removedKeys[0], keyInfo);
    return callbacks;
}

test('암호화된 GraphQL 응답의 복호화 실패는 전송 오류로 한 번 전달한다', async () => {
    const failure = new Error('복호화 실패');
    const callbacks = await receiveEncryptedResponse(async () => { throw failure; });
    assert.deepEqual(callbacks, [['transport', failure]]);
});

test('복호화한 응답의 JSON이 잘못되면 성공 대신 전송 오류를 전달한다', async () => {
    const callbacks = await receiveEncryptedResponse(() => '{');
    assert.deepEqual(callbacks.map(([kind, error]) => [kind, error.name]), [['transport', 'SyntaxError']]);
});

test('복호화가 성공하면 정상 데이터와 GraphQL 오류를 각각 해당 콜백으로 전달한다', async () => {
    const success = await receiveEncryptedResponse(() => '{"data":{"isAlive":true}}');
    assert.deepEqual(success.map(([kind, data]) => [kind, data.isAlive]), [['success', true]]);
    const rejected = await receiveEncryptedResponse(() => '{"errors":[{"message":"거부"}]}');
    assert.deepEqual(rejected.map(([kind, errors]) => [kind, errors[0].message]), [['graphql', '거부']]);
});

test('CMS 화면 매핑은 같은 경로의 A2UI 페이지와 엔티티를 가리킨다', () => {
    const screens = require('../../ui/runtime/src/data/screens.json').filter(page => page.route.startsWith('cms-'));
    const fields = require('../../ui/runtime/src/data/fields.json');
    const operations = require('../../ui/runtime/src/data/operations.json');
    const mappings = fs.readFileSync(path.join(__dirname,
        '../../components/content/starter/src/main/resources/config/optional/cfg.template.mappings.xml'), 'utf8');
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

test('Board와 Taxon은 앞 형제 기반 재정렬을 제공하고 순서를 직접 입력받지 않는다', () => {
    const page = load();
    assert.equal(page.actions('CmsBoard', {itemStatus: 'ENABLED'}).includes('changeParentOrder'), true);
    assert.equal(page.actions('CmsTaxon', {itemStatus: 'ENABLED'}).includes('changeParentOrder'), true);
    assert.equal(page.fields.CmsBoard.includes('sortOrder'), false);
    assert.equal(page.fields.CmsTaxon.includes('sortOrder'), false);
    assert.equal(page.actions('CmsContentBoard', {itemStatus: 'ENABLED'}).includes('reorder'), true);
});

test('Board 재정렬 query는 회사/감사/정렬값을 클라이언트 인자로 보내지 않는다', () => {
    const queries = new Map();
    const factory = new Proxy({}, {get: () => () => ''});
    const context = vm.createContext({window: {nowJS: {gql: {
        gqlFactory: () => factory, setQuery: (name, query) => queries.set(name, query)
    }}}, jQuery: {}});
    vm.runInContext(fs.readFileSync(path.join(classicBase(), 'info/cms/cms.board.gql.query.js'), 'utf8'), context);
    const query = queries.get('changeParentOrderCmsBoard');
    assert.match(query.query, /changeParentOrder\(oid: \$oid, parentOid: \$parentOid, preOid: \$preOid\)/);
    assert.doesNotMatch(query.query, /\$(compOid|updateUser|sortOrder)/);
    assert.equal(queries.has('moveCmsBoard'), true);
});

function fakeDom() {
    const elements = [];
    const jquery = value => {
        if (typeof value === 'object') return value;
        const element = {markup: value, attrs: {}, handlers: {}, value: '', disabled: false};
        const chain = new Proxy(element, {get(target, name) {
            if (name === '0') return {open: false, reportValidity: () => true, showModal() {}, close() {}};
            if (name === 'on') return (event, ...args) => { target.handlers[event] = args.at(-1); return chain; };
            if (name === 'attr') return (key, val) => {
                if (typeof key === 'object') Object.assign(target.attrs, key);
                else if (val === undefined) return target.attrs[key];
                else target.attrs[key] = val;
                return chain;
            };
            if (name === 'val') return (...args) => { if (!args.length) return target.value; target.value = args[0]; return chain; };
            if (name === 'text') return (...args) => { if (!args.length) return target.label; target.label = args[0]; return chain; };
            if (name === 'prop') return (key, val) => { if (val === undefined) return target[key]; target[key] = val; return chain; };
            if (name in target) return target[name];
            return () => chain;
        }});
        elements.push(chain);
        return chain;
    };
    return {elements, jquery};
}

test('#94 편집은 실제 콘텐츠의 draft를 보존하고 충돌 후 재조회로 덮어쓰지 않는다', async () => {
    const dom = fakeDom();
    const calls = [];
    const gql = {getQuery: key => ({operationName: key}), getQueryUrl: () => '/graphql', call: params => {
        const query = params.gqlQuery;
        calls.push(query);
        if (query.operationName === 'getCmsContent') params.gqlSuccessCallback({item: {oid: 'content', draftRevOid: 'loaded-draft', cntType: 'POST', cntTitle: '제목'}});
        else if (query.operationName === 'getCmsContentRevision') params.gqlSuccessCallback({item: {oid: 'loaded-draft', cntBody: '본문', bodyFormat: 'HTML'}});
        else params.gqlErrorCallback([{message: 'INVALID_STATUS'}]);
    }};
    let reloads = 0;
    const ui = {selector: '#content', uiInfo: {itemsInfo: []}, reload() { reloads++; }, destroy() {}};
    const page = load(gql, dom.jquery).enhance(ui, 'CmsContent', 'company', false);
    const stale = {oid: 'content', draftRevOid: 'stale-grid-draft'};
    page.records.set('content', stale);
    const button = dom.jquery('<button>').attr({'data-oid': 'content', 'data-op': 'edit'});
    await dom.elements.find(e => e.markup === '#content').handlers['click.cms']({currentTarget: button});
    await new Promise(resolve => setImmediate(resolve));
    stale.draftRevOid = 'changed-grid-draft';
    const form = dom.elements.find(e => e.markup.includes('<form'));
    await form.handlers.submit({preventDefault() {}});
    await form.handlers.submit({preventDefault() {}});
    const commands = calls.filter(call => call.operationName === 'editWithRevisionCmsContent');
    assert.equal(commands.length, 2);
    for (const command of commands) {
        assert.equal(command.variables.input.expectedDraftRevOid, 'loaded-draft');
        assert.equal(command.variables.input.revision.cntBody, '본문');
        assert.equal(command.variables.input.content.draftRevOid, undefined);
        assert.equal(command.variables.draft, undefined);
    }
    assert.equal(calls.filter(call => call.operationName === 'getCmsContent').length, 1);
    assert.equal(reloads, 0);
});

test('#94 리비전 화면은 콘텐츠 범위 PageResult를 그대로 페이징한다', async () => {
    const dom = fakeDom();
    let received;
    const gql = {getQuery: key => ({operationName: key}), getQueryUrl: () => '/graphql', call: params => {
        received = params.gqlQuery;
        params.gqlSuccessCallback({result: {list: [{oid: 'rev'}], totalCount: 31, size: 10, page: 2}});
    }};
    const ui = {selector: '#revision', uiInfo: {itemsInfo: []}, reload() {}, transformItem: item => item, destroy() {}};
    const page = load(gql, dom.jquery).enhance(ui, 'CmsContentRevision', 'company', false);
    await page.select('content', null);
    const result = await ui.loadGridData({page: 2, size: 10});
    assert.equal(received.operationName, 'revisionsCmsContent');
    assert.deepEqual(JSON.parse(JSON.stringify(received.variables)), {cntOid: 'content', searchParam: {needPage: true, page: 2, size: 10}});
    assert.equal(result.list[0].oid, 'rev');
    assert.equal(result.totalCount, 31);
});

test('콘텐츠 저장은 CmsContentInput을 사용하고 리비전 목록과 페이지 조회를 구분한다', () => {
    const output = require('node:child_process').execFileSync(process.execPath, [path.join(__dirname, 'export-cms-queries.cjs')], {encoding: 'utf8'});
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

test('Board 재정렬 버튼은 부모/앞 형제 명령을 보내고 성공 시 Tree를 재조회한다', async () => {
    const dom = fakeDom();
    const calls = [];
    const gql = {getQuery: key => ({operationName: key}), getQueryUrl: () => '/graphql', call: params => {
        calls.push(params.gqlQuery);
        params.gqlSuccessCallback({item: {oid: 'board', parentOid: 'old', itemStatus: 'ENABLED'}});
    }};
    let reloads = 0;
    const ui = {selector: '#tree', uiInfo: {itemsInfo: []}, getSelected: () => ['board'], reload: () => { reloads++; }, destroy() {}};
    load(gql, dom.jquery).enhance(ui, 'CmsBoard', 'company', true);
    const button = dom.elements.find(e => e.label === '재정렬' && e.handlers.click);
    await button.handlers.click();
    dom.elements.find(e => e.attrs.name === 'parentOid').val('new');
    dom.elements.find(e => e.attrs.name === 'preOid').val('previous');
    const form = dom.elements.find(e => e.markup.includes('<form'));
    await form.handlers.submit({preventDefault() {}});
    const command = calls.find(call => call.operationName === 'changeParentOrderCmsBoard');
    assert.deepEqual(JSON.parse(JSON.stringify(command.variables)), {oid: 'board', parentOid: 'new', preOid: 'previous'});
    assert.equal(reloads, 1);
});

test('Taxon 재정렬은 위치만 입력받고 트리 조회는 부모와 경로가 있는 평탄 목록을 반환한다', () => {
    const queries = new Map();
    const factory = new Proxy({}, {get: () => () => ''});
    const context = vm.createContext({window: {nowJS: {gql: {
        gqlFactory: () => factory, setQuery: (name, query) => queries.set(name, query)
    }}}, jQuery: {}});
    vm.runInContext(fs.readFileSync(path.join(classicBase(), 'info/cms/cms.taxon.gql.query.js'), 'utf8'), context);
    const query = queries.get('changeParentOrderCmsTaxon').query;
    assert.match(query, /changeParentOrder\(oid: \$oid, parentOid: \$parentOid, preOid: \$preOid\)/);
    assert.doesNotMatch(query, /\$(compOid|updateUser|sortOrder|nodeDepth|fullPath)/);
    assert.match(query, /sortOrder\s+nodeDepth\s+fullPath/);
    const tree = queries.get('listTreeCmsTaxon').query;
    assert.match(tree, /list:\s*listTree\(rootOid: \$rootOid\)/);
    const flat = queries.get('listFlatCmsTaxon').query;
    assert.match(flat, /list:\s*list\s*\{/);
    for (const document of [tree, flat]) {
        for (const field of ['oid', 'taxonSlug', 'parentOid', 'sortOrder', 'nodeDepth', 'fullPath']) {
            assert.match(document, new RegExp('\\b' + field + '\\b'));
        }
        assert.doesNotMatch(document, /\bchildren\b/);
    }
});

test('Taxon 재정렬은 루트/첫 위치 명령 후 새로 읽고 실패 시 성공 처리하지 않는다', async () => {
    for (const fail of [false, true]) {
        const dom = fakeDom();
        const calls = [];
        let reloads = 0;
        const gql = {getQuery: key => ({operationName: key}), getQueryUrl: () => '/graphql', call: params => {
            calls.push(params.gqlQuery);
            if (fail && params.gqlQuery.operationName === 'changeParentOrderCmsTaxon') {
                params.gqlErrorCallback([{message: 'ACCESS_DENIED'}]);
            } else params.gqlSuccessCallback({item: {oid: 'taxon', parentOid: 'old', itemStatus: 'ENABLED'}});
        }};
        const ui = {selector: '#tree', uiInfo: {itemsInfo: []}, getSelected: () => ['taxon'], reload: () => { reloads++; }, destroy() {}};
        load(gql, dom.jquery).enhance(ui, 'CmsTaxon', 'company', true);
        assert.equal(ui.checkDragEnter(), false);
        await dom.elements.find(e => e.label === '재정렬' && e.handlers.click).handlers.click();
        dom.elements.find(e => e.attrs.name === 'parentOid').val('');
        const form = dom.elements.find(e => e.markup.includes('<form'));
        await form.handlers.submit({preventDefault() {}});
        const command = calls.find(call => call.operationName === 'changeParentOrderCmsTaxon');
        assert.deepEqual(JSON.parse(JSON.stringify(command.variables)), {oid: 'taxon', parentOid: null});
        assert.equal(reloads, fail ? 0 : 1);
        assert.equal(dom.elements.some(e => e.label === 'ACCESS_DENIED'), fail);
    }
});

test('Taxon 편집에서 명시적으로 지운 부모만 빈 문자열 루트 명령으로 보낸다', async () => {
    const dom = fakeDom();
    const calls = [];
    const gql = {getQuery: key => ({operationName: key}), getQueryUrl: () => '/graphql', call: params => {
        calls.push(params.gqlQuery);
        params.gqlSuccessCallback({item: {oid: 'taxon', parentOid: 'old', taxonName: '제목', itemStatus: 'ENABLED'}});
    }};
    const ui = {selector: '#tree', uiInfo: {itemsInfo: []}, getSelected: () => ['taxon'], reload() {}, destroy() {}};
    load(gql, dom.jquery).enhance(ui, 'CmsTaxon', 'company', true);
    await dom.elements.find(e => e.label === 'edit' && e.handlers.click).handlers.click();
    dom.elements.find(e => e.attrs.name === 'parentOid').val('');
    await dom.elements.find(e => e.markup.includes('<form')).handlers.submit({preventDefault() {}});
    const input = calls.find(call => call.operationName === 'editCmsTaxon').variables.input;
    assert.equal(input.parentOid, '');
    assert.equal(input.oid, 'taxon');
    // 회사는 스키마로 구분하므로 클라이언트는 compOid 를 보내지 않는다.
    assert.equal(input.compOid, undefined);
    assert.equal(input.sortOrder, undefined);
});

test('Taxon 구조 표시/순서 정보는 입력 위젯을 갖지 않는다', () => {
    const infos = new Map();
    const info = new Proxy({setInfo: (name, value) => infos.set(name, value)}, {get: (target, key) => target[key] || (() => ({}))});
    const context = vm.createContext({window: {nowJS: {info, msg: key => key}}, jQuery: {}});
    vm.runInContext(fs.readFileSync(path.join(classicBase(), 'info/cms/cms.taxon.ui.info.js'), 'utf8'), context);
    for (const name of ['sortOrder', 'nodeDepth', 'fullPath']) {
        const field = infos.get('CmsTaxonGrid').itemsInfo.find(item => item.name === name);
        assert.ok(field?.view, name);
        assert.equal(field.input, undefined, name);
    }
});

test('콘텐츠 분류 해제/재정렬은 콘텐츠와 매핑 행의 리비전·Taxon 키를 함께 보낸다', async () => {
    for (const op of ['unlink', 'reorder']) {
        const dom = fakeDom();
        const calls = [];
        const gql = {getQuery: key => ({operationName: key}), getQueryUrl: () => '/graphql', call: params => {
            calls.push(params.gqlQuery); params.gqlSuccessCallback({item: {oid: 'mapping'}});
        }};
        const ui = {selector: '#mapping', uiInfo: {itemsInfo: []}, reload() {}, destroy() {}};
        const page = load(gql, dom.jquery).enhance(ui, 'CmsContentTaxon', 'company', false);
        page.records.set('mapping', {oid: 'mapping', cntOid: 'content', revOid: 'revision', taxonOid: 'taxon', itemStatus: 'ENABLED', sortOrder: 1});
        const button = dom.jquery('<button>').attr({'data-oid': 'mapping', 'data-op': op});
        await dom.elements.find(e => e.markup === '#mapping').handlers['click.cms']({currentTarget: button});
        if (op === 'reorder') dom.elements.find(e => e.attrs.name === 'sortOrder').val('3');
        await dom.elements.find(e => e.markup.includes('<form')).handlers.submit({preventDefault() {}});
        const variables = calls.find(call => call.operationName === op + 'CmsContentTaxon').variables;
        assert.deepEqual(JSON.parse(JSON.stringify(variables)), Object.assign({cntOid: 'content', revOid: 'revision', taxonOid: 'taxon'}, op === 'reorder' ? {sortOrder: 3} : {}));
    }
});
