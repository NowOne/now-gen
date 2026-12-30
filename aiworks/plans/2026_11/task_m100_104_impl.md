# 구현계획서 — [#104] [CMS] 콘텐츠 미디어 참조 구현

- Issue: https://github.com/NowOne/now-msa/issues/104
- Milestone: `m100` / Provider: github / Project: NowOne/now-msa
- 브랜치: `local/task104` (기준 `5bf1f5171`)
- 수행계획서: `aiworks/plans/2026_11/task_m100_104.md` v1 (**승인 완료: 2026-11-09**)
- 작성일: 2026-11-09
- 실행 모드: **Interactive** — Stage 마다 사용자 승인 요청
- 총 단계: **5단계** (Full Task)

---

## 1. 구현 원칙

1. **소스 생성 금지.** `CmsContentMediaRefGenTest` 는 컴파일 검증만 하고 실행하지 않는다. 기존 생성 골격을 직접 수정한다(`source-generation-workflow.md` §5·§7).
2. **조회 쿼리는 `SearchParam`.** 파생 쿼리 메서드를 새로 만들지 않는다(`persistence-jpa-guide.md` §4 Step 1 · `AGENTS.md` §5 규칙 7번).
3. **규칙은 가드 계층에.** 소유권·리비전 귀속·상태 전이는 서비스/가드 계층에서 처리하고 persistence 는 저장만 담당한다(`task_m100_98_report.md` §9.2).
4. **리비전 귀속 판정은 `CmsContentGuard` 재사용.** 동일한 판정 로직을 이중 구현하지 않는다.
5. **금지**: `:now-cm:now-cm-gen:test` 전체 실행, 루트 `build`/`test`, `now-cm-webui` `dist/` 재생성, 운영 DDL, Issue 조작(승인 없이).
6. 허용 범위를 벗어나면 `CHANGE_PENDING` 로 전환해 재승인을 요청한다.

---

## 2. Stage 1 — DBML 현행화 및 계약 선언

### 2.1 목표
DBML 주석의 사실 불일치를 정정하고, 도메인 규칙 구현에 필요한 **계약(인터페이스)만** 선언한다. 동작 로직은 Stage 2.

### 2.2 작업 항목

| # | 작업 | 파일 |
|---|---|---|
| 1.1 | DBML Note·헤더 주석 정정 (엔티티 존재 반영). **컬럼·인덱스·FK 정의는 불변** | `docs/db/dbml/cms.dbml` (헤더 22행, 248행, 275행) |
| 1.2 | `@Index` 선언 필요 여부 판정 — DBML 인덱스 3종이 H2(`ddl-auto: create`) 에 생성되지 않는 문제. **판정 결과만 기록**, 선언 추가는 별도 승인 대상 | `now-cms/now-cms-persistence-jpa/.../entity/CmsContentMediaRefEntity.java` (판정 근거 수집, 수정 없음) |
| 1.3 | 검증 포트 선언 | `now-cms/now-cms-service/src/main/java/com/nowone/cms/service/CmsMediaValidator.java` (신규) — `boolean exists(String compOid, String mediaOid)` / `String findOwnerCompOid(String mediaOid)` |
| 1.4 | 서비스 계약 선언 (도메인 조작) | `now-cms/now-cms-service/.../service/CmsContentMediaRefService.java` — `connect` · `unlink` · `reorder` · `listByRevision` · `listByMedia` · `listByField` |
| 1.5 | 상수 보강 (필드 키·정렬 값 규칙) | `now-cms/now-cms-cmm/.../constant/CmsConst.java` — `CmsConst.MediaRef` 보강 |
| 1.6 | persistence SPI 조회 메서드 선언 | `now-cms/now-cms-persistence/.../CmsContentMediaRefRepository.java` — `SearchParam` 으로 대체 불가한 것만 |

> 1.4·1.6 의 시그니처는 Stage 2 구현 전에 확정한다. Stage 1 은 **선언 + Javadoc** 만 포함하고 로직은 없다.

### 2.3 검증
- `./gradlew :now-cm:now-cm-gen:compileTestJava` (실행 금지 · 컴파일만)
- `./gradlew :now-cms:now-cms-cmm:compileJava :now-cms:now-cms-persistence:compileJava :now-cms:now-cms-service:compileJava :now-cms:now-cms-persistence-jpa:compileJava` — exit 0
- DBML ↔ 엔티티 대응표 작성(Stage 보고서 §대응 검증)

### 2.4 산출물
`aiworks/working/2026_11/task_m100_104_stage1.md` + 커밋

---

## 3. Stage 2 — 서비스 규칙 구현 (핵심)

### 3.1 목표
`now_cms_cnt_media_ref` 의 업무 규칙을 서비스 계층에 구현한다. 모든 조회는 `SearchParam` 으로 수행한다.

### 3.2 업무 규칙 (GLOSSARY §5.9 준수)

| 규칙 | 동작 | 오류 |
|---|---|---|
| 리비전 귀속 | `rev_oid` 는 `cnt_oid` 의 실제 리비전이어야 함 | 미존재 `DATA_NOT_FOUND`, 타 콘텐츠 `ACCESS_DENIED` |
| 소유권 | 콘텐츠·리비전의 `comp_oid` 일치 확인 | `ACCESS_DENIED` |
| 미디어 소유권 | 포트 `CmsMediaValidator` 로 존재·소유 회사 확인 (Stage 3 어댑터) | 미존재 `DATA_NOT_FOUND`, 타 회사 `ACCESS_DENIED` |
| `og_image` 일치 | `field_key='og_image'` 이면 리비전 `og_image_media_oid` 와 일치 | 불일치 `DATA_VALIDATE_ERROR`, 스냅샷 비면 생성 불가 |
| 중복 | `(comp_oid, cnt_oid, rev_oid, field_key, media_oid)` 사전 검사 (`sort_order` 제외) | `ALREADY_REGISTERED_VALUE` |
| 불변성 | `edit` 에서 `cnt_oid`/`rev_oid` 변경 금지. 변경 가능 = `field_key`/`media_oid`/`sort_order` | `INVALID_STATUS` |
| 비활성화 | 물리 삭제 없이 `item_status='DISABLED'` | — |
| 재연결 | 동일 조합의 비활성 행 중 `insert_time` 최신 1건만 재활성화 (idempotent) | — |
| 정렬 | `sort_order` → `insert_time` → `oid` | — |
| 참조 안정성 | 리비전 이동은 기존 행 수정 아닌 **신규 행 생성** | — |

### 3.3 작업 항목

| # | 작업 | 파일 |
|---|---|---|
| 2.1 | 서비스 구현 | `now-cms/now-cms-service-default/.../impl/DefaultCmsContentMediaRefService.java` |
| 2.2 | 가드 (필드 키·길이·정렬 값·`og_image` 규칙) — 리비전 귀속은 `CmsContentGuard` 재사용 | `now-cms/now-cms-service-default/.../util/CmsContentMediaRefGuard.java` (신규) |
| 2.3 | `SearchParam` 조회 (`listByRevision`·`listByMedia`·`listByField`·중복 검사) | 동일 서비스 impl |
| 2.4 | DTO 보강 (요청 입력 타입이 필요하면 `CmsContentMediaRef.Request` 활용) | `now-cms/now-cms-cmm/.../dto/CmsContentMediaRef.java` |
| 2.5 | 테스트 신규 | `now-cms/now-cms-service-default/src/test/.../DefaultCmsContentMediaRefServiceTest.java` |

### 3.4 테스트 시나리오 (최소)
1. 리비전 귀속 성공 / 미존재 리비전 `DATA_NOT_FOUND` / 타 콘텐츠 리비전 `ACCESS_DENIED`
2. 소유 회사 불일치 `ACCESS_DENIED`
3. `og_image` 스냅샷 일치 성공 / 불일치 `DATA_VALIDATE_ERROR` / 스냅샷 없음 거부
4. 중복 조합 등록 `ALREADY_REGISTERED_VALUE`, `sort_order` 만 다른 경우 허용
5. `edit` 에서 `cnt_oid`/`rev_oid` 변경 `INVALID_STATUS`, `field_key`/`media_oid`/`sort_order` 변경 성공
6. `unlink` → `DISABLED` (물리 행 유지), 재연결 시 `insert_time` 최신 행만 재활성화
7. `listByRevision` 정렬 = `sort_order` → `insert_time` → `oid`
8. `listByMedia`·`listByField` 조회 정확성
9. `listByContent`(전체 콘텐츠 범위) 참조 목록

### 3.5 검증
- `./gradlew :now-cms:now-cms-service-default:test` — 신규 포함 전부 통과
- `spotlessApply` 후 재실행

### 3.6 산출물
`aiworks/working/2026_11/task_m100_104_stage2.md` + 커밋

---

## 4. Stage 3 — now-flm 검증 어댑터

### 4.1 목표
CMS 소유 포트 `CmsMediaValidator` 의 실제 구현을 실행 모듈에 두고, CMS 가 `now-flm` 에 직접 의존하지 않는 구조를 완성한다.

### 4.2 작업 항목

| # | 작업 | 파일 |
|---|---|---|
| 3.1 | 어댑터 구현 — `FlmFileInterService.getFile(fileOid)` 조회 후 `FlmFile.DTO.getCompOid()` 와 `comp_oid` 비교. **소유 회사를 확인할 수 없으면 통과시키지 않는다**(존재만으로 통과 금지) | `now-cms/now-cms-webmvc-server/src/main/java/com/nowone/web/mvc/spring/media/FlmMediaValidator.java` (신규) |
| 3.2 | 포트 부재 환경 동작 확인 — `ObjectProvider<CmsMediaValidator>` + `getIfAvailable()` 로 **외부 미디어 검증만** 생략(스키마/테넌트 격리 검증은 생략 대상 아님) | `now-cms/now-cms-service-default/.../impl/DefaultCmsContentMediaRefService.java` |
| 3.3 | 어댑터 테스트 (소유일치 / 소유불일치 / 파일없음) | `now-cms/now-cms-webmvc-server/src/test/.../FlmMediaValidatorTest.java` (신규) |
| 3.4 | 서비스 테스트에 포트 stub 주입 케이스 추가 (검증 생략 경로) | Stage 2 테스트 파일 |

### 4.3 검증
- `./gradlew :now-cms:now-cms-webmvc-server:compileJava :now-cms:now-cms-webmvc-server:test`
- `./gradlew :now-cms:now-cms-service-default:test`
- `now-cms-webmvc-server` 의 `now-flm-inter` 의존이 **변경 없이** 동작하는지 확인 (dangling 의존 해소 여부 기록)

### 4.4 산출물
`aiworks/working/2026_11/task_m100_104_stage3.md` + 커밋

---

## 5. Stage 4 — InterService · GraphQL 공개 계약

### 5.1 목표
외부 도메인과 관리자 화면에 필요한 조회/조작 계약을 구현한다.

### 5.2 작업 항목

| # | 작업 | 파일 |
|---|---|---|
| 4.1 | InterService 계약 신설 (읽기 전용, aggregate 단위 — D11) | `now-cms/now-cms-inter/.../CmsContentMediaRefInterService.java` (신규) |
| 4.2 | InterService 구현 | `now-cms/now-cms-inter-default/.../impl/DefaultCmsContentMediaRefInterService.java` (신규) + 테스트 |
| 4.3 | GraphQL 서비스 계약 (도메인 조작 4종) | `now-cms/now-cms-graphql-service/.../CmsContentMediaRefGqlService.java` |
| 4.4 | GraphQL 서비스 구현 | `now-cms/now-cms-graphql-service-default/.../impl/DefaultCmsContentMediaRefGqlService.java` |
| 4.5 | GraphQL 컨트롤러 확장 (Query/Mutation) | `now-cms/now-cms-graphql-service-default-controller/.../CmsContentMediaRefQueryGqlController.java` · `...MutationGqlController.java` |
| 4.6 | SDL 확장 — `connect`·`unlink`·`listByRevision`·`listByMedia`. **생성된 범용 `add`/`edit`/`remove` 는 유지** | `now-mvc-server/now-admin-mvc-server/src/main/resources/graphqlall/cms/cms.contentmediaref.graphqls` |
| 4.7 | GraphQL 컨트롤러 테스트 (SDL ↔ 컨트롤러 매핑) | `now-cms/now-cms-graphql-service-default-controller/src/test/...` (신규) |

### 5.3 계약 상세(제안)
- InterService: `listByRevision(compOid, cntOid, revOid)` · `listByMedia(compOid, mediaOid)` — **모든 조회에 `comp_oid` 전달**(§9.1 원칙). 쓰기 capability 없음.
- GraphQL Mutation: `connect(input: CmsContentMediaRefInput!)` · `unlink(oid: String!)` — 서버 소유 값(`compOid`·감사값)은 서버가 결정.
- GraphQL Query: `listByRevision(cntOid: String!, revOid: String!)` · `listByMedia(mediaOid: String!)`.

### 5.4 검증
- `./gradlew :now-cms:now-cms-inter:compileJava :now-cms:now-cms-inter-default:test :now-cms:now-cms-graphql-service:compileJava :now-cms:now-cms-graphql-service-default:compileJava :now-cms:now-cms-graphql-service-default-controller:test`
- 관리자 서버 스키마 검증(`CmsGraphqlSchemaTest`) — baseline 과 비교(기존 잔존 실패 1건이 있다면 동일 여부 확인)

### 5.5 산출물
`aiworks/working/2026_11/task_m100_104_stage4.md` + 커밋

---

## 6. Stage 5 — 회귀 검증 및 문서 현행화

### 6.1 작업 항목

| # | 작업 | 파일 |
|---|---|---|
| 5.1 | CMS 회귀 테스트 (기존 305건 + 신규) | — |
| 5.2 | `spotlessApply` | — |
| 5.3 | 관리자 서버 `CmsGraphqlSchemaTest` baseline 비교 | — |
| 5.4 | GLOSSARY §5.9 구현 반영(각 소절에 구현 위치·검증 결과 명시) | `now-cms/GLOSSARY.md` |
| 5.5 | GLOSSARY §14 계약 공백 갱신 (미해결 항목 잔존 명시) · §15 Q16~Q20 결과 반영 | `now-cms/GLOSSARY.md` |
| 5.6 | Graphify 갱신 | `graphify update .` (생성 파일 커밋 범위 확인) |
| 5.7 | 최종 결과보고서 | `aiworks/report/2026_11/task_m100_104_report.md` (신규) |

### 6.2 검증 명령
```bash
./gradlew :now-cms:now-cms-cmm:test :now-cms:now-cms-persistence-jpa:test \
  :now-cms:now-cms-service-default:test :now-cms:now-cms-graphql-service-default:test \
  :now-cms:now-cms-graphql-service-default-controller:test
```
- 금지 항목 미실행 사실 기록
- 테스트 결과 XML 집계(건수·실패 수)를 보고서에 명시

### 6.3 산출물
`aiworks/working/2026_11/task_m100_104_stage5.md` + `aiworks/report/2026_11/task_m100_104_report.md` + 커밋

---

## 7. 허용 파일 목록 (Stage별)

| Stage | 허용 경로 |
|---|---|
| 1 | `docs/db/dbml/cms.dbml` · `now-cms/now-cms-cmm/src/main/**` · `now-cms/now-cms-service/src/main/**` · `now-cms/now-cms-persistence/src/main/**` · `now-cms/now-cms-persistence-jpa/src/main/**` · `aiworks/working/2026_11/task_m100_104_stage1.md` |
| 2 | `now-cms/now-cms-cmm/src/main/**` · `now-cms/now-cms-service/src/main/**` · `now-cms/now-cms-persistence/src/main/**` · `now-cms/now-cms-persistence-jpa/src/main/**` · `now-cms/now-cms-service-default/src/main/**` · `now-cms/now-cms-service-default/src/test/**` · `aiworks/working/2026_11/task_m100_104_stage2.md` |
| 3 | `now-cms/now-cms-service-default/src/main/**` · `now-cms/now-cms-service-default/src/test/**` · `now-cms/now-cms-webmvc-server/src/main/**` · `now-cms/now-cms-webmvc-server/src/test/**` · `aiworks/working/2026_11/task_m100_104_stage3.md` |
| 4 | `now-cms/now-cms-inter/src/main/**` · `now-cms/now-cms-inter-default/src/**` · `now-cms/now-cms-graphql-service/src/main/**` · `now-cms/now-cms-graphql-service-default/src/main/**` · `now-cms/now-cms-graphql-service-default-controller/src/**` · `now-mvc-server/now-admin-mvc-server/src/main/resources/graphqlall/cms/cms.contentmediaref.graphqls` · `aiworks/working/2026_11/task_m100_104_stage4.md` |
| 5 | `now-cms/GLOSSARY.md` · `aiworks/report/2026_11/task_m100_104_report.md` · `aiworks/working/2026_11/task_m100_104_stage5.md` · `aiworks/todos/2026_11/todo_20261109.md` · `graphify-out/**` |

목록 밖 파일 수정이 필요하면 `CHANGE_PENDING` 로 전환하고 재승인을 요청한다.

---

## 8. 롤백

- Stage 커밋 1개 = 롤백 단위. `git revert <stage-commit>` 으로 되돌린다.
- 브랜치 삭제·`reset --hard`·`push` 는 승인 없이 수행하지 않는다.

---

## 9. 승인 요청

1. **구현계획서 v1** 승인 → Stage 1 진입
2. Stage 1 완료 후 **Stage 1 보고서 승인** → Stage 2 진입 (반복)
