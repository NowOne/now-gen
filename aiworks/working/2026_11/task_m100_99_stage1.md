# CMS 콘텐츠 워크플로우·리뷰 이력 구현 Stage 1 완료보고서

## 1. 작업 식별·승인 상태

- 이슈: [#99](https://github.com/NowOne/now-msa/issues/99) `[CMS] 콘텐츠 워크플로우·리뷰 이력 구현`
- 마일스톤: GitHub `V1.0.0` (플랫폼 번호 2), 문서 식별자 `m100`
- 브랜치: `local/task99` (기준 HEAD `9d1961808`)
- 승인된 수행계획서: `aiworks/plans/2026_11/task_m100_99.md` v1 (2026-11-07, 승인 완료)
- 승인된 구현계획서: `aiworks/plans/2026_11/task_m100_99_impl.md` v1 (2026-11-07, 승인 완료)
- 이번 Stage: **Stage 1 — 리뷰 규칙 계층** (`now-cms-cmm` · `service-default` 가드)
- 승인 근거: 사용자 대화 메시지 `승인` (2026-11-07). Stage 1 소스 수정·커밋 허용 범위가 명시되었다.
- 시스템 날짜: `2026-11-07` → `yyyy_mm = 2026_11`, `yyyymmdd = 20261107`

## 2. Stage 목표

`CmsConst` 에 리뷰 액션별 **엄격한 규칙 맵**을 세우고, `CmsContentGuard` 에 리뷰 액션 검증 3종을 추가한다. 이 단계는 **규칙만** 정의하며 상태 전환·저장은 Stage 2 에서 수행한다.

## 3. 변경 내용

### 3.1 `CmsConst.ReviewType` — 액션별 규칙 맵 추가

`now-cms/now-cms-cmm/src/main/java/com/nowone/cms/cmm/constant/CmsConst.java` 에 `ReviewType.Rule` record 와 `RULES` 맵을 추가했다.

| `review_type` | 필요한 이전 상태 | 결과 상태 | 서비스중 포인터 이동 |
| --- | --- | --- | --- |
| `SUBMIT` | `DRAFT` | `REVIEW` | 없음 |
| `APPROVE` | `REVIEW` | `PUBLISHED` | `draft_rev_oid` 로 전환 |
| `REJECT` | `REVIEW` | `DRAFT` | 없음 |

- 이 맵은 `CmsConst.ContentStatus.ALLOWED_TRANSITIONS` 와 **별개**다. 일반 전이 맵은 콘텐츠 상태가 움직일 수 있는 방향을 기술하고, 이 맵은 리뷰 행위가 요구하는 이전 상태와 결과를 기술한다.
- `ContentStatus.isAllowedTransition(REVIEW, ARCHIVED)` 는 `true` 이지만 **리뷰 액션으로는 `ARCHIVED` 로 갈 수 없다.** 이 분리 자체가 테스트로 고정된다.
- 보조 판정 메서드 2종을 추가했다.
  - `ruleOf(reviewType)` — 규칙 조회. 알 수 없는 타입은 `null`.
  - `requiresIndependentReviewer(reviewType)` — `APPROVE` / `REJECT` 만 `true` (`SUBMIT` 은 작성자 본인이 수행).
  - `requiresFeedback(reviewType)` — `REJECT` 만 `true`.
- 기준은 `now-cms/GLOSSARY.md` §5.5 Reviews 다.

### 3.2 `CmsContentGuard` — 리뷰 액션 검증 3종 추가

`now-cms/now-cms-service-default/src/main/java/com/nowone/cms/service/util/CmsContentGuard.java` 에 다음을 추가했다. 기존 가드와 동일하게 **상태 기계 규칙만 판단하고 JPA 를 참조하지 않는다.**

| 메서드 | 판단 | 실패 시 |
| --- | --- | --- |
| `assertReviewActionAllowed(reviewType, currentStatus)` | 액션의 필요 이전 상태와 현재 상태 일치 | `INVALID_STATUS` (`cntStatus`) / 알 수 없는 액션은 `DATA_VALIDATE_ERROR` (`reviewType`) |
| `assertNotSelfReview(reviewType, content, reviewerOid)` | `APPROVE` / `REJECT` 에서 리뷰어 == `owner_user_oid` 이면 거부 | `ACCESS_DENIED` (`reviewerOid`) |
| `assertFeedbackRequired(reviewType, feedback)` | `REJECT` 는 `feedback` 이 공백이면 거부 | `DATA_VALIDATE_ERROR` (`feedback`) |

- JavaDoc 에 **"검사는 콘텐츠 행을 잠근 뒤 수행해야 한다"** 는 근거를 명시했다. 잠그지 않고 읽으면 동시 리뷰 요청이 모두 통과해 이력이 중복 생길 수 있다.
- `assertNotSelfReview` 는 `content == null` 이면 `DATA_NOT_FOUND` 를 먼저 던진다(기존 `assertOwned` 과 동일한 순서).

### 3.3 테스트

`now-cms/now-cms-service-default/src/test/java/com/nowone/cms/service/impl/CmsContentGuardTest.java` 에 **10개** 테스트를 추가했다. 기존 5개는 그대로 유지한다(총 15개).

| 테스트 | 검증 내용 |
| --- | --- |
| `리뷰_제출은_작성중_상태에서만_허용한다` | `SUBMIT` 은 `DRAFT` 에서만, `REVIEW` 에서 시도하면 `INVALID_STATUS` |
| `리뷰_승인과_반려는_리뷰중_상태에서만_허용한다` | `APPROVE` / `REJECT` 는 `REVIEW` 에서만. `DRAFT`·`PUBLISHED`·`ARCHIVED` 는 거부 |
| `일반_전이맵에서_가능한_전이라도_리뷰_액션으로는_수행할_수_없다` | `isAllowedTransition(REVIEW, ARCHIVED) == true` 이지만 리뷰로는 `ARCHIVED` 불가. **두 맵의 분리를 고정** |
| `알_수_없는_리뷰_액션은_거부한다` | `"UNKNOWN"` / `null` 은 `DATA_VALIDATE_ERROR` |
| `리뷰_액션_규칙_맵은_일반_전이맵과_별개다` | `RULES` 크기 3, 액션별 이전/결과 상태와 포인터 이동 정책 |
| `작성자는_자기_콘텐츠를_승인하거나_반려할_수_없다` | `APPROVE` / `REJECT` + 동일 사용자 → `ACCESS_DENIED` |
| `작성자는_자기_콘텐츠를_리뷰에_제출할_수_있다` | `SUBMIT` + 동일 사용자 → 허용 |
| `다른_사용자는_콘텐츠를_승인하거나_반려할_수_있다` | 다른 사용자 → 허용 |
| `반려에는_피드백이_필수다` | `REJECT` + 공백/`null` → `DATA_VALIDATE_ERROR` |
| `제출과_승인에는_피드백이_필수가_아니다` | `SUBMIT` / `APPROVE` 는 `feedback` 없어도 통과 |

## 4. 구현계획서 대비 조정 사항

**없음.** Stage 1 의 변경 파일 3개와 내용(§3.1·§3.2·§3.3)이 구현계획서 §3 Stage 1 과 일치한다.

## 5. 검증 결과

| 명령 | 결과 | 근거 |
| --- | --- | --- |
| `./gradlew :now-cms:now-cms-cmm:test :now-cms:now-cms-service-default:test` | **PASS** | 54건 통과 / 실패 0. `CmsContentGuardTest` 15건(기존 5 + 신규 10) 통과 |
| `./gradlew :now-cms:now-cms-cmm:test :now-cms:now-cms-persistence-jpa:test :now-cms:now-cms-service-default:test :now-cms:now-cms-graphql-service-default-controller:test :now-cms:now-cms-inter-default:test` | **PASS** | now-cms 5모듈 **91건 통과 / 실패 0** (기준선 81건 + 신규 10건). 실패 0 |
| `./gradlew :now-cms:now-cms-cmm:spotlessApply :now-cms:now-cms-service-default:spotlessApply` | **PASS** | 본 Stage 의 3개 파일은 **재실행 시 변하지 않는다**(Palantir Java Format 2.100.0 안정). 범위 밖 3개 파일은 spotless 가 매번 재포맷하므로 `git checkout --` 로 HEAD 복원 |
| `git diff --check` | **PASS** | 공백 오류 0건 |
| `git status --short` | **PASS** | 변경 파일이 Stage 1 대상 3개 + 계획 문서 3개로 한정됨 |

- **미실행**: `now-cm-webui` `dist/` 번들 재생성 없음(관리자 서버 테스트 미실행). GenTest 미실행(금지). `:now-cm:now-cm-gen:test` 미실행(금지). 루트 `build` / `test` 미실행(금지). `graphify update .` **미실행** — 소스 변경이 발생했으므로 Stage 5 에서 일괄 수행한다.

## 6. 변경 파일

| 파일 | 변경 내용 |
| --- | --- |
| `now-cms/now-cms-cmm/src/main/java/com/nowone/cms/cmm/constant/CmsConst.java` | `ReviewType.Rule` record · `RULES` 맵 · `ruleOf` · `requiresIndependentReviewer` · `requiresFeedback` 추가 (+68줄) |
| `now-cms/now-cms-service-default/src/main/java/com/nowone/cms/service/util/CmsContentGuard.java` | `assertReviewActionAllowed` · `assertNotSelfReview` · `assertFeedbackRequired` 추가 (+67줄) |
| `now-cms/now-cms-service-default/src/test/java/com/nowone/cms/service/impl/CmsContentGuardTest.java` | 신규 테스트 10개 + `CmsContent` import (+135줄) |

- 부수 효과로 범위 밖 파일 3개(`CmsContentRevision.java` · `CmsContentEventListener.java` · `CmsContentRevisionEventListener.java`)가 spotless 에 의해 재포맷되었고, **HEAD 로 복원하여 커밋 대상에서 제외**했다.

## 7. 위험·미해결 사항

1. **규칙만 있고 동작은 없다.** 이 Stage 는 규칙을 정의할 뿐 상태를 바꾸지 않는다. `SUBMIT` / `APPROVE` / `REJECT` operation 은 Stage 2 에서 구현된다.
2. **`assertReviewActionAllowed` 는 현재 상태를 인자로 받는다.** 잠금·재검사는 Stage 2 의 서비스 계층이 담당한다. 가드가 잠금을 소유하지 않는다는 점을 JavaDoc 에 명시했다.
3. **`Rule.publishLiveRevision` 은 Stage 1 에서는 참조되지 않는다.** Stage 2 의 `APPROVE` 경로가 `publishRevision` 호출 여부를 판단하는 데 쓴다. Stage 1 시점에는 미사용 필드다.
4. **권한은 여전히 동작하지 않는다.** `GqlSchemaMappingAspect` 가 만드는 권한 경로(`GQL:CmsContentMutation.submitReview` 등)는 아직 리소스 등록이 없어 `DefaultAmAccessChecker` 가 통과시킨다. D11 에 따라 #107 범위다.
5. **`CmsContentReviewEventListener` 는 Spring 빈 미등록** 상태다. Stage 2 가 발행할 리뷰 이벤트의 소비자가 아직 없다. 기존 공백(GLOSSARY §14 항목 12)과 같은 계열이며 범위 밖이다.

## 8. Skill Router 결과

```yaml
phase: STAGE_N
issue: 99
milestone: m100
classification:
  taskTypes: [NEW_FEATURE, TEST]
  risk: HIGH
  rationale: '이슈 위험도는 HIGH 유지. 이번 Stage 는 규칙 정의와 단위 테스트만이라 실제 위험은 MEDIUM 이하다'
approvedScope: 'Stage 1 — CmsConst.java · CmsContentGuard.java · CmsContentGuardTest.java'
selectedSkills:
  - name: java-coding-standards
    phase: STAGE_N
    reason: '명시적 타입·JavaDoc·Palantir 포맷 준수. var 미사용·인터페이스 주석 필수 규칙 준수'
    verifiedInstalled: true
  - name: tdd
    phase: STAGE_N
    reason: '규칙을 단위 테스트로 고정. 허용/거부 전이를 먼저 테스트로 표현'
    verifiedInstalled: true
  - name: hyper-waterfall
    phase: STAGE_N
    reason: '단계 승인 게이트와 보고서 작성'
    verifiedInstalled: true
requiredChecks:
  - 'CmsConst.ContentStatus 전이 맵과 ReviewType.RULES 가 서로 다른 출처인지 테스트로 고정'
  - 'Palantir Java Format 안정성(spotlessApply 재실행 시 무변경)'
  - 'now-cms 5모듈 회귀 91건 통과'
approvalGate: STAGE_APPROVAL
missingSkills: []
notes:
  - 'Router 출력은 제안이며 승인 증거가 아님'
```

## 9. 다음 단계 진입 조건

Stage 2 착수 조건(구현계획서 §3 Stage 2):

1. Stage 1 승인
2. Stage 2 소스 수정·커밋 허용 범위 지정
3. Stage 2 변경 파일(예정): `CmsContentService` · `CmsContentReviewService` · `DefaultCmsContentService` · `DefaultCmsContentReviewService` · `CmsContentReviewRepository` · `CmsContentReviewJPARepository` · `CmsContentReviewJPAdapterRepository` + 테스트 3종

## 10. 이번 Stage 결과 및 요청할 승인

- **수행**: `CmsConst.ReviewType` 에 액션별 규칙 맵과 보조 판정 3종 추가, `CmsContentGuard` 에 리뷰 액션 검증 3종 추가, `CmsContentGuardTest` 에 신규 테스트 10개 추가, now-cms 5모듈 회귀 91건 통과 확인, Palantir 포맷 안정성 확인, 범위 밖 spotless 재포맷 3개 파일 HEAD 복원.
- **검증**: now-cms **91건 통과 / 실패 0** (기준선 81 + 신규 10). `spotlessApply` 재실행 무변경. `git diff --check` PASS.
- **미실행**: 관리자 서버 테스트(Stage 3), `dist/` 번들 재생성, GenTest, `graphify update .`(Stage 5), 커밋·push·merge·Issue 종료.
- **현재 상태**: `STAGE_REVIEW_PENDING`. `current_stage` 승인 항목은 `PENDING` 이다.

### 요청할 승인

1. **Stage 1 승인** — §3 변경 내용(리뷰 액션 규칙 맵 + 가드 검증 3종 + 테스트 10개)과 §5 검증 결과를 승인해 주십시오.
2. **Stage 2 소스 수정·커밋 허용 범위 명시** — §9 의 변경 파일 목록과 테스트 3종으로 한정해 주십시오.
3. **`graphify update .` 실행 시점** — Stage 2 부터 소스가 계속 바뀌므로 Stage 5(통합 단계)에서 일괄 실행하는 안을 기본으로 제안합니다. Stage 2 마다 실행을 원하시면 지정해 주십시오.
