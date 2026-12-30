// 관리자 화면과 같은 등록부에서 CMS 문서를 읽는다. 출력은 등록 키<TAB>Base64 문서다.
const operations = require('../../ui/runtime/src/data/operations.json');
const entries = Object.entries(operations).filter(([name, query]) => name.includes('Cms') || /\{\s*cms[A-Z]/.test(query));
if (!entries.length) throw new Error('등록된 CMS 쿼리가 없다');
for (const [name, query] of entries) {
    if (typeof query !== 'string' || /^\s*(?:query|mutation)\s+(\w+)/.exec(query)?.[1] !== name) {
        throw new Error(`잘못된 쿼리 등록: ${name}`);
    }
    console.log(`${name}\t${Buffer.from(query).toString('base64')}`);
}
