"use strict";
const { chromium } = require("playwright-core");
const { AdminPage } = require("../../../../scripts/test/support.cjs");
const assert = require("node:assert/strict");
const fs = require("node:fs");
const path = require("node:path");
const [origin, variant, folder] = process.argv.slice(2);
assert.match(origin, /^http:\/\/127\.0\.0\.1:\d+$/);
const result = {};
const save = () => fs.writeFileSync(path.join(folder, variant + ".json"), JSON.stringify(result, null, 2));
const query = `query M2Probe($search: SearchParam) { hrGroupUser { list(searchParam:$search) { oid } } }`;
const departmentQuery = `query M2Department($search: SearchParam) { hrGroup { list(searchParam:$search) { oid groupName } } }`;
const equal = (column, keyword) => ({column, keyword, opType:"EQUAL"});
async function graphql(page, query, filters, csrf = true) {
  return page.evaluate(async ({query, filters, csrf}) => {
    const header = document.querySelector('meta[name="_csrf_header"]')?.content;
    const token = document.querySelector('meta[name="_csrf"]')?.content;
    const headers = {"Content-Type":"application/json"};
    if (csrf && header && token) headers[header] = token;
    const response = await fetch('/graphql', {method:'POST', headers, redirect:'manual', body:JSON.stringify({query,variables:{search:{columnList:filters,needPage:false,isAll:true}}})});
    try { return {http:response.status, body:await response.json()}; } catch { return {http:response.status}; }
  }, {query, filters, csrf});
}
function summary(response, root) {
  return {http:response.http, rows:response.body?.data?.[root]?.list?.length ?? null, errors:response.body?.errors?.map(x => x.extensions?.errorId ?? 'UNKNOWN') ?? []};
}
(async () => {
  const browser = await chromium.launch({executablePath:process.env.CHROME_PATH,headless:true});
  try {
    const administrator = await browser.newPage({locale:'ko-KR',timezoneId:'Asia/Seoul'});
    await new AdminPage(administrator, origin).loginAs(process.env.ADMIN_LOGIN, process.env.ADMIN_PASSWORD);
    const departments = await graphql(administrator, departmentQuery, [equal('itemStatus','ENABLED'),equal('groupType','DEPT')]);
    const key = departments.body.data.hrGroup.list.find(x => x.groupName === '연구소').oid;
    const filters = [equal('itemStatus','ENABLED'),equal('groupOid',key)];
    result.admin = summary(await graphql(administrator, query, filters),'hrGroupUser');
    result.empty = summary(await graphql(administrator, query, [...filters,equal('jobOid','m2-no-match')]),'hrGroupUser');
    result.csrf = summary(await graphql(administrator, query, filters, false),'hrGroupUser');
    assert.equal(result.admin.rows, 6);
    if (variant==='csrf') {
      save();
      assert.equal(result.csrf.rows,null);
      assert.equal(result.csrf.http,403);
      return;
    }
    await administrator.goto(origin + '/adm/hr-dept-user?nowJsApp=true');
    const root = administrator.locator('#nowjs-department-users');
    const select = root.locator('select');
    await select.locator('option', {hasText:'연구소'}).waitFor({state:'attached'});
    await select.selectOption(key);
    await administrator.waitForFunction(() => document.querySelectorAll('#nowjs-department-users tbody tr').length === 6);
    result.sampleRows = await root.locator('tbody tr').count();
    await root.locator('input').fill('joboid05');
    await root.locator('button[type=submit]').click();
    await root.getByText('조회 결과 1명',{exact:true}).waitFor();
    const before = await root.locator('tbody tr').innerText();
    const koMatches = await administrator.evaluate(() => window.i18next.t('common.button.search') === '검색' && window.i18next.t('enums.hrGroupType.DEPT') === '부서');
    await administrator.locator('.lang-btn[data-lang=en]').evaluate(button=>button.click());
    await root.getByText('Users found: 1',{exact:true}).waitFor();
    result.language = {koMatches, enMatches:await administrator.evaluate(() => window.i18next.t('common.button.search') === 'Search' && window.i18next.t('enums.hrGroupType.DEPT') === 'Department'), selectionPreserved:(await select.inputValue()) === key, filterPreserved:(await root.locator('input').inputValue()) === 'joboid05', rawPreserved:(await root.locator('tbody tr').innerText()) === before, locale:await administrator.locator('html').getAttribute('lang')};
    assert.deepEqual(result.language,{koMatches:true,enMatches:true,selectionPreserved:true,filterPreserved:true,rawPreserved:true,locale:'en'});
    await administrator.locator('.lang-btn[data-lang=ko]').evaluate(button=>button.click());
    await root.getByText('조회 결과 1명',{exact:true}).waitFor();
    save();
    await administrator.evaluate(() => {
      const original = window.fetch.bind(window);
      window.m2Pending = [];
      window.fetch = (url, options) => {
        if (!String(url).endsWith('/graphql') || !String(options?.body).includes('NowJsDepartmentUsers')) return original(url, options);
        return new Promise(resolve => window.m2Pending.push(resolve));
      };
    });
    const job = root.locator('input');
    await job.fill('old');
    await root.locator('button[type=submit]').click();
    await administrator.waitForFunction(() => window.m2Pending.length === 1);
    await job.fill('new');
    await root.locator('button[type=submit]').click();
    await administrator.waitForFunction(() => window.m2Pending.length === 2);
    await administrator.locator('.lang-btn[data-lang=en]').evaluate(button=>button.click());
    await root.getByText('Loading users.',{exact:true}).waitFor();
    assert.equal(await select.inputValue(),key);
    assert.equal(await job.inputValue(),'new');
    await administrator.locator('.lang-btn[data-lang=ko]').evaluate(button=>button.click());
    await root.getByText('사용자를 조회하는 중입니다.',{exact:true}).waitFor();
    await administrator.evaluate(() => window.m2Pending[1](new Response(JSON.stringify({data:{hrGroupUser:{list:[{oid:'new',userName:'NEW',jobName:'new',jobOid:'new'}]}}}))));
    await root.locator('tbody tr').getByText('NEW',{exact:true}).waitFor();
    await administrator.evaluate(() => window.m2Pending[0](new Response(JSON.stringify({data:{hrGroupUser:{list:[{oid:'old',userName:'OLD',jobName:'old',jobOid:'old'}]}}}))));
    await administrator.waitForTimeout(100);
    result.reverse = {rows:await root.locator('tbody tr').count(), latest:await root.getByText('NEW',{exact:true}).count(), stale:await root.getByText('OLD',{exact:true}).count(), loading:/조회하는 중/.test(await root.locator('[role=status]').innerText())};
    assert.deepEqual(result.reverse,{rows:1,latest:1,stale:0,loading:false});
    await job.fill('old2');
    await root.locator('button[type=submit]').click();
    await administrator.waitForFunction(() => window.m2Pending.length === 3);
    await job.fill('new2');
    await root.locator('button[type=submit]').click();
    await administrator.waitForFunction(() => window.m2Pending.length === 4);
    await administrator.evaluate(() => window.m2Pending[2](new Response(JSON.stringify({data:{hrGroupUser:{list:[{oid:'old2',userName:'OLD2',jobName:null,jobOid:'old2'}]}}}))));
    await administrator.waitForTimeout(100);
    result.pendingUnaffected={rows:await root.locator('tbody tr').count(),loading:await root.locator('[role=status]').innerText() === '사용자를 조회하는 중입니다.'};
    assert.deepEqual(result.pendingUnaffected,{rows:0,loading:true});
    await administrator.evaluate(() => window.m2Pending[3](new Response(JSON.stringify({data:{hrGroupUser:{list:[]}}}))));
    await root.getByText('조회 결과가 없습니다.',{exact:true}).waitFor();
    save();
    await administrator.context().clearCookies();
    await administrator.goto(origin+'/adm');
    result.expired=summary(await graphql(administrator,query,filters),'hrGroupUser');
    assert.equal(result.expired.rows,null);
    save();
    const limited = await browser.newPage({locale:'ko-KR',timezoneId:'Asia/Seoul'});
    await limited.goto(origin+'/adm');
    const form=limited.locator('#signin-form');
    await form.locator('input[type=text]').fill(process.env.DENIED_LOGIN);
    await form.locator('input[type=password]').fill(process.env.DENIED_PASSWORD);
    await Promise.all([limited.waitForNavigation({waitUntil:'networkidle'}),form.locator('[type=submit]').first().click()]);
    const page=await limited.goto(origin+'/adm/hr-dept-user?nowJsApp=true');
    result.deniedPage={http:page.status(),root:await limited.locator('#nowjs-department-users').count(),denied:/접근.*(권한|거부)|권한.*없|forbidden|denied/i.test(await limited.locator('body').innerText())};
    result.deniedDepartment=summary(await graphql(limited,departmentQuery,[equal('itemStatus','ENABLED'),equal('groupType','DEPT')]),'hrGroup');
    result.deniedMembers=summary(await graphql(limited,query,filters),'hrGroupUser');
    save();
    assert.equal(result.admin.rows,6);
    assert.equal(result.empty.rows,0);
    // test 프로필은 GraphQL CSRF 면제이며, 헤더 전달은 모의 테스트로 확인한다.
    assert.equal(result.deniedPage.root,0);
    assert.equal(result.deniedDepartment.rows,null);
    assert.equal(result.deniedMembers.rows,null);
    assert.deepEqual(result.deniedMembers.errors,["ACCESS_DENIED"]);
    assert.deepEqual(result.deniedDepartment.errors,["ACCESS_DENIED"]);
  } finally {await browser.close();}
})().catch(error=>{ console.error(error.name, error.stack?.split('\n').find(l=>l.includes('probe.cjs'))?.match(/probe.cjs:\d+/)?.[0]);process.exitCode=1; });
