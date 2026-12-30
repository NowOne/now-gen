'use strict';
const { test } = require('node:test');
const { createServer } = require('node:http');
const assert = require('node:assert/strict');
const { readFileSync } = require('node:fs');
const { resolve } = require('node:path');
const { startBrowser, base, root } = require('./nowjs-browser.cjs');

async function fixture(page, file) {
    const url = '/fixture/' + file;
    await page.route('**' + url, (r) =>
        r.fulfill({ path: resolve(base, file), contentType: 'text/javascript' }),
    );
    await page.addScriptTag({ url });
}

async function mockUploads(page, failFirst = false) {
    const sent = [];
    await page.route('**/api/**', (route) => {
        const request = route.request();
        sent.push({
            url: new URL(request.url()).pathname,
            method: request.method(),
            headers: request.headers(),
            body: request.postDataBuffer()?.toString(),
        });
        if (failFirst && sent.length === 1)
            return route.fulfill({ status: 400, json: { error: 'retry' } });
        return route.fulfill({ json: { fileOid: 'parent', itemOid: 'item1' } });
    });
    await page.evaluate(() => {
        document.head.insertAdjacentHTML(
            'beforeend',
            '<meta name="_csrf_header" content="X-CSRF-Test"><meta name="_csrf" content="one">',
        );
        document.querySelector('#app').replaceChildren();
        window.addFile = (ui, name = 'sample.txt') =>
            ui.uiObject.addFile({
                name,
                type: 'text/plain',
                data: new File(['test data'], name, { type: 'text/plain' }),
            });
    });
    return sent;
}

test('원본과 생성자, getter, 34개 메서드, 플러그인 설정과 이벤트 순서를 비교한다', async (t) => {
    const { openPage, errors } = await startBrowser(t);
    const results = [];
    for (const classic of [true, false]) {
        const page = await openPage();
        const requests = await mockUploads(page);
        if (classic) await fixture(page, 'ui/cm/cm.ui.uploader.js');
        results.push(
            await page.evaluate(async () => {
                const { CmUploadUI, CmBaseUI } = nowJS.ui;
                const log = [];
                if (Object.getPrototypeOf(CmUploadUI.prototype) !== CmBaseUI.prototype)
                    throw Error('상속');
                const proto = CmUploadUI.prototype;
                const api = Object.getOwnPropertyNames(proto)
                    .sort()
                    .map((name) => {
                        const d = Object.getOwnPropertyDescriptor(proto, name);
                        return [name, d.value?.length, !!d.get, !!d.set];
                    });
                const ui = new CmUploadUI('#app', {
                    headers: { 'X-Custom': 'config' },
                    meta: { folderOid: 'folder' },
                    uppyConfig: { restrictions: { maxNumberOfFiles: 2 } },
                    dashboardConfig: { height: 300 },
                    xhrUploadConfig: { headers: (file) => ({ 'X-Custom': file.name }) },
                    fileMeta(file) {
                        log.push(['meta', this === ui]);
                        return { sortOrder: 1 };
                    },
                    onFileAdded(file) {
                        log.push(['added', this.getFile(file.id).meta.sortOrder]);
                    },
                    events: {
                        'file-added'(file) {
                            log.push(['custom', file.name, this === ui]);
                        },
                        complete() {
                            log.push('custom-complete');
                        },
                    },
                });
                const core = ui.createUppyConfig(),
                    dash = ui.createDashboardConfig(),
                    http = ui.createXHRUploadConfig();
                const before = [ui.getFiles(), ui.getFile('x'), ui.getPlugin('Dashboard')];
                ui.init();
                ui.init();
                ui.onUploadSuccess = function (file, response) {
                    log.push(['success', this === ui, response.body.itemOid]);
                };
                ui.onComplete = function (result) {
                    log.push(['complete', result.successful.length]);
                };
                const id = addFile(ui);
                await ui.upload();
                const result = {
                    api,
                    before,
                    core,
                    dash,
                    http: JSON.stringify(http),
                    headers: http.headers({ name: 'test' }),
                    name: ui.uiName,
                    versions: [Uppy.Uppy.VERSION, Uppy.Dashboard.VERSION, Uppy.XHRUpload.VERSION],
                    log,
                    meta: ui.getFile(id).meta.folderOid,
                };
                ui.destroy();
                return { ...result, violations };
            }),
        );
        assert.equal(requests.length, 1);
        assert.equal(requests[0].headers['x-custom'], 'sample.txt');
        assert.match(requests[0].body, /name="folderOid"\r\n\r\nfolder/);
        assert.match(requests[0].body, /name="sortOrder"\r\n\r\n1/);
        await page.close();
    }
    assert.deepEqual(results[1], results[0]);
    assert.equal(results[1].api.length, 36);
    const { '@uppy/core': uppyCore, '@uppy/dashboard': uppyDashboard, '@uppy/xhr-upload': uppyXhr } =
        JSON.parse(readFileSync(resolve(root, 'package.json'), 'utf8')).dependencies;
    assert.deepEqual(results[1].versions, [uppyCore, uppyDashboard, uppyXhr]);
    assert.deepEqual(results[1].violations, []);
    assert.deepEqual(errors, []);
});

test('첨부는 명시적 제거만 DELETE하고 취소·초기화·종료는 서버 파일을 보존한다', async (t) => {
    const { openPage, errors } = await startBrowser(t);
    const page = await openPage();
    const sent = await mockUploads(page);
    // removeFile은 DELETE 요청을 시작한 뒤 응답을 기다리지 않고 반환한다.
    const removed = page.waitForResponse(
        (response) => response.request().method() === 'DELETE' &&
            new URL(response.url()).pathname === '/api/upload/item1',
    );
    const result = await page.evaluate(async () => {
        for (const action of ['cancelAll', 'raw', 'clear', 'destroy', 'removeFile']) {
            const ui = new nowJS.ui.CmUploadUI('#app', {
                endpoint: '/api/attach',
                headers: { 'X-Action': action },
            });
            ui.onUploadSuccess = function (file, response) {
                this.setFileMeta(file.id, { itemOid: response.body.itemOid });
            };
            ui.init();
            ui.initEvent();
            const id = addFile(ui);
            const result = await ui.upload();
            if (result.successful.length !== 1) throw Error('업로드 실패');
            if (action === 'raw') ui.uiObject.cancelAll();
            else ui[action](id);
            if (ui.getFiles().length) throw Error(action);
            ui.destroy();
            ui.destroy();
        }
        return violations;
    });
    assert.equal((await removed).status(), 200);
    assert.deepEqual(
        sent.map((r) => [r.method, r.url, r.headers['x-action']]),
        [
            ...['cancelAll', 'raw', 'clear', 'destroy', 'removeFile'].map((a) => [
                'POST',
                '/api/attach',
                a,
            ]),
            ['DELETE', '/api/upload/item1', 'removeFile'],
        ],
    );
    assert.ok(sent.every((r) => r.headers['x-csrf-test'] === 'one'));
    assert.deepEqual(result, []);
    assert.deepEqual(errors, []);
});

test('초기화 실패 복구, 제한, 재시도, 전송 주소·헤더 갱신과 플러그인 교체', async (t) => {
    const { openPage, errors } = await startBrowser(t);
    const page = await openPage();
    const sent = await mockUploads(page, true);
    const result = await page.evaluate(async () => {
        const calls = [];
        const ui = new nowJS.ui.CmUploadUI('#later', {
            uppyConfig: { restrictions: { allowedFileTypes: ['.txt'] } },
            xhrUploadConfig: { shouldRetry: () => false },
            onUploadError() {
                calls.push('error');
            },
            onRestrictionFailed() {
                calls.push('restriction');
            },
            onUploadSuccess() {
                calls.push('success');
            },
        });
        try {
            ui.init();
        } catch {
            calls.push(ui.isInit);
        }
        document.querySelector('#app').innerHTML = '<div id="later"></div>';
        ui.init();
        try {
            addFile(ui, 'bad.pdf');
        } catch {}
        const id = addFile(ui);
        const failed = await ui.upload();
        if (failed.failed.length !== 1) throw Error('실패 응답');
        ui.setEndpoint('/api/changed');
        calls.push(ui.getEndpoint());
        document.querySelector('meta[name="_csrf"]').content = 'two';
        await ui.uiObject.retryUpload(id);
        ui.clear();
        ui.applyXHRUpload({ endpoint: '/api/next', headers: { 'X-Test': 'next' } });
        addFile(ui);
        await ui.upload();
        const endpoint = ui.getEndpoint();
        ui.removePlugin('XHRUpload');
        ui.destroy();
        return [calls, endpoint, violations];
    });
    assert.deepEqual(result, [
        [false, 'restriction', 'error', '/api/changed', 'success', 'success'],
        '/api/next',
        [],
    ]);
    assert.deepEqual(
        sent.map((r) => [r.url, r.headers['x-csrf-test']]),
        [
            ['/api/upload', 'one'],
            ['/api/changed', 'two'],
            ['/api/next', 'two'],
        ],
    );
    assert.equal(sent[2].headers['x-test'], 'next');
    assert.deepEqual(errors, []);
});

test('Mustache CRUD의 upload 및 uploader 필드는 폼 초기화와 재생성 시 선택과 이벤트를 정리한다', async (t) => {
    const { openPage, errors } = await startBrowser(t);
    const page = await openPage();
    const sent = await mockUploads(page);
    await page.evaluate(() => {
        document.querySelector('#app').innerHTML =
            '<div class="item-input-cont-wrap"><input class="item-input-type"><form class="item-input-form"></form></div>';
        window.form = new nowJS.ui.CmCrud('#app', {
            entityName: 'Doc',
            isInputPage: true,
            inputform: true,
            itemsInfo: ['upload', 'uploader'].map((name) => ({
                name,
                input: {
                    type: name,
                    tplId: 'input-upload-tpl',
                    uiInfo: { dashboardConfig: { height: 220 } },
                },
            })),
        });
        form.init();
    });
    await page.waitForFunction(() => document.querySelectorAll('.uppy-Dashboard').length === 2);
    const state = await page.evaluate(() => {
        const old = form.uiCompMap['input-upload'];
        const other = form.uiCompMap['input-uploader'];
        if (!(old instanceof nowJS.ui.CmUploadUI) || !(other instanceof nowJS.ui.CmUploadUI))
            throw Error('폼 생성');
        const id = addFile(old);
        old.setFileMeta(id, { itemOid: 'old' });
        addFile(other);
        form.openAdd();
        const counts = [old.getFiles().length, other.getFiles().length];
        form.initInputForm();
        const next = form.uiCompMap['input-upload'];
        const fresh = !!next.uiObject && !old.uiObject && !other.uiObject;
        form.destroy();
        return [counts, fresh, next.uiObject, violations];
    });
    assert.deepEqual(state, [[0, 0], true, null, []]);
    await page.locator('.uppy-Dashboard').waitFor({ state: 'detached' });
    assert.deepEqual(sent, []);
    assert.deepEqual(errors, []);
});

test('A2UI Dashboard 직접 생성과 maxFiles 매핑을 유지한다', async (t) => {
    const { openPage, errors } = await startBrowser(t);
    const page = await openPage();
    await mockUploads(page);
    await page.evaluate(async () => {
        const { A2UploadComponent } = await import('/src/a2ui/components/upload/upload.component.js');
        const host = document.getElementById('app');
        host.dataset.nowWidget = 'Upload';
        host.node = { props: { value: { maxFiles: 2 } } };
        const target = document.createElement('div');
        host.append(target);
        const config = {
            kind: 'Dashboard',
            uppyConfig: { restrictions: { maxNumberOfFiles: 10 } },
        };
        const uppy = (window.demo = A2UploadComponent.controllerFactory(target, config)());
        if (
            uppy.opts.restrictions.maxNumberOfFiles !== 2 ||
            config.uppyConfig.restrictions.maxNumberOfFiles !== 10
        )
            throw Error('maxFiles');
        uppy.use(window.Uppy.Dashboard, { target, inline: true }).use(window.Uppy.XHRUpload, {
            endpoint: '/api/upload',
        });
    });
    await page.locator('.uppy-Dashboard').waitFor();
    assert.deepEqual(
        await page.evaluate(() => {
            demo.destroy();
            return violations;
        }),
        [],
    );
    assert.deepEqual(errors, []);
});

// 업무 화면의 업로드 코드를 그대로 실행하고 그리드·트리와 레이아웃 분할만 대체한다.
for (const a2ui of [false, true]) {
    test(
        (a2ui ? 'A2UI' : '기존') + ' 첨부·파일 관리의 메타데이터, 모달 닫기, 재조회와 취소',
        async (t) => {
            const { openPage, errors } = await startBrowser(t);
            for (const attach of [true, false]) {
                const page = await openPage();
                const sent = await mockUploads(page);
                await page.evaluate(
                    async ({ attach, a2ui }) => {
                        const { A2UploadComponent } =
                            await import('/src/a2ui/components/upload/upload.component.js');
                        const root = document.querySelector('#app');
                        root.innerHTML =
                            '<div id="flmattach-drag-drop-area"></div><div id="flmfile-drag-drop-area"></div><div id="grid-FlmAttach-cont-wrap"><button class="row-fileadd-btn" data-altid="parent">첨부</button></div>';
                        nowJS.a2ui = { adapters: new Map() };
                        window.reloads = 0;
                        if (!a2ui) window.Split = () => {};
                        const grid = ({ wrapSel }) => ({
                            getSelector: () => wrapSel,
                            getItem: (oid) => ({ oid }),
                            reload() {
                                window.reloads++;
                            },
                            init() {
                                this.initExt?.();
                            },
                            insertToolbar() {},
                            getFilterValue: () => 'folder',
                        });
                        const tree = () => ({ init() {} });
                        const compound = () =>
                            (window.compound = {
                                grid: grid({ wrapSel: '#grid-FlmFile-cont-wrap' }),
                                navi: {},
                                init() {
                                    this.initEvent();
                                },
                            });
                        Object.assign(nowJS.ui.BaseUiUtil, {
                            getGridUiInfo: () => ({}),
                            getTreeUiInfo: () => ({}),
                            getPageGrid: grid,
                            getPageTree: tree,
                        });
                        nowJS.ui.CmTreeNaviGrid = class {
                            constructor() {
                                return compound();
                            }
                        };
                        const original = nowJS.ui.CmUploadUI.prototype.init;
                        nowJS.ui.CmUploadUI.prototype.init = function () {
                            window.uploadUi = this;
                            return original.call(this);
                        };
                        if (a2ui)
                            window.ctx = {
                                now: nowJS,
                                create: (_, selector, options) =>
                                    A2UploadComponent.controllerFactory(
                                        document.querySelector(selector),
                                        options,
                                    )(),
                                start: (ui) => ui.init(),
                                createGrid: grid,
                                createTree: tree,
                                createCompound: compound,
                            };
                    },
                    { a2ui, attach },
                );
                const name = attach ? 'flm-attach' : 'flm-file-manager';
                if (a2ui) {
                    await page.evaluate(async (name) => {
                        const { default: connect } = await import('/src/a2ui/adapters/' + name + '.js');
                        connect(ctx);
                    }, name);
                } else
                    await fixture(
                        page,
                        attach
                            ? 'pagejs/flm/admin.flm.attach.js'
                            : 'pagejs/flm/admin.flm.file.manager.js',
                    );
                await page.waitForFunction(
                    (attach) => window.uploadUi && (attach || window.compound?.grid.onOpenAdd),
                    attach,
                );
                if (attach) await page.locator('.row-fileadd-btn').click();
                else await page.evaluate(() => compound.grid.onOpenAdd());
                await page.locator('.uppy-Dashboard-inner').waitFor();
                const result = await page.evaluate(async (attach) => {
                    const ui = window.uploadUi;
                    const id = addFile(ui);
                    await ui.upload();
                    const meta = ui.getFile(id).meta;
                    const value = attach ? meta.itemOid : meta.fileOid;
                    ui.closeDashboard();
                    return [value, ui.getMaxFileSize()];
                }, attach);
                assert.deepEqual(result, [
                    attach ? 'item1' : 'parent',
                    (attach ? 10 : 100) * 1024 * 1024,
                ]);
                await page.waitForFunction(() => reloads === 1 && uploadUi.getFiles().length === 0);
                assert.deepEqual(
                    await page.evaluate(() => {
                        uploadUi.destroy();
                        return violations;
                    }),
                    [],
                );
                await page.close();
                assert.deepEqual(
                    sent.map((r) => [r.method, r.url]),
                    [['POST', attach ? '/api/attach' : '/api/upload']],
                );
                assert.match(
                    sent[0].body,
                    attach ? /name="fileOid"\r\n\r\nparent/ : /name="folderOid"\r\n\r\nfolder/,
                );
            }
            assert.deepEqual(errors, []);
        },
    );
}

test('Dashboard 제거 버튼과 전송 중 취소를 구분하고 외부 요청에 CSRF를 자동으로 넣지 않는다', async (t) => {
    const { openPage, errors } = await startBrowser(t);
    const page = await openPage();
    const sent = await mockUploads(page);
    await page.evaluate(() => {
        window.ui = new nowJS.ui.CmUploadUI('#app', {
            endpoint: '/api/attach',
            onUploadSuccess(file, response) {
                this.setFileMeta(file.id, { itemOid: response.body.itemOid });
            },
        });
        ui.init();
        ui.setEndpoint('https://example.invalid/upload');
        if (ui.createXHRUploadConfig().headers({})['X-CSRF-Test']) throw Error('외부 헤더');
        ui.setEndpoint('/api/attach');
    });
    await page
        .locator('.uppy-Dashboard input[type=file]')
        .first()
        .setInputFiles({ name: 'demo.txt', mimeType: 'text/plain', buffer: Buffer.from('file') });
    await page.waitForFunction(() => ui.getFiles().length === 1);
    await page.evaluate(async () => {
        await ui.upload();
    });
    const deleted = page.waitForResponse((response) => response.request().method() === 'DELETE');
    await page.locator('.uppy-Dashboard-Item-action--remove').click();
    await deleted;
    const started = page.waitForRequest('**/api/wait');
    const aborted = page.waitForEvent('requestfailed', {
        predicate: (request) => request.url().endsWith('/api/wait'),
    });
    let resume;
    const hold = new Promise((resolve) => {
        resume = resolve;
    });
    await page.route('**/api/wait', async (route) => {
        await hold;
        await route.abort();
    });
    try {
        await page.evaluate(() => {
            ui.setEndpoint('/api/wait');
            const id = addFile(ui, 'pending.txt');
            ui.setFileMeta(id, { itemOid: 'pending' });
            window.pending = ui.upload();
        });
        await started;
        await page.evaluate(() => ui.cancelAll());
        await aborted;
    } finally {
        resume();
    }
    assert.deepEqual(
        await page.evaluate(async () => {
            await pending;
            ui.destroy();
            return [ui.getFiles(), violations];
        }),
        [[], []],
    );
    assert.deepEqual(
        sent.map((r) => r.method + ' ' + r.url),
        ['POST /api/attach', 'DELETE /api/upload/item1'],
    );
    assert.deepEqual(errors, []);
});

test('실제 로컬 HTTP 전송에서 진행률과 다른 출처의 CSRF 제외를 확인한다', async (t) => {
    const { openPage, errors } = await startBrowser(t);
    const page = await openPage();
    const requests = [];
    const server = createServer((req, res) => {
        res.setHeader('Access-Control-Allow-Origin', new URL(page.url()).origin);
        res.setHeader('Access-Control-Allow-Methods', 'OPTIONS, POST');
        if (req.method === 'OPTIONS') {
            res.writeHead(204).end();
            return;
        }
        requests.push([req.method, req.headers['x-csrf-test']]);
        req.resume();
        req.on('end', () =>
            res.writeHead(200, { 'Content-Type': 'application/json' }).end('{"itemOid":"ok"}'),
        );
    });
    await new Promise((resolve) => server.listen(0, '127.0.0.1', resolve));
    t.after(() => server.close());
    const result = await page.evaluate(
        async (url) => {
            document.head.insertAdjacentHTML(
                'beforeend',
                '<meta name="_csrf_header" content="X-CSRF-Test"><meta name="_csrf" content="test">',
            );
            const bytes = [];
            const ui = new nowJS.ui.CmUploadUI('#app', {
                endpoint: url,
                onUploadProgress(file, progress) {
                    bytes.push(progress.bytesUploaded);
                },
            });
            ui.init();
            const data = new File([new Uint8Array(1024 * 1024)], 'bytes.dat', {
                type: 'application/octet-stream',
            });
            ui.uiObject.addFile({ name: data.name, type: data.type, data });
            const result = await ui.upload();
            ui.destroy();
            return [result.successful.length, Math.max(...bytes), violations];
        },
        'http://127.0.0.1:' + server.address().port + '/upload',
    );
    assert.deepEqual(result, [1, 1024 * 1024, []]);
    assert.deepEqual(requests, [['POST', undefined]]);
    assert.deepEqual(errors, []);
});
