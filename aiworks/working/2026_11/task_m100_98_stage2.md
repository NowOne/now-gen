# CMS 콘텐츠 DTO 평탄화 및 add/edit 계약 복구 Stage 2 완료보고서

## 1. 작업 식별·승인 상태

| 항목 | 내용 |
| --- | --- |
| Issue | [#98](https://github.com/NowOne/now-msa/issues/98) `[CMS] 콘텐츠 DTO 평탄화 및 add/edit 계약 복구` |
| 마일스톤 | GitHub `V1.0.0` (플랫폼 번호 2), 문서 식별자 `m100` |
| 작업 브랜치 | `local/task98` (HEAD `6700172ee` 기준) |
| 현재 단계 | `STAGE_IMPLEMENTING` (stage 2) → 완료 후 `STAGE_REVIEW_PENDING` |
| 승인 상태 | 수행계획 v1 · 구현계획 v1 · Stage 1 · **Stage 2 소스 수정·커밋 허용** 모두 APPROVED (작업지시자 `승인`) |
| 이전 커밋 | `6700172ee` (Stage 1) |

## 2. Stage 목표

`CmsContentService.add(DTO)` / `edit(DTO)` 를 **실제 구현**으로 복구한다. 두 경로 모두 항상 새 리비전 1건을 만들고 작업중 리비전 포인터를 이동시킨다. `now_cms_cnt_rev` 의 NOT NULL 제약이 "리비전 없는 콘텐츠"를 허용하지 않으므로, 리비전을 만들지 않는 저장 경로는 존재하지 않는다.

## 3. 변경 내용

### 3.1 `CmsContentService` (계약)

| 항목 | 변경 |
| --- | --- |
| `add(CmsContent.DTO)` | **신규 선언**. `CmService.add(DTO)` 를 재선언해 도메인 규칙(항상 새 리비전 1건)을 JavaDoc 으로 고정 |
| `edit(CmsContent.DTO)` | **신규 선언**. `draftRevOid` 를 "편집 시작 시점의 기대값"으로만 쓰고 저장 결과는 서버가 결정한다는 규칙 명시 |
| `saveWithRevision(DraftDTO)` | **구형 경로로 유지**. GraphQL 공개 계약이 단일 DTO 로 교체되는 Stage 3 에서 함께 제거된다 |

`UNSUPPORTED_OPERATION` 으로 막던 `add` / `edit` 가 사라져 **`CmService` 공통 계약이 복구**되었다. 공통 그리드의 `addCmsContent` / `editCmsContent` 등록을 되살릴 수 있게 된다.

### 3.2 `DefaultCmsContentService` (구현)

```
add(dto)    ─┐
             ├─→ save(dto, creating)  ─→ ① 검증 ② 분기 ③ 잠금 조회·소유권·상태·충돌 검증
edit(dto)   ─┘                                ④ 버전 할당 ⑤ 리비전 insert ⑥ 포인터 이동 ⑦ 이벤트
```

| 순서 | 처리 | 실패 시 |
| --- | --- | --- |
| 1 | `validateSaveCommand` — 회사·소유자·`cntType`·`cntTitle`·`cntBody` | `DATA_VALIDATE_ERROR` |
| 2 | `assertNewContent` / `assertExistingContent` — 최초 저장은 OID 없어야, 수정은 OID 있어야 | `DATA_VALIDATE_ERROR` |
| 3 | 수정: 행 비관적 잠금 조회 → 소유권·상태·동시 수정 검증 | `DATA_NOT_FOUND` / `ACCESS_DENIED` / `INVALID_STATUS` / `draftRevisionConflict` |
| 4 | 버전 번호 할당 (`max(version_no)+1`, 잠금 안에서) | - |
| 5 | 리비전 insert (OID·버전·회사·감사값은 서버 결정) | UNIQUE 위반 시 롤백 |
| 6 | 메타 갱신 + `draft_rev_oid` 이동 (같은 트랜잭션) | 롤백 |
| 7 | 이벤트 발행 (`CmsContent.Event` ADD/EDIT, `CmsContentRevision.Event` ADD) | 커밋 후 발행 |

- **제목·요약 단일화**: 평탄화로 리비전 입력과 메타 입력이 같은 필드가 되었으므로 `resolveTitle` / `resolveSummary` 의 "리비전 우선" 규칙이 사라졌다. 메타 `cntTitle` / `cntSummary` 를 **그대로** 메타 행과 리비전 스냅샷 양쪽에 기록한다.
- **`applyRevision(content, revision)`** — 리비전 본문·SEO 9개 필드를 `CmsContent.DTO` 에 옮기는 **유일한 채움 지점**을 서비스 계층에 세웠다. 저장 결과에 바로 적용하며, Stage 3 의 단건 조회 경로도 같은 메서드를 쓴다.
- **구형 경로 위임**: `saveWithRevision(DraftDTO)` 는 `toSaveCommand()` 로 단일 명령에 합친 뒤 같은 `save()` 를 호출한다. 저장 로직이 둘로 갈리지 않는다.

### 3.3 `CmsContentGuard` (규칙)

| 메서드 | 변경 |
| --- | --- |
| `validateSaveCommand(CmsContent.DTO)` | `DraftDTO` 오버로드 → **단일 DTO 기준**으로 교체. `cntTitle` / `cntBody` 는 각각 단일 필드로 판정 |
| `assertNewContent(oid)` | **신규**. 최초 저장에 콘텐츠 OID 가 있으면 거부 |
| `assertExistingContent(oid)` | **신규**. 수정에 콘텐츠 OID 가 없으면 거부 |
| `assertOwned` · `assertEditable` · `assertDraftUnchanged` · `assertLivePointerUnchanged` · `assertRevisionBelongsTo` | **변경 없음** (#94 규칙 재사용) |

### 3.4 `CmsContentJPAdapterRepository` (영속성 경계)

클래스 JavaDoc 에 다음 사실을 고정했다.

- 9개 리비전 필드는 `now_cms_cnt` 에 대응 컬럼이 없으므로 이 어댑터는 **쓰지도 읽지도 않는다**.
- 채움은 `service-default` 가 리비전에서 가져와 수행한다.
- 이 9개 필드는 **검색 컬럼으로 쓸 수 없다**. `AbstractJPAAdapter.resolvePath()` 가 엔티티 속성 기준으로 찾기 때문이다.

## 4. 구현계획서 대비 조정 사항 (2건)

| 항목 | 계획서 원안 | 조정 | 사유 |
| --- | --- | --- | --- |
| `saveWithRevision` 제거 시점 | Stage 2 | **Stage 3 으로 이동** | `CmsContentGqlService` → `DefaultCmsContentGqlService` → `CmsContentMutationGqlController` → `CmsContentGraphQlInput` 이 이 메서드에 묶여 있다. SDL 의 `addWithRevision` 도 함께 바꿔야 스키마가 깨지지 않으므로 GraphQL 계약 교체와 동일 Stage 에서 처리한다. Stage 2 에서 제거하면 SDL 과 리졸버가 어긋나 런타임 장애가 난다 |
| 저장 결과에 본문 채우기 | 명시 없음 | **적용** | `add` / `edit` 가 본문 없는 DTO 를, `get` 이 본문 있는 DTO 를 돌려주면 같은 타입의 의미가 달라진다. `applyRevision()` 하나로 저장·조회 양쪽을 일관되게 한다 |

두 조정 모두 승인 범위(공개 계약·동작) 안이며, **각 단계 종료 시 빌드·테스트가 green** 인 상태를 유지한다.

## 5. 검증 결과

| 시각 | 명령 | 결과 |
| --- | --- | --- |
| 2026-11-07 02:31 | `compileJava` 6개 모듈 (service · service-default · persistence-jpa · graphql-service · graphql-service-default · graphql-service-default-controller) | BUILD SUCCESSFUL |
| 2026-11-07 02:34 | `:now-cms:now-cms-service-default:test` + `:now-cms:now-cms-persistence-jpa:test` | BUILD SUCCESSFUL — `DefaultCmsContentServiceTest` **18건**(기존 15 + 신규 3), `CmsContentTransactionIntegrationTest` 6건, `CmsContentGuardTest` 5건, 영속성 16건 통과 |
| 2026-11-07 02:36 | now-cms 5개 모듈 `test` | **BUILD SUCCESSFUL — 77건 통과, 실패 0** (기준선 70건 + Stage 1 신규 4건 + Stage 2 신규 3건) |
| 2026-11-07 02:38 | `spotlessApply` 3개 모듈 | 적용 완료. 범위 밖 파일 3개(이벤트 리스너 2 · `CmsContentGuardTest`)가 자동 재포맷되어 **HEAD 로 복원**했다 |
| 2026-11-07 02:39 | `:now-cms:now-cms-service-default:test` `:now-cms:now-cms-persistence-jpa:test` `:now-cms:now-cms-cmm:test` `--rerun-tasks` | BUILD SUCCESSFUL (1m 21s) — 복원 후 재확인 |

### 5.1 테스트 변경·추가

**`DefaultCmsContentServiceTest`** (15 → 18건)

| 테스트 | 상태 | 검증 내용 |
| --- | --- | --- |
| `최초_저장은_버전1_리비전을_만들고_작업중_포인터를_연결한다` | 수정 | `saveWithRevision` → `add` |
| `수정은_다음_버전번호_리비전을_만들고_서비스중_포인터를_보존한다` | 수정 | `saveWithRevision` → `edit` |
| `저장_결과에는_새_리비전의_본문과_SEO가_담긴다` | **신규** | `applyRevision` 가 본문·SEO 를 채우는지 |
| `예상_작업중_리비전이_다르면_충돌로_거부한다` | 수정 | `expectedDraftRevOid` → `draftRevOid` 기대값 |
| `필수값이_없으면_거부한다` | 수정 | 단일 DTO 기준으로 `cntType`·`cntBody`·`cntTitle`·`compOid`·`ownerUserOid` |
| `최초_저장에_콘텐츠_OID가_있으면_거부한다` | **신규** | `assertNewContent` |
| `수정_저장에_콘텐츠_OID가_없으면_거부한다` | **신규** | `assertExistingContent` |
| `구형_결합_저장_경로도_새_단일_명령으로_저장한다` | **신규** | 구형 경로 위임이 리비전 제목 우선 규칙을 유지하는지 |
| `범용_추가와_수정은_거부한다` | **삭제** | `add` / `edit` 가 이제 허용되므로 대체 |

**`CmsContentTransactionIntegrationTest`** (6건 유지) — `saveWithRevision` → `add` / `edit`, `expectedDraftRevOid` → `draftRevOid`. 트랜잭션 원자성·버전 미소비·UNIQUE 검증은 그대로 유지되고 **저장 결과에 본문이 담기는지** 검증 하나를 추가했다.

## 6. 변경 파일

| 파일 | 변경 |
| --- | --- |
| `now-cms/now-cms-service/src/main/java/com/nowone/cms/service/CmsContentService.java` | `add` / `edit` 계약 신규 선언, `saveWithRevision` 구형 명시 |
| `now-cms/now-cms-service-default/src/main/java/com/nowone/cms/service/impl/DefaultCmsContentService.java` | `add` / `edit` 구현, 공통 `save()` , `applyRevision()` , `toSaveCommand()` , `buildRevision()` 개편, `resolveTitle` / `resolveSummary` 제거 |
| `now-cms/now-cms-service-default/src/main/java/com/nowone/cms/service/util/CmsContentGuard.java` | `validateSaveCommand(CmsContent.DTO)` 로 교체, `assertNewContent` / `assertExistingContent` 추가 |
| `now-cms/now-cms-persistence-jpa/src/main/java/com/nowone/cms/persistence/jpa/CmsContentJPAdapterRepository.java` | 9개 필드 비대응 사실 JavaDoc 고정 |
| `now-cms/now-cms-service-default/src/test/.../DefaultCmsContentServiceTest.java` | 15 → 18건 |
| `now-cms/now-cms-service-default/src/test/.../CmsContentTransactionIntegrationTest.java` | `add` / `edit` 로 전환, 본문 검증 추가 |

## 7. 위험·미해결 사항

1. **구형 경로 잔존**: `saveWithRevision` / `DraftDTO` / `DraftInput` 이 Stage 3 까지 남아 있다. 저장 로직은 `save()` 하나로 합쳐져 **중복이 없다.** Stage 3 에서 제거한다.
2. **제목 단일화의 부작용**: 이전에는 리비전 제목이 메타 제목보다 우선했다. 이제 메타 제목이 두 곳의 값이 된다. 과거 리비전의 스냅샷 제목은 `CmsContentRevision.DTO` 에 그대로 남아 이력 조회에서 확인 가능하다.
3. **`add` / `edit` 의 소유자**: 최초 저장은 로그인 사용자, 수정은 기존 소유자를 보존한다. 요청의 `ownerUserOid` 는 API 계층에서 검증된다(Stage 3).
4. **미해결 (이번 Stage 범위 밖)**: 단건 조회의 본문 채움(Stage 3) · InterService live 경로(Stage 3) · GraphQL·UI 계약 교체(Stage 3) · 목록 조회 본문 미채움 · `item_status` NOT NULL 갭 · 이벤트 리스너 빈 등록.

## 8. Skill Router 결과

```yaml
phase: STAGE_N
classification:
  taskTypes: [NEW_FEATURE, REFACTOR, TEST]
  risk: MEDIUM
  rationale: '서비스 계층 쓰기 경로 교체. 공개 GraphQL 계약은 Stage 3 에서 교체하므로 이 Stage 는 동작 변경이 내부에 국한됨'
selectedSkills:
  - name: tdd
    phase: STAGE_N
    reason: 'add/edit 규칙(리비전 1건·포인터 이동·OID 검증)을 테스트로 고정'
    verifiedInstalled: true
  - name: java-coding-standards
    phase: STAGE_N
    reason: '명시적 타입·JavaDoc 필수·Palantir 포맷 준수'
    verifiedInstalled: true
  - name: code-review
    phase: STAGE_REVIEW
    reason: '저장 로직 중복 없음·원자성·포인터 소유권 회귀 검토'
    verifiedInstalled: true
requiredChecks:
  - 'now-cms 5개 모듈 회귀 77건 통과'
  - '구형 경로 위임이 저장 결과를 바꾸지 않음'
  - '범위 밖 spotless 재포맷 복원 확인'
approvalGate: STAGE_APPROVAL
missingSkills: []
notes:
  - 'Router 출력은 제안이며 승인 증거가 아님'
```

## 9. 다음 단계 진입 조건

Stage 3 (읽기 경로 + GraphQL 계약 교체)에 진입하려면:

1. 본 Stage 2 결과에 대한 작업지시자 승인
2. Stage 3 범위:
   - **읽기 경로**: `DefaultCmsContentService.get(oid)` · `getContent(compOid, oid)` 오버라이드로 draft 리비전 본문 채움, `CmsContentInterService.getLiveContent` 신설
   - **GraphQL 계약 교체**: SDL `cms.content.graphqls`(`CmsContent`/`CmsContentInput` 9개 필드, `add`/`edit` 추가, `CmsContentDraftInput`·`addWithRevision`·`editWithRevision` 제거), `CmsContentMutationGqlController`, `CmsContentGraphQlInput`, `CmsContentGqlService`·`DefaultCmsContentGqlService`(`saveWithRevision` 제거), `CmsContent.java`(`DraftInput`/`DraftDTO` 제거), UI JS 2개

## 10. 이번 Stage 결과 및 요청할 승인

- **수행**: `add` / `edit` 실제 구현(항상 새 리비전 1건 + `draft_rev_oid` 이동) · `saveWithRevision` 구형 위임 · `CmsContentGuard.validateSaveCommand(CmsContent.DTO)` · `assertNewContent` / `assertExistingContent` · `applyRevision()` 단일 채움 지점 · 어댑터 JavaDoc 고정 · 테스트 15 → 18건.
- **검증**: now-cms 5개 모듈 **77건 통과, 실패 0** (기준선 70 + Stage 1 신규 4 + Stage 2 신규 3). 컴파일·`spotlessApply`·`--rerun-tasks` 재확인 통과. 범위 밖 파일 3개 재포맷은 HEAD 복원.
- **미실행**: `graphify update .` (Stage 5), 관리자 서버 테스트 (SDL 미변경이라 Stage 3 에서 실행), push·merge·Issue 종료.
- **현재 상태**: `STAGE_REVIEW_PENDING`.

### 요청할 승인

1. **Stage 2 결과 승인** — `add` / `edit` 구현, `applyRevision()` 단일 채움 지점, §4 조정 2건(`saveWithRevision` 제거 시점을 Stage 3 으로, 저장 결과에 본문 채우기 적용)을 확인해 주십시오.
2. **Stage 3 소스 수정·커밋 허용** — 범위는 읽기 경로(`service-default` · `inter` · `inter-default`) + GraphQL 계약 교체(`graphql-service` · `graphql-service-default` · `graphql-service-default-controller` · `now-cms-cmm` · SDL 1개 · WebUI JS 2개) + 해당 테스트로 한정합니다.
