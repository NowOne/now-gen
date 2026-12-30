# CMS 콘텐츠 워크플로우·리뷰 이력 구현 Stage 2 완료보고서

## 1. 작업 식별·승인 상태

- 이슈: [#99](https://github.com/NowOne/now-msa/issues/99) `[CMS] 콘텐츠 워크플로우·리뷰 이력 구현`
- 마일스톤: GitHub `V1.0.0` (플랫폼 번호 2), 문서 식별자 `m100`
- 브랜치: `local/task99`
- 승인된 수행계획서: `aiworks/plans/2026_11/task_m100_99.md` v1 (2026-11-07)
- 승인된 구현계획서: `aiworks/plans/2026_11/task_m100_99_impl.md` v1 (2026-11-07)
- 이번 Stage: **Stage 2 — 서비스 리뷰 operation · 이력 insert-only**
- 승인 근거: 사용자 대화 메시지 `승인` (2026-11-07, Stage 1 승인 및 Stage 2 착수 지시)
- 시스템 날짜: `2026-11-07` → `yyyy_mm = 2026_11`, `yyyymmdd = 20261107`

## 2. Stage 목표

`CmsContentService` 에 리뷰 operation 3종(`submitReview` / `approveReview` / `rejectReview`)과 리뷰 이력 조회(`listReviews`)를 구현한다. 상태 전환과 불변 이력 insert 를 **하나의 트랜잭션**에 묶고, 리뷰 이력의 직접 쓰기 경로(`add` / `edit` / `remove`)를 차단한다.

## 3. 변경 내용

### 3.1 서비스 계약 (`now-cms-service`)

| 파일 | 변경 |
| --- | --- |
| `CmsContentService.java` | `submitReview(compOid, oid, reviewerOid)` · `approveReview(compOid, oid, reviewerOid, feedback)` · `rejectReview(compOid, oid, reviewerOid, feedback)` · `listReviews(compOid, cntOid)` 선언 (+59줄) |
| `CmsContentReviewService.java` | `listByContent(cntOid)` 선언 + **insert-only 계약 JavaDoc** (+10줄) |

- `reviewerOid` 는 **서버 소유 값**이므로 서비스가 로그인 컨텍스트를 읽지 않고 호출자가 넘긴다.
- `listReviews` 는 `compOid` 를 받아 **소유권을 검증한 뒤** 이력을 반환한다.

### 3.2 서비스 구현 (`now-cms-service-default`)

**`DefaultCmsContentService`** — 생성자에 `CmsContentReviewRepository` 를 추가하고(파라미터명 `cmsContentReviewRepository`), 리뷰 operation 을 구현했다.

`review(...)` private 공통 처리 순서(구현계획서 §2.3-2):

| 순서 | 처리 | 실패 시 |
| --- | --- | --- |
| 1 | 콘텐츠 행 **비관적 잠금** 조회 (`repository.getForUpdate(oid)`) | `DATA_NOT_FOUND` |
| 2 | 소유권 검증 (`assertOwned`) | `ACCESS_DENIED` |
| 3 | 액션의 **필요 이전 상태** 검증 — **잠금 이후** | `INVALID_STATUS` |
| 4 | 자기 승인 검사 (`assertNotSelfReview`) | `ACCESS_DENIED` |
| 5 | `REJECT` 피드백 필수 검사 (`assertFeedbackRequired`) | `DATA_VALIDATE_ERROR` |
| 6 | `APPROVE` 만 작업중 리비전 존재 사전 검사 | `DATA_VALIDATE_ERROR` (`draftRevOid`) |
| 7 | 상태 전환 | - |
| 8 | **리뷰 이력 1건 insert** (같은 트랜잭션) | 롤백 |
| 9 | 이벤트 발행 (`CmsContent.Event` · `CmsContentReview.Event`) | 커밋 후 발행 |

- **상태 전환 분기**
  - `SUBMIT` / `REJECT` : `repository.edit(before.toBuilder().cntStatus(rule.toStatus()).updateUser(reviewerOid).build())`. `draft_rev_oid` · `live_rev_oid` 는 건드리지 않는다.
  - `APPROVE` : **기존 `publishRevision(compOid, oid, draftRevOid)` 을 재사용**한다. 이 메서드는 이미 `canPublish`(=`REVIEW` 에서만 true) 검사 + `assertRevisionBelongsTo` + `live_rev_oid`·`cnt_status=PUBLISHED` 원자 갱신을 수행한다. 이벤트도 `publishRevision` 이 **한 번만** 발행한다(중복 발행 없음).
- **이력 행은 서버 계산값만 담는다.** `from_status` 는 전환 전 상태, `to_status` 는 `rule.toStatus()`, `reviewer_oid` 는 로그인 사용자. 클라이언트 입력값은 쓰지 않는다.
- `reviewRepository.add(...)` 로 직접 저장한다 — 리비전 precedent(`revisionRepository.add(...)`)와 동일하다. OID 발급과 `CmsContentReview.Event.ADD` 발행도 콘텐츠 서비스가 담당한다.

**`DefaultCmsContentReviewService`** — `add` / `edit` / `remove` 를 `CmException(UNSUPPORTED_OPERATION)` 으로 차단하고 `listByContent` 를 구현했다. 리비전 서비스와 동일한 precedent다.

### 3.3 영속성 (`now-cms-persistence`, `now-cms-persistence-jpa`)

| 계층 | 변경 |
| --- | --- |
| `CmsContentReviewRepository` | **`listByContent(cntOid)` 추가 — persistence SPI 신규는 이 1건뿐** |
| `CmsContentReviewJPARepository` | `@Query("select r from CmsContentReviewEntity r where r.cntOid = :cntOid order by r.insertTime asc, r.oid asc")` |
| `CmsContentReviewJPAdapterRepository` | `listByContent` 구현 — 리비전 어댑터와 동일 구조 |

- `insert_time` 이 같은 행이 있을 수 있어 `oid` 를 보조 정렬로 사용한다. 조회 결과의 순서가 흔들리지 않기 위한 정렬이다.

### 3.4 테스트 (신규 15건)

| 파일 | 신규 | 내용 |
| --- | --- | --- |
| `DefaultCmsContentServiceTest` | **8건** | 제출 전이·이력 내용, 잘못된 이전 상태 거부, 자기 승인 거부, 피드백 필수, 승인의 서비스중 포인터 이동, `draftRevOid` null 사전 검사, 반대의 전이, 이력 조회 소유권 |
| `CmsContentTransactionIntegrationTest` | **3건** | 리뷰 제출 end-to-end(상태+이력 동시 기록), **이력 insert 실패 시 상태 전환 롤백**, **동시 제출이 이력을 하나만 남김** |
| `DefaultCmsContentReviewServiceTest` | **4건 (신규 파일)** | `add` / `edit` / `remove` 차단, `listByContent` 위임 |

- 원자성 테스트는 서비스가 다음에 발급할 OID 를 미리 선점해(`nextOid()`) 리뷰 이력 insert 를 PK 충돌로 만들고, 콘텐츠 상태가 `DRAFT` 로 롤백되었는지 재조회한다.
- 동시성 테스트는 `CyclicBarrier` 로 두 스레드를 동시에 출발시켜 성공 건수와 남은 이력 수가 **모두 1 이하**이고 서로 같음을 확인한다. `CmsContentRepositoryLockTest` 와 동일하게 H2 의 잠금 대기 시간 초과 가능성을 허용하는 관대한 단언이다.

## 4. 구현계획서 대비 조정 사항

**없음.** 변경 파일 10개(수정 9 + 신규 1)와 내용(§3.1~§3.4)이 구현계획서 §3 Stage 2 와 일치한다. persistence SPI 신규 1건(`listByContent`)도 계획과 같다.

## 5. 검증 결과

| 명령 | 결과 | 근거 |
| --- | --- | --- |
| `./gradlew :now-cms:now-cms-persistence:test :now-cms:now-cms-persistence-jpa:test :now-cms:now-cms-service-default:test` | **PASS** | 80건 통과 / 실패 0. `CmsContentTransactionIntegrationTest` 9건(기존 6 + 신규 3), `DefaultCmsContentServiceTest` 30건(기존 22 + 신규 8), `DefaultCmsContentReviewServiceTest` 4건(신규) |
| `./gradlew :now-cms:now-cms-cmm:test :now-cms:now-cms-persistence-jpa:test :now-cms:now-cms-service-default:test :now-cms:now-cms-graphql-service-default-controller:test :now-cms:now-cms-inter-default:test` | **PASS** | now-cms 5모듈 **106건 통과 / 실패 0** (Stage 1 종료 시점 91건 + 신규 15건) |
| `./gradlew :now-cms:now-cms-persistence:spotlessApply :now-cms:now-cms-persistence-jpa:spotlessApply :now-cms:now-cms-service:spotlessApply :now-cms:now-cms-service-default:spotlessApply` (2회 실행) | **PASS** | Stage 2 대상 파일은 **재실행 시 변하지 않는다**. 범위 밖 3개 파일은 spotless 가 매번 재포맷하므로 `git checkout --` 로 HEAD 복원 |
| 포맷 적용 후 재검증 (5모듈) | **PASS** | 106건 통과 / 실패 0 |
| `git diff --check` | **PASS** | 공백 오류 0건 |

- **미실행**: `now-cm-webui` `dist/` 번들 재생성 없음(관리자 서버 테스트 미실행). GenTest 미실행(금지). `:now-cm:now-cm-gen:test` 미실행(금지). 루트 `build` / `test` 미실행(금지). `graphify update .` **미실행** — Stage 5 에서 일괄 수행.

## 6. 변경 파일 (10개)

| 파일 | 변경 내용 |
| --- | --- |
| `now-cms/now-cms-persistence/.../CmsContentReviewRepository.java` | `listByContent` 추가 — **SPI 신규 1건** (+10줄) |
| `now-cms/now-cms-persistence-jpa/.../repository/CmsContentReviewJPARepository.java` | `findByCntOidOrderByInsertTimeAsc` 추가 (+18줄) |
| `now-cms/now-cms-persistence-jpa/.../CmsContentReviewJPAdapterRepository.java` | `listByContent` 구현 (+25줄) |
| `now-cms/now-cms-service/.../CmsContentReviewService.java` | `listByContent` 선언 + insert-only JavaDoc (+10줄) |
| `now-cms/now-cms-service/.../CmsContentService.java` | 리뷰 operation 3종 + `listReviews` 선언 (+59줄) |
| `now-cms/now-cms-service-default/.../impl/DefaultCmsContentReviewService.java` | `add`/`edit`/`remove` 차단 + `listByContent` 구현 |
| `now-cms/now-cms-service-default/.../impl/DefaultCmsContentService.java` | 리뷰 operation 3종 + `listReviews` + `reviewRepository` 주입 (+160줄) |
| `now-cms/now-cms-service-default/src/test/.../DefaultCmsContentServiceTest.java` | 신규 8건 + `reviewRepository` mock (+156줄) |
| `now-cms/now-cms-service-default/src/test/.../CmsContentTransactionIntegrationTest.java` | 신규 3건 + 리뷰 엔티티·어댑터 연결 (+140줄) |
| `now-cms/now-cms-service-default/src/test/.../DefaultCmsContentReviewServiceTest.java` | **신규 파일** — insert-only 강제 4건 |

- 부수 효과로 범위 밖 파일 3개(`CmsContentRevisionRepository.java` · `CmsContentEventListener.java` · `CmsContentRevisionEventListener.java`)가 spotless 에 의해 재포맷되었고, **HEAD 로 복원하여 커밋 대상에서 제외**했다.

## 7. 위험·미해결 사항

1. **GraphQL 계약은 아직 없다.** 이 Stage 는 서비스 계층까지만이다. `submitReview` / `approveReview` / `rejectReview` / `reviews` 의 SDL·컨트롤러 계약은 Stage 3 이다.
2. **동시성 검증은 H2 인메모리 DB 기준이다.** 운영 DB 와 동일한 잠금 동작이라고 단정하지 않는다. 동시성 테스트는 관대하게 "성공 ≤ 1 且 이력 ≤ 1 且 두 값이 같음" 을 검증한다. 운영 DB 호환 환경에서 추가 검증이 필요하다.
3. **역할 기반 권한은 여전히 동작하지 않는다.** D11 에 따라 #107 범위다.
4. **`CmsContentReviewEventListener` 는 Spring 빈 미등록** 상태라 이번에 발행하는 리뷰 이벤트의 소비자가 없다. 기존 공백(GLOSSARY §14 항목 12)과 같은 계열이며 범위 밖이다.
5. **`publishRevision` 을 내부 호출한다.** 리뷰 operation 이 `@Transactional` 이므로 같은 트랜잭션에 participate 한다(프록시 경유 불필요). `CmsContent.Event.EDIT` 이 중복 발행되지 않는지 테스트로 확인하지는 않았다 — Stage 2 는 이벤트 발행 횟수를 검증하지 않는다.
6. **`listReviews` 는 소유권 검증만 하고 테넌트 격리는 하지 않는다.** 격리는 Schema-per-Tenant 이므로 이 검사는 격리 필터가 아니라 소유권 정합성 확인이다(기존 `listRevisions` 와 동일).

## 8. Skill Router 결과

```yaml
phase: STAGE_N
issue: 99
milestone: m100
classification:
  taskTypes: [NEW_FEATURE, TEST]
  risk: HIGH
  rationale: '이슈 위험도 HIGH 유지. 서비스 공개 계약 3종 추가와 이력 쓰기 차단이 포함된다'
approvedScope: 'Stage 2 — CmsContentService · CmsContentReviewService · DefaultCmsContentService · DefaultCmsContentReviewService · CmsContentReviewRepository · CmsContentReviewJPARepository · CmsContentReviewJPAdapterRepository + 테스트 3종'
selectedSkills:
  - name: java-coding-standards
    phase: STAGE_N
    reason: '명시적 타입·JavaDoc·Palantir 포맷 준수. 생성자 파라미터 명명 규칙 준수'
    verifiedInstalled: true
  - name: tdd
    phase: STAGE_N
    reason: '상태 전이·이력 내용·원자성·직렬화를 테스트로 고정'
    verifiedInstalled: true
  - name: verification-planning
    phase: STAGE_N
    reason: '원자성(롤백)과 동시성(직렬화) 증거 경로 확보'
    verifiedInstalled: true
  - name: hyper-waterfall
    phase: STAGE_N
    reason: '단계 승인 게이트와 보고서 작성'
    verifiedInstalled: true
requiredChecks:
  - 'now-cms 5모듈 106건 통과'
  - '이력 insert 실패 시 상태 롤백 증명'
  - '동시 제출이 이력을 하나만 남김 증명'
  - '리뷰 서비스 add/edit/remove 차단 증명'
approvalGate: STAGE_APPROVAL
missingSkills: []
notes:
  - 'H2 잠금 동작이 운영 DB 와 동일하다고 단정하지 않는다'
```

## 9. 다음 단계 진입 조건

Stage 3 착수 조건(구현계획서 §3 Stage 3):

1. Stage 2 승인
2. Stage 3 소스 수정·커밋 허용 범위 지정
3. Stage 3 변경 파일(예정): `cms.content.graphqls` · `cms.contentreview.graphqls` · `CmsContentGqlService` · `DefaultCmsContentGqlService` · `CmsContentMutationGqlController` · `CmsContentQueryGqlController` · `CmsContentGraphQlInput` · `CmsContentReviewMutationGqlController` · `cms.content.gql.query.js` · `cms.contentreview.gql.query.js` + `CmsContentGqlControllerTest`
4. **R6 기준선 재확인** — Stage 3 첫 검증에서 `:now-mvc-server:now-admin-mvc-server:test` 를 실행해 잔존 실패 기준선을 고정한다. `now-cm-webui` `dist/js/nowjs.*.min.js` 8개가 재생성되므로 **실행 직후 `git checkout --` 로 복원**한다.

## 10. 이번 Stage 결과 및 요청할 승인

- **수행**: `CmsContentService` 에 리뷰 operation 3종과 `listReviews` 추가, `DefaultCmsContentService` 에 3 operation 구현(잠금 → 규칙 검증 → 상태 전환 → 이력 insert, `APPROVE` 는 기존 `publishRevision` 재사용), `DefaultCmsContentReviewService` 의 `add`/`edit`/`remove` 차단, `listByContent` 조회 경로(SPI 1건 + JPA + 어댑터) 추가, 신규 테스트 15건 추가, now-cms 5모듈 106건 통과 확인, Palantir 포맷 안정성 확인, 범위 밖 spotless 재포맷 3개 파일 HEAD 복원.
- **검증**: now-cms **106건 통과 / 실패 0** (Stage 1 종료 시점 91 + 신규 15). 포맷 적용 후 재검증 동일. `git diff --check` PASS.
- **미실행**: 관리자 서버 테스트(Stage 3), `dist/` 번들 재생성, GenTest, `graphify update .`(Stage 5), 커밋·push·merge·Issue 종료.
- **현재 상태**: `STAGE_REVIEW_PENDING`.

### 요청할 승인

1. **Stage 2 승인** — §3 변경 내용(리뷰 operation 3종·이력 insert-only·`listByContent` 경로)과 §5 검증 결과를 승인해 주십시오.
2. **Stage 3 소스 수정·커밋 허용 범위 명시** — §9 의 변경 파일 목록으로 한정해 주십시오.
3. **R6 기준선 재확인 허용** — Stage 3 첫 검증에서 관리자 서버 테스트 실행 후 `dist/` 8개 복원하는 절차를 함께 허용해 주십시오.
