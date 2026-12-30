# Stage 1 완료보고서 — [#104] [CMS] 콘텐츠 미디어 참조 구현

- Issue: https://github.com/NowOne/now-msa/issues/104 · Milestone `m100`
- 브랜치: `local/task104` · Stage 1 / 5
- 수행계획서: `aiworks/plans/2026_11/task_m100_104.md` v1 (승인 완료 2026-11-09)
- 구현계획서: `aiworks/plans/2026_11/task_m100_104_impl.md` v1 (승인 완료 2026-11-09)
- 실행 모드: Interactive (Stage별 승인)

---

## 1. Stage 1 목표

DBML 주석의 사실 불일치를 현행화하고, 도메인 규칙 구현에 필요한 **계약만** 선언한다. 동작 로직은 Stage 2.

---

## 2. 변경 내용

| # | 작업 | 파일 | 내용 |
|---|---|---|---|
| 1.1 | DBML 현행화 | `docs/db/dbml/cms.dbml` | 헤더 22행 `(TODO: CmsContentMediaRefEntity, 현행화 미대상)` → `← CmsContentMediaRefEntity (콘텐츠-미디어 참조)`. 248행 절 주석 · 275행 `Note` 를 현행화. **컬럼·인덱스·FK 정의는 불변** |
| 1.2 | 인덱스 판정 → 반영 | `now-cms/now-cms-persistence-jpa/.../entity/CmsContentMediaRefEntity.java` | DBML 인덱스 3종에 대응하는 `@Index` 3종을 `@Table` 에 선언 |
| 1.3 | 검증 포트 선언 | `now-cms/now-cms-service/.../service/CmsMediaValidator.java` (신규) | `exists(compOid, mediaOid)` · `findOwnerCompOid(mediaOid)`. “존재만으로 통과 금지” 를 계약 Javadoc 로 명시 |
| 1.4 | 서비스 계약 선언 | `now-cms/now-cms-service/.../service/CmsContentMediaRefService.java` | `connect` · `unlink` · `reorder` · `listByContent` · `listByRevision` · `listByMedia` · `listByField` |
| 1.5 | 상수 보강 | `now-cms/now-cms-cmm/.../constant/CmsConst.java` | `CmsConst.MediaRef.MIN_SORT_ORDER` · `DEFAULT_SORT_ORDER` 추가 |
| 1.6 | persistence SPI | `now-cms/now-cms-persistence/.../CmsContentMediaRefRepository.java` | **조회 메서드 추가 없음.** 모든 조회가 `SearchParam` 으로 표현 가능함을 주석으로 명시 (`persistence-jpa-guide.md` §4 Step 1) |
| 1.7 | 구현 클래스 임시 봉쇄 | `now-cms/now-cms-service-default/.../impl/DefaultCmsContentMediaRefService.java` | Stage 2 구현 전까지 규칙 없는 경로가 열리지 않도록 `add`/`edit`/`remove` 및 신규 7개 메서드를 `UNSUPPORTED_OPERATION` 으로 봉쇄 |

### 2.1 1.2(인덱스) 판정 근거

- DBML 인덱스 3종(`idx_now_cms_cnt_media_ref_comp_rev_sort` · `_media` · `_field`)이 엔티티에 선언되지 않아, H2 개발 환경(`ddl-auto: create`)에는 인덱스가 생성되지 않았다.
- 동일 모듈의 형제 엔티티(`CmsContentTaxonEntity` 등 8종)는 DBML 인덱스를 `@Table(indexes=…)` 로 모두 선언한다. → **대응 누락**으로 판정하여 동일 패턴으로 보완했다.
- 운영 DDL 은 건드리지 않았다. 운영 반영 절차는 범위 밖이다.

### 2.2 1.7(임시 봉쇄) 근거

Stage 1 은 “선언만” 하는 단계이므로 신규 계약을 구현하지 않는다. 그대로 두면 **규칙 없는 `add` 가 리비전 귀속 검증 없이 행을 만들 수 있어** §5.9.2 의 불변성이 잠시 깨진다. 저장소 기왕 패턴(`DefaultCmsContentRevisionService` · `DefaultCmsContentReviewService` 의 `UNSUPPORTED_OPERATION`)을 따라 전 경로를 봉쇄하고 Stage 2 에서 규칙 구현과 함께 연다.

---

## 3. DBML ↔ 엔티티 대응 검증 (Issue 공통 완료 조건 1)

| DBML | 엔티티 | 판정 |
|---|---|---|
| `oid VARCHAR(50) [pk]` | `oid` `@Id` length 50, not null | 대응 |
| `comp_oid VARCHAR(50) [not null]` | `compOid` `@NotNull` length 50 | 대응 |
| `cnt_oid VARCHAR(50) [not null]` | `cntOid` `@NotNull` length 50 | 대응 |
| `rev_oid VARCHAR(50) [not null]` | `revOid` `@NotNull` length 50 | 대응 |
| `field_key VARCHAR(100) [not null]` | `fieldKey` `@NotNull` `@Size(max=100)` | 대응 |
| `media_oid VARCHAR(50) [not null]` | `mediaOid` `@NotNull` `@Size(max=50)` | 대응 |
| `sort_order BIGINT [default: 0]` | `sortOrder` `Long` (nullable) | 대응. **기본값 0 은 JPA 가 설정하지 않으므로 서비스가 `DEFAULT_SORT_ORDER` 로 명시** (Stage 2) |
| `item_status VARCHAR(20) [not null, default 'ENABLED']` | `AbstractEntity.itemStatus` | 대응(값). **단, `nullable=false` 가 공통 기본 클래스에 없어 DDL null 허용 — GLOSSARY §14-10 잔존 이슈, `now-cm` 수정 필요로 범위 밖** |
| `delete_user` · `delete_time` · `insert_user` · `update_user` · `insert_time` · `update_time` | `AbstractEntity` 6종 | 대응 |
| Indexes 3종 | `@Table(indexes=…)` 3종 (**Stage 1 에서 보완**) | 대응 |
| Ref 3건 (`cnt_oid`→`now_cms_cnt.oid`, `rev_oid`→`now_cms_cnt_rev.oid`, `comp_oid`→`now_corp_company.oid`) | JPA 연관관계 없음(값 컬럼) | 참조 정합성은 **서비스 검증** 으로 보장(Stage 2). DB FK 는 운영 DDL 대상 |

---

## 4. 검증 결과

| 시각 | 명령 | 결과 | 근거 |
|---|---|---|---|
| 2026-11-09 | `./gradlew :now-cm:now-cm-gen:compileTestJava` | **PASS** | 생성 테스트는 **컴파일만**. 실행 금지 준수(`source-generation-workflow.md` §7.1) |
| 2026-11-09 | `./gradlew :now-cms:now-cms-cmm:compileJava :now-cms:now-cms-persistence:compileJava :now-cms:now-cms-service:compileJava :now-cms:now-cms-persistence-jpa:compileJava :now-cms:now-cms-service-default:compileJava` | **PASS** | exit 0. 최초 시도에서 `@Index` import 를 `org.hibernate.annotations` 로 잘못 사용해 실패 → `jakarta.persistence.Index` 로 정정 후 통과 |
| 2026-11-09 | `spotlessApply` (cmm · persistence · service · persistence-jpa · service-default) | **PASS** | BUILD SUCCESSFUL |
| 2026-11-09 | 단위 테스트 | **NOT_RUN** | Stage 1 은 계약 선언만이며 동작 로직은 Stage 2. 회귀 테스트는 Stage 5 에서 일괄 수행 |

---

## 5. 위험·미해결

1. `item_status` 의 DDL nullable 불일치는 `now-cm` 공통 모듈 수정 필요 → 범위 밖(GLOSSARY §14-10 잔존).
2. 운영 DB 의 인덱스·FK 반영 절차는 별도(Stage 5 미해결 항목으로 유지).
3. `add`/`edit`/`remove` 과 신규 7개 메서드가 `UNSUPPORTED_OPERATION` 상태다. **Stage 2 진입 전까지 미디어 참조를 생성할 수 없다**(의도된 봉쇄).
4. `listBy*` 조회의 정렬 기준(`sort_order` → `insert_time` → `oid`)은 Stage 2 에서 `SearchParam.addSort` 로 구현한다.

---

## 6. 다음 단계 진입 조건

Stage 2 (서비스 규칙 구현):
1. 본 Stage 1 보고서 승인
2. Stage 2 승인 범위 = `now-cms-service-default`(main·test) · `now-cms-service`(main) · `now-cms-cmm`(main) · persistence 계층(main) · `aiworks/working/2026_11/task_m100_104_stage2.md`
3. `CmsContentGuard.assertRevisionBelongsTo` 재사용, `SearchParam` 조회, `CmsMediaValidator` 는 Stage 3 어댑터 구현 전까지 **포트 미제공**으로 동작
