'use strict';

const { test } = require('node:test');
const assert = require('node:assert/strict');
const { readFileSync, readdirSync } = require('node:fs');
const { resolve } = require('node:path');
const { pathToFileURL } = require('node:url');
const { startBrowser, base } = require('./nowjs-browser.cjs');

async function script(page, name, body) {
    await page.route('**/' + name, (route) =>
        route.fulfill({ body, contentType: 'text/javascript' }),
    );
    await page.addScriptTag({ url: '/' + name });
}

test('원본 메시지 전체와 Vite 리소스의 값, 배열, 빈 객체, 날짜 함수를 비교한다', async (t) => {
    const { openPage, errors } = await startBrowser(t);
    const page = await openPage();
    const dir = resolve(base, 'locales');
    const files = readdirSync(dir)
        .filter((file) => file.endsWith('.js'))
        .sort();
    const common = ['message_ko.js', 'message_en.js'];
    const source = [...common, ...files.filter((file) => !common.includes(file))]
        .map((file) => readFileSync(resolve(dir, file), 'utf8'))
        .join('\n;\n');
    // 원본의 전역 대입을 격리하고 CSP가 허용한 동일 출처 스크립트로 실행한다.
    await script(
        page,
        'original.js',
        'window.original = (function(window) {\n' +
            source +
            '\nreturn [message_ko, message_en]; })({});',
    );
    const result = await page.evaluate(() => {
        const snapshot = (value) =>
            JSON.parse(
                JSON.stringify(value, (_, v) =>
                    typeof v === 'function' ? ['function', v(1), v(22)] : v,
                ),
            );
        return {
            expected: snapshot(original),
            actual: snapshot([message_ko, message_en]),
            shared: ['ko', 'en'].every(
                (lang) =>
                    i18next.getResourceBundle(lang, 'translation') === window['message_' + lang],
            ),
            violations,
        };
    });
    // 기존 메시지 전체를 유지하며 새로 등록한 필드와 선택 항목도 값까지 비교한다.
    const [ko, en] = result.expected;
    Object.assign(ko.domain.cmsTaxon, { sortOrder: '정렬 순서', nodeDepth: '분류 깊이', fullPath: '전체 경로' });
    Object.assign(en.domain.cmsTaxon, { sortOrder: 'Sort order', nodeDepth: 'Depth', fullPath: 'Full path' });
    Object.assign(ko.enums.gender, { M: '남성', F: '여성' });
    Object.assign(en.enums.gender, { M: 'Male', F: 'Female' });
    Object.assign(ko.common.button, { childAdd: '하위 추가', moreActions: '더보기' });
    Object.assign(en.common.button, { childAdd: 'Add child', moreActions: 'More actions' });
    en.enums.loginStatus = {
        INIT: 'Initial registration', ACTIVE: 'Active', REJECT: 'Rejected',
        OUT: 'Withdrawn', CHANGE_PW: 'Password change required', SLEEPER: 'Dormant',
    };
    Object.assign(ko.common.form, {
        changes: '변경 이력', copied: '복사됨', copyDenied: '복사할 수 없습니다. 값을 선택해 복사해 주세요.', extra: '추가 정보',
        basic: '기본 정보', codeName: '코드명', codeType: '코드 유형', deptId: '부서 ID', deptName: '부서명',
        discard: '저장하지 않은 변경 내용을 버릴까요?', required: '필수 입력',
    });
    Object.assign(en.common.form, {
        changes: 'Change history', copied: 'Copied', copyDenied: 'Select the value to copy it manually.', extra: 'Additional information',
        basic: 'Basic information', codeName: 'Code name', codeType: 'Code type', deptId: 'Department ID',
        deptName: 'Department name', discard: 'Discard unsaved changes?', required: 'Required',
    });
    // 교정한 도메인 표시는 현행 영어 원본과, 그 밖의 리소스는 기존 배포본과 대조한다.
    const directory = resolve(__dirname, '../../../ui/runtime/src/locales');
    for (const file of readdirSync(directory).filter(name => name.endsWith('_en.js')).sort()) {
        const { domain } = (await import(pathToFileURL(resolve(directory, file)))).default;
        for (const [entity, fields] of Object.entries(domain ?? {})) {
            Object.assign(en.domain[entity] ??= {}, fields);
        }
    }
    // 이후 UI 설정이 추가한 호환 키는 과거 메시지 원본과 현재 등록부를 함께 반영한다.
    for (const lang of [ko, en]) {
        Object.assign(lang.enums.subscription, lang === ko
            ? { Y: '구독', N: '해지' }
            : { Y: 'Subscribed', N: 'Unsubscribed' });
    }
    assert.deepEqual(result.actual, result.expected);
    assert.ok(result.shared);
    assert.deepEqual(result.violations, []);
    assert.deepEqual(errors, []);
});

test('언어 선택, HR 검증 재등록, 화면 갱신과 새로고침 후 세션 언어를 확인한다', async (t) => {
    const { openPage, errors } = await startBrowser(t);
    const page = await openPage();
    const first = await page.evaluate(() => {
        document.querySelector('#app').innerHTML =
            '<input id="day-datepicker"><button class="lang-btn" data-lang="en"><b>EN</b></button>' +
            '<span data-i18n="common.button.save"></span><div id="app-content"></div>';
        $('#app').localize();
        window.refreshes = [];
        nowJS.web.refresh = () =>
            refreshes.push(nowJS.info.getInfo('HrUserValidate').messages.userName.required);
        window.snapshot = () => {
            const picker = new nowJS.ui.CmDatePicker('#day', {});
            picker.init();
            const month = picker.uiObject.l10n.months.longhand[0];
            picker.destroy();
            const grid = new nowJS.ui.CmDataTable('#app', { itemsInfo: [] });
            return [
                i18next.language,
                document.querySelector('[data-i18n="common.button.save"]').textContent,
                nowJS.msg('common.file.maxSize', { maxSize: '10MB' }),
                nowJS.info.getInfo('HrUserValidate').messages.userName.required,
                grid.genDatatableInfo().language.search,
                month,
                nowJS.msg('missing.key', 'default'),
            ];
        };
        return snapshot();
    });
    assert.deepEqual(first, [
        'ko',
        '저장',
        '최대:10MB',
        '필수 정보입니다',
        '검색:',
        '1월',
        'default',
    ]);
    await page.click('.lang-btn b');
    assert.deepEqual(await page.evaluate(() => snapshot()), [
        'en',
        'Save',
        'Maximum file size is 10MB.',
        'This field is required.',
        'Search:',
        'January',
        'default',
    ]);
    assert.deepEqual(await page.evaluate(() => refreshes), ['This field is required.']);
    await page.evaluate(() => nowJS.web.changeLanguage('ko'));
    assert.deepEqual(await page.evaluate(() => snapshot()), first);
    assert.deepEqual(await page.evaluate(() => violations), []);
    await page.reload({ waitUntil: 'networkidle' });
    assert.deepEqual(
        await page.evaluate(async () => {
            const initial = i18next.language;
            nowJS.web.refresh = () => {
                throw Error('단독 화면에서 관리자 페이지 요청');
            };
            await nowJS.web.changeLanguage('ko');
            return [initial, nowJS.msg('common.button.save'), violations];
        }),
        ['en', '저장', []],
    );
    assert.deepEqual(errors, []);
});

test('현재 언어를 다시 선택하면 세션에 저장하고 관리자 입력을 유지한다', async (t) => {
    const { openPage, errors } = await startBrowser(t);
    const page = await openPage();
    await page.evaluate(() => {
        document.querySelector('#app').innerHTML =
            '<button class="lang-btn" data-lang="ko"><b>한국어</b></button>' +
            '<div id="app-content"><input value="작성 중"></div>';
        nowJS.web.refresh = () => document.querySelector('#app-content').replaceChildren();
    });

    await page.click('.lang-btn b');
    assert.equal(await page.evaluate(() => sessionStorage.getItem('selectedLang')), 'ko');
    assert.equal(await page.locator('#app-content input').count(), 1);
    assert.equal(await page.inputValue('#app-content input'), '작성 중');
    assert.deepEqual(errors, []);
});

test('관리자 화면 교체 시 가져온 HTML을 번역하고 기존 언어 선택 기준을 유지한다', async (t) => {
    const { openPage, errors } = await startBrowser(t);
    const page = await openPage();
    const requests = [];
    await page.route(page.url(), (route) => {
        requests.push(route.request().method());
        return route.fulfill({
            contentType: 'text/html',
            body:
                '<span data-i18n="domain.hrUser.userName"></span>' +
                '<input data-i18n="[placeholder]common.button.save">',
        });
    });
    await page.evaluate(async () => {
        document.querySelector('#app').innerHTML = '<div id="app-content"></div>';
        await nowJS.web.changeLanguage('en');
    });
    await page.waitForSelector('#app-content input');
    assert.deepEqual(requests, ['POST']);
    assert.equal(await page.textContent('#app-content span'), 'Name');
    assert.equal(await page.getAttribute('#app-content input', 'placeholder'), 'Save');
    assert.equal(await page.getAttribute('html', 'lang'), 'en');
    assert.deepEqual(await page.evaluate(() => violations), []);
    await page.unroute(page.url());
    await page.addInitScript(() =>
        Object.defineProperty(navigator, 'language', { value: 'fr-FR' }),
    );
    await page.reload({ waitUntil: 'networkidle' });
    assert.equal(await page.evaluate(() => i18next.language), 'en');
    assert.equal(await page.textContent('#common-ui-confirm .confirm-btn-close span'), 'Cancel');
    assert.deepEqual(await page.evaluate(() => violations), []);
    assert.deepEqual(errors, []);
});

test('플러그인 없이 기존 pagejs와 공통 UI가 재정의 가능한 web.localize를 공유한다', async (t) => {
    const { openPage, errors } = await startBrowser(t);
    const page = await openPage();
    const result = await page.evaluate(() => {
        const { web } = nowJS;
        const original = web.localize;
        const calls = [];
        web.localize = function (root, options) {
            calls.push(root.id || root.tagName);
            return original.call(this, root, options);
        };

        document.querySelector('#app').innerHTML = `
            <div id="app-content">
                <span data-i18n="common.button.save"></span>
                <input data-i18n="[placeholder]common.button.save;[title]common.button.save">
                <b data-i18n="common.file.maxSize" data-i18n-options='{"maxSize":"12MB"}'></b>
                <i data-i18n="missing.translation">기본값</i>
            </div>`;
        const content = $('#app-content');
        const chain = content.localize() === content;
        const values = [
            content.find('span').text(), content.find('input').attr('placeholder'),
            content.find('input').attr('title'), content.find('b').text(), content.find('i').text(),
        ];
        const detached = $('<span data-i18n="common.file.maxSize"></span><b data-i18n="common.button.save"></b>');
        detached.localize({ maxSize: '5MB' });
        $('body').localize();
        new nowJS.ui.CmRead('#app-content', { itemsInfo: [] }).localize();
        web.pageAjaxSuccess('/next', '<span data-i18n="common.button.save"></span>');
        return {
            plugin: typeof window.jqueryI18next,
            aliases: [$.i18n === window.i18next, $.t('common.button.save')],
            chain, values, detached: detached.text(), calls,
            next: $('#app-content span').text(), violations,
        };
    });
    assert.deepEqual(result, {
        plugin: 'undefined', aliases: [true, '저장'], chain: true,
        values: ['저장', '저장', '저장', '최대:12MB', '기본값'],
        detached: '최대:5MB저장',
        calls: ['app-content', 'SPAN', 'B', 'BODY', 'app-content', 'app-content'],
        next: '저장', violations: [],
    });
    assert.deepEqual(errors, []);
});

test('jQuery가 없는 화면에서도 web.localize는 본문과 지정한 요소를 번역한다', async (t) => {
    const { openPage, errors } = await startBrowser(t);
    const page = await openPage({ standalone: true });
    const result = await page.evaluate(async () => {
        const app = document.querySelector('#app');
        app.innerHTML = '<span data-i18n="common.button.save"></span>';
        const child = app.firstElementChild;
        nowJS.web.localize(child);
        const first = child.textContent;
        child.textContent = '';
        nowJS.web.localize();
        const body = child.textContent;
        await nowJS.web.changeLanguage('en');
        return [typeof window.jQuery, typeof window.jqueryI18next, first, body, child.textContent, violations];
    });
    assert.deepEqual(result, ['undefined', 'undefined', '저장', '저장', 'Save', []]);
    assert.deepEqual(errors, []);
});
