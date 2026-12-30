# [#396](https://github.com/NowOne/now-msa/issues/396) JS·CSS 전환 및 이전 버전 복원

[통합계획](../../plans/2026_12/task_m6_396.md) · Full HIGH Batch · 최종 승인 및 로컬 통합 완료

격리 H2와 Chrome에서 동일한 실행 JAR을 유지한 채 최소 SPA → 관리자 SPA → 변경 표본 → 최소 SPA 순으로 전환했다. 내장 경로가 기본이다. 처음 외부 선택 기능을 도입할 때는 시작 문서가 포함된 서버를 배포해야 한다. 이후 계약 1 범위의 정적 자산은 [배치 도구](../../../scripts/nowjs/release.mjs)로 전환할 수 있다.

## #387 인계 자료

후보 `f7fdfd52f373f24c310a993efb8c7c17d777f5d6`은 #393·#394·#395가 포함된 `7c8861c87` 기준이다. [실행 설정과 복원 명령](../../../docs/manual/webui/now-js-migration.md)은 Git blob `1db0526815b41ed9cbcf4ce4c056cbb779b131d1`, [Vite 설정](../../../now-ui/now-js/vite.config.js)은 `eaed30b413049846d3c6ee78ffd0f2f6485acf0d`다. 검증 서버는 nowJsSpa와 nowJsApp을 모두 포함했고 외부 선택은 NOWJS_RELEASE_ENABLED=true와 전용 정적 폴더로 켰다.

| 대상 | SHA-256 |
|---|---|
| 실행 JAR 전환 전후 | `3a660a32583fe1ee372f7bef0ee348e7007e35680f5e9321aca5ea25170e6205` |
| Thymeleaf nowjs-spa/index.html | `6910ff52b19c59adc9199de71d809f2896133f18c68a45aeccb17f269d43e5ad` |
| boot-v1.js | `199a78e3efcf935ef69bb45c967eae8d3160af97d5b14ed2f66536a61aa8cf42` |
| 최소 버전 및 복원 대상 | `01ead7cfdb764cee4b2e9984685bdb909b2e676d035a478045871d8b37f3ca01` |
| 관리자 버전 | `575d3c985b78acda2b501f193e6aedb83d82ceb808b5be0138f2723dec6b6d99` |
| 최소 진입 JS | `b4ca8ef143c4100de8919f72e9b64121db835054989abce09bd37a036f4651e5` |
| 관리자 진입 JS | `a808fb1f178683911d1fef01f7aa345a6ef4cfba2e92f0ae6f774e9b162e6a43` |
| 두 구성의 초기 CSS | `b5833c7f2f6415dc8ec05ce01d4de3ace28f7f613c5179e1a33de596dc7cf223` |
| 검증 표본의 변경 CSS | `b96bfe5bb8cbf0ba1a8edca36b10f3956c4ed531dc9073e9a2a50347d27e212e` |

버전은 계약과 Vite Manifest, 파일별 해시 목록을 합친 해시다. 전체 목록은 작업 트리의 `build/396/public/nowjs-release/<버전>/manifest.json`에 있다. 이전 탭이 남아 있거나 복원이 필요할 동안 버전 폴더를 보존한다. active.json은 캐시하지 않는다. 원본 입력과 공개 폴더의 쓰기 권한을 신뢰된 배치자로 제한한다.

[선행 검증](task_m6_394_report.md)의 장면 편집기, 기존 애니메이션과 포털 전체 동작은 보류한다. 기존 문서로 이동하는 경로를 유지한다. 메뉴와 권한 등록 후 실제 JAR에서 해당 장면의 진입·종료와 동등성을 확인하고, 후보 버전과 운영 설정에 대한 승인 후 #387 판정을 재개한다. 실제 운영 사용자·업로드·게시·배포와 비루트 외부 경로는 이번 검증에서 제외했다. GitHub는 변경하지 않았다.

## 최초 화면 측정

[기준선](task_m6_390_report.md)과 같은 Chrome 159.0.8154.108 및 격리 H2에서 로그인 뒤 SPA에 진입해 연구소 6행을 표시할 때까지 측정했다. 응답 헤더와 본문을 합산했다.

| 구성 | 응답 수 | 바이트 | 경과 ms |
|---|---:|---:|---:|
| P0 SPA 이동 전 | 23 | 298,115 | 897 |
| 최소 | 26 | 307,397 | 1,025 |
| 관리자 | 27 | 344,818 | 369 |
| 최소 복원 | 26 | 307,397 | 387 |

P0 대비 최소는 3건·9,282바이트, 관리자는 4건·46,703바이트 늘었다. 외부 선택기와 active.json도 요청에 포함된다. P0에 별도 관리자 SPA 수치는 없다. 같은 브라우저 세션에서 순차 관찰한 값이어서 캐시·서버 준비 상태에 따른 시간 차이를 성능 향상으로 판정하지 않는다.

기존 713.67 kB 경고는 선택 앱 단일 청크 크기다. 현재 선택 앱은 720.26 kB, Vite gzip 추정 176.82 kB다. [앱](../../../now-ui/now-js/src/app.ts)이 여러 업무를 정적으로 가져오며 [렌더러](../../../now-ui/now-js/src/a2ui/renderer.ts)가 widgets를 직접 가져와 registry의 동적 import로 분리되지 않는다. SPA는 별도 진입점과 지연 청크를 사용한다.

## 재현과 회귀

- Node 24.24.0·pnpm 10.34.10에서 변경 전후 `python -B scripts/worktree.py ui`로 30파일 177건, 코드 생성 일치·타입·린트·형식·빌드·소비자를 확인했다. 최초에는 --install을 사용했다. 자동 품질 도메인 scope는 NOT_APPLICABLE이라 기술별 검사를 수행했다. `python -B scripts/check_workflow.py --base 7c8861c87`에서 도구 232건과 문서 검사 오류 0건을 확인했다.
- 시작 경로 추가 전 `node scripts/test/nowjs-manifest.cjs`가 실패했다. 구현 후 미지원 계약, 누락과 변조, 잘못된 경로의 활성화를 거부하고 기존 포인터를 보존했다. 병행 JAR 빌드의 Vite 잠금 충돌은 Gradle 작업자 1개로 순차 실행해 해소했다.
- [브라우저 검사](../../../scripts/test/nowjs-switch.cjs)는 이전 탭의 지연 청크를 대기시켰다가 전환 후 이전 주소에서 200으로 받았다. 전환 전에 받은 문서가 관리자 JS로 실행됐다. 별도 표본에서는 브라우저가 받은 시작 문서의 로딩 문구 구조와 검증용 CSS 복사본을 바꿔 새 조합을 확인했다. 실제 서버 템플릿 교체는 수행하지 않았다. 복원 후 문서 해시와 포인터가 원본과 같고 스타일 표식은 사라졌다.
- 계약 99와 지연 청크 404를 각각 재현했다. 처음에 누락 청크 안내가 표시되지 않아 [시작 스크립트](../../../scripts/nowjs/boot-v1.js)에 일회성 안내를 추가했다. 재검사에서 각 문서 요청 1회, 저장 요청 0회였다. 실제 저장 중 네트워크 차단은 시험하지 않았다.
- 로컬 근거는 build/396의 ui.log, green.log, jar.log, bundled/spa.json, final/jar-browser.log, test3.log, verified/switch.json, verified/spa.json과 workflow.log다.

## 검증 1회차 · FINAL

- #393~#395 반영 후 Batch 계속 지시와 기준 커밋의 운영 규칙을 적용했다. local/task396 · D:/nowworks/wt/task396/now-msa · 1단계 8파일
- 구현 미참여 검증자 /root/verify395 · Windows · Node 24.24.0 · 2026-12-20 22:45:54~22:46:38 KST
- 기준 커밋 `7c8861c87bd570b94158b71d9dace402f9edac25`
- 검증 대상 커밋 `f7fdfd52f373f24c310a993efb8c7c17d777f5d6`
- 검증 대상 트리 `59cdb2321aaee85302d3a34ba3d4cc0df45b7fab`

| 조건 | 독립 확인 결과 | 판정 |
|---|---|---|
| AC-01 | JAR과 최소 16개·관리자 26개·표본 26개 자산의 해시를 대조하고 지연 로딩과 포인터 복원을 확인했다. | PASS |
| AC-02 | 배치 실패 검사를 다시 실행했다. 브라우저 8개 사례에서 각각 문서 1회, mutation 0회, 페이지 오류 0건이었다. | PASS |
| AC-03 | 최초 측정값과 P0을 대조하고 앱 청크 크기와 SPA 전송량을 구분했다. | PASS |
| AC-04 | 후보와 설정·문서·템플릿 버전을 확인했다. #387 보류와 재개 조건을 위에 기록했다. | PASS |

- 검증 전후 대상 일치 및 git diff --check 통과
- 판정 PASS

보고서 포함 9파일·2커밋, 조사와 검증을 포함한 적극 실행 약 19분을 사용했다. 기본 한도는 35파일·6커밋·120분이다.

## 최종 승인과 통합 검증

2026-12-20 작업지시자가 #396 최종 승인과 local/devel 통합을 지시했다. 승인된 a240c2279를 변경 없이 fast-forward로 반영했다. 통합 트리 5732045510f37938c432470dca3c8a20cd5186d9와 승인 트리가 일치한다.

- Node 24.24.0과 pnpm 10.34.10에서 원본 입력 검사, 최소·관리자 SPA 재빌드 및 배치 실패 검사를 통과했다. 두 자산 버전은 위 승인본과 일치했다.
- 승인된 실행 JAR의 SHA-256을 확인한 뒤 격리 H2와 Chrome에서 NowJsViteJarTest.packagedSpaUsesRegisteredGet을 재실행했다. 이전 탭·문서 호환·미지원 계약·누락 청크·복원 등 8개 사례가 모두 통과했다. 각각 문서 요청 1회, 저장 요청 0회였다.
- 원본 저장소의 build/396/test.log와 build/396/probe/switch.json에 근거를 남겼다. Graphify 갱신을 완료했다. #387은 계속 보류한다. 원격 변경, 이슈 종료, 작업 트리 정리와 운영 배포는 수행하지 않았다.

## 이슈 종료와 작업 트리 정리

작업지시자 승인에 따라 GitHub #396 종료를 확인했다(COMPLETED, 2026-12-20T13:54:05Z). 통합된 local/task396 브랜치와 작업 트리를 삭제했다. 원본 저장소 build/closed-issues/396 아래에 검증 자료를 보존했다. 자동 대조 도구가 승인본의 커밋·트리 두 줄 표기를 인식하지 못해 승인 당시와 통합 후 보고서의 FINAL 1회차 PASS, 커밋과 트리 해시, 승인 전 보고서 단독 변경을 Git 원본과 직접 대조했다.
