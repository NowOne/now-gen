# M6 · [#376](https://github.com/NowOne/now-msa/issues/376) 업무별 SPA 전환 판정

[전체 업무 빌드](../../../docs/manual/webui/now-js-migration.md#spa-plan)는 회사와 권한을 확인한 뒤 서버가 제공한 메뉴 ID로 [등록 화면](../../../now-ui/now-js/src/spa/admin.ts)을 연다. **현행 서버의 신규 업무 메뉴 배포는 보류한다.** 격리 관리자 계정의 실제 메뉴 응답은 hr-dept-user 하나였다. 서버는 대표 화면과 게시본만 반환한다. 기존 업무는 MVC·선택 앱으로 유지한다. 메뉴 계약이 확대되면 시험 메뉴 공급을 제거하고 동일 계정과 경로로 다시 비교한다.

[계획](../../plans/2026_12/task_m6_376.md)에 따라 선택 앱의 화면·검증·저장·정리 함수를 재사용했다. 기존 SPA 주소의 menu 값으로 이력을 복원한다. 임의 URL과 미등록 업무는 거부한다. 회사·세대 불일치와 권한 회수 시 화면 상태를 제거한다. 기본 SPA는 관리자 업무 모듈과 CMS 항목을 제외한다. 서버·DBML·GraphQL 스키마 변경은 없다.

## 수락 결과

Windows, JDK 25, Gradle 9.1.0, Node 24.24.0, pnpm 10.34.10, Chrome 159.0.8154.108. 선택 앱은 기존 [M8 검사](../../../scripts/test/nowjs-vite.cjs)를 실행했다. SPA는 같은 JAR의 임시 H2에서 메뉴 응답에 시험 항목만 추가했다. 세션 증명과 GraphQL은 실제 서버를 사용했다. 별도 [브라우저 시험](../../../now-ui/now-js/examples/verify-admin.mjs)은 메뉴·세션·업무 응답을 대역으로 제공한다.

| 조건 | 선택 앱과 기존 계약 | SPA 결과와 전환 조건 |
| --- | --- | --- |
| S12-01 HR | 일반 그룹 4개와 VG 2개. 사용자 e2eMember4의 계정 member4와 ACTIVE, 대표 부서와 일반 소속 보존. 부서 이동 대상에서 VG와 본인 제외 | 두 목록에서 선택 전 0건, e2eTeam 선택 시 e2eLink10 1건. VG에 deptoid0002 없음. 메모만 수정하고 joboid08 유지. 부서 deptoid0003을 연구소 아래에서 deptoid0004로 이동한 전후 e2eLink7·e2eMember1·일반 소속 N 일치. 대표 소속 변경과 미허용 계정 조작은 전환 대상에서 제외한다. |
| S12-02 AM | 10개 화면, 역할 대상 부여·회수·재부여와 관계 원복. 회수 시 두 탭 데이터 제거, 재부여 뒤 2개 복구. 회수된 계정은 메뉴 1개, 기존 URL·A2UI 선택 화면·세션 증명 모두 200, GraphQL 조회·변경은 ACCESS_DENIED, e2eAdmin 유지 | 시험 메뉴의 역할 3행·메뉴 20행·역할 대상 3행. 대역에서 업무 증명이 403일 때 두 탭 제거, 쓰기 0건. #335에서 메뉴·직접 접근·게시본·API 판정이 일치할 때까지 해당 경로 보류 |
| S12-03 회사·공통 | 회사 2개, Client 2개, 로그인 이력 2개, 코드 58개. 회사·로그인 10화면, 공통 9화면. Client 이름과 URI·계정 연결, 설정·코드·IP 변경 및 복원 | 회사·Client 각 2행과 코드 첫 20행. 대역 A→B 전환 시 입력 0개, B 재진입 검색값 공백. 이전 AM·CMS 직접 진입 거부. Client 로그인 URI·IP 허용과 거부는 #336에서 재검사. 동기화는 기존 조회만 유지하고 #337의 실행 권한·상태 계약 전까지 SPA 진입과 실행 차단 |
| S12-04 CMS | 13개 화면, 콘텐츠 2건과 Revision 4건. 이전 초안 복원 후 공개본 보존, 별도 검토자 승인, 예약·게시와 공개 본문 확인. 일반 계정 세션 증명 403, 직접 화면 500, 콘텐츠·Revision 거부와 비공개 행 0건. 직접 화면 응답은 #335 보류 | e2eNotice의 e2eDraft를 두 편집 흐름에서 열고 선행 변경 후 입력 보존·최신본 대조·명시적 재저장. 제목 Concurrent S12와 본문 일치. e2ePrevious 복원 뒤 이전 본문과 e2eLive 유지. e2eReview 게시 후 liveRevOid는 e2ePending. #338 공개 미리보기와 #332 미디어는 각각 공개 권한·첨부 계약 확인 후 재검사 |

## 실행 원본

전용 작업 트리 aiworks/.scratch 아래 baseline.log와 final.log에서 단위 29파일 176건 전후 일치. 타입·린트·소비자·제품·선택 앱·SPA 빌드·세션·게시본·작업 화면 통과. 최초 메뉴 0/12 실패 후 ko/en과 390·1280px에서 키보드 진입, 재진입, 가로 잘림, 권한 회수와 직접 접근을 13개 메뉴로 두 차례 확인했다. 트리 크기 변경 오류와 거부 시 GraphQL 모듈 요청 1건을 수정하고 각각 0건을 확인했다. Windows 줄바꿈은 동일 인덱스를 build/376에 LF로 추출했다. 임시 진단 파일 때문에 실패한 형식 검사는 실제 작업 트리 format.log에서 통과했다.

기본 JS 번들 누락과 동시 검사 충돌 후 minifyJS와 순차 재검사로 공식 HR·tenant·CMS 각각 1건 통과. build/test-evidence의 162638·162346·162512 및 aiworks/.scratch의 hr-retry.log, tenant-offline.log, cms-offline.log를 참조한다. waterfall.py scope --impact의 등록 도메인은 없고 UI 반복 대상이다. JAR 검사 첫 시도에서 숨겨진 트리 헤더 선택과 CMS 자료 누락을 확인했다. 표시 행과 DRAFT 자료로 재실행했다. m8-final.log, build/376/s12.gradle 및 build/376/build/s12 아래 core·cms의 jar.json과 spa·repeat의 probe.json, scripts/test/nowjs-vite.cjs에 결과와 절차를 보관했다. 반복 실행에서 e2eNotice 초안은 e2eDraft → NOW01MA9658XXE3VVT81DXJAVN8AG → NOW01MA9659APF3K9TB5ZV3XPKEQV → NOW01MA965AA9FHQRJN3XBWBZEPJQ로 바뀌었다. 본문 재저장과 복원, 일반 소속 수정, 게시 예약과 실행, 부서 이동 각 1회로 총 6건이며 새 콘솔 오류는 0건이었다.

assets.log에서 선택 앱 7개와 전체 SPA 21개 자산이 JAR과 일치했다. 최소 SPA의 JS 전체에서 CMS 문자열 0건, 전체 SPA에서 카탈로그·업무·편집기 3개 파일을 확인했다.

| 자산 | SHA-256 |
| --- | --- |
| 선택 앱 app-BcWmFfIG.js | 322ecf30c564c3c0503dd7b2ea935b801961b3677c4cc549682f63405a95b944 |
| 전체 SPA spa-abne4D0c.js | 305c026bd2ae9bf6ec98661d1ba27d152c7a00863c830869fd770cdc3f81a753 |
| 최소 SPA spa-tCPBAOAm.js | 44ee58551b4e8c6f33416c8732a188492dd3909881d142895c77f547203ab160 |

Batch 기본 120분·35파일·6커밋. P4는 16시 35분 38초부터 측정해 초반 구간이 누락됐다. 누락값은 추정하지 않았다.

## 검증 1회차 · FINAL

- 검증 HEAD 8aa34ad7f64de1c51d2bf98287126dc9a3b3617a · 트리 1367855592bdd20cc9430197b7d3bfc7c3116183
- 판정 PASS
- 구현에 참여하지 않은 verify376이 2026년 12월 20일 16시 38분 24초부터 16시 39분 00초 KST까지 local/task376에서 Full HIGH Batch 계획 §1, 공식 본문 및 기준 0e112d52a0b69d44a87f0370480eaf29f953ae10 이후 변경 10개를 대조했다. 검사 전후 HEAD와 트리가 일치했고 미커밋 변경이 없었다.
- Chrome에서 메뉴와 증명 각각 13개, 쓰기 0건을 재현했다. 단위 176건을 재실행하고 최소·전체 CMS 포함 파일 0개와 3개를 확인했다. 네 수락 항목과 공식 E2E, JAR, 소비자·형식·빌드·문서 원본을 대조했다. 신규 회귀와 차단 결함은 없었다. 위의 서버 의존 경로는 보류한다.
- 사용자의 “끝날때 까지 모두 승인”을 검증 통과 조건부로 적용한다. 별도 사후 답변은 없었다.

## 통합과 종료

검증 통과 조건부 사전 승인을 보고서 81270936c3095136f2fbab907e71b859de8b534f에 적용했다. local/devel 통합 e5eaa31f55a8eaf64a4e1f175248cd3432a29939의 트리 fb9aca58adec2676706903f6737860ad7e722f79가 승인본과 일치했다. P4 연결과 종료 전 검사 위반은 0건이다.

통합 후 단위 176건, Chrome 13개 메뉴 두 차례와 문서 검사를 통과했다. 다시 빌드한 선택 앱 7개·최소 SPA 12개·전체 SPA 21개 자산의 SHA-256이 검증본과 일치했다. Graphify를 한 번 갱신했다. 원본 저장소 aiworks/.scratch/task_m6_376에 검사 로그가 있다.

2026년 12월 20일 16시 41분 31초 KST에 GitHub #376을 종료하고 CLOSED·COMPLETED를 확인했다. 종료 기록 포함 11파일·4커밋이며 31분 이내에 진행했다. 원격 push와 운영 변경 없이 전용 브랜치와 작업 트리를 유지했다.
