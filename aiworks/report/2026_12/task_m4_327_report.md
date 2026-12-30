# #327 M4 부서 사용자 조회 BATCH 결과보고

[#320](https://github.com/NowOne/now-msa/issues/320)과 [#327](https://github.com/NowOne/now-msa/issues/327)의 최신 본문·코멘트를 확인하고 작업지시자의 재개 승인에 따라 보류를 해제했다. 실제 GraphQL 계약, Wunderbaum 부서 Tree, DataTables 서버 페이징 Grid와 읽기 전용 HR 화면을 연결했다. 기존과 A2UI 및 표본의 조회 ID를 동일하게 확인하고 두 관리자 컨텍스트에서 실제 조회·권한·메뉴 재진입을 검증했다. 네 단계 및 전체 FINAL PASS를 근거로 최종 승인을 요청한다.

## 승인과 검증 대상

- 최초 재개 승인 “그럼 #327의 보류를 해제하고, #320과 #327 이슈의 본문과 코멘트를 확인한 뒤 최신 local/devel 기준으로 #327을 BATCH 모드로 진행해줘.” [#327 재개 코멘트](https://github.com/NowOne/now-msa/issues/327#issuecomment-7835364778), [#320 상태 갱신](https://github.com/NowOne/now-msa/issues/320#issuecomment-7835365771).
- `Full HIGH`, BATCH. [수행계획](../../plans/2026_12/task_m4_327.md), [구현계획](../../plans/2026_12/task_m4_327_impl.md). todaytodo-batch, Hyper-Waterfall, Skill Router, java-coding-standards(격리 Java 검증), project-test, Graphify, verify 적용.
- 착수 기준 `3ff6a3640428112121d9b14e25cf7c5194951f58`, #278 및 M0~M3 개선 통합. `local/task327`의 독립 검증 HEAD `f47ec1cbe94a203cfff2c0af9568a2ec91c326c5`, 트리 `0f8626ad042730b7da1a95fbfabad51787663de0`.

## 구현 결과와 단계 근거

| 단계 | 핵심 결과 | 단계 커밋·보고 |
| --- | --- | --- |
| M4-01 | 실제 관리자 SDL Query 및 선택 타입 재현, 소속/사용자/직무/부서 식별자 구별, DEPT·ENABLED, 서버 페이지 및 안정 정렬 | `ce6f8831c` [단계 보고](../../working/2026_12/task_m4_327_stage1.md) |
| M4-02 | Wunderbaum 0.14.1, 지연 자식 조회, 선택·해제·재선택, 중복 및 늦은 응답 폐기와 종료 | `ef971b422` [단계 보고](../../working/2026_12/task_m4_327_stage2.md) |
| M4-03 | DataTables 3.1.4 / Select 4.1.1 서버 페이지·draw·정렬·행 선택 및 역순 응답 처리 | `dd4dd9421` [단계 보고](../../working/2026_12/task_m4_327_stage3.md) |
| M4-04 | 읽기 전용 HR 앱, 입력·초점·언어·소유자 경계, GET/POST와 재진입, 기본 JAR 복원, 공식 전체 회귀 | `f47ec1cbe` [단계 보고](../../working/2026_12/task_m4_327_stage4.md) |

```text
[부서 Tree / 보조 선택] ── 부서 oid ──→ [검색 조건 groupOid, jobOid]
          │ 해제                             │ 서버 page, size, sort
          └── 조회 취소 · 목록 비움           ↓
                        [hrGroupUser.listWithPage] ── 소속 oid 및 totalCount ──→ [Grid]
```

- [GraphQL 소속 서비스](../../../now-ui/now-js/src/domains/hr/membership.ts)는 실제 관리자 SDL에 문서를 검증하고 필요한 타입을 재현 생성한다. 요청과 반환 페이지의 그룹, 페이지 번호, 행 수, 총건수, 고유한 소속 키가 일치해야 결과를 적용한다. 필터 변경은 0 페이지부터 되돌리고 원래 데이터 ID를 보존한다.
- [HR 화면 조합](../../../now-ui/now-js/src/domains/hr/department-users.ts)에서 아래와 같이 각 요청이 시작될 때 선택과 소유권을 고정한다. 현행 인증 소유자·문맥과 다르면 진행 요청과 목록을 폐기한다. 업무 데이터는 브라우저 저장소에 보관하지 않는다.

```ts
const page = await source.members({ groupOid: requestedGroup, jobOid: requestedJob, page: query.page, size: query.size, sort }, signal);
guard(signal);
if (requestedGroup !== groupOid || requestedJob !== appliedJob) throw new NowError("cancelled");
return page;
```

- 선택 앱은 `-PnowJsApp=true`와 `/adm/hr-dept-user?nowJsApp=true`로 격리 실행한다. 기존 메뉴 POST 로더와 Manifest의 동일 출처 진입 파일을 연결하고, 이전 root와 새 root의 생명주기를 분리해 재진입에서 중복 조회를 막는다. 기본·표본 JAR과 기존 URL은 기존 읽기 계약을 유지한다. 개발 미리보기에는 합성 데이터를 사용한다. 실제 소속 조회는 인증 소유자 정보가 포함된 관리자 JAR에서 검증했다.

## 실제 조회와 기존 회귀

| 확인 | 기존 | A2UI | JS 표본 | 신규 M4 |
| --- | --- | --- | --- | --- |
| 초기 소속 요청 | 1 | 0 | 자체 0(동시 기존 1) | 0 |
| 연구소 소속 ID / joboid05 | 6 / 1 | 6 / 1 | 6 / 1 | 6 / 1 |
| 동일 노드 재클릭 | 6행 유지 | 6행 유지 | 보조 선택 목록 | 신규 소속 요청 추가 0 |
| 명시적 선택 해제 | 기존 활성·6행 유지 | 기존 활성·6행 유지 | 0행 | 조회 취소 및 0행 |
| 여러 페이지·정렬 및 빈 결과 | 기준 기록 | 기준 기록 | 전체 목록 | 4+2, ASC/DESC, 6→1→0→6 |

#322와 동일한 6개 시험용 소속 ID 해시 `02bd04507fe8`, `04a6f035ea77`, `0caad0d63cb0`, `42b85c2886dc`, `6f6b6999ed53`, `b18df99c8a86`. 직무 필터는 마지막 해시 한 개. 제한 계정 GET 신규 요청 0과 직접 API ACCESS_DENIED, A→B 이후 A가 늦게 도착해도 B만 표시, 취소·owner 변경·재진입, 뒤로/앞으로, IME, 오류 복구, 키보드·Dialog 초점·390px, ko/en 및 테마·BFCache 확인. 실제 두 컨텍스트의 결과는 `build/327/run-6730810034920494542/{root,app}.json`.

| 검사 | 결과 |
| --- | --- |
| 최초 기준선 | JUnit 1,115/1,115, Vitest 42/42 |
| 최종 pnpm lint/typecheck/codegen:check/format/test/build/build:sample/test:consumer | PASS, Vitest 49/49, 독립 JS·TS 소비 |
| `waterfall.py stage --base ... --domain all --offline` | 네 단계 quick/gate/boundaries/architecture PASS |
| `waterfall.py final --base ... --domain all --offline` | 1,134 PASS, FAIL/SKIP 0, Python 85/85. 최종 `2026-12-18_18-45-53_final/evidence.json` |
| 실제 후보 JAR M4, M1, M3 및 M0 기본·표본 복원 | 모두 PASS. 단계 보고의 실행 경로 참조 |
| `python -B project-test e2e hr --offline` | PASS 1/1, `build/test-evidence/20261218-183505-a3c2d5ea/summary.json` |
| `python -B project-test e2e a2ui --offline` | PASS 1/1, 실제 61개, 실패·누락·건너뜀 0, `build/test-evidence/20261218-183522-dbb4879a` |
| `node scripts/export-a2ui-catalog.mjs --check`, 문서 검사 | PASS, 232페이지·7,613링크·61화면, errors=0 |
| Graphify 갱신 | PASS, 53,316 노드, 133,164 간선 |

누적 FINAL 첫 실행의 Python 품질 도구 시험 2건은 macOS 기본 TMPDIR 심볼릭 링크를 검증하는 경로 조건에서 실패해 BLOCKED였다. 실제 경로 `/private/tmp/now-js-327`을 사용하여 도구 85/85 및 전체 FINAL을 동일 후보로 다시 실행해 PASS했다. 이력을 품질 대시보드에 보존했다. #322에서 A2UI 40개 매핑만 읽어 61개 전체 검사가 실패했던 이력은 그대로 남고, 현재 #323 개선을 포함한 공식 61개 검사가 통과했다.

JAR의 기존 자산 `base/` 535개, `dist/js` 4개, 설정과 기존 HR 페이지 스크립트는 #278 통합 기준의 해시와 일치한다. 신규 앱 Manifest JS/CSS 및 POST 브리지 3개, 표본 자산 2개, 기본 복원 JAR 선택 자산 0개. 기존 런타임 Select 4.1.1과 실제 `dataTables.select.min.js` 요청, 스타일 래퍼 `select.dataTables.js` 요청 0, 신규 실제 선택·해제 이벤트 각 1회 확인. 기존 `A2JsTreeUI` 호환 카탈로그는 보존되고 신규 앱에는 jsTree 의존성·CSS·번들·등록이 없다. `style.less`의 이전 컴파일 입력은 저장소 이력에서 확인되지 않아 단계2의 출처와 미확인 부분을 기록했다.

## 실행 도중 최신 local/devel 변경 대조

착수 이후 #279가 승인되면서 `local/devel`이 `f106d6ad8f298acfa0fe73e42d38f4eb67d4331b`까지 전진했다. 이후 `54a9cabefd8563fc77e2f98808efac0d69ac5cf2`는 #279 공식 이슈 종료 결과보고서만 추가했다. #327의 네 단계 커밋 기준은 유지했고, detached 검증 경로 `task327-latest-check/now-msa`에서 f106d6ad8에 #327 제품 및 검증 파일 25개를 정확히 적용해 `git diff f47ec1cbe -- <동일 경로>` 차이 0을 확인했다. 원본 `local/devel`은 해당 승인 커밋을 유지한다.

- 최신 조합의 실제 관리자 JAR 빌드 및 M4ViewTest 1/1. 루트·`/nowjs-check` 동일 결과 `build/327/run-2890015357668524400/{root,app}.json`, 신규/제한 인증, 식별자·총건수·페이지·역순·owner·AJAX 재진입 모두 PASS.
- #279 `PasswordPolicyIntegrationTest` 성공, 공식 HR 1/1 (`build/test-evidence/20261218-184437-f2c64e1e`), 공식 A2UI 1/1 및 실제 61개 (`build/test-evidence/20261218-184505-274f9a4e`) PASS. 최신 보고서 변경 이외 제품·테스트 차이 없음.

## 독립 검증과 승인

- [독립 FINAL 검증 보고서](../../working/2026_12/task_m4_327_verify.md) 1회차 PASS. 구현 미참여 검증자가 고정된 후보에서 패키지 49건, 실제 Chrome Tree/Grid, 실제 root 및 context JAR, 기존 M1/M3/M0, 공식 HR·A2UI 61개, 자산 해시와 독립 누적 FINAL을 직접 재실행했다. `2026-12-18_18-56-29_final/evidence.json`의 Python 85/85 및 전체 1,134 PASS, FAIL/SKIP 0을 확인했다. 검증 HEAD·트리·변경 경로 일치, 차단 결함과 신규 회귀 없음. `waterfall.py report --verify aiworks/working/2026_12/task_m4_327_verify.md` PASS 및 품질 대시보드 `aiworks/quiality/2026-12-18/hyper-waterfall/17-46-29_all/index.html` 갱신.

- BATCH 예산 120분, 35파일, 6커밋. 재개 승인 17:46:15부터 보고 작성 18:58:00까지 작업·자동검사·독립 검증 약 71분이며 사용자 승인 대기 구간은 없다. 이전 중단된 기준선 준비 이력을 포함해 시간 상한 내에서 수행했다. 실제 최종 기록 포함 35/35개 파일, 단계 4개와 최종 기록 1개로 5/6개 커밋 사용.
- REQ-041 진행 현황을 재개 및 최종 승인 대기 상태로 갱신했다. #327 OPEN/진행 중, #320 M4 진행 중. 작업지시자의 최종 승인 후 최신 `local/devel`에 통합하고 변경 영향까지 포함한 통합 검증과 종료 승인을 확인한다.

<a id="local-devel-integration"></a>

## 최종 승인 및 local/devel 통합 검증

- 작업지시자 최종 승인 원문 “최종 승인할게. #279가 반영된 최신 local/devel에 #327을 병합하고 변경 영향까지 포함해 통합 검증한 뒤, 이상 없으면 #327 이슈를 종료하고 코멘트 남겨주고, #320의 진행 현황도 갱신해줘.”
- 승인 대상 `7f76aebbe7abd42ec19791e4ca20d1bacd1d3982`, 기준 `54a9cabefd8563fc77e2f98808efac0d69ac5cf2` (#279 CLOSED/COMPLETED), squash 통합 `42fe5ca2bd65d6127eb8c5fa58af15d24517d0e9`, 트리 `5250f42a964ab0b41bca31d7466b76edc8333f03`. 공통 TODO 충돌에서 두 이슈 기록을 보존했다. 35개 파일의 통합 변경 중 제품과 격리 검증 소스는 승인 후보와 동일했다.

| 검사 | 결과 및 근거 |
| --- | --- |
| 프런트엔드·소비자 | Vitest 49/49, typecheck·codegen check·lint·format·app/lib/sample build·consumer PASS |
| 실제 M4 JAR | 루트·`/nowjs-check` 결과 동일, 1/1 PASS, 초기 요청0·소속6·필터1·빈0·페이지4+2·권한·owner·취소·역순·메뉴 재진입·테마·초점·언어 확인. `build/327/run-15202128097204820537/{root,app}.json` |
| 기존 M1/M3/M0 | 각각 1/1 PASS, 선택·표본·기본 JAR 복원과 기존/A2UI/표본 6→1 ID 대조, `build/327/integration-m{0,1,3}.log`, `build/322/run-3100653955463582423` |
| 자산 격리 | 실제 Manifest·브라우저 해시, 기존 base 535개·dist/js 4개 및 #278 JAR 대조 PASS. `build/327/integration-assets.json` |
| #279 정책 영향 | `PasswordPolicyIntegrationTest` PASS, `build/327/integration-279.log` |
| 공식 HR / A2UI | 각각 1/1 PASS, A2UI 실제 61개 화면, `build/test-evidence/20261218-190546-26e23c5e` 및 `20261218-190603-c986128f` |
| 전체 도메인 | `qualityFull -Pdomain=all`, 37개 모듈 1,128/1,128, 실패·오류·생략 0, `build/327/integration-quality.log` |
| 문서·카탈로그·Graphify | errors=0, 카탈로그 check PASS, 53,415노드·133,501간선 갱신 PASS. `build/327/integration-{docs,catalog,graphify}.log` |

통합 검사 전후 HEAD 일치 및 깨끗한 작업 트리를 확인했다. 결과 기록만 추가한다.

- #327 공식 CLOSED/COMPLETED 확인. [통합 검증·종료 코멘트](https://github.com/NowOne/now-msa/issues/327#issuecomment-7837241834).
- #320 공식 OPEN, M4 완료 체크 확인; M0~M4 7/13 완료. [진행 현황 코멘트](https://github.com/NowOne/now-msa/issues/320#issuecomment-7837250367). 다음 M5는 #328이다.
