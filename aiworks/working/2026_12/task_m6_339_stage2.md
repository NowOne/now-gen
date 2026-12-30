# #339 S0-02 부서 사용자 조회와 JAR 복원

마일스톤 6 · local/task339 · Standard MEDIUM · [작업 대조](task_m6_339_stage1.md) · [기존 비교](../../../docs/reference/now-js-hr-baseline.md) · [기존 복원](../../../docs/reference/now-js-rollback.md)

## 동일 조건과 복원 순서

기본(root, ctx) → 선택(root, ctx) → 기본(root, ctx). root는 루트이고 ctx는 /nowjs-check다. 각각 새 임시 H2 파일과 새 Chrome 문맥으로 시작한다. 동일한 E2eData.openJarFixture HR 초기 자료, Fixture.Account.ADMIN, 회사 A(corpcompany0001)를 쓴다. 이 시험은 로그인·읽기와 새 세션의 자산 복원을 다룬다. 쓰기, 동일 브라우저 캐시 유지, 운영 DB 및 운영 배포 전환은 검증하지 않았다.

- #332 제품 4f5a148a8과 설계 기준 18bd09eab 사이 제품 차이 0건. 서버 1.0.0-SNAPSHOT, Windows, JDK 25.0.1, Gradle 9.1.0 오프라인, Node 26.15.0, playwright-core 1.56.1, ko-KR, Asia/Seoul.
- [#332 기록](../../report/2026_12/task_m9_332_report.md)의 기본 repair-base-final.jar와 선택 selected-final.jar를 재빌드 없이 사용한다. JAR과 내장 설정·번들을 함께 바꾼다. 종료 후 다음 JAR을 127.0.0.1의 임시 포트로 띄우고 같은 접두 경로로 재로그인한다. 해시 불일치 시 중단하고 보관본을 확보한다.
- 프로필 test, SQL 초기화 never, Hibernate DDL none, 임시 업로드·A2UI 경로를 지정한다. 실제 인자는 NowJsViteJarTest가 정한다. 구성 묶음은 BOOT-INF/classes/ 아래 yml·yaml·properties·xml, 앱 묶음은 내장 now-cm-webui의 dist/app/ 전체다. 두 묶음 모두 경로 순으로 “경로 + 탭 + 파일 SHA-256 소문자 + LF”를 이어 UTF-8 SHA-256으로 계산한다.

| 대상 | SHA-256 |
|---|---|
| 기본과 복원 JAR | e5e78224fd82744970d785495ee5c8722296522ec473a1f7b7beb1f28b9c2b19 |
| 선택 JAR | a0871a930d98ecfee4613f90a54294d47e967702373ec655f968391adbee58f9 |
| 설정 15개 공통 | 5afd77699e1686ab1e441b1ef05be0604f803155f3fffb7abc0897de7df49809 |
| 선택 앱 묶음 10개 (기본은 0개) | b77ee9b988b259d23d44e587695de92cff95317356284bbf907c47d74de5b9e4 |
| nowjs.base.min.js | c43dff76f0892430b199d0ca2f71d2cb9463f0305c41e7cc081d107a267e0727 |
| nowjs.infos.min.js | 00c94e6130232ef36d783ba8c103bbd19031189032cb0b92666f029a51abe19c |
| nowjs.locales.min.js | b9ef866f0d593bee80783bd5087fde279cf2709fa5298d29079770074f43af7d |
| nowjs.ui.min.js | dcd411d0c4dd1350d2953ef580e673a3194656b0dd4c9bff58a2b498db82fac4 |

## 선택 상태와 소속 ID

Chrome 159.0.8154.108에서 /adm/hr-dept-user를 열고 연구소를 선택한 뒤 joboid05로 검색했다. 재진입은 /adm으로 돌아간 뒤 일반 부서 사용자 메뉴를 눌렀다. 직접 URL은 GET, 일반 메뉴는 변형 인자 없는 POST다. 셀은 **선택 상태 / 소속 목록 요청 수 / 표시 행 수**다. 트리·기타 GraphQL·정적 자산은 횟수에서 제외했다. 두 경로에서 같은 결과를 기대하고 각각 대조했다.

| 대상 | 진입 | 연구소 선택 | 직무 적용 | 메뉴 재진입 시 관찰 |
|---|---|---|---|---|
| MVC | 첫 루트 / 1 / 0 | 연구소 / 1 / 6 | 연구소 / 1 / 1 | MVC 첫 루트 / 1 / 0 |
| ?ui=a2ui | 미선택 / 0 / 0 | 연구소 / 1 / 6 | 연구소 / 1 / 1 | MVC 첫 루트 / 1 / 0 |
| ?nowJsApp=true (선택 JAR) | 미선택 / 0 / 0 | 연구소 / 1 / 6 | 연구소 / 1 / 1 | MVC 첫 루트 / 1 / 0 |

모든 메뉴 재진입에서도 다시 연구소를 고르면 1회 6행, 직무 적용은 1회 1행이다. 변형 화면 유지가 필요한 경우 S3·S4에서 메뉴 경로와 상태 복원을 정의해야 한다. POST로 A2UI 또는 선택 앱을 열었다는 근거로 사용할 수 없다.

- **표본 단독** — now-ui/now-js/src/sample-source.js의 createSampleSource().users에 deptoid0003과 빈 직무를 주면 sample01~06, joboid05를 주면 sample05만 반환했다. Node로 직접 확인했다.
- **격리 서버** — groupOid는 deptoid0002다. 아래 R은 소속 oid에 #322와 같은 접두어 322-fixture/를 붙여 SHA-256 앞 12자리를 정렬한 집합이다. R = 02bd04507fe8, 04a6f035ea77, 0caad0d63cb0, 42b85c2886dc, 6f6b6999ed53, b18df99c8a86. J = b18df99c8a86. 사용자 ID나 표본 ID와 섞지 않는다.

| 접두 경로 | 기본 R/J | 선택 R/J | 복원 R/J | 로그인·정적 자산 |
|---|---|---|---|---|
| / | 4회 모두 일치 | 6회 모두 일치 | 4회 모두 일치 | 3회 로그인, 기존 번들 12/12, 선택 3/3 |
| /nowjs-check | 4회 모두 일치 | 6회 모두 일치 | 4회 모두 일치 | 3회 로그인, 기존 번들 12/12, 선택 3/3 |

기본 4회는 MVC·A2UI 각 직접 진입과 메뉴 재진입이고 선택 6회는 앱 두 경로를 추가했다. 복원 전후 브라우저 JSON 값이 일치한다. 선택 앱에서 page-bridge.js와 app-DFlf59-P.js, app-B47m2iMK.css의 응답을 내장 파일과 비교했다. 비루트 A2UI의 과거 404·Grid 미표시는 재현되지 않았다. 이후 차이가 나면 해당 조합의 전환을 보류하고 JAR·시험 데이터·접두 경로와 실패 응답을 확인한 뒤 기본 → 선택 → 기본을 다시 실행한다.

## 재현과 측정 보정

첫 시도에서 기존 목록 별칭 result를 빠뜨렸고 메뉴의 첫 자동 조회 응답이 선택 단계에 섞였다. #322의 비교 방식으로 별칭·해시를 맞추고 MVC 초기 응답을 기다린다. 예비 측정은 합계에서 제외했다. 최종 측정은 아래 순서다. 앞선 예비 실행에서 복귀한 기본 JAR을 새 기준으로 사용해 첫 두 폴더 이름이 after다.

전용 트리의 build/339 아래에 다음 네 블록을 각 제목 경로로 UTF-8 저장한다. 경로에 맞는 #332 보존본, Chrome, playwright-core 위치를 확인한다. 빈 run/admin 디렉터리를 준비하고 저장소 루트의 PowerShell에서 아래 명령을 실행한다. 전용 s0Read는 기존 NowJsViteJarTest의 격리 기동·종료를 사용하며 별도 작업 디렉터리에서 이번 관찰기를 실행한다. 기존 test 태스크와 원본 시험 스크립트는 그대로다. Gradle 성공 후 JSON 판정까지 통과해야 한다.

```powershell
New-Item -ItemType Directory -Force build/339/run/admin
& ./build/339/run.ps1 -cases 'root-after','ctx-after','root-app2','ctx-app2','root-restored','ctx-restored'
python -B build/339/check.py
```

시험 로그는 build/339/<조합>.log, 브라우저 기록은 각 조합 폴더 read.json이다. 임시 DB와 인증 자료를 배포하지 않는다.

## 자체 검사

- Hyper-Waterfall·Skill Router 적용. 기준 18bd09eab, 1단계 1818e1b. HR 자료는 now-mvc-server/now-admin-mvc-server/src/test/resources/e2e/hr/department.sql Git blob c663cf5d8939dba42c9ef92b98d8989695d56f5f다.
- 회귀 기준은 [#322의 비교값](../../../docs/reference/now-js-hr-baseline.md)과 기본 JAR의 8회다. 6번의 기동에서 직접·메뉴 28회, 6명·1명 목록 56개를 대조한다. 기존 4개 번들 외 선택 앱은 실제 로드한 3개만 HTTP로 측정한다.
- 문서 검사 의존성은 원본 트리 build/docs-tools를 PYTHONPATH에 연결한다. python -B scripts/check-docs.py는 최초와 동일한 234페이지·7,736링크 오류 0건이다. 도메인 stage는 NOT_APPLICABLE이다. 변경은 분석 기록에 한정해 Graphify 재생성과 제품 빌드·생성은 생략했다. 독립 FINAL 대상은 이 단계 커밋까지다.

### s0.gradle

```groovy
gradle.projectsEvaluated {
    def p = gradle.rootProject.project(':now-mvc-server:now-admin-mvc-server')
    def area = gradle.rootProject.file('build/339')
    p.tasks.register('s0Read', Test) { t ->
        t.testClassesDirs = p.sourceSets.test.output.classesDirs
        t.classpath = p.sourceSets.test.runtimeClasspath
        t.useJUnitPlatform()
        t.filter.includeTestsMatching('*NowJsViteJarTest')
        t.workingDir = new File(area, 'run/admin')
        t.outputs.upToDateWhen { false }
        t.outputs.cacheIf { false }
    }
}
```

### run.ps1

```powershell
param([string[]]$cases)
$ErrorActionPreference='Continue'
$env:NODE_PATH='D:/nowworks/now-msa/build/a2ui-tools/node_modules'
$env:CHROME_PATH='C:/Program Files/Google/Chrome/Application/chrome.exe'
foreach($case in $cases){
    $app=$case.Contains('app')
    $jar=if($app){'selected-final.jar'}else{'repair-base-final.jar'}
    $env:NOWJS_TEST_JAR=(Resolve-Path "../../task332/now-msa/build/332/$jar").Path
    $env:NOWJS_TEST_VARIANT=if($app){'app'}else{'base'}
    $env:NOWJS_TEST_CONTEXT_PATH=if($case.StartsWith('ctx')){'/nowjs-check'}else{''}
    $env:NOWJS_TEST_EVIDENCE=Join-Path (Get-Location) "build/339/$case"
    Write-Output "$case $(Get-Date -Format o)"
    .\gradlew.bat --offline --console=plain -I build/339/s0.gradle :now-mvc-server:now-admin-mvc-server:s0Read *> "build/339/$case.log"
    Get-Content "build/339/$case.log" -Tail 8
    if($LASTEXITCODE){throw $case}
}
```

### scripts/test/nowjs-vite.cjs

```javascript
const {chromium}=require('playwright-core'), fs=require('node:fs'), hash=b=>require('node:crypto').createHash('sha256').update(b).digest('hex');
const [mode,origin,out]=process.argv.slice(2),env=process.env,ctx=env.NOWJS_TEST_CONTEXT_PATH||'',base=origin+ctx,app=env.NOWJS_TEST_VARIANT==='app';
if(!/^http:\/\/127\.0\.0\.1:\d+$/.test(origin)) throw Error('loopback');
const r={version:3,ctx,app,visits:[],assets:{},errors:[]},save=()=>fs.writeFileSync(out+'/read.json',JSON.stringify(r,null,2));
(async()=>{
 const b=await chromium.launch({executablePath:env.CHROME_PATH,headless:true});
 try{
 r.chrome=b.version();
 const p=await b.newPage({locale:'ko-KR',timezoneId:'Asia/Seoul'});
 p.setDefaultTimeout(6500);
 await p.route('**/*',route=>new URL(route.request().url()).origin===origin?route.continue():route.abort());
 let phase={name:'login',requests:[]},pending=[];
 p.on('response',res=>{
   const path=new URL(res.url()).pathname,q=res.request();
   const ph=phase;
   if(res.status()>=400) r.errors.push([ph.name,path,res.status()]);
   if(/\/dist\/(js|app)\/.*\.(js|css)$/.test(path)&&res.status()===200) pending.push(res.body().then(buf=>r.assets[path]=hash(buf)).catch(()=>r.errors.push([ph.name,path,'body'])));
   if(!path.endsWith('/graphql')||!q.postData()) return;
   const payload=q.postDataJSON();
   if(!/hrGroupUser/i.test(payload.query)||!/listWithPage|list\s*\(/.test(payload.query))return;
   const args=JSON.stringify(payload);
   const item={status:res.status(),keys:[...new Set(args.match(/deptoid\w+|joboid\w+/g)||[])]};
   ph.requests.push(item);
   pending.push(res.json().then(json=>{
    const h=json.data?.hrGroupUser;
    const list=h?.result?.list??h?.listWithPage?.list??h?.list;
    item.company=[...new Set(list?.map(x=>x.compOid).filter(Boolean)||[])];
    item.ids=list?.map(x=>hash('322-fixture/'+x.oid).slice(0,12)).sort();
    item.errors=json.errors?.length||0;
   }).catch(()=>item.errors=1));
 });
 const idle=async()=>{await p.waitForLoadState('networkidle');await Promise.all(pending)};
 const home=async()=>{await p.goto(base+'/adm');await idle()};
 await home();
 const f=p.locator('#signin-form');
 await f.locator('input[type=text]').fill(env.A2UI_TEST_LOGIN);
 await f.locator('input[type=password]').fill(env.A2UI_TEST_PASSWORD);
 await f.locator('[type=submit]').first().click();
 await p.waitForURL(u=>u.pathname.replace(/\/$/,'')===ctx+'/adm');
 await idle();r.login=true;r.bundles={};
 for(const name of ['base','infos','locales','ui']){
   const res=await p.request.get(base+'/webjars/nowjs/2.0.0/dist/js/nowjs.'+name+'.min.js');
   r.bundles[name]=[res.status(),hash(await res.body())];
 }
 save();
 for(const type of (app?['app','mvc','a2ui']:['mvc','a2ui']))for(const menu of [false,true]){
   const v={type,menu,steps:[]};r.visits.push(v);
   const step=name=>{phase={name:type+'-'+(menu?'menu':'get')+'-'+name,requests:[]};v.steps.push(phase)};
   try{
   if(menu){phase={name:'home',requests:[]};await home()}
   step('entry');
   if(menu){
     const link=p.locator('a.page-push-link[href$="/adm/hr-dept-user"]').first();
     const response=p.waitForResponse(res=>new URL(res.url()).pathname===ctx+'/adm/hr-dept-user'&&res.request().method()==='POST');
     await link.evaluate(el=>el.click());v.status=(await response).status();
   }else v.status=(await p.goto(base+'/adm/hr-dept-user'+({mvc:'',a2ui:'?ui=a2ui',app:'?nowJsApp=true'}[type]))).status();
   await idle();
   const root=p.locator('#nowjs-department-users'),grid=p.locator('#grid-HrGroupUser-cont-wrap').first();
   const active=await root.count()>0, a2=await p.locator('now-grid').count()>0;
   v.actual=active?'app':a2?'a2ui':await grid.count()?'mvc':'none';
   const dept=root.locator('select[name=department]'),job=root.locator('input[name=job]');
   const rows=active?root.locator('tbody tr[data-oid]'):grid.locator('tbody tr:has(.row-edit-btn)');
   const snap=async()=>{await idle();phase.rows=await rows.count();phase.job=active?await job.inputValue():await grid.locator('#filter-HrGroupUser-jobOid').evaluateAll(list=>list.map(e=>e.value));phase.selected=active?await dept.inputValue():await p.locator('.wb-active .wb-title').allTextContents();save()};
   if(v.actual==='mvc') {
     for(let i=0;i<100&&!phase.requests.length;i++)await p.waitForTimeout(50);
   }
   await snap();
   if(!menu&&v.actual!==type){v.failure='view';continue}
   step('dept');
   if(active) await dept.selectOption({label:'연구소'});
   else await p.locator(a2?'now-tree':'#tree-simple-HrGroup-cont-wrap').getByText('연구소',{exact:true}).first().click();
   await rows.nth(5).waitFor({state:'attached'});await snap();
   step('job');
   if(active){await job.fill('joboid05');await root.getByRole('button',{name:'검색'}).click()}
   else{await grid.locator('#filter-HrGroupUser-jobOid').selectOption('joboid05');await grid.locator('.item-filter-btn-ok:visible').first().click()}
   await rows.nth(1).waitFor({state:'detached'});await rows.first().waitFor({state:'attached'});await snap();
   }catch(e){v.failure=e.message.split('\n').slice(0,3);await idle();save()}
 }
 await idle();save();
 }finally{await b.close()}
})().catch(e=>{console.error(e);process.exitCode=1})
```

### check.py

```python
from pathlib import Path
import json,io,zipfile,hashlib
def sha(b): return hashlib.sha256(b).hexdigest()
def group(d): return sha(''.join(f'{k}\t{sha(d[k])}\n' for k in sorted(d)).encode())
expected=['02bd04507fe8','04a6f035ea77','0caad0d63cb0','42b85c2886dc','6f6b6999ed53','b18df99c8a86']
jarDir=Path('../../task332/now-msa/build/332')
cases=['root-after','ctx-after','root-app2','ctx-app2','root-restored','ctx-restored']
saved={}
for case in cases:
    app='app' in case
    ctx='/nowjs-check' if case.startswith('ctx') else ''
    d=json.loads(Path('build/339',case,'read.json').read_text(encoding='utf-8'))
    assert 'BUILD SUCCESSFUL' in Path('build/339',case+'.log').read_text(encoding='utf-8',errors='replace')
    assert d['version']==3 and d['ctx']==ctx and d['app']==app and d['login'] and not d['errors']
    jar=jarDir/('selected-final.jar' if app else 'repair-base-final.jar')
    assert sha(jar.read_bytes())==('a0871a930d98ecfee4613f90a54294d47e967702373ec655f968391adbee58f9' if app else 'e5e78224fd82744970d785495ee5c8722296522ec473a1f7b7beb1f28b9c2b19')
    with zipfile.ZipFile(jar) as z:
        cfg={k:z.read(k) for k in z.namelist() if k.startswith('BOOT-INF/classes/') and k.endswith(('.yml','.yaml','.xml','.properties'))}
        assert len(cfg)==15 and group(cfg)=='5afd77699e1686ab1e441b1ef05be0604f803155f3fffb7abc0897de7df49809'
        with zipfile.ZipFile(io.BytesIO(z.read('BOOT-INF/lib/now-cm-webui-1.0.0-SNAPSHOT.jar'))) as w:
            dist={k:w.read(k) for k in w.namelist() if '/2.0.0/dist/app/' in k and not k.endswith('/')}
            assert (len(dist)==10 and group(dist)=='b77ee9b988b259d23d44e587695de92cff95317356284bbf907c47d74de5b9e4') if app else not dist
            for name in ('base','infos','locales','ui'):
                path='META-INF/resources/webjars/nowjs/2.0.0/dist/js/nowjs.'+name+'.min.js'
                assert d['bundles'][name]==[200,sha(w.read(path))]
            assets={'META-INF/resources'+p[len(ctx):]:v for p,v in d['assets'].items() if '/dist/app/' in p}
            assert len(assets)==(3 if app else 0)
            assert all(sha(dist[k])==v for k,v in assets.items())
    wanted=[(kind,menu) for kind in (['app'] if app else [])+['mvc','a2ui'] for menu in (False,True)]
    assert [(v['type'],v['menu']) for v in d['visits']]==wanted
    for v in d['visits']:
        kind='mvc' if v['menu'] else v['type']
        assert v['status']==200 and v['actual']==kind and 'failure' not in v
        entry,dept,job=v['steps']
        assert [s['rows'] for s in v['steps']]==[0,6,1]
        assert bool(entry['selected'])==(kind=='mvc')
        assert all(('deptoid0002' if kind=='app' else '연구소') in s['selected'] for s in [dept,job])
        assert [len(s['requests']) for s in v['steps']]==[int(kind=='mvc'),1,1]
        assert not any(q['ids'] for q in entry['requests'])
        for s,ids,keys in [(dept,expected,['deptoid0002']),(job,['b18df99c8a86'],['deptoid0002','joboid05'])]:
            q=s['requests'][0]
            assert q['ids']==ids and sorted(q['keys'])==keys
        assert all(q['status']==200 and not q['errors'] for s in v['steps'] for q in s['requests'])
    if not app:
        assert saved.setdefault(ctx,d)==d
    print(case,len(wanted),'PASS')
```

## 실행 기록 지문

각 read.json 원본의 SHA-256이다. 재실행은 JSON 값으로 비교한다.

- root-after 0483a461b7ff7745620af482414dcced6e9bcb05825197cb679048660aa40866
- ctx-after 172d02604bc03d5aabe1864ab4abf310a2b13d4a4e2b32dc0758afff45c5855a
- root-app2 3cdc98d878c887eae7b0b50d54145562a084f399795a86646975493aa5390304
- ctx-app2 3d32cc305efaea90a5b85bad6ff146f4b679eb0681dc1e657b81c21941410e09
- root-restored 0483a461b7ff7745620af482414dcced6e9bcb05825197cb679048660aa40866
- ctx-restored 172d02604bc03d5aabe1864ab4abf310a2b13d4a4e2b32dc0758afff45c5855a
