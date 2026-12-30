'use strict';

const { execFileSync } = require('node:child_process');
const { mkdtempSync, rmSync } = require('node:fs');
const { tmpdir } = require('node:os');
const path = require('node:path');

// 이관 전 동작 비교에만 사용한다. 빌드나 WebJar 리소스 경로에는 복원하지 않는다.
const baseline = '49c943cc6d615f5740deaf8a01ea699794bbb723';
const directory = 'now-cm/now-cm-webui/src/main/resources/META-INF/resources/webjars/nowjs/2.0.0/base';
let base;
module.exports = function classicBase() {
    if (process.env.NOWJS_CLASSIC_BASE) return path.resolve(process.env.NOWJS_CLASSIC_BASE);
    if (base) return base;
    base = extract(baseline, directory);
    return base;
};

// A2UI 전환 직전의 설정에는 과거 WebJar 이후 수정된 검증 규칙과 표시 필드가 포함된다.
module.exports.beforeUnification = () => process.env.NOWJS_INFO_BASE ||
    extract('0d65d52bc11c254228e5cf4108a094699248c1c0', 'now-ui/now-js/src/info');

function extract(commit, folder) {
    const cwd = execFileSync('git', ['rev-parse', '--show-toplevel'], { cwd: __dirname, encoding: 'utf8' }).trim();
    const input = execFileSync('git', ['archive', '--format=tar', commit + ':' + folder], {
        cwd, maxBuffer: 16 * 1024 * 1024,
    });
    const folderPath = mkdtempSync(path.join(tmpdir(), 'nowjs-classic-'));
    process.once('exit', () => rmSync(folderPath, { recursive: true, force: true }));
    execFileSync('tar', ['-xf', '-', '-C', folderPath], { input });
    return folderPath;
}
