'use strict';

const assert = require('node:assert/strict');
const { test } = require('node:test');
const { resolve } = require('node:path');
const { startBrowser, base } = require('./nowjs-browser.cjs');

test('기본 DB는 레이아웃과 연결을 공유하고 콜백과 Promise를 함께 지원한다', async (t) => {
    const { openPage, errors } = await startBrowser(t);
    const page = await openPage();
    const result = await page.evaluate(async () => {
        const db = nowJS.cmIndexDb;
        const layout = new nowJS.CmIndexDB('cmIndexDb', [{ name: 'cmCacheTB' }], 1);
        const ready = db.init();
        const same = layout === db && layout.init() === ready;
        const calls = [];
        await db.put('name', '홍길동', (...args) => calls.push(args));
        const value = await db.get('name', (...args) => calls.push(args));
        await db.remove('name', (...args) => calls.push(args));
        await db.putData('cmDataTB', 'name', { value: 1 });
        await db.putData('cmCacheTB', 'name', { value: 2 });
        const data = await db.getData('cmDataTB', 'name');
        const cache = await db.getData('cmCacheTB', 'name');
        await db.removeData('cmCacheTB', 'name');
        const removed = (await db.get('name')) === undefined &&
            (await db.getData('cmCacheTB', 'name')) === undefined;
        return { same, value, calls, data, cache, removed, stores: [...db.db.objectStoreNames] };
    });
    assert.deepEqual(result, {
        same: true, value: '홍길동', calls: [[], ['홍길동'], []], data: { value: 1 },
        cache: { value: 2 }, removed: true, stores: ['_DFTSTORE__', 'cmCacheTB', 'cmDataTB'],
    });
    assert.deepEqual(await page.evaluate(() => violations), []);
    assert.deepEqual(errors, []);
});

test('초기화 실패를 전달한 뒤 재시도하고 버전 변경과 종료 시 연결을 정리한다', async (t) => {
    const { openPage, errors } = await startBrowser(t);
    const page = await openPage();
    const result = await page.evaluate(async () => {
        const db = new nowJS.CmIndexDB('items', [{ name: 'orders' }], 1);
        const open = indexedDB.open;
        indexedDB.open = () => { throw new DOMException('blocked', 'SecurityError'); };
        const failures = [];
        try {
            await db.get('a', null, (err) => failures.push(err.name));
        } catch (err) {
            failures.push(err.name);
        } finally {
            indexedDB.open = open;
        }
        const writing = db.putData('orders', 1, 'first');
        const same = db.init() === db.init();
        await writing;
        const next = new nowJS.CmIndexDB('items', [{ name: 'orders' }, { name: 'lines' }], 2);
        await next.init();
        const value = await next.getData('orders', 1);
        const stores = [...next.db.objectStoreNames];
        next.close();
        const closed = !next.isInit && !next.db && !db.isInit && !db.db;
        await next.init();
        return { failures, same, value, stores, closed, reopened: next.isInit };
    });
    assert.deepEqual(result, {
        failures: ['SecurityError', 'SecurityError'], same: true, value: 'first',
        stores: ['_DFTSTORE__', 'lines', 'orders'], closed: true, reopened: true,
    });
    assert.deepEqual(errors, []);
});

test('원본 v1의 데이터와 암호문을 읽고 새 저장소를 사용한 뒤에도 원본이 열린다', async (t) => {
    const { openPage, errors } = await startBrowser(t);
    const page = await openPage();
    // 이 테스트 전용 브라우저 컨텍스트에 원본 스크립트로 v1 DB를 구성한다.
    await page.route('**/now.indexdb.js', (route) => route.fulfill({
        path: resolve(base, 'js/now.indexdb.js'), contentType: 'text/javascript',
    }));
    await page.evaluate(async () => {
        await nowJS.cmIndexDb.init();
        nowJS.cmIndexDb.close();
        await idb.deleteDB('cmIndexDb');
    });
    await page.addScriptTag({ url: '/now.indexdb.js' });
    await page.waitForFunction(() => nowJS.cmIndexDb.isInit);
    const legacy = await page.evaluate(async () => {
        const db = nowJS.cmIndexDb;
        await new Promise((ok, fail) => db.put('name', '기존', ok, fail));
        await new Promise((ok, fail) => db.putData('cmDataTB', 'name', '원본', ok, fail));
        const hex = await new Promise((ok, fail) => db.encrypt('  이전 값  ', ok, fail));
        const api = Object.entries(Object.getOwnPropertyDescriptors(nowJS.CmIndexDB.prototype))
            .filter(([name]) => !name.startsWith('_'))
            .map(([name, descriptor]) => [name, descriptor.value?.length, !!descriptor.get]);
        db.db.close();
        return { hex, api };
    });
    await page.reload({ waitUntil: 'networkidle' });
    const result = await page.evaluate(async ({ hex, api }) => {
        const db = nowJS.cmIndexDb;
        const compatible = api.every(([name, length, getter]) => {
            const d = Object.getOwnPropertyDescriptor(nowJS.CmIndexDB.prototype, name);
            return d?.value?.length === length && !!d.get === getter;
        });
        const old = await db.decrypt(hex);
        await db.putData('cmCacheTB', 'name', '캐시');
        const callbacks = [];
        const first = await db.encrypt('  새 값  ', (encrypted, text) => callbacks.push([encrypted, text]));
        const second = await db.encrypt('  새 값  ');
        const decoded = await db.decrypt(first, (text) => callbacks.push(text));
        return { compatible, old, first, second, decoded, callbacks };
    }, legacy);
    assert.equal(result.compatible, true);
    assert.equal(result.old, '  이전 값  ');
    assert.equal(result.decoded, '  새 값  ');
    assert.deepEqual(result.callbacks, [[result.first, '  새 값  '], '  새 값  ']);
    assert.match(result.first, /^[0-9a-f]+$/);
    assert.notEqual(result.first, result.second);
    await page.reload({ waitUntil: 'networkidle' });
    const saved = await page.evaluate(async (hex) => {
        const db = nowJS.cmIndexDb;
        const values = await Promise.all([
            db.get('name'), db.getData('cmDataTB', 'name'), db.getData('cmCacheTB', 'name'),
            db.decrypt(hex),
        ]);
        await db.removeData('cmCacheTB', 'name');
        return [...values, (await db.getData('cmCacheTB', 'name')) === undefined];
    }, result.second);
    assert.deepEqual(saved, ['기존', '원본', '캐시', '  새 값  ', true]);
    await page.addScriptTag({ url: '/now.indexdb.js' });
    await page.waitForFunction(() => nowJS.cmIndexDb.isInit);
    const old = await page.evaluate((hex) =>
        new Promise((ok, fail) => nowJS.cmIndexDb.decrypt(hex, ok, fail)), legacy.hex);
    assert.equal(old, '  이전 값  ');
    assert.deepEqual(errors, []);
});

test('Web Crypto가 없어도 일반 데이터는 저장하고 암호화 오류는 콜백으로 전달한다', async (t) => {
    const { openPage, errors } = await startBrowser(t);
    const page = await openPage();
    const result = await page.evaluate(async () => {
        const db = nowJS.cmIndexDb;
        Object.defineProperty(window, 'crypto', { value: undefined });
        await db.put('test', 'ok');
        const error = await new Promise((resolve) => db.encrypt('value', null, resolve));
        return [await db.get('test'), error.message];
    });
    assert.deepEqual(result, ['ok', 'window.crypto not supported!']);
    assert.deepEqual(errors, []);
});

test('첫 암호화가 동시에 실행돼도 저장한 키로 재연결 후 모두 읽을 수 있다', async (t) => {
    const { openPage, errors } = await startBrowser(t);
    const page = await openPage();
    const result = await page.evaluate(async () => {
        const a = new nowJS.CmIndexDB('parallel');
        const b = new nowJS.CmIndexDB('parallel');
        const values = await Promise.all([a.encrypt('A'), b.encrypt('B')]);
        a.close();
        b.close();
        const text = await Promise.all(values.map((hex) => a.decrypt(hex)));
        const key = await a.get('_DFTKEY__');
        return { text, extractable: key.extractable, iv: await a.get('_DFTIV__') };
    });
    assert.deepEqual(result, { text: ['A', 'B'], extractable: false, iv: undefined });
    assert.deepEqual(errors, []);
});

test('다른 탭이 업그레이드를 막으면 대기를 끝내고 연결 해제 후 재시도한다', async (t) => {
    const { openPage, errors } = await startBrowser(t);
    const page = await openPage();
    const result = await page.evaluate(async () => {
        const old = await idb.openDB('blocked', 1);
        const next = new nowJS.CmIndexDB('blocked', [{ name: 'updated' }], 2);
        const failure = await next.init().catch((err) => err.name);
        old.close();
        await next.init();
        return [failure, next.db.version, next.db.objectStoreNames.contains('updated')];
    });
    assert.deepEqual(result, ['InvalidStateError', 2, true]);
    assert.deepEqual(errors, []);
});
