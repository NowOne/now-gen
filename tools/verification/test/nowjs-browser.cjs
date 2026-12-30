'use strict';

const { execFileSync } = require('node:child_process');
const { globSync, readFileSync } = require('node:fs');
const { homedir } = require('node:os');
const { createRequire } = require('node:module');
const { resolve } = require('node:path');
const { pathToFileURL } = require('node:url');
const { chromium } = require('playwright-core');
const { after } = require('node:test');

const root = resolve(__dirname, '../../../ui/runtime');
const classicBase = require('./nowjs-classic.cjs');
const webjarBase = resolve(root, '../../ui/components/src/main/resources/META-INF/resources/webjars/nowjs/2.0.0/base');
const local = createRequire(resolve(root, 'package.json'));

// 실제 관리자 서버에서 제공하는 WebJar를 사용한다. 독립 실행 테스트에는 주입하지 않는다.
const legacyScripts = '<script src="/jquery.js"></script>';
const legacyAdapter = '<link data-nowjs-script href="/now.jquery.compat.js">';
const jars = new Map();

function webjar(name, version, path) {
    if (!jars.has(name)) {
        const cache = process.env.GRADLE_USER_HOME || resolve(homedir(), '.gradle');
        const cwd = resolve(cache, 'caches/modules-2/files-2.1/org.webjars.npm', name, version);
        const [jar] = globSync('*/' + name + '-' + version + '.jar', { cwd });
        if (!jar) throw new Error('관리자 서버의 WebJar가 필요합니다: ' + name);
        const file = 'META-INF/resources/webjars/' + name + '/' + version + '/' + path;
        const args = [resolve(cwd, jar), file];
        const bytes = process.platform === 'win32'
            ? execFileSync('tar', ['-xOf', ...args])
            : execFileSync('unzip', ['-p', ...args]);
        jars.set(name, bytes);
    }
    return jars.get(name);
}

async function serveLegacy(page) {
    const contentType = 'text/javascript';
    await page.route('**/jquery.js', (route) =>
        route.fulfill({ contentType, body: webjar('jquery', '4.0.0', 'dist/jquery.min.js') }));
    await page.route('**/now.jquery.compat.js', (route) =>
        route.fulfill({ contentType, path: resolve(webjarBase, 'js/now.jquery.compat.js') }));
}

// 실제 HTTP 문서에서 실행해야 Chrome의 다른 로컬 포트 전송 검사도 유지된다.
function serveLegacyDocument(server) {
    server.middlewares.use('/legacy.html', (_request, response) => {
        const index = resolve(root, process.env.NOWJS_PREVIEW ? previewDir : '.', 'index.html');
        response.setHeader('Content-Type', 'text/html; charset=utf-8');
        response.setHeader('Content-Security-Policy', "script-src 'self'");
        response.end(readFileSync(index, 'utf8').replace('<head>', '<head>' + legacyScripts));
    });
}

const previewDir = process.env.NOWJS_PREVIEW_DIR || 'dist';

// 실행 모드별 서버와 Chrome만 공유한다. 테스트별 쿠키, 저장소, 요청과 이벤트는 새 컨텍스트가 소유한다.
let runtime;
async function launch() {
    const { createServer, preview } = await import(pathToFileURL(local.resolve('vite')));
    const serverOptions = {
        host: '127.0.0.1',
        port: 0,
        headers: { 'Content-Security-Policy': "script-src 'self'" },
    };
    const plugins = [{
        name: 'nowjs-legacy-test',
        configureServer: serveLegacyDocument,
        configurePreviewServer: serveLegacyDocument,
    }];
    const site = process.env.NOWJS_PREVIEW
        ? await preview({ root, plugins, build: { outDir: previewDir }, preview: serverOptions })
        : await createServer({ root, plugins, server: serverOptions });
    try {
        if (!process.env.NOWJS_PREVIEW) await site.listen();
        const browser = await chromium.launch({ executablePath: process.env.CHROME_PATH, headless: true });
        return { site, browser };
    } catch (error) {
        await site.close();
        throw error;
    }
}

after(async () => {
    if (!runtime) return;
    const { site, browser } = await runtime;
    try {
        await browser.close();
    } finally {
        await site.close();
    }
});

async function startBrowser(t) {
    const { site, browser } = await (runtime ??= launch());
    const contexts = [];
    t.after(() => Promise.all(contexts.map(context => context.close())));
    const errors = [];
    async function openPage({ standalone = false } = {}) {
        const context = await browser.newContext({ locale: 'ko-KR' });
        contexts.push(context);
        const page = await context.newPage();
        page.setDefaultTimeout(6000);
        page.on('pageerror', (error) => errors.push(error.stack || error.message));
        await page.addInitScript(() => {
            window.violations = [];
            document.addEventListener('securitypolicyviolation', (e) =>
                window.violations.push(e.blockedURI),
            );
        });
        const url = site.resolvedUrls.local[0];
        if (!standalone) await serveLegacy(page);
        await page.goto(standalone ? url : url + 'legacy.html', { waitUntil: 'networkidle' });
        if (!standalone) await page.addScriptTag({ url: '/now.jquery.compat.js' });

        return page;
    }
    return { openPage, errors };
}

module.exports = { startBrowser, get base() { return classicBase(); }, root, legacyScripts, legacyAdapter };
