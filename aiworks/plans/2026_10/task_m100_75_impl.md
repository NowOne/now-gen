# CMS 콘텐츠 워크플로우·리뷰 이력 구현 구현 계획서

## 1. 작업 식별

- GitHub 이슈: [#75](https://github.com/NowOne/now-msa/issues/75)
- 수행계획서: `aiworks/plans/2026_10/task_m100_75.md`
- 브랜치: `local/task75`
- 마일스톤: `m100`

## 2. 구현 목표

DBML의 기존 스키마를 변경하지 않고, 생성된 CMS 레이어를 직접 수정하여 콘텐츠 워크플로우 상태 전이 규칙과 submit/approve/reject 리뷰 불변 이력을 구현한다.

## 3. 단계별 구현 계획

### 단계 1: 상태 전이·리뷰 계약 정의

- `CmsConst`에 `ReviewType`(SUBMIT/APPROVE/REJECT) 상수를 추가한다.
- 허용 전이 맵을 `CmsConst.ContentStatus`에 정의한다(`DRAFT → REVIEW`, `REVIEW → DRAFT`, `REVIEW → PUBLISHED`, `PUBLISHED → DRAFT`, `PUBLISHED → ARCHIVED`, `DRAFT → ARCHIVED`, `ARCHIVED → DRAFT`).
- `cmm`에 리뷰 행위 요청 모델 `CmsContentReviewRequest`를 추가한다(tenant, cntOid, reviewerOid, feedback, reviewType).
- `CmsContentReviewRepository`에 tenant+content 범위 이력 조회 SPI(`listByContent`)를 정의한다.
- `CmsContentReviewEntity`에 DBML 인덱스 `idx_now_cms_content_review_comp_cnt_time`를 반영한다.
- `CmsContentReviewJPARepository`에 tenant+content 범위 조회 쿼리를 추가한다.
- `CmsContentReviewJPAdapterRepository`에 `listByContent` 구현과 append-only 강제(edit/remove 거부)를 추가한다.

**검증**
- 관련 모듈 `compileJava`
- Entity column/index와 DBML 대조
- Repository method의 tenant 조건 포함 여부 검토

### 단계 2: 서비스 도메인 규칙 구현

- `CmsContentService`에 다음 operation을 추가한다.
  - `submitReview(compOid, cntOid, reviewerOid, feedback)`
  - `approveReview(compOid, cntOid, reviewerOid, feedback)`
  - `rejectReview(compOid, cntOid, reviewerOid, feedback)`
- `CmsContentReviewService`에 `listByContent(compOid, cntOid)`를 추가한다.
- `DefaultCmsContentService` 구현:
  - content row `PESSIMISTIC_WRITE` lock 하에서 현재 상태를 읽는다.
  - 허용 전이가 아니면 거부한다.
  - submit: `DRAFT → REVIEW`, `draft_rev_oid` 유지.
  - approve: `REVIEW → PUBLISHED`, `live_rev_oid = draft_rev_oid`, `cnt_status = PUBLISHED`.
  - reject: `REVIEW → DRAFT`, `draft_rev_oid` 유지, 피드백 기록.
  - 자기 승인 금지(작성자 = 검토자) 검증을 한다.
  - tenant 불일치·콘텐츠 없음·필수값 누락을 검증한다.
  - 콘텐츠 상태 변경과 리뷰 이력 insert를 하나의 트랜잭션 경계에서 처리한다.
- `DefaultCmsContentReviewService`:
  - `listByContent` 위임.
  - `edit`/`remove`는 `UNSUPPORTED_OPERATION`으로 거부하여 append-only를 보장한다.

**검증**
- service 단위 테스트: 허용 전이 3종, 거부 전이, 자기 승인 거부, tenant 불일치, submit/approve/reject의 draft/live 처리
- persistence 통합 테스트: tenant 범위 이력 조회, append-only

### 단계 3: GraphQL·InterService·REST 계약 연결

- `CmsContentInterService`에 `listReviews(compOid, cntOid)` capability를 추가하고 구현체를 보완한다.
- GraphQL service/default에 리뷰 행위와 이력 조회를 추가한다.
- GraphQL controller에서 로그인 사용자의 `comp_oid`, 사용자 OID를 서버 소유 값으로 주입하고, 클라이언트가 보낸 `reviewer_oid`/`from_status`/`to_status`는 무시한다.
- CMS GraphQL schema(`cms.graphqls`)에 `CmsContentReview` 타입, input, Query/Mutation 필드를 추가한다.
- persistence REST client/controller에 리뷰 행위·이력 조회 endpoint를 쌍으로 추가한다.

**검증**
- controller/inter delegation 테스트
- 관련 graphql/inter/persistence-rest 모듈 `compileJava`
- CMS 서버 모듈 `compileJava`

### 단계 4: 동시성·회귀 검증 및 단계 보고

- 동시 승인/반려 시나리오에서 하나만 성공하고 나머지는 거부되는지 검증한다.
- 중복 제출(현재 상태 `REVIEW`)이 거부되는지 검증한다.
- tenant 불일치, append-only, 상태 전이 회귀 테스트를 실행한다.
- 변경 범위 diff를 검토하고 범위를 벗어난 변경이 없는지 확인한다.
- `aiworks/working/2026_10/task_m100_75_stage1.md`를 작성하고 승인 요청한다.

**검증**
- 범위 한정 테스트 전체 통과
- `git diff --check`
- 관련 모듈 compile 결과 기록

### 단계 5: 최종 보고서·할 일 갱신

- `aiworks/report/2026_10/task_m100_75_report.md`를 작성한다.
- `aiworks/todos/2026_10/todo_20261026.md`의 #75 상태를 완료로 갱신한다.
- 작업지시자의 최종 승인 후 commit 및 GitHub issue 종료를 수행한다.

## 4. 변경 범위

예상 파일/모듈:

- `now-cms/now-cms-cmm`
- `now-cms/now-cms-persistence`
- `now-cms/now-cms-persistence-jpa`
- `now-cms/now-cms-persistence-rest`
- `now-cms/now-cms-persistence-rest-controller`
- `now-cms/now-cms-service`
- `now-cms/now-cms-service-default`
- `now-cms/now-cms-inter`
- `now-cms/now-cms-inter-default`
- `now-cms/now-cms-graphql-service`
- `now-cms/now-cms-graphql-service-default`
- `now-cms/now-cms-graphql-service-default-controller`
- `now-cms/now-cms-webmvc-server/src/main/resources/graphqlall/cms.graphqls`
- 관련 테스트

이번 단계에서는 다음을 변경하지 않는다.

- `docs/db/dbml/cms.dbml` — 기존 스키마 기능 개발이므로 schema 변경이 필요하지 않으면 그대로 유지한다.
- GenTest source 및 GenTest 실행
- `now-cms-webmvc` 화면 구현 — 별도 이슈 #83
- `pub_status`/발행 이벤트 워커 — 별도 이슈 #77
- now-am 권한 resource/action 문자열 확정 — 후속 보안 이슈 (이번 이슈는 서버 소유 값 주입 + 자기 승인 금지 규칙을 적용)

## 5. 검증 예산

| 주장 | 책임 | 최소 증거 |
| --- | --- | --- |
| 허용 전이만 통과하고 나머지는 거부된다 | 단계 1~2 | service 전이 매트릭스 테스트 |
| 리뷰 행위가 사용자·시간·이전/이후 상태와 함께 이력으로 남는다 | 단계 2 | service 테스트 + persistence 통합 테스트 |
| 리뷰 이력은 불변이다 | 단계 2 | review edit/remove 거부 테스트 |
| 승인/반려가 draft/live 포인터를 규칙대로 처리한다 | 단계 2 | approve/reject 테스트 |
| 중복 제출·동시 승인/반려가 안전하게 거부된다 | 단계 4 | 상태 불일치 거부 테스트 + 동시 시나리오 |
| 권한/인증이 서버에서 수행된다 | 단계 3 | 서버 소유 값 주입 테스트 |
| tenant 경계를 넘을 수 없다 | 단계 1~3 | tenant mismatch 테스트 |
| API 계층은 동일한 도메인 규칙을 사용한다 | 단계 3 | delegation 테스트 + compile |

## 6. 완료 기준

- [ ] 단계 1~5가 완료된다.
- [ ] 관련 compile/test 및 회귀 검증이 통과한다.
- [ ] DBML과 Entity/constraint 대응을 확인한다.
- [ ] 단계별 완료보고서를 작성하고 승인을 받는다.
- [ ] 승인 전 Git commit 및 GitHub issue 종료를 수행하지 않는다.
