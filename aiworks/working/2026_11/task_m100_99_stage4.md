# CMS 콘텐츠 워크플로우·리뷰 이력 구현 Stage 4 완료보고서

## 1. 작업 식별·승인 상태

- 이슈: [#99](https://github.com/NowOne/now-msa/issues/99) `[CMS] 콘텐츠 워크플로우·리뷰 이력 구현`
- 마일스톤: GitHub `V1.0.0` (플랫폼 번호 2), 문서 식별자 `m100`
- 브랜치: `local/task99`
- 승인된 수행계획서: `aiworks/plans/2026_11/task_m100_99.md` v1 (2026-11-07)
- 승인된 구현계획서: `aiworks/plans/2026_11/task_m100_99_impl.md` v1 (2026-11-07)
- 이번 Stage: **Stage 4 — DBML 정합 · 영속성 스키마 기준**
- 승인 근거: 사용자 대화 메시지 `승인` (2026-11-07, Stage 3 승인) → `모두 승인` (2026-11-07, Stage 4 범위 · 승인 범위 확장 · R7 처리)
- 시스템 날짜: `2026-11-07` → `yyyy_mm = 2026_11`, `yyyymmdd = 20261107`

## 2. Stage 목표

`now_cms_content_review` 의 DBML 선언과 JPA 엔티티 매핑을 일치시킨다(D10). DDL 은 만들지 않는다.

## 3. 변경 내용

### 3.1 `docs/db/dbml/cms.dbml` — v1.4 → v1.5

`now_cms_content_review` 의 감사 컬럼을 DBML 에 명시했다.

```
    // AbstractEntity 상속 컬럼 (리뷰 이력은 불변이므로 update 값은 갱신하지 않는다)
    item_status VARCHAR(20) [not null, default: 'ENABLED', ...]
    delete_user VARCHAR(50) [note: '삭제자']
    delete_time BIGINT [note: '삭제시간']
    insert_user VARCHAR(50) [note: '입력자 (= reviewer_oid 와 동일 가능)']
    update_user VARCHAR(50) [note: '수정자 (리뷰 이력은 불변이므로 갱신하지 않는다)']
    insert_time BIGINT [default: 0, note: '입력시간']
    update_time BIGINT [default: 0, note: '수정시간 (리뷰 이력은 불변이므로 갱신하지 않는다)']
```

- **정정 사유의 핵심**: `CmsContentReviewEntity` 는 `AbstractEntity` → `AbstractEditEntity` 상속으로 `update_user` / `update_time` 을 이미 매핑하고, `prePersist` 가 `update_time` 을 채운다. 운영 `ddl-auto: create` 환경에서 실제 스키마에는 두 컬럼이 **존재한다**. DBML 에만 없었던 것이 문제였다. 따라서 DBML 을 코드에 맞추는 것이 SSOT 규칙(`docs/manual/source-generation-workflow.md` §9 "DBML과 코드의 타입·PK·nullable 및 기본값·인덱스·FK 대응을 확인했는가?")에 맞는 방향이다.
- **불변성은 애플리케이션 규칙**이다. `DefaultCmsContentReviewService` 가 `edit` / `remove` 를 `UNSUPPORTED_OPERATION` 으로 차단하고 리뷰 operation 안에서만 insert 한다. 리비전 테이블도 append-only 이면서 같은 두 컬럼을 갖는다.
- 헤더를 `v1.4` → `v1.5` 로 올리고 문서 이력에 1건을 추가했다. 13개 엔티티와 컬럼 수 변화는 없다.

### 3.2 `CmsContentReviewGenTest` — GenTest 선언 동기화

DBML 을 바꿨으므로 GenTest 선언도 맞춰야 한다. `source-generation-workflow.md` §5 "필요에 따라 GenTest 선언을 동기화하더라도 애플리케이션 소스가 자동 반영되는 것은 아니며, 재실행 허가도 아니다" 에 따라 **선언만** 동기화하고 **실행하지 않았다**.

```java
fieldList.add(new FieldInfo("insertUser", "insert_user", "String", false, 0, 50, true, false));
fieldList.add(new FieldInfo("updateUser", "update_user", "String", false, 0, 50, true, false));
fieldList.add(new FieldInfo("insertTime", "Long"));
fieldList.add(new FieldInfo("updateTime", "Long"));
```

- `CmsContentRevisionGenTest` 가 같은 두 필드를 선언하고 있다(DBML 에도 있으므로). 패턴을 그대로 맞췄다.
- **GenTest 를 실행하지 않았다.** `:now-cm:now-cm-gen:test` 전체 실행 금지와 "동일 엔티티 재실행 금지" 규칙을 지켰다. 검증은 `compileTestJava` 로만 했다.

### 3.3 `CmsContentSchemaBaselineTest` — 리뷰 테이블 기준 추가

- `CmsJpaTestSupport.create(...)` 에 `CmsContentReviewEntity` 를 추가해 실제 H2 스키마를 만든다.
- `now_cms_content_review` 기준 케이스 1건을 추가했다. 컬럼 수 **15**(업무 8 + AbstractEntity 상속 7), 널 가능성 15개 전부.
- **기존 주석 정정**: `item_status` 갭에 관해 Stage 4 계획은 "`9d1961808` 로 해소됐다"고 적었으나 **틀렸다.** `@NotNull` 은 Bean Validation 런타임 검증이고 DDL 의 `nullable` 를 바꾸지 않는다. `@Column(name="item_status", length=20)` 에 `nullable=false` 가 없으므로 H2 스키마는 여전히 NULL 을 허용한다. 주석을 이 사실에 맞게 고쳤다.

| 항목 | 이전 표기 | 정정 |
| --- | --- | --- |
| `item_status` 갭 | "#94 범위 밖" | "`9d1961808` 로 `@NotNull` 런타임 검증이 추가되었으나 DDL 의 nullable 는 바뀌지 않았다. 정정에 `now-cm` 공통 모듈 수정이 필요해 **범위 밖**" |

- `assertNullableColumn(columns, "item_status")` 단언 자체는 그대로다(실제 스키마가 nullable 이므로 여전히 맞다).

## 4. 구현계획서 대비 조정 사항 (2건)

### 4.1 승인 파일 목록 밖 파일 변경 — `CmsContentReviewGenTest` (1건)

- **사유**: DBML 을 2줄 바꾸면 DBML ↔ GenTest 선언이 어긋난다. `dbml-sync.mjs diff` 로 확인한 결과 `[ADD] update_user` / `[ADD] update_time` 2건이 검출됐다. DBML 을 SSOT 로 두려면 GenTest 선언도 맞춰야 하며, 이 파일은 DBML 변경의 **직접 귀결**이다.
- **판단**: "승인 범위 밖의 무관한 변경"이 아니므로 함께 처리했다. **승인 요청에서 명시한다.**

### 4.2 `item_status` 갭에 대한 Stage 4 계획의 오류 정정

- Stage 4 계획(구현계획서 §3 Stage 4 세부 ③)은 `9d1961808` 이 `item_status` 갭을 "해소"했다고 가정했으나 **틀렸다**(@NotNull 은 DDL nullable 를 바꾸지 않는다). 실제 코드 주석을 사실에 맞게 고쳤고, `now-cms/GLOSSARY.md` §14 항목 10 도 Stage 5 에서 같은 사실로 현행화한다.

## 5. 검증 결과

| 명령 | 결과 | 근거 |
| --- | --- | --- |
| `node .opencode/skills/dbml-gen/scripts/dbml-sync.mjs diff --table now_cms_content_review` | **PASS** | `OK  DBML and GenTest declarations agree` — 변경 전에는 `add (+add) 2` 로 검출됐다 |
| `./gradlew :now-cm:now-cm-gen:compileTestJava` | **PASS** | 컴파일 성공. **소스 생성 없음**(실행 후 `git status` 에 생성 파일 없음 확인) |
| `./gradlew :now-cms:now-cms-persistence-jpa:test --tests "…CmsContentSchemaBaselineTest"` | **PASS** | 4건 통과 (기존 3 + 신규 1) |
| `./gradlew :now-cms:now-cms-cmm:test :now-cms:now-cms-persistence-jpa:test :now-cms:now-cms-service-default:test :now-cms:now-cms-graphql-service-default-controller:test :now-cms:now-cms-inter-default:test` | **PASS** | now-cms 5모듈 **113건 통과 / 실패 0** (Stage 3 종료 시점 112 + 신규 1) |
| `spotlessApply` (2개 모듈, 2회 실행) | **PASS** | Stage 4 대상 파일은 재실행 시 변하지 않는다. 범위 밖 1개 파일(`now-cm-gen` 의 `SourceInfo.java`)은 HEAD 복원 |
| 포맷 적용 후 재검증 | **PASS** | `persistence-jpa` BUILD SUCCESSFUL |
| `git diff --check` | **PASS** | 공백 오류 0건 |

- **미실행**: DDL 적용(운영 반영은 별도 승인 대상). GenTest 실행(금지). `graphify update .`(Stage 5). `:now-cm:now-cm-gen:test` 전체(금지). 루트 `build`/`test`(금지).

## 6. 변경 파일 (3개)

| 파일 | 변경 내용 |
| --- | --- |
| `docs/db/dbml/cms.dbml` | `now_cms_content_review` 에 `update_user` / `update_time` 추가, 헤더 v1.4 → v1.5, 문서 이력 1건 추가 |
| `now-cm/now-cm-gen/src/test/.../CmsContentReviewGenTest.java` | `updateUser` / `updateTime` 선언 추가 — **승인 목록 밖 파일(§4.1)** |
| `now-cms/now-cms-persistence-jpa/src/test/.../CmsContentSchemaBaselineTest.java` | 리뷰 테이블 기준 케이스 1건 추가, `item_status` 갭 주석 정정 |

- 범위 밖 spotless 재포맷 1개 파일(`now-cm-gen` 의 `SourceInfo.java`)은 HEAD 복원하여 커밋 대상에서 제외했다.

## 7. 위험·미해결 사항

1. **운영 DDL 반영이 필요하다.** 이 Stage 는 DDL 을 만들지 않는다. 운영 DB 에 이미 `update_user` / `update_time` 이 있는 환경(엔티티 기반 스키마)이면 무방하다. DBML 기준 DDL 로 관리하는 환경이면 반영 절차가 별도로 필요하다.
2. **`item_status` 갭은 여전히 존재한다.** DDL `nullable = false` 를 넣으려면 `now-cm` 공통 `AbstractEntity` 수정이 필요해 범위 밖이다. GLOSSARY §14 항목 10 과 동일 상태다.
3. **`CmsContentReviewEntity` 는 `update_user` / `update_time` 을 실제로 채우지 않는다.** `convertToEntity` 가 두 값을 설정하지 않아 저장 시 NULL 이다. 리뷰 이력은 불변이므로 값이 없는 것이 의도에 맞다. DBML 주석에 그 사실을 명시했다.
4. **GenTest 는 실행하지 않았다.** 선언 동기화만 했다. 다음 생성 시점에 이 선언이 실제 산출물에 어떻게 반영되는지는 별도 확인이 필요하다(지금 실행하면 기존 소스를 덮어쓴다).

## 8. Skill Router 결과

```yaml
phase: STAGE_N
issue: 99
milestone: m100
classification:
  taskTypes: [DATABASE, TEST]
  risk: HIGH
  rationale: 'DBML 변경은 FULL/HIGH 대상. 2줄 한정이지만 스키마 SSOT 이므로 HIGH 유지'
approvedScope: 'Stage 4 — docs/db/dbml/cms.dbml · CmsContentSchemaBaselineTest'
selectedSkills:
  - name: java-coding-standards
    phase: STAGE_N
    reason: '테스트 소스 JavaDoc·Palantir 포맷 준수'
    verifiedInstalled: true
  - name: verification-planning
    phase: STAGE_N
    reason: 'DBML↔엔티티↔GenTest 3자 대응을 검증하는 근거 확보'
    verifiedInstalled: true
  - name: hyper-waterfall
    phase: STAGE_N
    reason: '단계 승인 게이트와 보고서 작성'
    verifiedInstalled: true
requiredChecks:
  - 'dbml-sync diff 0건'
  - 'GenTest compileTestJava 통과(실행 없음)'
  - 'H2 실제 스키마 컬럼 수·널 가능성 기준 테스트'
  - 'now-cms 5모듈 113건 통과'
approvalGate: STAGE_APPROVAL
missingSkills: []
notes:
  - 'CmsContentReviewGenTest 는 승인 파일 목록 밖이지만 DBML 변경의 직접 귀결로 함께 갱신했다(§4.1)'
  - 'Stage 4 계획의 item_status 해소 가설이 틀렸음을 확인해 주석을 정정했다(§4.2)'
```

## 9. 다음 단계 진입 조건

Stage 5 착수 조건(구현계획서 §3 Stage 5):

1. Stage 4 승인
2. Stage 5 소스 수정·커밋 허용 범위 지정 (예정: `now-cms/GLOSSARY.md` · `aiworks/todos/2026_11/todo_20261107.md` · `aiworks/report/2026_11/task_m100_99_report.md`)
3. `graphify update .` 실행 허용

## 10. 이번 Stage 결과 및 요청할 승인

- **수행**: `cms.dbml` v1.4 → v1.5 (`now_cms_content_review` 에 `update_user`/`update_time` 2줄 + 문서 이력), `CmsContentReviewGenTest` 선언 동기화, `CmsContentSchemaBaselineTest` 에 리뷰 테이블 기준 케이스 1건 추가 및 `item_status` 갭 주석 정정.
- **검증**: DBML ↔ GenTest **일치 확인**(변경 전 2건 갭 → 0건), GenTest 컴파일 통과(실행 없음), 기준 테스트 4건 통과, now-cms **113건 통과 / 실패 0**, `git diff --check` PASS.
- **미실행**: DDL 적용, GenTest 실행(금지), `graphify update .`(Stage 5), 커밋·push·merge·Issue 종료.
- **현재 상태**: `STAGE_REVIEW_PENDING`.

### 요청할 승인

1. **Stage 4 승인** — §3 변경 내용과 §5 검증 결과를 승인해 주십시오.
2. **승인 범위 확장에 대한 확인** — `CmsContentReviewGenTest` 가 승인 파일 목록 밖이지만 DBML 변경의 직접 귀결로 함께 갱신했다(§4.1). Stage 4 범위에 포함해 주십시오.
3. **Stage 5 소스 수정·커밋 허용 범위 명시** — `now-cms/GLOSSARY.md` 현행화, todo 갱신, 최종 결과보고서 작성, `graphify update .` 실행.
4. **§4.2 정정 확인** — Stage 4 계획이 "`9d1961808` 이 `item_status` 갭을 해소했다"고 가정했으나 틀렸음을 확인했다. 실제 코멘트와 GLOSSARY 를 사실대로 고친다.
