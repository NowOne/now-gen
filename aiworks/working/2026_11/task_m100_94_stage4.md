# CMS 콘텐츠 메타·리비전·draft/live 포인터 구현 Stage 4 완료보고서

## 1. 작업 식별·승인 상태

- 이슈: [#94](https://github.com/NowOne/now-msa/issues/94), 마일스톤 `V1.0.0`(`m100`), 브랜치 `local/task94`
- 수행계획서 v1 / 구현계획서 v1 — 승인 완료
- Stage 3 결과 승인 + **Stage 4 착수·소스 수정·커밋 허용**: 작업지시자 `승인`(2026-11-06)
- 이전 단계 커밋: `8dfd3401f`(Stage 1), `af62038c4`(Stage 2), `9e2a67b58`(Stage 3)
- Stage 5 착수·커밋은 **별도 승인 전에는 진행하지 않는다.**

## 2. Stage 4 산출물

### 2.1 수정 파일 (기존 소스 14개)

| 파일 | 변경 내용 |
| --- | --- |
| `cms.content.graphqls` | `CmsContentDraftInput` 신설, `CmsContentMutation` 을 `addWithRevision`/`editWithRevision`/`remove` 로 교체, `CmsContentQuery` 에 `revisions(cntOid)` 추가 |
| `cms.contentrevision.graphqls` | `type CmsContentRevisionMutation` 과 `extend type Mutation { cmsContentRevision }` **삭제** |
| `CmsContentMutationGqlController.java` | 공통 기반 상속을 중단하고 자체 매핑(`addWithRevision`/`editWithRevision`/`remove`)으로 교체 |
| `CmsContentQueryGqlController.java` | `revisions` 매핑 추가 |
| `CmsContentRevisionMutationGqlController.java` | **파일 삭제** |
| `CmsContentGqlService.java` / `DefaultCmsContentGqlService.java` | `saveWithRevision`, `listRevisions` 추가 |
| `CmsContentRevisionGqlService.java` / `DefaultCmsContentRevisionGqlService.java` | `listByContent` 추가 |
| `CmsContentService.java` / `DefaultCmsContentService.java` | 소유권 검증 포함 `getContent(compOid, oid)` 추가(InterService 계약 구현에 필요) |
| `cms.content.gql.query.js` | `addCmsContent`/`editCmsContent` 등록 제거, `addWithRevisionCmsContent`/`editWithRevisionCmsContent` 등록 추가 |
| `cms.contentrevision.gql.query.js` | `addCmsContentRevision`/`editCmsContentRevision`/`removeCmsContentRevision` 등록 제거 |

### 2.2 신규 파일 (5개)

| 파일 | 내용 |
| --- | --- |
| `CmsContentGraphQlInput.java` | 로그인 컨텍스트에서 회사·사용자 확보, 서버 소유 값 위조 검사, 최초/수정 명령 분리 |
| `CmsContentInterService.java` | 도메인 간 공개 계약(회사 OID 범위 조회 4종) |
| `DefaultCmsContentInterService.java` | 업무 서비스 위임 구현 |
| `CmsContentGqlControllerTest.java` | 위조 검사·서버 소유 값 강제·최초/수정 분리 검증 (12건) |
| `DefaultCmsContentInterServiceTest.java` | 위임·오류 전파 검증 (6건) |
| `CmsContentGraphQlContractTest.java` | SDL ↔ 컨트롤러 매핑 1:1 계약 검증 (6건) |

## 3. 공개 계약

### 3.1 GraphQL SDL

| 타입 | 필드 | 비고 |
| --- | --- | --- |
| `CmsContentDraftInput` | `content`, `revision`, `expectedDraftRevOid` | 회사·사용자·상태·포인터·버전 번호는 받지 않는다 |
| `CmsContentMutation` | `addWithRevision(input: CmsContentDraftInput!): CmsContent` | 최초 저장. 콘텐츠 OID 가 있으면 거부 |
| | `editWithRevision(input: CmsContentDraftInput!): CmsContent` | 수정 저장. 콘텐츠 OID 가 없으면 거부 |
| | `remove(oid: String!): CmsContent` | 논리 삭제. 회사와 삭제자는 서버 소유 값 |
| `CmsContentQuery` | `revisions(cntOid: String!): [CmsContentRevision]` | 소유권 검증 포함 |
| `CmsContentRevisionMutation` | **삭제** | 리비전 직접 쓰기 차단 |
| `CmsContentRevisionQuery` | 유지 | 읽기 전용 |

### 3.2 입력 위조 검사 (`CmsContentGraphQlInput`)

| 검사 | 거부 코드 |
| --- | --- |
| 로그인하지 않음 | `NOT_LOGIN` |
| 요청 컨텍스트 없음, 스키마 미지정, 로그인 사용자의 회사와 요청 회사 불일치 | `ACCESS_DENIED` |
| 입력의 `compOid`·`loginOid`·`insertUser`·`updateUser` 가 서버 소유 값과 다름 | `ACCESS_DENIED` |
| 입력의 `insertTime`·`updateTime`·`deleteUser`·`deleteTime` 존재 | `DATA_VALIDATE_ERROR` |
| 입력의 `draftRevOid`·`liveRevOid`·`cntStatus`·`itemStatus` 존재(리비전 `oid`·`cntOid`·`versionNo` 포함) | `DATA_VALIDATE_ERROR` |
| 최초 저장에서 `ownerUserOid` 가 로그인 사용자와 다름 | `ACCESS_DENIED` |

- 수정 경로에서는 `ownerUserOid` 를 검사하지 않는다. 수정은 서비스가 기존 소유자를 보존하므로 입력의 소유자 값은 무시된다.
- `CmsContentDraft.toDTO(company, user)` 가 서버 소유 값을 최종 적용한다.

### 3.3 InterService

| operation | 동작 |
| --- | --- |
| `getContent(compOid, oid)` | `CmsContentService.getContent` 위임(소유권 검증 포함) |
| `getLiveRevision(compOid, cntOid)` | 콘텐츠의 `live_rev_oid` 를 따라 리비전 조회. 게시 전이면 null |
| `getDraftRevision(compOid, cntOid)` | 콘텐츠의 `draft_rev_oid` 를 따라 리비전 조회. 리비전 없으면 null |
| `listRevisions(compOid, cntOid)` | `CmsContentService.listRevisions` 위임 |

쓰기 capability 은 공개하지 않는다. JPA Entity·Repository 를 직접 참조하지 않는다.

## 4. 검증 결과

| 시각 | 명령 | 결과 |
| --- | --- | --- |
| 2026-11-06 23:45 | `./gradlew` now-cms 7개 모듈 `compileJava` + 5개 모듈 `test` | **BUILD SUCCESSFUL** (22s) — 총 **70건 통과, 실패 0** (CMM 4 + persistence-jpa 16 + service-default 32 + graphql-controller 12 + inter-default 6) |
| 2026-11-06 23:50 | `./gradlew :now-mvc-server:now-admin-mvc-server:test --tests CmsContentGraphQlContractTest --tests CmsGraphqlSchemaTest` | 10건 중 2건 실패 — **기존 실패와 동일** (아래 회귀 판정) |
| 2026-11-06 23:52 | `node scripts/export-cms-queries.cjs` | exit 0, 등록 쿼리 79건. `addWithRevisionCmsContent`/`editWithRevisionCmsContent` 추가, 리비전 add/edit/remove 제거 확인 |

### 4.1 회귀 판정 (중요)

기준선을 확실히 하기 위해 Stage 3 상태(`9e2a67b58`)에 `git stash` 로 되돌려 **원본에서 기준선을 재실행**했다.

| 항목 | 기준선(Stage 3) | Stage 4 | 판정 |
| --- | --- | --- | --- |
| `CmsGraphqlSchemaTest` 전체 | 4건 중 2건 실패 | 4건 중 2건 실패 | **동일** |
| `webuiQueries_shouldValidateAgainstCmsSchema` 실패 쿼리 | `changeParentOrderCmsBoard`, `changeUseYnCmsBoard`, `changeParentOrderCmsTaxon`, `changeUseYnCmsTaxon` (모두 `hrGroup` Mutation 필드 미정의) | **동일 4건** | **신규 실패 0건** |
| `cmsSchema_shouldDeclareContentDomainOperations` 첫 누락 operation | `addWithRevision` | `submitReview` | **#94 operation 선언 충족(진행)**. #75~#82 operation 부재로 테스트는 계속 실패 |
| `CmsContentGraphQlContractTest` | (존재하지 않음) | 6건 통과 | 신규 통과 |

- **정정 기록**: Stage 3 보고서와 이전 조사에서 기준선 실패 쿼리를 3건으로 기록했으나, 이는 콘솔 출력 잘림으로 인한 오독이었다. 원본에서 재실행해 **4건**임을 확인했다. 본 보고서가 정확한 기준선이다.
- 실패 원인은 `hrGroup` Mutation 필드가 조립 스키마에 없는 것으로, Board/Taxon/HR 도메인 영역이며 **#94 범위 밖**이다.

### 4.2 UI 쿼리 등록 결과

| 쿼리 | 변경 |
| --- | --- |
| `addCmsContent` / `editCmsContent` | 제거 |
| `addWithRevisionCmsContent` / `editWithRevisionCmsContent` | 추가 (입력 타입 `CmsContentDraftInput!`) |
| `removeCmsContent` | 유지 |
| `addCmsContentRevision` / `editCmsContentRevision` / `removeCmsContentRevision` | 제거 |

## 5. 부작용·원복 기록

- `spotlessApply` 가 범위 밖 파일 3개(`CmsContentEventListener`, `CmsContentRevisionEventListener`, `CmsContentRevisionQueryGqlController`)를 자동 재포맷 → **HEAD 로 복원**했다. 이번 Stage 에서 의미 변경이 없는 파일이다.
- 기준선 재확인을 위해 `git stash push -u` → 기준선 실행 → `git stash pop` 을 사용했다. `stash pop` 이 `dist/` 재생성 파일과 충돌해 stash 가 유지되었으나, 실제 작업 내용은 모두 복원된 것을 `git diff stash@{0}` 로 대조해 확인한 뒤 **stash 를 정리**했다. 작업 손실 없음.
- `now-cm-webui` `dist/js/nowjs.*.min.js` 재생성 부작용이 2회 발생 → **두 번 모두 HEAD 로 복원**했다. `dist/` 번들은 커밋하지 않는다.
- 그 외 빌드 부작용 없음.

## 6. 남은 사항·한계

1. **관리자 CMS 콘텐츠 화면의 저장 기능이 동작하지 않는다.** 그리드 쓰기 쿼리 이름은 공통 규칙 `'add' + entityName` 이라 `addCmsContent` 이 필요한데 이를 제거했다. 화면 재작성은 **후속 UI 이슈**로 남긴다(구현계획 §2.6.4 의 의도된 결과).
2. **`hrGroup` 필드 미정의 실패 4건이 그대로 남는다.** Board/Taxon/HR 도메인 영역이며 #94 범위 밖이다.
3. `cmsSchema_shouldDeclareContentDomainOperations` 는 #75~#82 operation 부재로 계속 실패한다. 테스트를 축소해 통과시키지 않는다.
4. **GraphQL 요청 바인딩을 실제 서버 기동으로 확인하지 못했다.** 컨트롤러 계약은 SDL 파싱 + 리플렉션으로 검증했고, 입력 위조 검사는 단위 테스트로 검증했다. 실제 GraphQL 요청 실행은 `now-admin-mvc-server` 기동이 필요한 별도 검증 대상이다.
5. `CmsContentEventListener`·`CmsContentRevisionEventListener` 는 여전히 빈 등록이 없다. Stage 4 도 이벤트를 새로 등록하지 않는다.
6. InterService 의 소비 서버(다른 도메인에서 호출하는 코드)는 아직 없다. 계약과 위임 구현만 제공했다.
7. `item_status` NOT NULL 갭(#94 범위 밖)은 그대로다.

## 7. 다음 Stage 진입 조건·승인 요청

- **Stage 5 착수 승인**을 요청한다. Stage 5 범위는 구현계획 §4 Stage 5 대로다.
  1. Stage 2~4 테스트를 한 묶음으로 실행해 회귀 확인
  2. 동시 저장 시나리오 재현(Stage 2 에서 이미 확인했으나 최종 회귀로 재확인)
  3. 부분 실패 시 3개 상태(메타·리비전·포인터) 롤백 재확인
  4. `now-cms/GLOSSARY.md` 의 #94 관련 서술 현행화 — `CmsContentRepository.publishLiveRevision` 시그니처 일치, `CmsContentDraft`·`expectedDraftRevOid`·발행 전환 상태 전이(`REVIEW` 필요)·리비전 직접 쓰기 차단 명시. CMS 전체 문서는 일괄 수정하지 않는다
  5. `graphify update .` 실행 후 산출물 변화 기록
  6. 최종 결과보고서(`aiworks/report/2026_11/task_m100_94_report.md`) 작성
- **Stage 5 소스 수정·커밋 허용 범위**도 함께 지정해 주십시오. GLOSSARY 문서 수정이 포함되므로, 그 밖의 문서·소스는 건드리지 않겠습니다.
- Stage 5 결과는 `aiworks/working/2026_11/task_m100_94_stage5.md` 에 기록하고, 최종 보고서 승인은 별도로 요청한다.
- merge·push·Issue 종료는 수행하지 않는다.
