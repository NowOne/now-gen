// 현재 관리자 화면은 서버의 공통 셸과 화면별 선언을 결합한다.
// 실제 렌더링·인증·읽기 전용 동작은 ui/runtime/test/templates.test.ts에서도 검증한다.
import assert from 'node:assert/strict';
import { readdirSync, readFileSync } from 'node:fs';
import { sep } from 'node:path';
import test from 'node:test';

const webui = new URL('../../../ui/components/src/main/resources/', import.meta.url);
const vite = new URL('../../../ui/runtime/', import.meta.url);
const folder = new URL('templates/', webui);
const read = (root, file) => readFileSync(new URL(file, root), 'utf8');
const html = name => read(folder, name + '.html');
const pages = readdirSync(folder, { recursive: true })
    .filter(file => file.endsWith('.html'))
    .map(file => file.split(sep).join('/'));

test('화면마다 하나의 선언이 같은 기본 위젯과 대화상자를 사용한다', () => {
    const screens = JSON.parse(read(vite, 'src/data/screens.json'));
    const templates = JSON.parse(read(vite, 'src/data/templates.json'));
    assert.deepEqual(Object.keys(templates).sort(), screens.map(s => s.route).sort());
    const catalog = JSON.parse(read(vite, '../catalog/a2ui-admin.catalog.json')).pages;
    const server = JSON.parse(read(vite, '../../solutions/admin/src/main/resources/a2ui/a2ui-admin.catalog.json')).pages;
    assert.deepEqual(server, catalog);
    for (const { route, primary, dialogs, widgets: definitions } of screens) {
        const { layout, widgets } = templates[route];
        assert.equal(layout.primary, primary, route);
        assert.deepEqual(layout.dialogs, dialogs, route);
        assert.equal(widgets.filter(w => w.id === primary).length, 1, route);
        assert.deepEqual(catalog[route].layout.dialogs, dialogs, route);
        assert.deepEqual(catalog[route].widgets, widgets, route);
        for (const dialog of dialogs) {
            const { operations, ...definition } = definitions.find(w => w.id === dialog);
            assert.deepEqual(widgets.find(w => w.id === dialog), definition, dialog);
            assert.deepEqual(catalog[route].operations[dialog], operations, dialog);
        }
    }
});

test('WebUI 패키징에서 실행하는 Vite 빌드가 현재 now-js 명령과 일치한다', () => {
    const gradle = read(webui, '../../../nowjs-vite.gradle');
    const { scripts } = JSON.parse(read(vite, 'package.json'));
    const builds = [...gradle.matchAll(/'((?:build|codegen):[\w-]+)'/g)].map(match => match[1]);
    assert.ok(builds.includes('build:nowjs'));
    for (const name of builds) assert.ok(scripts[name], name);
});

test('로그인과 비밀번호 변경 양식에 인증 모듈이 사용하는 입력과 제출 대상이 있다', () => {
    for (const name of ['admin/loginForm', 'cm/loginForm', 'admin/adminLoginForm', 'admin/changePasswordForm']) {
        const page = html(name);
        assert.match(page, /<form\b[^>]*method="POST"/i, name);
        assert.match(page, /type="password"[^>]*id="input-password"/, name);
        assert.match(page, /id="input-password-enc"/, name);
        if (name === 'admin/changePasswordForm') {
            assert.match(page, /id="input-new-password-enc"/);
            assert.match(page, /id="input-confirm-password"/);
        } else {
            assert.match(page, /id="signin-form"/, name);
            assert.match(page, /data-signin-submit/, name);
        }
    }
});

test('관리자 화면은 선택 앱이나 표본 템플릿 없이 기본 본문을 로딩한다', () => {
    for (const file of pages) {
        const content = read(folder, file);
        assert.doesNotMatch(content, /ui\/cmTpl\b|data-pagejs|\/cm\.cms\.js\b/, file);
        assert.doesNotMatch(content, /param\.nowJs(App|Sample)|~\{(nowjs-app|vite)\/department-users/, file);
    }
    assert.match(html('a2ui/admin'), /th:data-view="\$\{a2uiView\}"/);
});

const bundles = {
    'a2ui/admin': ['nowjs'],
    'admin/loginForm': ['auth'],
    'admin/adminLoginForm': ['auth'],
    'cm/loginForm': ['auth'],
    'admin/changePasswordForm': ['auth'],
    'admin/loginProcess': ['pages'],
    'sso/loginProcess': ['pages'],
    'fragments/adminlayout': ['pages'],
    'fragments/a2ui-classic': ['pages'],
    'fragments/layout': ['pages'],
    'fragments/layoutEmpty': ['pages'],
};

test('서버 화면마다 지정된 스타일을 한 번씩 불러온다', () => {
    for (const file of pages) {
        const names = [...read(folder, file).matchAll(/\/dist\/vite\/([\w-]+)\.min\.css\(/g)].map(m => m[1]);
        assert.deepEqual(names, bundles[file.slice(0, -5)] ?? [], file);
    }
    for (const name of Object.keys(bundles)) assert.ok(html(name).length, name);
});

test('필요한 모듈 스크립트만 중복 없이 읽고 레이아웃에 인증 진입점을 유지한다', () => {
    for (const file of pages) {
        const name = file.slice(0, -5);
        const tags = [...html(name).matchAll(/<script\b[^>]*\/dist\/vite\/([\w-]+)\.min\.js\([^>]*>/g)];
        const expected = name.endsWith('/loginProcess') ? [] : [...(bundles[name] ?? [])];
        if (['fragments/layout', 'fragments/layoutEmpty'].includes(name)) expected.push('auth');
        assert.deepEqual(tags.map(m => m[1]).sort(), expected.sort(), file);
        for (const [tag] of tags) assert.match(tag, /type="module"/, file);
    }
});

test('공통 UI는 동적 코드 실행과 과거 전역 스크립트 없이 렌더링한다', () => {
    const legacy = /admin-?lte|bootstrap(?:\.min)?\.(?:js|css)|\/webjars\/(?:jquery|bootstrap)\/|mustache\.min\.js|cm\.ui\.common\.js/i;
    for (const file of pages) assert.doesNotMatch(read(folder, file), legacy, file);
    assert.doesNotMatch(read(vite, 'index.html'), legacy);
    for (const file of readdirSync(new URL('src/', vite), { recursive: true })) {
        if (!/\.(tsx?|css)$/.test(file)) continue;
        const source = read(vite, 'src/' + file);
        assert.doesNotMatch(source, legacy, file);
        assert.doesNotMatch(source, /\beval\s*\(|new Function\s*\(|dangerouslySetInnerHTML/, file);
    }
});

test('회사 상세보기의 읽기 전용 속성을 공통 화면에 전달한다', () => {
    assert.match(html('a2ui/admin'), /th:data-read-only="\$\{a2uiReadOnly == true\}"/);
    assert.match(read(vite, 'src/Panel.tsx'), /const canWrite\s*=\s*!readonly/);
});
