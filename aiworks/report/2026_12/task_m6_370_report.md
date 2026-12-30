# M6 · [#370](https://github.com/NowOne/now-msa/issues/370) 부서 사용자 게시본 통합 검증

부서 트리와 소속·사용자 그리드를 가로로 연결한 [게시본](../../../docs/reference/now-hr/membership.md#spa-membership)은 직접 열거나 다시 진입할 때 선택 없이 시작한다. 기존 HR 검색과 사용자 대화상자, 원본 메뉴가 있는 경우 소속 편집기를 재사용한다. Studio의 미리보기는 조회만 가능하다. 서버·DBML·GraphQL 스키마 변경은 없다.

## 수락 결과

[계획](../../plans/2026_12/task_m6_370.md)과 [S0 표본](../../working/2026_12/task_m6_339_stage2.md)을 기준으로 Windows, JDK 25, Gradle 9.1.0, Node 24.24.0, pnpm 10.34.10, Chrome 159.0.8154.108에서 검사했다. 모델 대역이 세 위젯을 제안했고 서버가 검증한 문서를 관리자가 게시했다. 선택 앱에서 AI를 해제하고 /adm/spa/a2ui/team으로 직접 진입했다.

| 항목 | 입력과 관찰 |
| --- | --- |
| S10-01 조회 | MVC·A2UI·선택 앱 직접 진입 및 메뉴 복귀 6회에서 연구소 6건, joboid05 1건의 관계 ID 집합이 SPA와 일치했다. SPA는 sortOrder, oid 오름차순으로 첫 4건 0caad0d63cb0, b18df99c8a86, 04a6f035ea77, 02bd04507fe8과 마지막 2건 6f6b6999ed53, 42b85c2886dc를 표시했다. 직무 결과 b18df99c8a86의 userOid로 상세를 요청했다. ID는 S0와 같은 방식으로 마스킹했다. |
| S10-01 선택 | 메뉴 재진입 때 선택값만 남던 문제를 수정했다. [Chrome 검사](../../../now-ui/now-js/examples/verify-publication.mjs)에서 선택 해제 및 늦은 응답 뒤 빈 부서 0건, 부서 전환 페이지 0, 선택과 Enter 검색 각 1회였다. |
| S10-01 재진입 | 390·1280px에서 ko 이름·직무, en Name·Job과 키보드 검색, 화면 오른쪽 경계를 확인했다. 게시본 재진입 때 중복 요청과 새 오류 0건이다. |
| S10-02 관계 | 빈 대상 부서에 일반 소속을 추가하고 joboid05에서 joboid08로 수정한 뒤 해제했다. 첫 통합 실행의 관계 해시 5455f1875fa8은 해제 뒤 DISABLED였다. 등록·수정자와 수정 시각을 확인했다. 기존 e2eLink6, 계정과 대표 변경 이력 건수는 유지됐다. 별도 중복 추가는 거부됐다. 읽기 계정의 추가·해제 결과 변경 0건이다. |
| S10-02 응답 유실 | 추가·해제 각각 두 번 클릭하고 서버 처리 후 응답을 끊었다. 각 요청 1회, 수정 1회였다. 같은 oid로 저장 결과를 확인하고 해제 취소 시 해제 요청은 0건이었다. |
| S10-02 복원 | Revision 1의 이름·직무를 2에서 뒤집고 1을 복원해 3으로 열었다. 해제 관계의 저장값과 감사 필드가 동일하고 추가 업무 요청 0건이었다. |
| 공통 후보 | 빌드 변경 없이 재게시·복원했다. 실행 JAR과 로컬 앱·SPA 자산 17개가 바이트 단위로 일치했다. |
| 회귀 | 변경 전후 단위 검사 176건. Studio와 게시 Chrome 검사를 같은 후보로 각 2회 실행했다. 형식·타입·린트·소비자·선택 앱·SPA 빌드와 문서 검사를 통과했다. |

## 재현과 한계

작업 트리 build/370에서 s0.gradle, s0.cjs, scripts/test/nowjs-vite.cjs와 실행 원본을 보존했다. [S0 격리 기동](../../working/2026_12/task_m6_339_stage2.md)과 [소속 검사](../../working/2026_12/task_m5_328/probe.cjs)를 조합했다. 관리자 bootJar에 -PnowJsApp=true -PnowJsSpa=true를 적용하고 NOWJS_TEST_VARIANT=app과 NOWJS_M8_AM=true로 s0Read를 실행한다. 임시 H2와 별도 게시 저장소만 사용한다. initial.log, initial-gradle.log는 첫 통합 통과 기록이다. build/studio-stage.log에 양쪽 전체 해시가 있다.

- 선택 앱 app-Cd16CdvD.js SHA-256 f5700c51ec20634977525986ef07dab503eab08023949c963bb66333c73b2416
- SPA spa-DUomaIpl.js SHA-256 fccebe5da89c55fd4d0b4d04c50d059c4268e44ead43f82a1d77091e4703f566
- 게시 모듈 published-DDAf064n.js SHA-256 5eacee17a2c736a767603fedec5e0aedc9325db420fc0386925275b809d39d0a

새 트리에서 기본 번들이 없어 첫 HR·A2UI 검사가 실패했다. :now-cm:now-cm-webui:minifyJS 후 python -B project-test e2e hr --offline과 e2e a2ui --offline으로 재검사했다. build/test-evidence의 153128·153209가 기준선이다. 초기 build/red-studio.log, red-spa.log, red2.log는 사용자 원본·검색·편집 누락을 재현했다. 이후 build/*-stage.log와 docs.log에서 결과를 확인한다. 생성 파일은 원본 LF로 검사한 뒤 Windows 줄바꿈을 복구했다. 소비자 검사는 D 드라이브 임시 경로에서 실행했다.

실제 외부 모델과 운영 데이터는 사용하지 않았다. 지원하지 않는 표시 열 jobOid는 검증에서 거부되어 검색 조건으로만 사용했다. 복원 시 쓰기를 중단하고 관계를 재조회한 뒤 검증된 게시본이나 기존 HR 화면을 사용한다. 전체 Express 호환성은 별도 검증 대상이다.

<!-- waterfall:checks abf46d3b36f012c74aceadc981f0fa2a8417430ce8f5f0a6840f78ce6a60d364 -->
## 검사 요약

UI 외부 검사만 수집했다.

후보 `d42fcaca95d3fbad4842341f7eb4c4e71d4cfacd` · 트리 `3c0267ce84d477e66c75f361994546f6de335afa`

## UI 검사

| 검사 | 출처 | 확인 건수 | 실행 시간(ms) |
|---|---|---:|---:|
| vitest | 실행 | 176 | 2891 |
| build | 실행 | 1 | 4235 |
| browser | 실행 | 5 | 5078 |

원본이 있는 종류만 표시한다. 빌드·브라우저·단위 건수는 합산하지 않는다.

<details>
<summary>UI 실행 원본</summary>

- vitest `1797749334304398200-vitest/run.json`
- build `1797749337928606000-build/run.json`
- browser `1797749342833773400-browser/run.json`

</details>
<!-- /waterfall:checks -->

## 보강 검사

독립 검증 중 요청을 받아 같은 JAR의 두 페이지를 동일 조건의 별도 GraphQL 결과와 순서까지 비교했다. build/370/jar-browser.log에서 page PASS 0·1의 총건수는 각각 6이다. 이 실행의 신규 관계 해시 dd5443cbf2e7은 복원 뒤에도 비활성 상태였다. 응답 유실을 주입한 두 요청의 ERR_FAILED를 구분했다. 조회와 복원 후 재진입의 새 콘솔 오류는 0건이었다. 다시 연 화면에서 부서를 선택하자 조회 한 번으로 앞선 첫 페이지와 같은 행이 표시됐다.

고정본 HR은 154946에서 통과했다. A2UI 155026 실행이 끝나기 전에 격리 JAR 검사를 시작했다. 두 작업이 같은 Gradle 출력을 사용하면서 sync-connector의 DTOBuilder를 읽지 못해 59개 중 1개가 실패했다. build/sync-failure.log에 예외를 남겼다. 이후 Gradle 검사를 순차로 분리했다.

단독 재실행 155345에서 59개 화면과 재기동·권한 회수 검사가 통과했다. 누락·건너뜀은 없다.

## 검증 1회차 · FINAL

- 검증 HEAD d42fcaca95d3fbad4842341f7eb4c4e71d4cfacd · 트리 3c0267ce84d477e66c75f361994546f6de335afa
- 판정 PASS
- 2026년 12월 20일 15시 56분 KST에 독립 검증자 verify370이 2d49e47f9 이후 전체 변경, GitHub 원문, 실행 원본과 보강 검사를 대조했다. Chrome 게시 검사를 독립 실행하고 JAR 자산 17건을 직접 비교했다. S10-01·02와 공통 회귀에 차단 결함이 없었다.
- Batch 상한은 120분·35파일·6커밋이다. 최초 요청의 “끝날때 까지 모두 승인”을 검증 통과 조건으로 적용한다. 추가 사용자 응답은 없었다. P4 시작 명령을 15시 45분에 실행해 초기 구간이 빠졌다. 미관측 편집·전사 시간은 추정하지 않았다.

<a id="integration"></a>

## 최종 승인과 통합

원 요청의 조건부 사전 승인을 독립 PASS 확인 후 보고서 513ab8637에 적용했다. local/devel 통합 커밋 912d90bd8f46f11f47a7bd3b50fbb589e420c174의 트리는 승인한 트리 a9d67e415439a6f5fb41d9adb0048d951fc11c17과 같다. 승인 근거 연결과 종료 전 검사에서 품질 위반 0건이었다.

통합 후 단위 176건, 앱·SPA 빌드, 게시와 Studio Chrome 검사 및 문서 검사에 통과했다. Graphify를 한 번 갱신했다. 소스 줄바꿈과 번들 안의 HTML 줄바꿈, 해시가 붙은 자산 참조를 정규화한 뒤 소스 106개와 앱·SPA 자산 17개의 내용이 모두 일치했다. 통합본 앱과 SPA 진입 파일은 app-CUqaXGPA.js와 spa-DrLEFHiy.js다. 원본 저장소 aiworks/.scratch/task_m6_370/integration에 해시와 검사 로그를 보관했다.

2026년 12월 20일 15시 58분 27초 KST에 [#370](https://github.com/NowOne/now-msa/issues/370)을 완료로 종료하고 CLOSED·COMPLETED를 확인했다. 보고 기록 포함 11파일·4커밋, 실행 35분 이내다. 원격 push와 운영 변경은 없고 전용 트리와 브랜치는 유지했다.
