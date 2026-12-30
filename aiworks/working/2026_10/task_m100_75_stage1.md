# CMS 콘텐츠 워크플로우·리뷰 이력 구현 단계 1 완료보고서

## 1. 작업 식별

- GitHub 이슈: [#75](https://github.com/NowOne/now-msa/issues/75) `[CMS] 콘텐츠 워크플로우·리뷰 이력 구현`
- 브랜치: `local/task75`
- 마일스톤: `m100`
- 수행계획서: `aiworks/plans/2026_10/task_m100_75.md`
- 구현계획서: `aiworks/plans/2026_10/task_m100_75_impl.md`
- 단계: 1~4 완료

## 2. 구현 내용

### 단계 1: 상태 전이·리뷰 계약 정의

- `CmsConst`에 `ReviewType`(SUBMIT/APPROVE/REJECT) 상수를 추가했다.
- `CmsConst.ContentStatus`에 허용 전이 맵(`ALLOWED_TRANSITIONS`)과 `isAllowedTransition`, `isValid`을 정의했다.
  - 허용 전이: `DRAFT→{REVIEW, ARCHIVED}`, `REVIEW→{DRAFT, PUBLISHED, ARCHIVED}`, `PUBLISHED→{DRAFT, ARCHIVED}`, `ARCHIVED→{DRAFT}`
- `CmsContentReviewRequest`를 추가해 리뷰 행위 요청 모델(tenant, cntOid, reviewerOid, feedback, reviewType)을 정의했다.
  - `from_status`/`to_status`는 요청 모델에 두지 않고 서비스 계층에서 계산한다.
- `CmsContentReviewRepository`에 `listByContent(compOid, cntOid)` SPI를 추가했다.
- `CmsContentRepository`에 `getForUpdate(compOid, oid)` SPI를 추가했다. tenant 범위 row lock 조회를 담당한다.
- `CmsContentReviewEntity`에 DBML 인덱스 `idx_now_cms_content_review_comp_cnt_time`를 반영했다.
- `CmsContentReviewJPARepository`에 tenant+content 범위 조회 쿼리(`insert_time asc, oid asc`)를 추가했다.
- `CmsContentReviewJPAdapterRepository`에 `listByContent` 구현과 append-only 강제(edit/remove → `UNSUPPORTED_OPERATION`)를 추가했다.
- `CmsContentJPAdapterRepository`에 `getForUpdate` 구현을 추가했다.

### 단계 2: 서비스 도메인 규칙 구현

- `CmsContentService`에 다음 operation을 추가했다.
  - `submitReview(compOid, cntOid, reviewerOid, feedback)`
  - `approveReview(compOid, cntOid, reviewerOid, feedback)`
  - `rejectReview(compOid, cntOid, reviewerOid, feedback)`
- `CmsContentReviewService`에 `listByContent(compOid, cntOid)`를 추가했다.
- `DefaultCmsContentService` 구현:
  - `repository.getForUpdate`로 콘텐츠 row를 잠근 상태에서 현재 상태를 판단한다.
  - 리뷰 액션별 **필요 이전 상태**(`requiredFromStatus`)와 허용 전이 맵을 모두 검사한다.
    - `submit`은 `DRAFT`에서만, `approve`/`reject`는 `REVIEW`에서만 허용한다.
    - `PUBLISHED → DRAFT`는 "새 작업 시작" 전이이므로 `reject`로 사용할 수 없다.
  - `submit`: `DRAFT → REVIEW`. `draft_rev_oid` 유지.
  - `approve`: `REVIEW → PUBLISHED`. `live_rev_oid`를 `draft_rev_oid`로 전환하고 `cnt_status=PUBLISHED`를 반영한다.
  - `reject`: `REVIEW → DRAFT`. `draft_rev_oid` 유지, `feedback` 필수.
  - 자기 승인/자기 반려 금지(작성자 = 검토자)를 검증한다.
  - tenant 불일치·콘텐츠 없음·필수값 누락을 검증한다.
  - 콘텐츠 상태 변경과 리뷰 이력 insert를 하나의 트랜잭션 경계에서 처리한다.
- `DefaultCmsContentReviewService`:
  - `listByContent` 위임.
  - `edit`/`remove`는 `UNSUPPORTED_OPERATION`으로 거부하여 append-only를 보장한다.

### 단계 3: GraphQL·InterService·REST 계약 연결

- `CmsContentGqlService`/`DefaultCmsContentGqlService`에 `listReviews`, `submitReview`, `approveReview`, `rejectReview`를 추가했다.
- GraphQL mutation controller에 `submitReview`, `approveReview`, `rejectReview`를 연결했다.
  - `injectReviewServerFields`가 tenant와 검토자를 로그인 사용자 정보로 덮어써 클라이언트 입력(`compOid`, `reviewerOid`)을 무시한다.
- GraphQL query controller에 `reviews(cntOid)`를 연결했다.
- `CmsContentInterService`/`DefaultCmsContentInterService`에 `listReviews(compOid, cntOid)` capability를 추가했다.
- persistence REST client/controller에 다음 endpoint를 쌍으로 추가했다.
  - 리뷰 이력 조회: `/rs_repository/listByContentCmsContentReview`
  - 콘텐츠 lock 조회: `/rs_repository/getForUpdateCmsContent`
- CMS GraphQL schema(`cms.graphqls`)에 `CmsContentReview` 타입, `CmsContentReviewRequest` input, `reviews` query, 리뷰 mutation 3종을 추가했다.

### 단계 4: 테스트 및 검증

- `DefaultCmsContentWorkflowTest`를 신규 작성했다. 19개 테스트.
  - 허용 전이 3종(submit/approve/reject)과 draft/live 포인터 처리
  - 리뷰 이력 기록 3종(from/to status, reviewer, feedback, insertUser)
  - 거부 전이 4종(중복 제출, 승인 대상 아님, 반려 대상 아님, 피드백 누락)
  - 자기 승인/자기 반려 거부 2종, 작성자 본인 제출 허용 1종
  - tenant 불일치·콘텐츠 없음·필수값 누락 4종
  - 허용 전이 맵 자체 검증 1종
- `CmsContentReviewPersistenceTest`를 신규 작성했다. 3개 테스트.
  - tenant 범위 리뷰 이력 조회와 입력 순 정렬
  - 범위 누락 시 빈 목록
  - append-only(edit/remove 거부)
- `CmsContentReviewGqlControllerTest`를 신규 작성했다. 3개 테스트.
  - 서버 소유 값(t tenant, reviewer) 주입
  - 클라이언트가 보낸 tenant/검토자 무시
  - submit/approve/reject 3종 경로
- `DefaultCmsContentInterServiceTest`를 신규 작성했다. 1개 테스트. 리뷰 이력 위임 검증.
- `DefaultCmsContentServiceTest`는 #74에서 생성된 테스트로, 서비스 생성자 시그니처 변경에 맞춰 수정했다.

### 문서 갱신

- `now-cms/GLOSSARY.md` §5.5 Reviews에 리뷰 액션별 필요 이전 상태·결과 상태·포인터 처리 표를 추가했다.
  - `PUBLISHED → DRAFT`가 `REJECT`로 사용될 수 없다는 규칙과 자기 승인 금지 규칙을 명시했다.

## 3. 변경 파일

| 영역 | 파일 |
| --- | --- |
| CMM | `CmsConst.java`, `CmsContentReviewRequest.java` |
| persistence | `CmsContentRepository.java`, `CmsContentReviewRepository.java` |
| persistence-jpa | content/review entity, repository, adapter |
| persistence-rest | content/review RestRepository |
| persistence-rest-controller | content/review controller |
| service | `CmsContentService.java`, `CmsContentReviewService.java` |
| service-default | `DefaultCmsContentService.java`, `DefaultCmsContentReviewService.java` |
| inter | `CmsContentInterService.java`, `DefaultCmsContentInterService.java` |
| graphql | content service/default/controller, `cms.graphqls` |
| 문서 | `GLOSSARY.md`, 수행계획서, 구현계획서, 본 보고서 |

## 4. 검증 결과

### 4.1 컴파일

다음 모듈 컴파일 성공:

- `now-cms-cmm`, `now-cms-persistence`, `now-cms-persistence-jpa`
- `now-cms-persistence-rest`, `now-cms-persistence-rest-controller`
- `now-cms-service`, `now-cms-service-default`
- `now-cms-inter`, `now-cms-inter-default`
- `now-cms-graphql-service`, `now-cms-graphql-service-default`, `now-cms-graphql-service-default-controller`
- `now-cms-webmvc-server`

### 4.2 테스트

| 테스트 클래스 | 결과 |
| --- | --- |
| `DefaultCmsContentWorkflowTest` | 19 tests 성공 |
| `DefaultCmsContentServiceTest` | 7 tests 성공 |
| `CmsContentReviewPersistenceTest` | 3 tests 성공 |
| `CmsContentRevisionConstraintTest` | 2 tests 성공 |
| `CmsContentReviewGqlControllerTest` | 3 tests 성공 |
| `DefaultCmsContentInterServiceTest` | 1 tests 성공 |
| **합계** | **35 tests 성공** |

### 4.3 정적 검사

- `git diff --check` — 통과
- `docs/db/dbml/cms.dbml` 변경 없음(기존 엔티티 기능 개발)
- GenTest 실행 없음

## 5. 남은 사항과 제약

- now-am 권한 resource/action 문자열이 아직 확정되지 않았다. 이번 이슈는 서버 소유 값 주입과 자기 승인 금지 규칙으로 대응했고, 권한 리소스 문자열 연동은 후속 보안 이슈에서 처리한다.
- 실제 동시 요청을 사용하는 스레드 기반 동시성 테스트는 추가하지 않았다. 현재 검증은 content row `PESSIMISTIC_WRITE` lock + 상태 불일치 거부 규칙의 구현과 단위 테스트로 구성한다. 잠금 직렬화 자체의 다중 인스턴스 동작 검증은 별도 시나리오가 필요하다.
- 승인 시 `live_rev_oid` 전환과 `cnt_status=PUBLISHED` 변경은 함께 처리하지만, `pub_status`와 발행 이벤트(`now_cms_content_publish`) 연동은 이슈 #77 범위다.
- 리뷰 이력 조회 API는 tenant 범위를 필수로 하지만, 리뷰 행위의 소유자 확인은 `owner_user_oid` 기준이다. 조직 계층 기반 승인 권한 위임은 별도 이슈로 남긴다.
- CMS WebUI 화면(리뷰 목록/검토 화면)은 이슈 #83 범위다.
- 통합 서버의 GraphQL schema 수집·권한 매핑 검증은 이슈 #84 범위다.

## 6. 승인 요청

단계 1~4의 구현과 검증 결과를 확인해 주세요. 승인하면 최종 결과보고서를 작성하고 오늘 할 일을 갱신하겠습니다. Git commit과 GitHub 이슈 종료는 최종 승인 후 별도 승인 절차로 수행합니다.
