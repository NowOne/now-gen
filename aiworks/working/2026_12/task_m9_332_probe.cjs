'use strict';

const assert = require('node:assert/strict');
const fs = require('node:fs/promises');
const path = require('node:path');
const { chromium } = require('playwright-core');

const [, , mode, origin, output] = process.argv;
const contextPath = process.env.NOWJS_TEST_CONTEXT_PATH ?? '';
assert.equal(mode, 'jar');
assert.match(origin, /^http:\/\/127\.0\.0\.1:\d+$/);
const base = origin + contextPath;
const evidence = { result: 'FAIL', steps: [] };
const contents = Buffer.from('M9 isolated Uppy fixture');

async function run() {
    const browser = await chromium.launch({ executablePath: process.env.CHROME_PATH, headless: true });
    const page = await browser.newPage({ viewport: { width: 390, height: 844 } });
    try {
        page.on('pageerror', error => console.log('browser error', error.name, error.message));
        page.on('console', message => { if (message.type() === 'error' && /Uppy|cancel/i.test(message.text())) console.log('upload console', message.text().slice(0, 180)); });
        page.on('response', response => { if (response.url().includes('/api/attach')) console.log('attachment HTTP', response.status()); });
        await page.goto(base + '/adm');
        const login = page.locator('#signin-form');
        await login.locator('input[type=text]').fill(process.env.A2UI_TEST_LOGIN);
        await login.locator('input[type=password]').fill(process.env.A2UI_TEST_PASSWORD);
        await login.locator('[type=submit]').first().click();
        await page.waitForURL(url => url.pathname.replace(/\/$/, '') === contextPath + '/adm');
        if (process.env.NOWJS_M9_UI25D_SAMPLES === 'true') {
            await page.setViewportSize({ width: 1280, height: 720 });
            const scenePage = base + '/page/ui25d-test?runtime=';
            const canvas = page.locator('#spatial-page canvas');
            await page.goto(base + '/page/ui25d-test');
            await page.waitForFunction(() => Boolean(window.ui25dStage0));
            const lifecycle = await page.evaluate(() => window.ui25dStage0.verifyLifecycle());
            assert.equal(lifecycle.cycles, 20);
            assert.equal(lifecycle.maxActiveInput, 1);
            assert.deepEqual(lifecycle.failed.map(item => item.mode), ['prepare', 'activate', 'cancel']);
            assert.equal(lifecycle.timeouts, 1);
            assert.deepEqual(lifecycle.residual, { activeInput: 0, listeners: 0, timers: 0, dom: 0, leases: 0, texture: false });
            assert.equal(lifecycle.restoredFocus, true);
            evidence.steps.push('Stage0 실제 전환 20회·실패 복구·자원 잔여 0');
            const markerResource = /\/samples\/marker\.svg(?:\?.*)?$/;
            let rejectedAssets = 0;
            await page.route(markerResource, route => { rejectedAssets++; return route.abort('failed'); });
            await page.goto(scenePage + 'stage1');
            await page.locator('#ui25d-stage1-status').getByText('Scene을 처리하지 못했습니다.').waitFor();
            assert.ok(rejectedAssets > 0);
            await page.unroute(markerResource);
            await page.goto(scenePage + 'stage1');
            await page.locator('#spatial-page[data-ui25d-scene="stage1-sample"]').waitFor();
            await canvas.waitFor();
            await page.locator('#ui25d-stage1-close').click();
            await canvas.waitFor({ state: 'detached' });
            evidence.steps.push('Stage1 실패 자산 요청·새 진입·canvas 해제');

            await page.goto(scenePage + 'stage2');
            await page.locator('#spatial-page[data-ui25d-scene="stage2-sample"]').waitFor();
            await page.locator('#ui25d-stage2-direct').click();
            await page.locator('#ui25d-stage2-stop').click();
            await page.locator('#ui25d-stage2-path').click();
            await page.locator('#ui25d-stage2-close').click();
            await canvas.waitFor({ state: 'detached' });
            evidence.steps.push('Stage2 캐릭터 자산·이동 명령·정지·종료');

            await page.goto(scenePage + 'stage3');
            await page.locator('#ui25d-stage3-status').getByText(/stage3-main/).waitFor();
            const rect = await canvas.boundingBox();
            assert.ok(rect);
            await page.mouse.click(rect.x + 320 * rect.width / 640, rect.y + 136 * rect.height / 360);
            await page.locator('#ui25d-stage3-status').getByText('stage-marker: completed').waitFor();
            await page.locator('dialog[open]').waitFor();
            assert.equal(await page.locator('#ui25d-stage3-status').getAttribute('data-summary'), '안내 표지');
            await page.keyboard.press('Escape');
            await page.locator('dialog[open]').waitFor({ state: 'detached' });
            await page.locator('#ui25d-stage3-close').click();
            await canvas.waitFor({ state: 'detached' });
            evidence.steps.push('Stage3 기존 실제 클릭·Registry·등록 업무창·종료');

            await page.goto(scenePage + 'stage4');
            await page.locator('#ui25d-stage4-status').getByText(/stage4-home/).waitFor();
            await page.locator('[data-camera-command="in"]').click();
            await page.locator('[data-camera-command="reset"]').click();
            await page.locator('[data-camera-command="close"]').click();
            await canvas.waitFor({ state: 'detached' });
            evidence.steps.push('Stage4 기업 안내 렌더·카메라·종료');

            await page.goto(scenePage + 'stage5');
            await page.locator('#ui25d-stage5-status').getByText('구성: stage5-main').waitFor();
            await page.locator('[data-stage5-scene="stage5-alt"]').click();
            await page.locator('#ui25d-stage5-status').getByText('구성: stage5-alt').waitFor();
            assert.equal(await page.evaluate(() => window.ui25dStage5.error), null);
            evidence.steps.push('Stage5 Preset/Plugin 표본 전환');

            const raw = await page.request.get(base + '/adm/api/ui25d/scenes/stage7/raw');
            assert.equal(raw.status(), 200);
            assert.ok((await raw.json()).objects.length > 0);
            evidence.steps.push('Stage7 서버 작성 원본 표본 조회');
            await page.goto(base + '/page/ui25d-editor');
            await page.locator('[data-editor-status]').getByText('Scene 편집 준비 완료').waitFor();
            await page.locator('[data-editor-canvas] canvas').waitFor();
            await page.locator('[data-editor-palette] button').first().click();
            assert.notEqual(await page.locator('[data-editor-selection]').textContent(), '선택 없음');
            evidence.steps.push('Stage8 기존 실제 편집기 진입·사물 편집');

            // 기존 Stage9에는 공개 페이지 매핑이 없으므로 실제 서버 원본과 WebJar 생성기 모듈을 사용한다.
            const rawStage9 = await page.request.get(base + '/adm/api/ui25d/scenes/stage9');
            assert.equal(rawStage9.status(), 200);
            const initial = await rawStage9.json();
            const generated = await page.evaluate(async ({ moduleUrl, initial }) => {
                const { CmAiGenerator } = await import(moduleUrl);
                return new CmAiGenerator().draft({ instruction: 'move object stage-marker x3 y4', sceneJson: JSON.stringify(initial) });
            }, { moduleUrl: base + '/webjars/nowjs/2.0.0/base/ui25d/ai/cm.ai.generator.js', initial });
            assert.equal(generated.status, 'valid');
            assert.deepEqual(JSON.parse(generated.sceneJson).objects.find(item => item.id === 'stage-marker').transform, { x: 3, y: 4, z: 0 });
            evidence.steps.push('Stage9 실제 JAR 원본 API·브라우저 생성기 모듈 검증');

            await page.goto(base + '/adm/ui25d/stage10');
            const status = page.locator('[data-multiplayer-status]');
            await page.locator('[data-multiplayer-connect]').click();
            await status.getByText('연결됨', { exact: true }).waitFor();
            assert.ok(JSON.parse(await page.locator('[data-multiplayer-snapshot]').textContent()).generation);
            await page.locator('[data-multiplayer-leave]').click();
            await status.getByText('이탈함', { exact: true }).waitFor();
            assert.equal(await page.locator('[data-multiplayer-snapshot]').textContent(), '');
            await page.locator('[data-multiplayer-connect]').click();
            await status.getByText('연결됨', { exact: true }).waitFor();
            await page.locator('[data-multiplayer-leave]').click();
            await status.getByText('이탈함', { exact: true }).waitFor();
            evidence.steps.push('Stage10 실제 서버 협업 참가·이탈·재연결');
            evidence.result = 'PASS';
            return;
        }
        if (process.env.NOWJS_M9_STAGE6_LEGACY === 'true') {
            await page.setViewportSize({ width: 1280, height: 720 });
            await page.goto(base + '/page/ui25d-test?runtime=stage6');
            await page.locator('#spatial-page canvas').waitFor();
            await page.waitForFunction(() => window.ui25dStage6?.spineReady === true);
            assert.equal(await page.locator('#ui25d-stage6-unavailable').count(), 0);
            assert.equal(await page.evaluate(() => window.ui25dStage6.animation), 'idle');
            for (const suffix of ['vendor/spine-phaser-v4.min.js', 'spineboy/spineboy.png']) {
                assert.equal((await page.request.get(base + '/webjars/nowjs/2.0.0/base/ui25d/samples/' + suffix)).status(), 200);
            }
            evidence.steps.push('기존 JAR Stage 6 Spine 실제 로드·idle 애니메이션·자산 접근 보존');
            evidence.result = 'PASS';
            return;
        }
        await page.goto(base + '/adm/hr-dept-user?nowJsApp=true');
        await page.locator('#nowjs-department-users').waitFor();
        assert.equal(await page.evaluate(() => performance.getEntriesByType('resource')
            .filter(entry => /(?:attachment-page|file-manager|cms-editor|scene-adapter)-/.test(entry.name)).length), 0);
        evidence.steps.push('일반 화면 첨부·파일·CMS 편집·UI25D 청크 미로드');

        await page.goto(base + '/adm/flm-attach?nowJsApp=true');
        const root = page.locator('#nowjs-department-users');
        await root.locator('.uppy-Dashboard').waitFor();
        assert.ok(await page.evaluate(() => performance.getEntriesByType('resource')
            .some(entry => entry.name.includes('attachment-page-'))));
        evidence.steps.push('첨부 선택 화면 Uppy 지연 연결');
        const fileInput = root.locator('input[type=file]').first();
        await fileInput.setInputFiles({ name: 'm9-fixture.txt', mimeType: 'text/plain', buffer: contents });
        const uploadButton = root.locator('.uppy-StatusBar-actionBtn--upload');
        let firstReceipt;
        await page.route('**/api/attach', async route => {
            const response = await route.fetch();
            console.log('interrupted upload reached server', response.status());
            assert.equal(response.status(), 201);
            firstReceipt = await response.json();
            await route.abort('failed');
        }, { times: 1 });
        const repeated = page.waitForResponse(response => response.url() === base + '/api/attach' && response.status() === 201);
        await uploadButton.click();
        const receipt = await (await repeated).json();
        assert.ok(firstReceipt?.itemOid);
        assert.deepEqual(receipt, firstReceipt);
        const row = root.locator(`[data-upload-item="${receipt.itemOid}"]`);
        await row.waitFor();
        evidence.steps.push('실제 전송 응답 유실 후 Uppy 재시도 동일 ID');
        const fileUrl = base + '/api/attach/download/' + receipt.itemOid;
        const download = await page.request.get(fileUrl);
        assert.equal(download.status(), 200);
        assert.deepEqual(await download.body(), contents);
        evidence.steps.push('격리 서버 다운로드 원본 일치');

        const cancellation = page.waitForResponse(response => new URL(response.url()).pathname === contextPath + '/api/upload/' + receipt.itemOid
            && response.request().method() === 'DELETE');
        await root.locator('.uppy-Dashboard-Item-action--remove').first().click();
        assert.equal((await cancellation).status(), 200);
        await row.waitFor({ state: 'detached' });
        assert.equal((await page.request.get(fileUrl)).status(), 403);
        evidence.steps.push('TEMP 취소 및 이전 다운로드 주소 차단');
        await page.goto(base + '/adm/hr-dept-user?nowJsApp=true');
        await page.goto(base + '/adm/flm-attach?nowJsApp=true');
        await root.locator('.uppy-Dashboard').waitFor();
        assert.equal(await root.locator('[data-upload-item]').count(), 0);
        evidence.steps.push('종료 후 재진입 초기 상태');
        if (process.env.NOWJS_M9_CANCEL_RECOVERY === 'true') {
            const uploadPath = '**/api/attach';
            const attachmentPage = base + '/adm/flm-attach?nowJsApp=true';
            const getPending = () => page.evaluate(() => Object.keys(sessionStorage)
                .filter(key => key.startsWith('nowjs:flm:pending:'))
                .flatMap(key => JSON.parse(sessionStorage.getItem(key))));
            const uploadFixture = name => fileInput.setInputFiles({ name, mimeType: 'text/plain', buffer: contents });
            const cancelButton = root.locator('[data-attachment-pending-cancel]');
            const deleteResponse = itemOid => page.waitForResponse(response =>
                new URL(response.url()).pathname === contextPath + '/api/upload/' + itemOid
                && response.request().method() === 'DELETE');
            const oldDownload = itemOid => page.request.get(base + '/api/attach/download/' + itemOid);
            function deferred() {
                let resolve;
                const promise = new Promise(done => { resolve = done; });
                return { promise, resolve };
            }
            const stored = deferred();
            const heldResponse = deferred();
            await page.route(uploadPath, async route => {
                const response = await route.fetch();
                assert.equal(response.status(), 201);
                stored.resolve(await response.json());
                await heldResponse.promise;
                await route.abort('failed').catch(() => {});
            }, { times: 1 });
            await uploadFixture('m9-cancel-unacknowledged.txt');
            await uploadButton.click();
            const unacknowledged = await stored.promise;
            assert.ok((await getPending()).some(item => item.itemOid === unacknowledged.itemOid));
            assert.equal((await oldDownload(unacknowledged.itemOid)).status(), 200);
            const cancelledPromise = deleteResponse(unacknowledged.itemOid);
            const [cancelled] = await Promise.all([cancelledPromise, (async () => { await cancelButton.click(); heldResponse.resolve(); })()]);
            assert.equal(cancelled.status(), 200);
            assert.equal((await oldDownload(unacknowledged.itemOid)).status(), 403);
            await page.waitForFunction(itemOid => !Object.keys(sessionStorage)
                .filter(key => key.startsWith('nowjs:flm:pending:'))
                .some(key => JSON.parse(sessionStorage.getItem(key)).some(item => item.itemOid === itemOid)), unacknowledged.itemOid);
            evidence.steps.push('응답 미수신 실제 저장 항목의 알려진 ID 취소·다운로드 차단');

            const waiting = deferred();
            const releaseUpload = deferred();
            await page.route(uploadPath, async route => {
                waiting.resolve();
                await releaseUpload.promise;
                await route.abort('failed').catch(() => {});
            }, { times: 1 });
            await uploadFixture('m9-cancel-before-storage.txt');
            await uploadButton.click();
            await waiting.promise;
            const [reserved] = await getPending();
            assert.ok(reserved?.fileOid && reserved.itemOid);
            const [earlyCancelled] = await Promise.all([deleteResponse(reserved.itemOid), (async () => { await cancelButton.click(); releaseUpload.resolve(); })()]);
            assert.equal(earlyCancelled.status(), 200);
            const proof = await (await page.request.get(base + '/adm/api/session?page=flm-attach')).json();
            const lateUpload = await page.request.post(base + '/api/attach', {
                headers: { [proof.csrfHeader]: proof.csrfToken },
                multipart: { fileOid: reserved.fileOid, tempId: reserved.itemOid,
                    file: { name: 'm9-cancel-before-storage.txt', mimeType: 'text/plain', buffer: contents } },
            });
            assert.ok(lateUpload.status() >= 400, `취소 뒤 늦은 POST ${lateUpload.status()}`);
            assert.equal((await oldDownload(reserved.itemOid)).status(), 403);
            evidence.steps.push('실 저장 전 취소 예약 성공·같은 ID의 늦은 POST 및 다운로드 거부');

            const exitStored = deferred();
            const exitHeld = deferred();
            await page.route(uploadPath, async route => {
                const response = await route.fetch();
                assert.equal(response.status(), 201);
                exitStored.resolve(await response.json());
                await exitHeld.promise;
                await route.abort('failed').catch(() => {});
            }, { times: 1 });
            await uploadFixture('m9-exit-unacknowledged.txt');
            await uploadButton.click();
            const exitReceipt = await exitStored.promise;
            const interruptedDelete = url => url.pathname === contextPath + '/api/upload/' + exitReceipt.itemOid;
            await page.route(interruptedDelete, route => route.abort('failed'));
            await page.goto(base + '/adm/hr-dept-user?nowJsApp=true');
            exitHeld.resolve();
            assert.ok((await getPending()).some(item => item.itemOid === exitReceipt.itemOid));
            assert.equal((await oldDownload(exitReceipt.itemOid)).status(), 200);
            await page.unroute(interruptedDelete);
            await page.goto(attachmentPage);
            await root.locator('.uppy-Dashboard').waitFor();
            await root.getByText(/임시 첨부 정리 완료|Temporary attachment cleanup complete/).waitFor();
            assert.equal((await oldDownload(exitReceipt.itemOid)).status(), 403);
            assert.ok(!(await getPending()).some(item => item.itemOid === exitReceipt.itemOid));
            assert.equal(await root.locator('[data-attachment-recovery]').isVisible(), false);
            evidence.steps.push('이탈 직전 응답·정리 요청 유실 후 재진입 ID 복구와 실제 정리');
        }

        if (process.env.NOWJS_M9_FILE_MANAGER === 'true') {
            const proofResponse = await page.request.get(base + '/adm/api/session?page=flm-file-manager');
            assert.equal(proofResponse.status(), 200);
            const proof = await proofResponse.json();
            const csrf = { [proof.csrfHeader]: proof.csrfToken };
            const fileResponse = await page.request.post(base + '/api/upload', {
                headers: csrf,
                multipart: { folderOid: 'm9FixtureFolder', file: { name: 'm9-normal.txt', mimeType: 'text/plain', buffer: contents } },
            });
            assert.equal(fileResponse.status(), 201);
            const saved = await fileResponse.json();
            assert.ok(saved.fileOid && saved.itemOid);
            await page.goto(base + '/adm/flm-file-manager?nowJsApp=true');
            const manager = page.locator('#nowjs-department-users');
            const selectedFolder = manager.locator('[data-file-folder]');
            await selectedFolder.locator('option[value=m9FixtureFolder]').waitFor({ state: 'attached' });
            await selectedFolder.selectOption('m9FixtureFolder');
            const fileRow = manager.locator(`[data-file-oid="${saved.fileOid}"]`);
            await fileRow.click();
            await manager.locator('[data-file-action=download]').waitFor();
            const downloadUrl = base + '/api/files/download/' + saved.fileOid;
            const normalDownload = await page.request.get(downloadUrl);
            assert.equal(normalDownload.status(), 200);
            assert.deepEqual(await normalDownload.body(), contents);
            const meta = await page.request.get(base + '/api/files/meta/' + saved.fileOid);
            assert.equal(meta.status(), 200);
            assert.equal((await meta.json()).itemOid, saved.itemOid);
            const gql = (query, variables) => page.request.post(base + '/graphql', { headers: csrf, data: { query, variables } });
            const item = await gql('query($id:String!){flmFileItem{get(oid:$id){oid fileOid versionNo}}}', { id: saved.itemOid });
            assert.deepEqual((await item.json()).data.flmFileItem.get, { oid: saved.itemOid, fileOid: saved.fileOid, versionNo: 1 });
            evidence.steps.push('실제 일반 파일 업로드·폴더 선택·목록 상세·버전과 항목 계약');
            const changeOwner = 'mutation($input:FlmFileFolderInput!){flmFileFolder{edit(input:$input){oid ownerOid}}}';
            const denied = await gql(changeOwner, { input: { oid: 'm9FixtureFolder', ownerOid: 'e2eCompanyB' } });
            assert.equal((await denied.json()).data.flmFileFolder.edit.ownerOid, 'e2eCompanyB');
            try {
                for (const url of [downloadUrl, base + '/api/files/view/' + saved.fileOid,
                    base + '/api/files/thumb/' + saved.fileOid, base + '/api/files/meta/' + saved.fileOid,
                    base + '/api/files/list?folderOid=m9FixtureFolder']) {
                    assert.equal((await page.request.get(url)).status(), 403);
                }
                const visibleFolders = await (await page.request.get(base + '/api/files/folders')).json();
                assert.ok(!visibleFolders.some(folder => folder.oid === 'm9FixtureFolder'));
                await page.evaluate(() => window.dispatchEvent(new Event('focus')));
                await manager.locator('[data-file-action=download]').waitFor({ state: 'detached' });
                evidence.steps.push('소유권 회수 후 원본·미리보기·썸네일·목록·상세 기존 주소 403');
            } finally {
                const restored = await gql(changeOwner, { input: { oid: 'm9FixtureFolder', ownerOid: proof.owner.split(':')[0] } });
                assert.equal((await restored.json()).data.flmFileFolder.edit.ownerOid, proof.owner.split(':')[0]);
            }
            assert.equal((await page.request.get(downloadUrl)).status(), 200);
            evidence.steps.push('소유권 복구 후 원래 파일 보존');
        }
        if (process.env.NOWJS_M9_CMS_EDITOR === 'true') {
            const cmsUrl = base + '/adm/cms-content?nowJsApp=true';
            const stagedBody = '<p>M9 원문 <strong>보존</strong></p>\n<p>두 번째 문단</p>';
            async function openEditor(contentId = 'e2eNotice') {
                await page.goto(cmsUrl);
                const host = page.locator('#nowjs-department-users');
                await host.locator(`[data-management-grid] tbody tr[data-oid="${contentId}"]`).click();
                await host.locator('[data-cms-edit-body]').click();
                await host.locator('[data-cms-body]').waitFor();
                await page.waitForFunction(() => !document.querySelector('[data-cms-body]')?.disabled);
                return host;
            }
            let cms = await openEditor();
            let input = cms.locator('[data-cms-body]');
            assert.equal(await input.inputValue(), '<p>초안</p>');
            const unsafe = '<p>allowed <b>bold</b></p><script>window.__m9Executed=1</script><img src=x onerror="window.__m9Executed=1"><a href="javascript:alert(1)">link</a>';
            await input.fill(unsafe);
            const preview = cms.locator('[data-cms-body-preview]');
            assert.equal(await input.inputValue(), unsafe);
            assert.equal(await preview.locator('script,img,[href],[onerror]').count(), 0);
            assert.equal(await preview.locator('b').textContent(), 'bold');
            assert.equal(await page.evaluate(() => window.__m9Executed), undefined);
            evidence.steps.push('CMS HTML 원문 보존과 금지 표시 요소 정화');
            await input.fill(stagedBody);
            await cms.locator('[data-cms-close-body]').click();
            await page.goto(base + '/adm/hr-dept-user?nowJsApp=true');
            cms = await openEditor();
            input = cms.locator('[data-cms-body]');
            assert.equal(await input.inputValue(), stagedBody);
            evidence.steps.push('CMS 입력 중 종료 및 재진입 원문 복구');

            const proof = await (await page.request.get(base + '/adm/api/session?page=cms-content')).json();
            const graphql = (query, variables) => page.request.post(base + '/graphql', {
                headers: { [proof.csrfHeader]: proof.csrfToken }, data: { query, variables },
            });
            const concurrent = await graphql('mutation($input:CmsContentInput!){cmsContent{edit(input:$input){oid draftRevOid}}}', {
                input: { oid: 'e2eNotice', cntType: 'POST', cntTitle: 'Concurrent M9', bodyFormat: 'HTML', cntBody: '<p>concurrent</p>', draftRevOid: 'e2eDraft' },
            });
            const concurrentData = await concurrent.json();
            assert.ok(concurrentData.data?.cmsContent?.edit?.draftRevOid);
            await cms.locator('[data-cms-save-body]').click();
            await cms.locator('[data-cms-editor-status]').getByText(/리비전이 변경되었습니다|Revision changed/).waitFor();
            assert.equal(await input.inputValue(), stagedBody);
            assert.equal(await cms.locator('[data-cms-latest-body]').textContent(), '<p>concurrent</p>');
            assert.equal(await cms.locator('[data-cms-save-body]').isDisabled(), true);
            evidence.steps.push('CMS Revision 충돌 입력 보존 및 최신본 비교');
            await cms.locator('[data-cms-rebase-body]').click();
            await cms.locator('[data-cms-save-body]').click();
            await cms.locator('[data-cms-editor-status]').getByText(/본문 저장 완료|Body saved/).waitFor();
            const current = await (await graphql('query{cmsContent{get(oid:"e2eNotice"){oid draftRevOid liveRevOid cntBody}}}')).json();
            assert.equal(current.data.cmsContent.get.cntBody, stagedBody);
            assert.equal(current.data.cmsContent.get.liveRevOid, 'e2eLive');
            evidence.steps.push('CMS 원문 저장 왕복과 공개 Revision 보존');
            for (const [format, original, updated] of [
                ['MARKDOWN', '# Markdown\n\nOriginal', '# Markdown\n\n**수정** <img src=x onerror=alert(1)>'],
                ['JSON', '{"value":"original"}', '{\n  "value": "수정"\n}'],
                ['TEXT', 'original', '문자열 <b>그대로</b>\n두 번째 줄'],
            ]) {
                const created = await (await graphql('mutation($input:CmsContentInput!){cmsContent{add(input:$input){oid draftRevOid}}}', {
                    input: { cntType: 'POST', cntTitle: `M9 ${format}`, bodyFormat: format, cntBody: original },
                })).json();
                const id = created.data?.cmsContent?.add?.oid;
                assert.ok(id, `${format} 콘텐츠 생성 확인`);
                const host = await openEditor(id);
                const editor = host.locator('[data-cms-body]');
                assert.equal(await editor.inputValue(), original);
                await editor.fill(updated);
                if (format === 'MARKDOWN') {
                    const rendered = host.locator('[data-cms-body-preview]');
                    assert.equal(await rendered.locator('h1').textContent(), 'Markdown');
                    assert.equal(await rendered.locator('strong').textContent(), '수정');
                    assert.equal(await rendered.locator('img').count(), 0);
                    assert.equal(await editor.inputValue(), updated);
                }
                await host.locator('[data-cms-save-body]').click();
                await host.getByText(/본문 저장 완료|Body saved/, { exact: true }).waitFor();
                const result = await (await graphql('query($oid:String!){cmsContent{get(oid:$oid){bodyFormat cntBody}}}', { oid: id })).json();
                assert.deepEqual(result.data.cmsContent.get, { bodyFormat: format, cntBody: updated });
                evidence.steps.push(`CMS ${format} 원문 왕복`);
            }
        }
        if (process.env.NOWJS_M9_UI25D === 'true') {
            await page.setViewportSize({ width: 1280, height: 800 });
            const queries = [];
            page.on('request', request => {
                if (request.url().includes('/adm/api/ui25d/queries/')) queries.push(new URL(request.url()));
            });
            const sceneUrl = base + '/page/ui25d-test?runtime=stage3';
            const canvas = page.locator('#spatial-page canvas');
            await page.goto(sceneUrl);
            await page.locator('#ui25d-stage3-status').getByText(/stage3-main/).waitFor();
            await canvas.waitFor();
            await page.locator('#ui25d-stage3-close').click();
            await canvas.waitFor({ state: 'detached' });
            assert.equal(queries.length, 0);
            evidence.steps.push('기존 UI25D Stage 3 장면 진입·종료 보존');

            await page.goto(sceneUrl + '&nowJsApp=true');
            const panel = page.locator('#nowjs-ui25d-controls');
            const status = panel.locator('[data-scene-status]');
            const bubble = panel.locator('[data-scene-bubble]');
            const startScene = async mode => {
                await panel.locator(`[data-scene-start="${mode}"]`).click();
                await status.getByText('stage3-main 준비 완료').waitFor();
                await canvas.waitFor();
            };
            const stopScene = async () => {
                await panel.locator('[data-scene-close]').click();
                await status.getByText('Scene 종료', { exact: true }).waitFor();
                await canvas.waitFor({ state: 'detached' });
                assert.equal(await bubble.textContent(), '');
            };
            const marker = async () => {
                const rect = await canvas.boundingBox();
                assert.ok(rect);
                await page.mouse.click(rect.x + 320 * rect.width / 640, rect.y + 136 * rect.height / 360);
            };
            await startScene('general');
            await marker();
            await page.waitForTimeout(200);
            assert.equal(queries.length, 0);
            await stopScene();
            evidence.steps.push('실 일반 장면 클릭·종료 Registry 호출 0');

            await startScene('npc');
            assert.match(await bubble.textContent(), /표식을 클릭하면/);
            assert.equal(queries.length, 0);
            await marker();
            await status.getByText('NPC 응답 완료').waitFor();
            assert.equal(await bubble.textContent(), '안내 표지');
            assert.equal(queries.length, 1);
            assert.equal(queries[0].searchParams.get('objectId'), 'stage-marker');
            assert.equal(await bubble.locator('p').count(), 1);
            evidence.steps.push('실 장면 NPC 클릭 Registry 1회·CmA2ui 표시 연동');

            let release;
            const pending = new Promise(resolve => { release = resolve; });
            await page.route('**/adm/api/ui25d/queries/stage3-object-summary?*', async route => {
                const response = await route.fetch();
                await pending;
                await route.fulfill({ response }).catch(() => {});
            }, { times: 1 });
            await marker();
            await page.waitForFunction(() => performance.getEntriesByType('resource').some(item => item.name.includes('stage3-object-summary')));
            for (let i = 0; queries.length < 2 && i < 20; i++) await page.waitForTimeout(50);
            assert.equal(queries.length, 2);
            await marker();
            await stopScene();
            release();
            await page.waitForTimeout(200);
            assert.equal(await bubble.textContent(), '');
            assert.equal(queries.length, 2);
            await startScene('npc');
            await marker();
            await status.getByText('NPC 응답 완료').waitFor();
            assert.equal(await bubble.textContent(), '안내 표지');
            assert.equal(queries.length, 3);
            await stopScene();
            evidence.steps.push('실 NPC 중복 클릭·취소·늦은 응답 무시·장면 재진입');
            for (let attempt = 0; attempt < 2; attempt++) {
                await startScene('npc');
                await page.evaluate(() => window.dispatchEvent(new PageTransitionEvent('pagehide', { persisted: true })));
                await status.getByText('Scene 종료', { exact: true }).waitFor();
                await canvas.waitFor({ state: 'detached' });
                assert.equal(await bubble.textContent(), '');
            }
            evidence.steps.push('같은 문서 반복 pagehide·Scene 재진입 및 자원 해제');
            if (process.env.NOWJS_M9_SPINE_EXCLUDED === 'true') {
                const spineRequests = [];
                page.on('request', request => {
                    if (/\/spineboy\/|\/spine-phaser-/.test(request.url())) spineRequests.push(request.url());
                });
                await page.goto(base + '/page/ui25d-test?runtime=stage6');
                await page.locator('#ui25d-stage6-unavailable').waitFor();
                assert.equal(await canvas.count(), 0);
                assert.equal(spineRequests.length, 0);
                for (const suffix of ['vendor/spine-phaser-v4.min.js', 'spineboy/spineboy.png', 'spineboy/spineboy.atlas',
                    'spineboy/spineboy-ess.json', 'spineboy/license.txt', 'spineboy/SPINE-RUNTIMES-LICENSE.txt']) {
                    const response = await page.request.get(base + '/webjars/nowjs/2.0.0/base/ui25d/samples/' + suffix);
                    assert.ok(response.status() >= 400, `선택 JAR 제외 자산 HTTP ${response.status()}: ${suffix}`);
                }
                await page.locator('#ui25d-stage6-unavailable a').click();
                await panel.waitFor();
                await startScene('npc');
                await stopScene();
                evidence.steps.push('선택 JAR Stage 6 제한 안내·런타임 요청 0·직접 자산 접근 차단·대체 NPC 장면');
            }
        }
        evidence.result = 'PASS';
    } catch (error) {
        await page.screenshot({ path: path.join(output, 'm9-failure.png') });
        throw error;
    } finally {
        await fs.writeFile(path.join(output, 'jar.json'), JSON.stringify(evidence, null, 2) + '\n');
        await browser.close();
    }
}

run().catch(error => { console.error(error.message); process.exitCode = 1; });