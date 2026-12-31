'use strict'
const assert = require('node:assert/strict')
const {writeFile,appendFile,access} = require('node:fs/promises')
const {join} = require('node:path')
const {randomUUID} = require('node:crypto')
const {setTimeout:delay} = require('node:timers/promises')
const {AdminPage} = require('./support.cjs')

module.exports = async function policy({page,visitor,origin,address,versions,files}) {
  const other = await page.context().browser().newPage({locale:'ko-KR'})
  other.setDefaultTimeout(9000)
  await new AdminPage(other,origin).loginAs(process.env.OTHER_LOGIN,process.env.OTHER_PASSWORD)
  assert.equal(await other.locator('#server-val-id').getAttribute('data-company'),'corpcompany0002')
  const log = join(process.env.EVIDENCE_DIR,'channels.jsonl')
  await writeFile(log,'')
  const sessions = [['방문자',visitor],['편집자',page],['타사',other]]
  async function compare(stage,n,links) {
    for(const [role,session] of sessions) {
      const statuses = {}
      const request = randomUUID()
      async function fetchChannel(name,url,status) {
        const response = await session.request.get(url,{headers:{'X-Request-ID':request+'-'+name},maxRedirects:0})
        statuses[name] = {status:response.status(),requestId:response.headers()['x-request-id'] || request+'-'+name}
        assert.equal(response.status(),status,stage+' '+role+' '+name)
        return response
      }
      const list = await (await fetchChannel('list',origin+'/site/notices',stage==='withdraw'?404:200)).text()
      const search = await (await fetchChannel('search',origin+'/site/search?q='+encodeURIComponent('기록'),200)).text()
      const detail = await (await fetchChannel('detail',address,n?200:404)).text()
      assert.ok(search.includes('검색 결과 '+(n?1:0)+'건'),stage+' 검색 건수')
      for(const text of [list,search,detail]) {
        if(n) assert.ok(text.includes('기록 '+n),stage+' 공개 제목')
        for(const v of [1,2]) if(n!==v) {
          assert.ok(!text.includes('기록 '+v),stage+' 제목 누출')
          assert.ok(!text.includes('요약 '+v),stage+' 요약 누출')
        }
      }
      if(n) {
        assert.ok(detail.includes('property="og:title" content="기록 '+n+'"'),stage+' 공유 제목')
        assert.ok(detail.includes('property="og:description" content="요약 '+n+'"'),stage+' 공유 설명')
      }
      const [cover,pdf] = links
      const thumb = new URL(cover)
      thumb.searchParams.set('variant','thumb')
      const image = await fetchChannel('image',cover,n?200:404)
      const small = await fetchChannel('thumbnail',thumb.href,n?200:404)
      const file = await fetchChannel('file',pdf,n?200:404)
      if(n) {
        assert.match(image.headers()['content-type'],/^image\//)
        assert.match(small.headers()['content-type'],/^image\//)
        assert.ok((await file.body()).equals(files.get(n)))
      }
      if(versions.has(2)) {
        for(const [version,urls] of versions) {
          if(links[0]===urls[0]) continue
          await fetchChannel('staleImage'+version,urls[0],404)
          await fetchChannel('staleThumb'+version,urls[0]+'&variant=thumb',404)
          await fetchChannel('staleFile'+version,urls[1],404)
        }
      }
      await appendFile(log,JSON.stringify({time:new Date(),request,role,stage,publicTitle:n?'기록 '+n:null,statuses})+'\n')
    }
  }
  return async (stage,n,links) => {
    await compare(stage,n,links)
    if(stage!=='수정 게시') return
    for(const [step,v] of [['private',0],['edit',1],['review',1],['reserve',1],['withdraw',0],['restore',2]]) {
      const file=join(process.env.FIXTURE_DIR,step)
      await writeFile(file,'')
      for(let i=0;i<200;i++) {
        if(await access(file+'.ready').then(()=>true,()=>false)) break
        await delay(50)
      }
      await access(file+'.ready')
      await compare(step,v,versions.get(v||2))
    }
  }
}
