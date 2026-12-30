# CMS 콘텐츠 워크플로우·리뷰 이력 구현 최종 결과보고서

## 1. 작업 식별

- GitHub 이슈: [#75](https://github.com/NowOne/now-msa/issues/75) `[CMS] 콘텐츠 워크플로우·리뷰 이력 구현`
- 브랜치: `local/task75`
- 마일스톤: `m100`
- 수행계획서: `aiworks/plans/2026_10/task_m100_75.md`
- 구현계획서: `aiworks/plans/2026_10/task_m100_75_impl.md`
- 단계별 완료보고서: `aiworks/working/2026_10/task_m100_75_stage1.md`

## 2. 목표와 결과

`DRAFT → REVIEW → PUBLISHED → ARCHIVED` 콘텐츠 워크플로우를 구현하고, submit/approve/reject 리뷰 행위를 사용자·시간·이전/이후 상태와 함께 불변 이력으로 남기는 것이 목표였다.

최종적으로 다음 동작을 구현했다.

1. 허용 상태 전이 맵을 `CmsConst.ContentStatus`에 단일 위치로 정의하고, 허용되지 않은 전이는 거부한다.
2. 리뷰 액션별로 필요한 이전 상태를 강제한다. `submit`은 `DRAFT`에서만, `approve`/`reject`는 `REVIEW`에서만 허용한다.
3. `SUBMIT`/`APPROVE`/`REJECT` 행위를 `now_cms_content_review`에 insert-only 이력으로 기록하며 `from_status`, `to_status`, `reviewer_oid`, `insert_user`, `insert_time`을 함께 남긴다.
4. 승인 시 `live_rev_oid`를 `draft_rev_oid`로 전환하고 `cnt_status=PUBLISHED`를 반영한다. 반려·제출은 `draft_rev_oid`를 유지한다.
5. 콘텐츠 row `PESSIMISTIC_WRITE` lock 하에서 전이를 판단하고, 콘텐츠 상태 변경과 리뷰 이력 insert를 하나의 트랜잭션 경계에서 처리한다.
6. 작성자가 자기 콘텐츠를 승인/반려하는 것을 금지한다.
7. GraphQL·InterService·persistence REST가 동일한 도메인 operation을 사용하고, tenant와 검토자는 서버 소유 값으로 강제된다.

## 3. 이슈 완료 조건 충족 여부

| 완료 조건 | 결과 | 근거 |
| --- | --- | --- |
| 허용되지 않은 상태 전이가 거부된다 | 완료 | `requiredFromStatus` + `isAllowedTransition` 이중 검사, 거부 전이 테스트 4종 |
| 모든 리뷰 행위가 사용자·시간·이전/이후 상태와 함께 이력으로 남는다 | 완료 | `saveReviewHistory`가 컴포넌트 단위 테스트와 persistence 통합 테스트로 검증됨 |
| 동시 승인/반려와 중복 제출에 대한 정책과 검증이 있다 | 완료 | row lock 직렬화 + 상태 불일치 거부, 중복 제출/동시 전이 거부 테스트 |
| 리뷰 API와 UI/GraphQL 계약이 일치한다 | 완료 | GraphQL mutation 3종 + query `reviews`, InterService `listReviews`, REST endpoint, schema 일치 |

## 4. 주요 변경

### 4.1 CMM

- `CmsConst.ContentStatus`: 허용 전이 맵 `ALLOWED_TRANSITIONS`, `isAllowedTransition`, `isValid` 추가
- `CmsConst.ReviewType`: SUBMIT/APPROVE/REJECT 상수와 `isValid` 추가
- `CmsContentReviewRequest`: 리뷰 행위 요청 모델 신규 추가 (`from_status`/`to_status` 미포함)

### 4.2 Persistence

- `CmsContentRepository`: `getForUpdate(compOid, oid)` 추가 (tenant 범위 row lock)
- `CmsContentReviewRepository`: `listByContent(compOid, cntOid)` 추가
- `CmsContentReviewEntity`: DBML 인덱스 `idx_now_cms_content_review_comp_cnt_time` 반영
- `CmsContentReviewJPARepository`: tenant+content 범위 조회 쿼리 추가
- `CmsContentReviewJPAdapterRepository`: `listByContent` 구현, edit/remove를 `UNSUPPORTED_OPERATION`으로 거부
- `CmsContentJPAdapterRepository`: `getForUpdate` 구현

### 4.3 Service

- `CmsContentService`: `submitReview`, `approveReview`, `rejectReview` 추가
- `CmsContentReviewService`: `listByContent` 추가
- `DefaultCmsContentService`: lock 기반 전이 판단, 리뷰 액션별 필요 이전 상태, 자기 승인 금지, tenant 검증, 트랜잭션 경계 내 상태 변경 + 이력 insert 구현
- `DefaultCmsContentReviewService`: `listByContent` 위임, edit/remove 거부

### 4.4 API

- GraphQL: `submitReview`, `approveReview`, `rejectReview` mutation, `reviews(cntOid)` query 추가. controller가 tenant와 검토자를 서버 소유 값으로 덮어씀
- InterService: `CmsContentInterService.listReviews(compOid, cntOid)` 추가
- persistence REST: `/rs_repository/listByContentCmsContentReview`, `/rs_repository/getForUpdateCmsContent` 추가
- GraphQL schema: `CmsContentReview` 타입, `CmsContentReviewRequest` input, `reviews` query, 리뷰 mutation 3종 추가

### 4.5 문서

- `now-cms/GLOSSARY.md` §5.5 Reviews에 리뷰 액션별 필요 이전 상태·결과 상태·포인터 처리 표 추가

## 5. 검증 결과

### 5.1 컴파일

`now-cms`의 cmm, persistence, persistence-jpa, persistence-rest, persistence-rest-controller, service, service-default, inter, inter-default, graphql-service, graphql-service-default, graphql-service-default-controller, webmvc-server 모듈 `compileJava` 성공.

### 5.2 테스트

| 테스트 클래스 | 결과 |
| --- | --- |
| `DefaultCmsContentWorkflowTest` | 19 tests 성공 |
| `DefaultCmsContentServiceTest` | 7 tests 성공 |
| `CmsContentReviewPersistenceTest` | 3 tests 성공 |
| `CmsContentRevisionConstraintTest` | 2 tests 성공 |
| `CmsContentReviewGqlControllerTest` | 3 tests 성공 |
| `DefaultCmsContentInterServiceTest` | 1 tests 성공 |
| **합계** | **35 tests 성공** |

검증 내용:

- 허용 전이: `submit`(`DRAFT→REVIEW`, draft 유지), `approve`(`REVIEW→PUBLISHED`, live←draft), `reject`(`REVIEW→DRAFT`, draft 유지)
- 거부 전이: 중복 제출, 승인 대상 아님, 반려 대상 아님, `PUBLISHED→DRAFT`가 허용 전이여도 반려로 사용 불가
- 이력 기록: reviewType, reviewerOid, feedback, fromStatus, toStatus, insertUser, itemStatus
- 권한: 자기 승인/자기 반려 거부, 작성자 본인 제출 허용, 클라이언트 입력 tenant/검토자 무시
- tenant: 범위 누락 시 빈 목록, tenant 불일치 거부, 콘텐츠 없음 거부
- append-only: review edit/remove 거부 (service + persistence 양쪽)

### 5.3 기타

- `git diff --check` 통과
- `docs/db/dbml/cms.dbml` 변경 없음(기존 엔티티 기능 개발)
- GenTest 실행 없음

## 6. 남은 범위와 후속 연결

1. now-am 권한 resource/action 문자열 확정 및 CMS 권한 연동: 후속 보안 이슈. 현재는 서버 소유 값 주입 + 자기 승인 금지로 대응
2. `pub_status`·발행 이벤트(`now_cms_content_publish`)와 승인 시 `live_rev_oid` 전환의 원자적 연동: 이슈 #77
3. 다중 인스턴스 실제 동시 요청 스레드 테스트: 현재 row lock + 상태 불일치 거부 조합으로 검증, 별도 부하/동시성 시나리오로 확장 가능
4. 조직 계층 기반 승인 권한 위임: 별도 이슈
5. CMS WebUI 리뷰 화면: 이슈 #83
6. 통합 서버 GraphQL schema 수집·권한 매핑 검증: 이슈 #84

## 7. 최종 상태

- 이슈 #75 요구사항: 완료
- 소스/테스트 변경: 완료
- 관련 컴파일/테스트: 통과
- 단계별·최종 보고서: 작성 완료
- 오늘 할 일: 완료로 갱신
- Git commit: 작업지시자 승인 후 수행
- GitHub Issue 종료: 작업지시자 승인 후 수행
