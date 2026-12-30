# CMS 콘텐츠 메타·리비전·draft/live 포인터 구현 Stage 5 완료보고서

## 1. 작업 식별·승인 상태

- 이슈: [#94](https://github.com/NowOne/now-msa/issues/94), 마일스톤 `V1.0.0`(`m100`), 브랜치 `local/task94`
- 수행계획서 v1 / 구현계획서 v1 — 승인 완료
- Stage 4 결과 승인 + **Stage 5 착수·소스 수정·커밋 허용**: 작업지시자 `승인`(2026-11-06)
- 이전 단계 커밋: `8dfd3401f`(S1), `af62038c4`(S2), `9e2a67b58`(S3), `22ac7e166`(S4)
- **작성일: 2026-11-07**(작업 시작 2026-11-06, Stage 5 착수 시 자정 경과). `yyyy_mm = 2026_11`.
- 최종 승인·merge·push·Issue 종료는 별도 승인 대상이다.

## 2. Stage 5 산출물

| 종류 | 경로 | 내용 |
| --- | --- | --- |
| 수정(문서) | `now-cms/GLOSSARY.md` | #94 관련 서술 현행화 (§5.2.1 추가, §5.3.3·§9.1·§9.2·§13.2·§14·§15 개정) |
| 신규(문서) | `aiworks/working/2026_11/task_m100_94_stage5.md` | 본 보고서 |
| 신규(문서) | `aiworks/report/2026_11/task_m100_94_report.md` | 최종 결과보고서 |
| 수정(문서) | `aiworks/todos/2026_11/todo_20261106.md` | Stage 4 승인까지 반영 |
| 신규(문서) | `aiworks/todos/2026_11/todo_20261107.md` | Stage 5 · 최종 보고서 대기 기록 |
| 갱신(비추적) | `graphify-out/` | `graphify update .` 실행. `graphify-out/` 은 `.gitignore` 대상이라 커밋 대상 없음 |

**소스 변경은 없다.** Stage 5 는 검증과 문서 현행화 단계다.

## 3. GLOSSARY 현행화 내용

| 절 | 개정 |
| --- | --- |
| §5.2.1 (신규) | 콘텐츠 저장 경로. 결합 저장 단위, 버전 할당(비관적 잠금 + `max+1` + DB UNIQUE), 원자성·버전 미소비, 포인터 소유권, 새 초안 규칙, `REVIEW`/`ARCHIVED` 편집 거부 근거, `expectedDraftRevOid` 충돌, append-only, 소유자 보존, 논리 삭제 |
| §5.3.3 | `CmsContentRepository.publishLiveRevision(oid, liveRevOid)` 시그니처 일치. 서비스 계약 `CmsContentService.publishRevision(compOid, oid, liveRevOid)` 추가. **게시 전이는 `REVIEW`에서만** 성립 |
| §9.1 | InterService 공개 능력을 **읽기 4종**으로 정정. **쓰기 capability 없음**을 명시 |
| §9.2 | `cmsContent.revisions(cntOid)` (목록, 페이지 아님)로 정정. 저장 Mutation 2종과 `CmsContentDraftInput` 3필드 명시. 서버 소유 값 강제 규칙 명시 |
| §13.2 | #94가 **실제로 수행한 검증 범위**를 명시(단일 H2 Schema, GraphQL 실제 요청 미수행, 발행 E2E 미검증) |
| §14 | 계약 공백 3건 추가: 관리자 콘텐츠 화면 저장 기능 미작업, `item_status` NOT NULL 갭(#94 범위 밖), `hrGroup` 스키마 부재, 이벤트 리스너 빈 미등록 |
| §15 | `REVIEW → DRAFT`/`ARCHIVED → DRAFT` 전이를 일반 저장 경로가 수행하지 않는다는 해석을 §5.2.1 참조로 명시 |

## 4. 검증 결과 (전체 회귀)

| 시각 | 명령 | 결과 |
| --- | --- | --- |
| 2026-11-07 00:00 | `./gradlew :now-cms:now-cms-cmm:test :now-cms:now-cms-persistence-jpa:test :now-cms:now-cms-service-default:test :now-cms:now-cms-graphql-service-default-controller:test :now-cms:now-cms-inter-default:test` + now-cms 6개 모듈 `compileJava` | **BUILD SUCCESSFUL** (15s) — **70건 통과, 실패 0** |
| 2026-11-07 00:01 | `./gradlew :now-mvc-server:now-admin-mvc-server:test --tests CmsContentGraphQlContractTest --tests CmsGraphqlSchemaTest` | 10건 중 2건 실패 — **기준선과 동일**(아래) |
| 2026-11-07 00:01 | `node scripts/export-cms-queries.cjs` | exit 0, 등록 쿼리 79건 |
| 2026-11-07 00:02 | `graphify update .` | 종료 0 — 40,429 nodes / 101,914 edges / 2,471 communities |

### 4.1 now-cms 테스트 70건 상세

| 테스트 클래스 | 건수 | 실패 |
| --- | --- | --- |
| `CmsContentDraftTest` (cmm, 기존) | 4 | 0 |
| `CmsContentSchemaBaselineTest` | 3 | 0 |
| `CmsContentRevisionConstraintTest` | 6 | 0 |
| `CmsContentRepositoryLockTest` | 3 | 0 |
| `CmsContentAdapterRepositoryTest` | 4 | 0 |
| `CmsContentGuardTest` | 5 | 0 |
| `DefaultCmsContentServiceTest` | 15 | 0 |
| `DefaultCmsContentRevisionServiceTest` | 6 | 0 |
| `CmsContentTransactionIntegrationTest` | 6 | 0 |
| `CmsContentGqlControllerTest` | 12 | 0 |
| `DefaultCmsContentInterServiceTest` | 6 | 0 |
| **합계** | **70** | **0** |

### 4.2 관리자 서버 10건

| 테스트 클래스 | 건수 | 실패 | 판정 |
| --- | --- | --- | --- |
| `CmsContentGraphQlContractTest` | 6 | 0 | 신규 통과 |
| `CmsGraphqlSchemaTest` | 4 | 2 | **기준선과 동일**(기존 실패) |

기존 실패 2건은 Stage 4 에서 `git stash` 로 원본 재실행해 확정한 기준선과 동일하다.

- `webuiQueries_shouldValidateAgainstCmsSchema` — `hrGroup` Mutation 필드 미정의 쿼리 4건(`changeParentOrderCmsBoard`·`changeUseYnCmsBoard`·`changeParentOrderCmsTaxon`·`changeUseYnCmsTaxon`). Board/Taxon/HR 도메인 영역으로 #94 범위 밖.
- `cmsSchema_shouldDeclareContentDomainOperations` — 첫 누락이 `submitReview`. #94의 `addWithRevision`/`editWithRevision` 단언은 충족되며 #75~#82 operation 부재로 테스트는 계속 실패.

### 4.3 동시 저장·부분 실패 롤백 재확인

- **동시 저장**: `CmsContentRepositoryLockTest.동시_저장_경합에서_버전_번호_중복이_커밋되지_않는다` 통과. Stage 2 에서 관측한 커밋 버전 `{1, 2, 3}` 직렬화 결과가 재현되며 중복 미커밋 불변식이 유지된다.
- **부분 실패 롤백**: `CmsContentTransactionIntegrationTest.저장_도중_실패하면_리비전_insert까지_롤백된다` 통과. 콘텐츠 insert 를 PK 충돌로 만들어 리비전 insert 이후 단계에서 실패시킨 뒤, 리비전 0건·콘텐츠 1건(미리 넣은 행만 잔존)으로 부분 상태가 남지 않음을 재확인했다.
- **버전 미소비**: `실패한_저장은_버전번호를_소비하지_않는다` 통과. 거부된 저장 다음 정상 저장이 버전 `{1, 2}` 로 이어진다.

## 5. 부작용·원복 기록

- 관리자 서버 테스트 실행으로 `now-cm-webui` `dist/js/nowjs.*.min.js` 8개가 재생성 → **HEAD 로 복원**했다. `dist/` 번들은 커밋하지 않는다.
- `graphify update .` 은 `graphify-out/` 을 갱신했으나 해당 디렉터리는 `.gitignore` 대상이라 **커밋 대상이 없다**.
- 그 외 빌드 부작용 없음.

## 6. 남은 사항·한계 (최종 보고서와 동일)

1. **발행 전환의 end-to-end 미검증** — `REVIEW` 도달 경로(리뷰 이력 #75)가 소스 초기화로 제거되어 있다. 저장소 계층 검증까지만 확보했다.
2. **관리자 CMS 콘텐츠 화면의 저장 기능 미작업** — 후속 UI 이슈.
3. **GraphQL 실제 요청 실행 미검증** — 계약은 SDL 파싱 + 리플렉션, 위조 검사는 단위 테스트로만 검증했다.
4. **`item_status` NOT NULL 갭** — `now-cm` 공통 모듈 수정 필요로 #94 범위 밖.
5. **`hrGroup` 스키마 부재** — Board/Taxon/HR 영역으로 #94 범위 밖.
6. **이벤트 리스너 빈 미등록** — 이벤트 이력이 기록되지 않는다.
7. **테넌트 격리 미입증** — Schema-per-Tenant 이므로 `comp_oid` 비교만으로 격리를 입증하지 않는다. H2 단일 Schema 기준이다.
8. **운영 DB·운영 DDL 미적용** — 운영 스키마/데이터 변경은 하지 않았다.
9. **UI 번들 미반영** — `now-cm-webui` `dist/` 재생성·반영은 별도 승인 작업으로 남긴다.
10. **InterService 실제 소비 코드 없음** — 계약과 위임 구현만 제공했다.

## 7. 다음 게이트

- Stage 5 결과를 포함하는 **최종 결과보고서**(`aiworks/report/2026_11/task_m100_94_report.md`) 승인 요청.
- 승인 후에도 **merge·push·Issue 종료는 별도 승인**이 필요하다.
