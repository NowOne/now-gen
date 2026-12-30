'use strict';

const { test } = require('node:test');
const assert = require('node:assert/strict');
const { startBrowser } = require('./nowjs-browser.cjs');

test('HTML 조각의 모달이 닫힐 때만 내부 포커스를 해제한다', async (t) => {
    const { openPage, errors } = await startBrowser(t);
    const page = await openPage();
    page.on('console', (msg) => {
        if (msg.text().includes('Blocked aria-hidden')) errors.push(msg.text());
    });

    const result = await page.evaluate(() => {
        const root = document.createElement('div');
        root.className = 'modal';
        root.tabIndex = -1;
        root.innerHTML = '<div class="modal-dialog"><input></div>';
        document.body.append(root);
        const modal = new bootstrap.Modal(root, { focus: false });
        const input = root.querySelector('input');
        const outside = document.body.appendChild(document.createElement('button'));
        modal.show();
        input.focus();
        root.addEventListener('hide.bs.modal', (event) => event.preventDefault(), { once: true });
        modal.hide();
        const cancelled = document.activeElement === input;
        // hidden 시점에는 display:none만으로도 포커스를 잃으므로 hide 전파 중 확인한다.
        const focus = [];
        document.addEventListener('hide.bs.modal', () => focus.push(document.activeElement.tagName));
        modal.hide();
        modal.show();
        outside.focus();
        modal.hide();
        return { cancelled, focus };
    });
    assert.deepEqual(errors, []);
    assert.deepEqual(result, { cancelled: true, focus: ['BODY', 'BUTTON'] });
    assert.deepEqual(await page.evaluate(() => violations), []);
});

test('공통 모달은 확인 콜백과 입력 초기화를 유지하고 재사용할 수 있다', async (t) => {
    const { openPage, errors } = await startBrowser(t);
    const page = await openPage();
    const result = await page.evaluate(async () => {
        const answers = [];
        const web = nowJS.web;
        const once = (root, event) =>
            new Promise((resolve) => root.addEventListener(event, resolve, { once: true }));
        async function cycle(name, show, close) {
            const root = document.getElementById('common-ui-' + name);
            const shown = once(root, 'shown.bs.modal');
            show();
            await shown;
            const hidden = once(root, 'hidden.bs.modal');
            close(root);
            await hidden;
            return Array.from(root.querySelectorAll('input'), (input) => input.value);
        }
        const answer = (value) => answers.push(value);
        const click = (selector) => (root) => {
            const button = root.querySelector(selector);
            button.focus();
            button.click();
        };
        await cycle('alert', () => web.alert('알림', () => answer('닫힘')), click('.alert-btn-close'));
        await cycle('confirm', () => web.confirm('확인', answer), click('.confirm-btn-ok'));
        await cycle('confirm', () => web.confirm('취소', answer), click('.confirm-btn-close'));
        const prompt = await cycle('prompt', () => web.prompt('입력', answer), (root) => {
            root.querySelector('input').value = '테스트';
            click('.prompt-btn-ok')(root);
        });
        const passwords = await cycle('changepw', () => web.promptPass('변경'), (root) => {
            for (const field of root.querySelectorAll('input')) field.value = 'test';
            root.querySelector('input').focus();
            web.closePromptPass();
        });
        await cycle('view-modal', () => web.showView('보기', '본문'), click('.btn-close'));
        return { answers, prompt, passwords };
    });
    assert.deepEqual(result.answers, ['닫힘', true, false, '테스트']);
    assert.deepEqual(result.prompt, ['']);
    assert.deepEqual(result.passwords, ['', '']);
    assert.deepEqual(await page.evaluate(() => violations), []);
    assert.deepEqual(errors, []);
});
