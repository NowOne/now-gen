const test = require('node:test');
const assert = require('node:assert/strict');
const {graphql, p95, pixelRatio} = require('./support.cjs');

test('GraphQL은 로그인 리다이렉트와 부분 오류를 성공으로 간주하지 않는다', async () => {
    const origin = 'http://127.0.0.1:8765';
    const run = (status, body) => graphql({post: async (url, options) => {
        assert.equal(options.maxRedirects, 0);
        assert.equal(url, origin + '/graphql');
        assert.deepEqual(options.data.variables, {id: 'a'});
        return {status: () => status, json: async () => body, dispose: async () => {}};
    }}, origin, 'query', {id: 'a'});
    assert.deepEqual(await run(200, {data: {id: 'a'}}), {id:'a'});
    await assert.rejects(run(302, {}), /HTTP/);
    await assert.rejects(run(200, {data:{},errors:[{message:'private'}]}), /GRAPHQL/);
    await assert.rejects(run(200, {}), /GRAPHQL/);
});

test('p95는 오름차순 100개 중 95번째를 선택한다', () => {
    assert.equal(p95(Array.from({length:100}, (_, i) => 100 - i)), 95);
    assert.throws(() => p95([]));
});

test('한 픽셀의 여러 채널 변화는 한 번만 센다', () => {
    assert.equal(pixelRatio([[1,2,3,255,0,0,0,255], [3,5,3,255,255,255,255,255]]), 0.5);
});
