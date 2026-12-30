'use strict';

const { test } = require('node:test');
const assert = require('node:assert/strict');
const { startBrowser } = require('./nowjs-browser.cjs');

test('독립 Vite 화면은 외부 스크립트 없이 필터, 번역, 표와 모달을 사용한다', async (t) => {
    const { openPage, errors } = await startBrowser(t);
    const page = await openPage({ standalone: true });
    assert.equal(await page.evaluate(() => !!(window.jQuery || window.$)), false);
    const result = await page.evaluate(async () => {
        const app = document.querySelector('#app');
        app.innerHTML = `<form class="item-filter-form">
            <input name="name" value="관리자">
            <select name="role" multiple><option value="a">A</option><option value="b">B</option></select>
            <input type="checkbox" name="skip"><input disabled name="inactive" value="1">
            <input type="file" name="file"><textarea name="memo">a\nb</textarea>
            <span data-i18n="common.button.save"></span><input data-i18n="[placeholder]common.button.save">
        </form><table id="sample"></table>`;
        const read = new nowJS.ui.CmRead('#app', { itemsInfo: [] });
        read.getFilterId = (key) => key;
        app.querySelector('select').id = 'role';
        read.setFilterValue('role', ['a', 'b']);
        const selected = read.getFilterValue('role');
        read.setFilterAttr('role', 'disabled', true);
        const disabled = app.querySelector('select').disabled;
        read.removeFilterAttr('role', 'disabled');
        read.getItemInfo = () => ({ filter: {} });
        let values;
        read.setUICache = (data) => { values = data.filterValue; };
        read.getUICache = () => ({});
        read.listDataSearchParamAndCache({ cache: true });
        read.localize();
        const label = app.querySelector('span').textContent;
        await nowJS.web.changeLanguage('en');
        const placeholder = app.querySelector('[placeholder]').placeholder;
        const table = new DataTable('#sample', { columns: [{ title: 'Name' }], data: [['Test']], select: true });
        table.row(0).select();
        const count = table.rows({ selected: true }).count();
        table.destroy();
        const modal = document.querySelector('#common-ui-alert');
        modal.classList.remove('fade');
        let closed = 0;
        nowJS.web.alert('test', () => closed++);
        bootstrap.Modal.getInstance(modal).hide();
        return { values, selected, disabled, label, placeholder, count, closed, violations };
    });
    assert.deepEqual(result, {
        values: [
            { name: 'name', value: '관리자' }, { name: 'role', value: 'a' },
            { name: 'role', value: 'b' }, { name: 'memo', value: 'a\r\nb' },
        ],
        selected: ['a', 'b'], disabled: true, label: '저장', placeholder: 'Save',
        count: 1, closed: 1, violations: [],
    });
    assert.deepEqual(errors, []);
});

test('애니메이션이 없는 모달의 확인과 취소 콜백도 열 때마다 한 번만 실행한다', async (t) => {
    const { openPage, errors } = await startBrowser(t);
    const page = await openPage({ standalone: true });
    const answers = await page.evaluate(() => {
        const result = [];
        const root = document.getElementById('common-ui-confirm');
        root.classList.remove('fade');
        for (const button of ['.confirm-btn-ok', '.confirm-btn-close']) {
            nowJS.web.confirm('선택', (value) => result.push(value));
            root.querySelector(button + ' span').click();
        }
        return result;
    });
    assert.deepEqual(answers, [true, false]);
    assert.deepEqual(errors, []);
});
