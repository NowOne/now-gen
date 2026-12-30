# #357 문서 기반 화면 실행

[GitHub #357](https://github.com/NowOne/now-msa/issues/357) · [계획과 범위](../../plans/2026_12/task_m6_357.md) · Full HIGH BATCH

[공통 실행기](../../../now-ui/now-js/src/a2ui/renderer.ts)가 배치와 열 순서, 선택 관계를 읽는다. [HR 미리보기](../../../now-ui/now-js/src/domains/hr/membership-preview.ts)는 기존 업무 서비스와 메시지를 공급한다. 서버, GraphQL, DBML, 의존성 버전은 그대로다.

## 수락 결과

| 사례 | 기대와 관찰 |
| --- | --- |
| S6-01 기존 문서 | /1의 bindDepartment를 selectionChanged와 groupOid ← oid로 변환했다. 원본은 그대로이고 JSON 직렬화 후 /2를 다시 읽은 결과가 일치했다. |
| S6-01 공식 입력 | [A2UI 공식 예시](https://a2ui.org/concepts/inference-formats/)의 정적 Row 또는 Column 안에 Text와 Button 하나를 둔 부분만 적용했다. [독립 표본](../../../now-ui/now-js/src/a2ui/renderer.test.ts)의 JSON과 Express 입력은 제목 People, 버튼 Reload, 이벤트 refresh와 자식 참조가 일치한다. 브라우저에서 두 번 열고 Enter 두 번에 두 번 실행됐다. |
| S6-01 오류 | 중복 ID는 components[2].id의 DUPLICATE, 잘못된 자식은 components[2].child의 REFERENCE, 미등록 동작은 components[2].action의 ACTION, 버전 2는 $[0].version의 FORMAT으로 거부했다. |
| S6-02 렌더링 | [Chrome 검사](../../../now-ui/now-js/examples/verify-renderer.mjs)에서 같은 JS로 /1 Row 이름·직무와 /2 Column 직무·이름을 실행했다. 390px·1280px에서 ko/en과 전환, 키보드 선택과 해제, 페이지 가로 넘침을 확인했다. 미지원 구성은 화면 유지, 생성 중 실패 포함 생성 13회·해제 13회, 새 콘솔 오류 0건이다. |
| S6-03 조회 | 초기 요청 0건. A와 B 각각 groupOid 일치, jobOid 빈 문자열, page 0, size 20, sort 빈 배열로 1회씩 요청했다. A가 늦게 도착해도 B의 소속 relation-B에서 user-B만 조회했다. 선택 해제와 빈 부서는 하위 행 0건이다. |
| S6-03 쓰기 | [등록 동작](../../../now-ui/now-js/src/a2ui/surface.ts)은 카탈로그와 주입한 핸들러의 교집합만 호출한다. 권한 없는 delete와 추가 코드 속성을 거부했다. event와 functionCall 재진입은 한 번만 처리했다. 모의 전송에서 relation-9 조회 → oid와 jobOid만 수정 → 응답 유실 후 relation-9 재조회로 저장을 확인했다. |
| 실서버 회귀 | 임시 H2 ADMIN에서 선택 앱 소속 e2eLink10 메모 변경, 기존 화면 복원과 메뉴 재진입에 성공했다. 부서 변경 후 deptoid0003 재조회는 e2eLink7, e2eMember1 한 건이다. 이 검사는 기존 업무 서비스와 화면 대상이다. 새 실행기의 응답 역전과 저장 유실은 제어 가능한 시험 응답으로 검증했다. |

## 검사와 재현

- Windows, Node 24.24.0, pnpm 10.34.10, Vitest 5.1.2, Chrome 159.0.8154.108. 이 Worktree의 aiworks/.scratch 아래 base24.log에서 44f3dcf17의 159건을 확인했다. red.log와 red2.log에서 미구현 API로 각 2건 실패했다. candidate2.log의 pnpm exec vitest run --reporter=verbose는 165건 통과, 기준 ID 누락·실패·생략 0건이다.
- pnpm typecheck, lint, format:check, build, build:spa, test:consumer와 node examples/verify-widgets.mjs, node examples/verify-renderer.mjs를 실행했다. 모두 종료 0이다. 브라우저는 EVIDENCE에 Playwright 설치 경로를 지정한다. Node 26, CRLF, 다른 드라이브의 오프라인 저장소 오류를 지정 Node, Git LF 원본, 같은 드라이브의 임시 폴더로 해소했다. 생성 파일은 체크아웃 상태로 복원했다.
- jarfinal2.log와 jar.json은 관리자 모듈의 bootJar 및 test --tests '*NowJsViteJarTest.packagedViteSampleUsesExistingDepartmentQueries' --rerun -PnowJsApp=true 결과다. NOWJS_TEST_VARIANT=app, NOWJS_M8_GROUPS=true로 H2에서 실행했다. python -B scripts/check-docs.py 오류 0건. waterfall.py scope --base 44f3dcf17 --risk HIGH는 NOT_APPLICABLE로 등록 Gradle 도메인 일괄 검사 대상이 없다.
- 두 문서 공통 검사 JS SHA-256은 aab21fded4f01e4bfd6bd0c394c6817b2949cc5aa15961921623065ad975b251이다. 다음은 assets2.log에 기록한 선택 앱과 SPA의 별도 산출물이다.

```text
app\assets\ai-DasOKTCS.js B8A34BAAEFC119B42957388443185B98A479E731909822F7B39D7F13B9048F5D
app\assets\app-CxezGDYo.css 3623D24482EB2B18CB70618EDE0394DF91E76603397248FDA8A0DC39A421FB5E
app\assets\app-slmrxPx0.js 2520C92990023B8827280875D0C84B8E8BED9D85A6A857348E59529AD33E309F
app\assets\attachment-page-DE_nRKs4.js 2F285E51E2807AC9E1BFF9BE77D45D5E7D29A8DAB6C7B26C31B550E4A1769FFC
app\assets\cms-editor-BM-KxRjF.js D4E3F10CA83113AF592F901ADB43A47C8829EB71653CCF3AA0A3A83ADA98B547
app\assets\file-manager-B3m1-wUC.js 35E3DF13C9FA739BEFCB426C511269399F01FE736D5499B6F99A77CE07E075D9
app\assets\scene-adapter-287CBpZU.js F458E949CA0C335DCF39443B429E7EB84506A99D907664AE5B198FB82FBA76E1
spa\assets\department-users-BZNxz_4B.js F97C32ED5E2BB18BF2F042C6B2352060A243766663580D0724DBFAF097446B5B
spa\assets\department-users-CxezGDYo.css 3623D24482EB2B18CB70618EDE0394DF91E76603397248FDA8A0DC39A421FB5E
spa\assets\graphql-source-DFgI6Nvp.js D29D0AAE3A29FAA12F04917E1F2DBB70DE5DF53FE7CE21EE137A4AAEDB9856C8
spa\assets\notes-BZMqjcjl.js AFFA2CD629FFB06425ACCF268D4EF36924582A5597D19AE31CC207CE1346095C
spa\assets\spa-BD7PNKvB.css E5DD0D56E27DFD8C427D5090FD2D57FA34FB5B537C6E7C568D869F5A20596E79
spa\assets\spa-DqJ-JPVS.js 0277D15C83723C28D528D037802F8C49EAE6F7EF71E22CB172F4DF23E5B92FA6
spa\assets\widgets-nWKfGdj9.js 710DCFE827728A9E30F91AFA2B668D8EBF1D2D72B2800972669C3C2D666E2528
```

## 지원 범위와 복구

Basic 정적 표본 밖의 Express 문법과 임의 인자, 전체 편집·게시 호환성은 판정하지 않았다. 저장·재열기는 JSON 왕복이며 서버 게시본 검증은 후속 #361 범위다. Vite는 500 kB 초과 청크와 widgets.ts 정적·동적 가져오기 중복을 경고한다. 실행기는 공통 스타일시트를 함께 로드해야 한다. 사용자 상세는 users 원본의 단건 Grid로 확인한다. 운영 DB 접근과 외부 배포는 없었다. 통합 시 Graphify를 갱신하고, 복구가 필요하면 별도 승인 후 구현 커밋을 되돌린다.

## 검증 1회차 · FINAL

- 검증 HEAD b3a455e7f75a4ff751a6511c1a8d31e1e5545d35 · 트리 721135de3cdcf319addaa0df4e1c81fe1f96a949
- 판정 FAIL

구현에 참여하지 않은 /root/verify357이 44f3dcf175b7826106175909348a5173fc33afa6부터 누적 변경, 승인 범위와 원본을 대조했다. 신규 Vitest 6건, Chrome 4조합과 위젯 13개 해제를 재실행했다. 모두 종료 0이었으나 추가 검사에서 일반 호스트의 Row가 Column과 같은 x좌표 8·8·8로 나타났다. HR 호스트 ID에 한정한 CSS가 원인이었다.

red3.log에서 일반 호스트의 실제 좌표 단언 실패를 재현하고 실행기 클래스에 배치와 폭을 적용했다. green3.log에서 1280px Row의 x는 8·434.66·861.33, Column은 8·8·8이며 390px은 모두 세로로 접혔다. CSS와 검사 스크립트를 함께 교정했다.

## 검증 2회차 · FINAL

- 검증 HEAD 1d5c523d0036f9b95d900f96ffae9c359844c392 · 트리 1cec1850a97b35b55276d6f754d27877a4adbe6c
- 판정 PASS

독립 검증자 /root/verify357이 D:/nowworks/wt/task357/now-msa의 local/task357에서 최초 기준부터 11파일을 검토했다. 실행 전후 커밋·트리 일치, 미커밋 변경 0건, git diff --check 통과. 1회차의 일반 호스트 배치 결함은 해소됐다.

| 검증 | 직접 실행 또는 원본 대조 | 종료 | 통과 | 실패·누락 |
| --- | --- | --- | --- | --- |
| S6-01·03 | pnpm exec vitest run src/a2ui/renderer.test.ts 직접 실행 | 0 | 6 | 0 |
| S6-01~03 | node examples/verify-renderer.mjs 직접 실행, 일반 호스트 좌표·선택·취소·역전·재열기·오류·해제 | 0 | 4조합, 13/13 | 0 |
| 전체 | candidate2.log와 base24.log 비교, 타입·린트·포맷·빌드·소비자·위젯 확인 | 0 | 165 | 0 |
| 패키지·문서 | jarfinal2.log, jar.json, assets2.log, docs.log 대조 | 0 | JAR 1건, 문서 234쪽 | 0 |

신규 차단 결함은 없다. 지원 표본을 넓히거나 실행 후보가 달라지면 영향 검사를 다시 수행한다.

기본 상한 120분·35파일·6커밋 중 승인 전 약 23분·12파일·3커밋을 사용했다.

## 최종 승인과 통합

2026-12-20 작업지시자가 73569f32a를 최종 승인했다. local/devel을 44f3dcf17에서 73569f32a까지 fast-forward로 통합했다. 검증한 1d5c523d0 이후 변경은 이 보고서뿐이다.

- 통합본에서 Node 24.24.0으로 pnpm test 165/165, typecheck, lint, Chrome 일반 호스트 4조합이 통과했다. 공통 검사 JS 해시가 같고 위젯 13개 모두 해제됐다.
- 선택 앱과 SPA를 다시 빌드했다. 14개 자산 중 6개는 바이트 단위로 같았다. 나머지 8개는 department-users.html의 CRLF와 LF 차이 62곳 및 연관 청크 파일명만 달랐다. 두 차이를 정규화한 뒤 전부 일치했다. 통합 앱 진입 JS SHA-256은 DF2E94AF92FF9E938D9A56C6C5D0FE5563EA4E1C50B6AF6617DD49EFBD589C2B, SPA는 3D20004B8990F82FB06665156A06EDBE965DE68B86B8BA8084151189E8B08734이다. 검사 원본과 해시 목록은 원본 저장소의 aiworks/.scratch/357-integration에 보존했다.
- Graphify 증분 갱신을 한 번 실행해 노드 55,583개, 연결 142,129개, 커뮤니티 2,059개를 확인했다.
- [GitHub #357](https://github.com/NowOne/now-msa/issues/357)은 2026-12-20 10:49:08 KST에 CLOSED · COMPLETED로 확인했다. 전용 Worktree와 local/task357을 정리했다. 원격 브랜치에는 push하지 않았다.
