# CMS 콘텐츠 메타·리비전·draft/live 포인터 구현 Stage 3 완료보고서

## 1. 작업 식별·승인 상태

- 이슈: [#94](https://github.com/NowOne/now-msa/issues/94), 마일스톤 `V1.0.0`(`m100`), 브랜치 `local/task94`
- 수행계획서 `aiworks/plans/2026_11/task_m100_94.md` v1 — 승인 완료 / 구현계획서 `aiworks/plans/2026_11/task_m100_94_impl.md` v1 — 승인 완료
- Stage 2 결과 승인 + **Stage 3 착수·소스 수정·커밋 허용**: 작업지시자 `승인`(2026-11-06)
- 이전 단계 커밋: `8dfd3401f`(Stage 1), `af62038c4`(Stage 2)
- Stage 4 착수·커밋은 **별도 승인 전에는 진행하지 않는다.**

## 2. Stage 3 산출물

### 2.1 수정 파일 (기존 소스 5개)

| 파일 | 변경 내용 |
| --- | --- |
| `now-cms-service/.../CmsContentService.java` | `saveWithRevision`, `listRevisions`, `publishRevision` operation 추가 |
| `now-cms-service/.../CmsContentRevisionService.java` | `listByContent` operation 추가 |
| `now-cms-service-default/.../impl/DefaultCmsContentService.java` | 저장 규칙·버전 할당·포인터 이동·발행 전환 구현, 범용 `add`/`edit` 차단, 논리 삭제 + 삭제 이벤트 |
| `now-cms-service-default/.../impl/DefaultCmsContentRevisionService.java` | 직접 `add`/`edit`/`remove` 을 `UNSUPPORTED_OPERATION` 으로 차단(append-only), `listByContent` 구현 |
| `now-cms-service-default/.../impl/CmsContentGuard.java` | 저장 명령 검증·소유권·편집 가능 상태·draft 충돌·리비전 소속 검사 추가, `DEFAULT_BODY_FORMAT` 추가 |

### 2.2 신규 파일 (테스트 3개)

| 파일 | 검증 대상 | 건수 |
| --- | --- | --- |
| `DefaultCmsContentServiceTest.java` | 최초/수정 저장, 버전 할당, live 보존, 충돌·소유권·상태·필수값 거부, 범용 쓰기 차단, 발행 전환, 이력 조회 | 15 |
| `DefaultCmsContentRevisionServiceTest.java` | 리비전 직접 쓰기 4종 차단, 이력 조회만 허용 | 6 |
| `CmsContentTransactionIntegrationTest.java` | 실제 H2 + 실제 어댑터로 저장 성공·수정 성공·**저장 도중 실패 롤백**·버전 미소비·발행 전환 | 6 |

## 3. 구현 계약

### 3.1 저장 경로 `saveWithRevision(CmsContentDraft.DTO command)`

하나의 `@Transactional` 안에서 다음 순서로 처리한다.

| 순서 | 처리 | 실패 시 |
| --- | --- | --- |
| 1 | 명령·필수값 검증(회사·사용자·타입·제목·본문) | `DATA_VALIDATE_ERROR` |
| 2 | 최초 저장/수정 분기. 수정이면 콘텐츠 행 **비관적 잠금** 조회 | - |
| 3 | 소유권(회사 일치)·편집 가능 상태(삭제/리뷰중/보관중 거부)·예상 draft 일치 검증 | `ACCESS_DENIED` / `INVALID_STATUS` / `DATA_VALIDATE_ERROR` |
| 4 | 버전 할당 — 잠금 상태에서 `max(version_no) + 1`, 최초 저장은 1 | - |
| 5 | 리비전 insert (OID·버전·회사·감사 사용자·`item_status`·`body_format` 기본값은 서버 결정) | 롤백 |
| 6 | 콘텐츠 저장/갱신 + **작업중 리비전 포인터 이동**, 서비스중 포인터는 보존 | 롤백 |
| 7 | `CmsContent.Event`(ADD/EDIT) + `CmsContentRevision.Event`(ADD) 발행 | - |

**원자성**: 5~6이 같은 트랜잭션이므로 부분 실패 시 리비전과 포인터가 함께 롤백된다. **버전 번호도 소비되지 않는다**(할당이 롤백되므로 다음 저장이 같은 번호를 다시 얻는다).

### 3.2 포인터 소유권

| 값 | 변경 주체 | 구현 |
| --- | --- | --- |
| `draft_rev_oid` | 저장 경로만 | 저장 성공 시 새 리비전 OID로 이동 |
| `live_rev_oid` | **발행 전환 전용 operation 만** | `publishRevision` 에서만 변경. 저장 경로는 `assertLivePointerUnchanged` 로 보호 |
| `cnt_status` | 서버 결정 | 최초 저장 = `DRAFT`. 저장 시 `DRAFT`/`PUBLISHED` 에서만 `DRAFT` 로 내림. 그 외 상태는 `INVALID_STATUS` 로 거부 |
| `item_status` | 삭제 경로만 | 논리 삭제(`DELETED`). 리비전 이력·포인터 보존 |

### 3.3 상태 전이 해석 (Stage 1 확정에 유지)

- `canStartNewDraft`: `DRAFT` 또는 `PUBLISHED` 에서만 true.
- `canPublish`: `isAllowedTransition(current, PUBLISHED)` → **`REVIEW` 에서만 true**.
- 전이 맵의 `REVIEW → DRAFT`(리뷰 반려)·`ARCHIVED → DRAFT`(복구)는 전용 operation 의 전이이므로 일반 저장 경로가 수행하지 않는다. 서비스 계층에서 강제한다.

### 3.4 append-only

- `CmsContentRevisionService` 의 `add`/`edit`/`remove`/`addAll` 은 모두 `UNSUPPORTED_OPERATION` 으로 거부된다. 리비전은 `CmsContentService.saveWithRevision` 경로에서만 만들어진다.
- `CmsContentService` 의 범용 `add`/`edit` 도 `UNSUPPORTED_OPERATION` 으로 거부된다. 리비전 없는 콘텐츠 저장 경로를 서비스 계층에서 막는다.

### 3.5 발행 전환 `publishRevision(compOid, oid, liveRevOid)`

- 콘텐츠 행을 잠그고 소유권을 확인한 뒤, `canPublish` 로 상태 전이를 검사한다.
- 대상 리비전이 해당 콘텐츠 소속이며 같은 회사인지 검증한다(위반 시 `ACCESS_DENIED`).
- `repository.publishLiveRevision` 로 서비스중 포인터와 `PUBLISHED` 상태를 **같은 트랜잭션 경계**에서 갱신한다.
- `@Transactional` 기본 전파로 **호출자의 트랜잭션에 참여**한다. 발행 이벤트 상태 갱신과 같은 트랜잭션에서 호출하면 함께 커밋·롤백된다.

### 3.6 소유자 보존

- `CmsContentDraft` 계약에 따라 **수정 시 기존 소유자(`owner_user_oid`)를 서비스가 보존**한다. 저장은 서버 소유 값(로그인 사용자)을 새 소유자로 쓴다. 소유자 변경 권한은 공통 권한 계층의 몫이다.

## 4. 검증 결과

| 시각 | 명령 | 결과 |
| --- | --- | --- |
| 2026-11-06 23:05 | `./gradlew :now-cms:now-cms-service:compileJava :now-cms:now-cms-service-default:compileJava` | BUILD SUCCESSFUL (6s) |
| 2026-11-06 23:08 | `./gradlew :now-cms:now-cms-service-default:test` | **BUILD SUCCESSFUL** — `DefaultCmsContentServiceTest` 15/15, `DefaultCmsContentRevisionServiceTest` 6/6, `CmsContentTransactionIntegrationTest` 6/6, `CmsContentGuardTest` 5/5 = **32건 통과, 실패 0** |
| 2026-11-06 23:09 | `./gradlew` now-cms 8개 모듈 + `:now-mvc-server:now-admin-mvc-server:compileJava` | BUILD SUCCESSFUL (43s) |
| 2026-11-06 23:10 | `./gradlew :now-cms:now-cms-cmm:test :now-cms:now-cms-persistence-jpa:test :now-cms:now-cms-service-default:test` | BUILD SUCCESSFUL — **총 52건 통과, 실패 0** (CMM 4 + persistence-jpa 16 + service-default 32) |
| 2026-11-06 23:12 | `git status --short` | Stage 3 대상 파일 외 변경 없음 |

- 테스트 결과 원본: `now-cms/now-cms-service-default/build/test-results/test/` 내 4개 XML 전부 `failures="0" errors="0"`.
- **부분 실패 롤백 검증 방법**: 서비스가 처음 발급할 OID 와 같은 OID 를 가진 콘텐츠 행을 미리 넣어 콘텐츠 insert 를 PK 충돌으로 만들고, 그때 리비전 insert 까지 진행된 뒤 롤백되는지 확인했다. 결과 **리비전 0건, 콘텐츠 1건**(미리 넣은 행만 잔존)으로 부분 상태가 남지 않음을 확인했다.
- **버전 미소비 검증**: 예상 draft 불일치로 거부된 저장 다음에 정상 저장을 수행해 버전이 `{1, 2}` 로 이어지는 것을 확인했다.
- 미실행: `:now-cm:now-cm-gen:test`, 루트 `build`/`test`, GenTest 재실행(금지 규칙). `:now-mvc-server:now-admin-mvc-server:test` 는 Stage 4 에서 기준선과 비교 수행. `graphify update .` 는 Stage 5.
- **한계**: 통합 테스트가 `@Transactional` 프록시 없이 엔티티 매니저로 트랜잭션을 직접 관리한다. 따라서 **Spring 트랜잭션 관리 자체가 아니라 서비스가 예외를 삼키지 않고 같은 트랜잭션 안에서 두 저장을 수행한다는 성질**을 검증한다. `@Transactional` 경계 적용은 운영 Spring 컨텍스트에서 별도로 확인해야 한다.

## 5. 부작용·원복 기록

- `spotlessApply` 가 Stage 3 범위 밖 파일인 `CmsContentEventListener`·`CmsContentRevisionEventListener` 2개를 자동 재포맷했다 → **HEAD 로 되돌렸다**(이번 Stage 에서 수정하지 않는 파일).
- Stage 3 대상 파일 5개에는 palantir 포맷이 적용되었다(원래 미포맷 상태였다).
- `now-cm-webui` `dist/js/nowjs.*.min.js` 재생성 부작용은 **발생하지 않았다**(now-cms 모듈만 검증).
- 그 외 빌드 부작용 없음.

## 6. 남은 사항·한계

1. **발행 전환의 end-to-end 시나리오는 입증하지 못했다.** `REVIEW` 상태에 도달하는 경로가 없다. 리뷰 이력 기능(#75)이 `7cf8bac1f` 소스 초기화로 제거되어 현재 코드에 `REVIEW` 로 만드는 operation 이 없다. 통합 테스트는 저장소 계층에서 `REVIEW` 로 세팅해 전이·원자성·소유권 검증까지 확인했지만, 실제 리뷰 승인 → 발행 흐름은 별도 이슈(#75 복구) 이후 검증해야 한다.
2. `CmsContentEventListener`·`CmsContentRevisionEventListener` 는 여전히 빈 등록이 없다. Stage 3 은 이벤트 계약을 새로 등록하지 않는다.
3. GraphQL 계층의 기존 `cmsContent.add`/`edit` mutation 은 지금 서비스에서 `UNSUPPORTED_OPERATION` 으로 거부된다(Stage 4 에서 해당 필드를 SDL 에서 제거한다). Stage 3~4 사이에는 관리자 화면의 콘텐츠 저장 기능이 동작하지 않는다. **의도된 중간 상태**이며 Stage 4 에서 정리된다.
4. `CmsContentService` 의 `listRevisions` 는 회사 소유권을 검증하지만, 스키마 격리는 Schema-per-Tenant 이므로 `compOid` 비교만으로 테넌트 격리를 입증하지 않는다.
5. `item_status` NOT NULL 갭(#94 범위 밖)은 그대로다.

## 7. 다음 Stage 진입 조건·승인 요청

- **Stage 4 착수 승인**을 요청한다. Stage 4 범위는 구현계획 §4 Stage 4 대로다.
  1. SDL 2개 파일 변경 — `CmsContentDraftInput` 신설, `CmsContentMutation` 을 `addWithRevision`/`editWithRevision`/`remove` 로 교체, `CmsContentRevisionMutation` 타입 제거, `CmsContentQuery` 에 `revisions` 추가
  2. `CmsContentMutationGqlController` 를 자체 매핑으로 교체(상속 해제), `CmsContentGraphQlInput` 신규 작성(입력 위조 검사), `CmsContentQueryGqlController` 에 `revisions` 추가, `CmsContentRevisionMutationGqlController` 삭제
  3. GraphQL service/default 에 저장·이력 operation 연결
  4. `now-cms-inter`·`now-cms-inter-default` 에 InterService 계약·구현 신규 작성(현재 모듈만 있고 `src/` 없음)
  5. `now-cm-webui` JS 2개 최소 호환 — 리비전 add/edit/remove 등록 제거, 콘텐츠 add/edit 등록 제거 후 `addWithRevision`/`editWithRevision` 등록 추가. **`dist/` 번들 재생성 금지**
  6. 테스트 — `CmsContentGqlControllerTest`(위조 입력 거부), `DefaultCmsContentInterServiceTest`(위임·오류), `CmsContentGraphQlContractTest`(SDL↔컨트롤러 계약)
- **회귀 판정 기준**: `:now-mvc-server:now-admin-mvc-server:test --tests "com.nowone.web.mvc.spring.config.CmsGraphqlSchemaTest"` 결과가 **기준선(4건 중 2건 실패)과 동일**해야 한다. 신규 실패가 생기면 Stage 4 에서 원인을 제거한다.
- **Stage 4 소스 수정·커밋 허용 범위**도 함께 지정해 주십시오. `now-cm-webui` JS 변경이 포함되므로, 선택 A(기본안) 유지 여부도 확인해 주십시오.
- Stage 4 결과는 `aiworks/working/2026_11/task_m100_94_stage4.md` 에 기록하고, Stage 5 착수는 별도 승인 후 진행한다.
- merge·push·Issue 종료는 수행하지 않는다.
