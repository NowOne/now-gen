# CMS 다국어 라우팅 구현 Stage 4 완료보고서

## 1. 작업 식별·승인 상태

- Issue: GitHub `NowOne/now-msa` [#100](https://github.com/NowOne/now-msa/issues/100) `[CMS] 다국어 라우팅 구현` · 마일스톤 `V1.0.0`(플랫폼 번호 2, 문서 식별자 `m100`)
- 작업 브랜치: `local/task100` (기준 `c0b0aa424` = `devel` = `origin/devel`)
- Stage: **4 / 4** — 회귀 검증 · 문서 현행화 · 최종 결과보고서
- 승인 상태: Stage 3 APPROVED · Stage 4 허용 범위 **APPROVED**(2026-11-08, `계획서대로(관리자 서버 테스트 제외)`)
  - 허용: 스키마 기준 테스트 1개 파일 · GLOSSARY §5.6 현행화 · 단계/최종 보고서 · todo 갱신 · 커밋 1건
  - **제외(작업지시자 승인)**: `:now-mvc-server:now-admin-mvc-server:test` 실행
- 직전 Stage: Stage 1·2·3 **APPROVED**(커밋 `1587a9a41` · `540ab5b1d` · `4f3fd45c8`)

## 2. Stage 목표

1. `now_cms_route` 의 H2 스키마가 DBML 선언과 대응되는지 **실제 DDL** 로 검증한다(Stage 1 엔티티 제약 반영의 효과 확인 포함).
2. `now-cms/GLOSSARY.md` §5.6 을 구현과 일치하도록 현행화한다.
3. 전체 회귀와 최종 결과보고서를 작성한다.

## 3. 변경 내용

### 3.1 `CmsContentSchemaBaselineTest` — `now_cms_route` 대응 케이스 2건 추가

- **케이스 1** `라우트_테이블_컬럼과_타입과_널_가능성이_현재_매핑을_그대로_따른다`
  - `CmsJpaTestSupport.create(CmsRouteEntity.class)` 로 route 엔티티만 포함한 H2 를 만들고 `DatabaseMetaData` 로 실제 DDL 결과를 조회한다(애너테이션 선언이 아니라 **실제 생성된 컬럼**을 검증한다).
  - 13개 컬럼의 이름·타입·길이·NULL 허용 여부를 기대값과 비교한다. PK(`oid`)도 확인한다.
- **케이스 2** `라우트_경로_유일_제약과_기본_라우트_조회_인덱스가_DBML을_따른다`
  - `getIndexInfo` 로 H2 에 실제 생성된 인덱스를 확인한다.
  - **UNIQUE**: `uq_now_cms_route_comp_locale_path` 로 시작하는 인덱스가 존재하고 비유일 플래그가 false이며 컬럼 순서가 `(comp_oid, cnt_locale, cnt_path)` 임을 확인한다. (H2 는 제약 이름에 접미사를 붙여 실제 인덱스 이름을 만든다 — 실제 확인값 `uq_now_cms_route_comp_locale_path_index_2`)
  - **조회 인덱스**: `idx_now_cms_route_comp_cnt_locale_primary` 가 존재하고 비유일이며 컬럼 순서가 `(comp_oid, cnt_oid, cnt_locale, primary_yn)` 임을 확인한다.
  - 즉 **Stage 1 의 `@UniqueConstraint`·`@Index` 반영이 H2 DDL 에 실제 생성**되었음이 입증된다.
- 기존 케이스(콘텐츠·리비전·리뷰)는 **수정·삭제하지 않고 추가만** 했다.

### 3.2 `now-cms/GLOSSARY.md` §5.6 현행화

| 절 | 변경 내용 |
| --- | --- |
| §5.6 | 규칙의 구현 위치(`CmsRoutePath` / `CmsRouteGuard` / `CmsRouteService`) 명시. 유틸은 서비스 계층에서만 호출한다 |
| §5.6.1 | 8단계가 `normalizePath` 의 실행 순서와 동일함 · percent-decoding이 query/fragment 제거보다 먼저 · `+` 를 공백으로 바꾸지 않음 · `..` 는 세그먼트 단위 해석 · 빈 입력은 `null` 반환 후 서비스가 `DATA_VALIDATE_ERROR` 로 변환 |
| §5.6.3 | **구현 기준** 추가 — 콘텐츠 행 우선 잠금, 잠금 순서 "콘텐츠 행 → 라우트 행", `oid` 오름차순, 신규 `primary_yn` 기본 `'N'`, 콘텐츠 존재 필수·회사 정합 |
| §5.6.4 | **구현 기준** 추가 — `compOid` 필수, 읽기 전용, live 리비전, 해석 실패 `null`(회사 불일치만 `ACCESS_DENIED` 보존), fallback 정렬 기준. "기존 `CmsRouteResolveResult` 유지" 전제 제거 |
| §5.6.5 | **구현 기준** 추가 — UNIQUE 가 H2 DDL 에 실제 생성됨, 위반 변환 위치, `edit` 사전 검사의 자기 자신 제외 |
| §5.6.6 (신규) | 라우트 상태(`disable`/`enable` 멱등·경로 점유 유지·보관/삭제 전이 금지) · 목록 상태 범위(`ENABLED`/`DISABLED` 포함, SQL 레벨) · 공개 계약(GraphQL 3개 operation, `CmsRouteInterService`, UI 는 #107) |

### 3.3 알려진 갭 2건 (스키마 테스트에 문서화)

1. **갭 1(기존과 동일)**: `item_status` 는 DBML `not null` <> 공통 `AbstractEntity` 매핑 nullable. `#94` 범위 밖의 기존 갭이며 CMS 전체 공통이다.
2. **갭 2(신규)**: `cnt_locale` default `'ko'`, `primary_yn` default `'Y'`, `item_status` default `'ENABLED'` 는 **엔티티에 DDL 기본값이 매핑되지 않아** Hibernate DDL 에 DEFAULT 가 없다.
   - `now-cms` 13개 엔티티 중 **어떤 것도 `columnDefinition` 을 쓰지 않는다** → route 전용 결함이 아니라 **CMS 엔티티 공통 관례**다. route 만에 적용하면 13개 엔티티와 형식이 어긋나고 생성 스키마도 바뀐다.
   - 애플리케이션 계층이 값을 명시한다: 라우트 저장은 로케일을 정규화해 필수로 만들고 `primary_yn` 기본을 `'N'` 으로 명시한다.
   - 운영 스키마에는 DBML 기본값을 별도 DDL 로 반영해야 한다.
   - → **Stage 4 에서 엔티티를 수정하지 않았다**(허용 범위 밖 + CMS 전체 공통 관례). DDL 기본값 반영은 별도 DDL 작업으로 남긴다.

## 4. 검증 결과

Orchestrator 가 **직접 재실행**해 확인한 값이다.

| # | 명령 | 종료 코드 | 결과 |
| --- | --- | --- | --- |
| 1 | `./gradlew :now-cms:now-cms-persistence-jpa:test --tests "com.nowone.cms.persistence.jpa.CmsContentSchemaBaselineTest"` | `0` | **6건 통과 · 실패 0** (기존 4 + 신규 2) |
| 2 | `./gradlew :now-cms:now-cms-cmm:test :now-cms:now-cms-service-default:test :now-cms:now-cms-persistence-jpa:test :now-cms:now-cms-inter-default:test :now-cms:now-cms-graphql-service-default-controller:test` | `0` | cmm **16** · service-default **98** · persistence-jpa **23** · inter-default **10** · graphql-controller **26** = **173건 통과 · 실패 0** |
| 3 | `graphify update .` | `0` | 44,869 노드 · 107,594 엣지 (Stage 3 대비 +22 노드). 비추적 산출물이라 커밋 대상 아님 |

- **작업 시작 시점 기준선 113건(5모듈) → 173건**(신규 60건). 실패 0.
- **미실행**: `:now-mvc-server:now-admin-mvc-server:test`(작업지시자 승인 제외) · `:now-cm:now-cm-gen:test` 전체 · 루트 `build`/`test` · `spotlessApply` · GenTest 재실행 · push·merge·Issue 종료.

## 5. 변경 파일

| 구분 | 파일 | 상태 |
| --- | --- | --- |
| 수정 | `now-cms/now-cms-persistence-jpa/src/test/java/com/nowone/cms/persistence/jpa/CmsContentSchemaBaselineTest.java` | `now_cms_route` 케이스 2건 추가 |
| 수정 | `now-cms/GLOSSARY.md` | §5.6 현행화 + §5.6.6 신규 |
| 문서 | `aiworks/working/2026_11/task_m100_100_stage4.md` | 본 보고서 |
| 문서 | `aiworks/report/2026_11/task_m100_100_report.md` | 최종 결과보고서 |
| 문서 | `aiworks/plans/2026_11/task_m100_100_impl.md` | Stage 4 관리자 서버 테스트 제외 정정 기록 |
| 문서 | `aiworks/todos/2026_11/todo_20261108.md` | #100 행 최종 상태 |

- 커밋: `docs(cms): #100 Stage 4 회귀·문서 현행화와 최종 결과보고서`

## 6. 위험·미해결 사항

1. **실제 Spring GraphQL 바인딩 미검증** — Stage 3 에서 미룬 항목이며, 관리자 서버 테스트를 이번 작업에서 실행하지 않으므로 **Stage 4 에서도 해소되지 않았다.** 최종 보고서의 잔여 위험으로 기록한다.
2. **관리자 서버 잔존 실패 기준선 미확정** — 동일 사유로 확정되지 않았다.
3. **DDL 기본값 갭** — §3.3 갭 2. 운영 DDL 반영은 별도 작업이다.
4. **운영 DB 제약·잠금·collation 미검증** — H2 기준이다. 운영 InnoDB 동작과 collation 은 운영 검증 대상이다.
5. **`edit` 는 라우트 행을 잠그지 않는다** — Stage 2 잔여.
6. **`CmsRouteResolveResult` 의 GraphQL 타입은 런타임 바인딩 미검증** — SDL 선언·컨트롤러 반사·mock 위임 수준까지 확인됨.
7. **Graphify 가 `.graphqls` 를 그래프에 포함하지 못한다** — SDL 계약은 그래프가 아니라 스키마 테스트로 검증해야 한다.

## 7. 다음 단계 진입 조건

모든 Stage 가 완료되었다. 다음은 **최종 승인** → 통합(merge·push) → Issue 종료이며, 각각 **별도 승인**이 필요하다.

- 최종 결과보고서 `aiworks/report/2026_11/task_m100_100_report.md` 와 Stage 1~4 보고서를 검토한다.
- 승인 시 상태는 `FINAL_APPROVED` 로 전이하고, 통합은 별도 승인 항목으로 남긴다.

## 8. 이번 Stage 결과 및 요청할 승인

- **수행**: 스키마 기준 테스트 2건 추가로 `now_cms_route` 의 H2 DDL(13개 컬럼·PK·UNIQUE·조회 인덱스)을 검증하고, GLOSSARY §5.6 을 구현과 일치하도록 현행화했다.
- **검증**: 3개 명령 전부 종료 코드 0. 스키마 테스트 6건 통과, 5모듈 회귀 **173건 통과** 실패 0, graphify 갱신.
- **설계 판단**: 알려진 갭 2건을 문서화하고 **엔티티를 수정하지 않았다**(허용 범위 밖 + CMS 13개 엔티티 공통 관례).
- **미실행**: 관리자 서버 테스트(작업지시자 승인 제외), GenTest, 루트 build/test, spotlessApply, push·merge·Issue 종료.
- **현재 상태**: `STAGE_REVIEW_PENDING` (stage 4/4). `current_stage`·`final_report` 승인 `PENDING`.

### 요청할 승인

1. **Stage 4 결과 승인** — §3 변경 내용·§4 검증 결과·§6 잔여 위험을 검토해 승인해 주신다.
2. **최종 결과보고서 승인** — `aiworks/report/2026_11/task_m100_100_report.md` 를 검토해 최종 승인을 주신다.
3. **통합(merge·push) 승인 여부** — `local/task100` → `local/devel` → `devel` 병합과 원격 push 는 **별도 승인 항목**이며 이번 승인 범위에 포함되지 않는다.
4. **Issue 종료 승인 여부** — GitHub Issue #100 종료는 **별도 승인 항목**이며 이번 승인 범위에 포함되지 않는다.
