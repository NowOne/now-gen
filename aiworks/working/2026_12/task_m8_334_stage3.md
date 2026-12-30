# #334 V1.1.0 · local/task334 · R4·R5 카탈로그 검증과 선언별 미리보기 및 중복 정리

공식 예제에서 부서 Grid가 Tree로 바뀌던 동작을 수정했다. 부서 표에서 하나를 선택하면 해당 OID의 소속만 조회한다. 초안 입력을 한 번만 기록한다. 최초 승인 범위의 A2UI, HR, Tree 어댑터와 회귀 시험만 변경했다. 단계 관리에 hyper-waterfall·skill-router, 수정 전 재현에 tdd를 적용했다.

| 조건 | 수정 전 | 수정 후 |
|---|---|---|
| ⑥·⑦ 비어 있는 pageSchema 또는 properties | 잘못된 문서 허용 또는 TypeError | INVALID_CATALOG. 정상 스키마의 format 검사·버전 변환 유지 |
| ⑧ 독립 예제의 지원 가능한 부서·소속 Grid | Tree 하나와 표 하나 | 표 두 개, groupName 및 userName·jobName 열. 선택 전 소속 조회 0회, 선택 후 groupOid=G 1회 |
| ⑨ 편집기 input 한 번 | 같은 키 두 번 저장 | 한 번 저장, 본문과 Revision 일치, 저장소 오류에도 계속 편집 |

[초안 입력 처리](../../../now-ui/now-js/src/a2ui/studio-panel.ts)에서 초기 활성화·게시 후 저장은 유지했다. 중간에 초기 저장을 지웠을 때 기존 2회 실패가 남아 활성화는 복원하고 입력 처리기만 고쳤다.

```diff
 studio?.edit(editor.value);
-rememberDraft();
 checked = false;
 message('studio.edit');
 rememberDraft();
```

[카탈로그 검사](../../../now-ui/now-js/src/a2ui/document.ts)는 사용하는 스키마의 필수 구조를 검사한다. 범용 JSON Schema 검증은 제외한다. [미리보기](../../../now-ui/now-js/src/domains/hr/membership-preview.ts)는 기존 createGrid와 Tree를 선언에 맞게 쓴다. 전체 활성 부서를 읽는 경우에만 부모 조건을 제외하고 DEPT·ENABLED 고정 조건과 정렬을 유지한다. 필터·강조·흐름 등 지원하지 않는 선언은 실행과 게시를 차단한다. 사용자와 소속 응답의 페이지·개수·중복 검사만 공유해 업무별 필터와 missing·response 구분을 유지했다. Tree 접근성 이름은 어댑터에 위임하고 한영 전환 시 갱신한다.

## 누적 검증

- build/334/red45.log와 schema-red.log의 카탈로그 4개 단위 실패, Grid 및 Draft 실패를 보완했다. 소스 치환 중 생긴 구문 오류와 TypeScript의 타입 좁히기 오류는 각각 수정 후 다시 검사했다. Node 24.24.0·pnpm 10.34.10·Chrome 159, probe.cjs 전체 26개 확인 통과(green53.log). pnpm codegen:check, typecheck, lint, format:check, test 103/103, build, build:sample, test:consumer 전부 종료 0(full-*.log). 임시 소비자 설치는 C 드라이브 캐시에 패키지가 없어 D 드라이브의 기존 캐시를 사용했다.
- 관리자 JAR은 --offline bootJar 기본·-PnowJsVite=true·-PnowJsApp=true를 분리했다. NowJsViteJarTest의 기본 루트·표본과 선택 /sample PASS. build/334/assets.json에서 #330 통합 JAR과 base 535개, dist/js 4개, HR 템플릿 일치. 소스맵 4개는 작업 경로(슬래시 및 역슬래시)만 정규화하면 일치한다.
- 실제 격리 H2·Chrome. M5_STAGE=3, M6_STUDIO=true, M6_AI=true로 NowJsM6JarTest 1/1 PASS(m56/m6.json). #329 사본의 AI 예제는 이전 전체 행 집계 대신 표 2개와 Tree 0개를 검사하고 두 번째 표에서 소속 6명을 센다. 이전 단계 기록은 그대로 유지했다. 추가·수정·해제, 응답 유실과 중복 거부, 감사 처리자 및 대표 변경 이력 증가 0, 타 소속과 계정 보존, 시험 관계 복구 확인. Studio 게시·이전 Revision 복원·권한 거부, AI 모의 모델 읽기 전용, 키보드·390px·한영 전환 통과. 외부 AI 모델 호출 없음.
- 최종 선택 JAR의 NowJsM7JarTest 1~3 모두 PASS(cum71~cum73/jar-browser.log). 로그아웃·복제 탭·403·다른 회사·지연 응답 폐기·AJAX·뒤로 가기 및 명시적 복원. 메뉴 권한 대조는 임시 H2의 HR 메뉴만 비활성화한 /proof 컨텍스트에서 실행했다. 공통·am-menu 조회 200 no-store, HR 조회 403 no-store 빈 본문, 로그아웃 후 302. 실제 허용 HTML 200, HR HTML은 ACCESS_DENIED 500, 마운트 0건. #330 통합 JAR 대조 결과도 동일했다(permission·previous/jar-browser.log). 기존 HTML 오류 매핑은 이번 서버 승인 범위에서 제외한다.
- python -B project-test e2e hr, a2ui, tenant 각각 --offline 1/1 PASS, 실패·건너뜀·누락 0. build/test-evidence/20261219-102110-f953215c, 20261219-102150-0a1a7928, 20261219-102402-19167ef3. node scripts/export-a2ui-catalog.mjs --check 통과. 기존 docs-tools로 python -B scripts/check-docs.py 233페이지·7,629링크 오류 0. Graphify 53,788노드·136,791간선. 구문 일부 추출 경고 142개와 심볼 미추출 경고 301개가 있어 실제 파일과 테스트로 대조했다.
- 다음은 전체 final과 독립 FINAL. 검증 실패 시 선택 앱을 해제하고 기본 화면 또는 이전 JAR·설정을 사용한다. 미확정 쓰기는 관계·감사 대조까지 재실행하지 않는다. SSO 실서버는 #320 별도이며 #331은 보류한다.

### 1~3단계 공통 착수 기준선

2493aa3da의 Vitest 97건, qualityFull 1,128건 통과. 잔존 실패·건너뜀 0건. 테스트 ID와 모듈은 aiworks/quiality/2026-12-19/hyper-waterfall/10-01-15_all/2026-12-19_10-03-11_baseline/evidence.json에 보존했다. 1~3단계 각각 quick 333, gate 580, boundaries 10, architecture 3 통과. 기준선 모듈별 통과 건수는 아래와 같다.

now-am-graphql-service-default-controller 17, now-am-inter-default 54, now-am-service-default 50, now-cm-cache 10, now-cm-cmm 49, now-cm-data 19, now-cm-data-jpa 4, now-cm-event 15, now-cm-graphql 2, now-cm-graphql-controller 29, now-cm-repository 1, now-cm-restclient-service 4, now-cm-service 13, now-cm-webmvc 2, now-cms-cmm 60, now-cms-graphql-service-default 3, now-cms-graphql-service-default-controller 93, now-cms-inter-default 16, now-cms-persistence-jpa 9, now-cms-service-default 39, now-corp-inter-default 6, now-ct-inter-default 2, now-hr-cmm 1, now-hr-graphql-service-default 12, now-hr-graphql-service-default-controller 23, now-hr-inter-default 14, now-hr-service-default 331, common-impl 37, web-common-impl 13, now-login-inter-default 9, now-login-service-default 7, now-admin-mvc-server 57, now-share-graphql-service-default 14, now-share-graphql-service-default-controller 2, now-share-inter-default 44, now-share-persistence-jpa 31, now-share-service-default 36.

Full HIGH BATCH. 단계 범위 대조 및 전체 도메인 quick·gate 통과. 중간 독립 검증 대상 아님. 커밋 대조는 상태 파일에 기록한다.
검사 후보 1ab43e91cf40b9506fae3847c3d336f70a379222, 근거 aiworks\quiality\2026-12-19\hyper-waterfall\10-01-15_all\2026-12-19_10-37-26_stage\evidence.json

## 3단계 재검사 · 계획 v2

[독립 FINAL 1회차](task_m8_334_verify.md)의 DEF-01~03으로 위 후보를 보류했다. 카탈로그 안쪽의 규칙·메타데이터를 검사하고, 11:01 추가 승인에 따라 기존 A2UI 게시 화면의 부트스트랩 경로를 고쳤다. 승인 범위는 [수행계획](../../plans/2026_12/task_m8_334.md) §2와 일치한다. hyper-waterfall과 skill-router로 실패 단계에 돌아가고 tdd로 같은 사례를 전후 대조했다. 추가 DB·스키마·배포 변경 없음.

| 독립 검증 결함 | 변경 전 | 재검사 |
|---|---|---|
| DEF-01 | 열 규칙이 비면 숫자 열 허용 | 열과 항목 타입, 구성 요소 열거형 및 패턴 검사. 손상된 규칙은 INVALID_CATALOG |
| DEF-02 | 등록 위젯·필드가 없으면 예외, 참조 정의 누락 시 문서 오류로 분류 | 참조와 위젯, 필드 메타데이터를 사용 전에 검사. 누락 시 INVALID_CATALOG |
| DEF-03 | /case 게시본 HTML이 HTTP 200이어도 루트 admin.js를 요청해 404. #330에서도 시간 초과 | 현재 컨텍스트를 반영한 URL을 GET·AJAX에서 한 번씩 생성. 루트와 /case 모두 Revision 4와 소속 6명 복원 |

[템플릿](../../../now-cm/now-cm-webui/src/main/resources/templates/a2ui/admin.html)에서 URL의 경로 변수 치환을 Thymeleaf의 컨텍스트 상대 URL 표현식으로 바꿨다.

```diff
- bootstrap=@{{path}(path=${#strings.substringBefore(pageJs, '/base/') + '/base/a2ui/pagejs/admin.js'})}
+ bootstrap=@{${#strings.substringBefore(pageJs, '/base/') + '/base/a2ui/pagejs/admin.js'}}
```

- [회귀 시험](task_m6_329/probe.cjs)은 복원 게시본에서 GET 스크립트와 CSRF가 포함된 AJAX POST 조각의 data-pagejs를 모두 단언한다. AI 예제는 두 표와 Tree 0개를 확인하고 두 번째 표에서 기존 6명 단언을 유지한다. 이제 저장소의 시험을 직접 사용한다.
- build/334/nested-red.log 6건 실패 → nested-green.log 109/109. repeat-*.log의 pnpm 8명령, Chrome 26건, 카탈로그·문서 검사 통과. Graphify 53,805노드·136,817간선.
- build/334/path-red/jar-browser.log 두 응답 모두 /case 누락 → v2-path-case 및 v2-path-root의 m6.json에서 각각 /case/webjars/…와 /webjars/… 일치. 임시 H2 및 실 JAR에서 M5·M6 각 1/1, 게시 거부 403, AI 대역 업무 쓰기 0.
- 관리자 spotlessJava 및 spotlessJavaCheck와 세션 테스트를 --rerun으로 통과했다. 공식 HR·A2UI·tenant E2E 각 1/1, 누락 0. 근거 build/test-evidence/20261219-110626-f1d1fcec, 20261219-110700-3f874fd0, 20261219-110908-256ed5b5. 기본 JAR 복귀 검사에 /test를 지정해 루트 전용 단언에서 실패한 뒤 실행 인자를 바로잡았다. 기본 루트, 표본·선택 /sample 모두 PASS. 이전 자산 비교는 v2-assets.json에서 경로 정규화 후 차이 0, 원본 차이는 소스맵 경로 4개다. /proof 허용 메뉴 200, HR 증명 403 및 기존 HR HTML 500·표시 0. v2-m71~v2-m73의 M7 세 단계 통과.
- 전체 도메인 quick·gate·boundaries·architecture PASS. 후보 ef1b3fd83f5f800a006eced7e834306ec63193d0 및 근거 aiworks/quiality/2026-12-19/hyper-waterfall/10-01-15_all/2026-12-19_11-20-23_stage/evidence.json 확인. 기준선과 복원 정책은 위와 같다. 동일 커밋을 누적 final과 독립 FINAL 2회차에 전달하고 결과를 대조한다.
