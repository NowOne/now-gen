# 구현 계획서 — Task m100 / #71

| 항목 | 내용 |
|---|---|
| Task 번호 | #71 |
| 제목 | [COMMON] 소스 생성 설정 현행화 |
| 대응 수행계획서 | `aiworks/plans/2026_10/task_m100_71.md` (2026-10-23 승인) |
| 작성일 | 2026-10-23 |
| 작성자 | AI (작업지시자 승인 대기) |
| 작업 브랜치 | `local/task71` |
| 총 단계 | 5단계 |

---

## 0. 적용 원칙

1. **수정 범위는 `now-cm/now-cm-gen/src/test/java/com/nowone/cm/gen/source/**` 의 GenTest 소스와
   `docs/db/dbml/*.dbml` 로 한정한다.** 도메인 서비스 소스는 직접 수정하지 않는다.
2. **생성 실행(`genAll()` 등)은 본 작업에서 수행하지 않는다.** GenTest 선언 정합까지만 다룬다.
3. **`git commit` 은 각 단계 승인 후에만 수행한다.**
4. 공통 컬럼 `item_status` / `delete_user` / `delete_time` 은 `AbstractEntity` 상속이므로 손대지 않는다.
5. `FieldInfo` 2-인자 생성자 `FieldInfo(fieldName, fieldType)` 를 쓸 때는
   컬럼명이 `CamelSnakeUtil.toSnake(fieldName)` 으로 자동 산출된다.
6. `now_hr_hier`, `now_passwd_history`, `*ModelCacheGenTest`, `now_ai_model`,
   `now_flm_chunk_embedding`, `now_flm_processing_job` 은 **D-2/D-3 결정에 따라 손대지 않는다.**
7. **nullability(nullable 플래그)는 D-1 결정으로 손대지 않는다.** 필드 추가 시에도 dbml `not null` 을 따른다.

---

## 1. 단계 구성

| 단계 | 제목 | 건수 | 산출물 | 위험도 |
|---|---|---|---|---|
| 1 | 구조 결함 수정 (테이블명 오류 / GenTest 누락) | 4 | 파일 2신규 + 1수정 + dbml 1 | 중 |
| 2 | 타입 결함 수정 (`Ineger` 오타 / BLOB 타입) | 5 | 파일 5수정 | **낮음(고가치)** |
| 3 | C1 컬럼 누락 보정 | 46 | 파일 12수정 | 중 |
| 4 | C4 길이 불일치 보정 | 22 | 파일 9수정 | 낮음 |
| 5 | C2-a 컬럼명 오기 정정 및 검증 | 5 | 파일 4수정 + 검증 | 낮음 |

---

## 2. Stage 1 — 구조 결함 수정

### 2.1 `CmsPreviewTokenGenTest` 테이블명 정정 (A1)

`now-cm/now-cm-gen/src/test/java/com/nowone/cm/gen/source/cms/mvc/CmsPreviewTokenGenTest.java`

```java
// 현재 (잘못됨)
EntityInfo entityInfo = new EntityInfo("CmsPreviewToken", "now_cms_content_review", fieldList);
// 수정
EntityInfo entityInfo = new EntityInfo("CmsPreviewToken", "now_cms_preview_token", fieldList);
```

필드 정의(`cnt_oid`, `cnt_locale`, `cnt_path`, `token_hash`, `expire_time` 등)는 이미
`now_cms_preview_token` 정의에 대응하므로 **테이블명만** 고친다.

### 2.2 `CmsContentReviewGenTest` 신규 작성 (A2)

신규 파일: `now-cm/now-cm-gen/src/test/java/com/nowone/cm/gen/source/cms/mvc/CmsContentReviewGenTest.java`

- `AbstractCmsGenTest` 상속 (패키지 `com.nowone.cm.gen.source.cms.mvc`)
- `EntityInfo("CmsContentReview", "now_cms_content_review", fieldList)`
- dbml `now_cms_content_review` 정의 (7개 컬럼 + 공통) 기준:

| fieldName | columnName | type | key | min | max | nullable | clob | 근거(dbml) |
|---|---|---|---|---|---|---|---|---|
| oid | oid | String | true | 1 | 50 | false | false | `varchar(50) [pk]` |
| contentOid | content_oid | String | false | 1 | 50 | false | false | `not null` |
| reviewType | review_type | String | false | 1 | 20 | false | false | `not null` |
| reviewerOid | reviewer_oid | String | false | 0 | 50 | true | false | nullable |
| feedback | feedback | String | false | 0 | 2000 | true | false | nullable |
| fromStatus | from_status | String | false | 0 | 20 | true | false | nullable |
| toStatus | to_status | String | false | 0 | 20 | true | false | nullable |
| insertTime | insert_time | Long | | | | | | `bigint [not null]` → `new FieldInfo("insertTime", "Long")` |
| insertUser | insert_user | String | false | 1 | 50 | true | false | nullable |

- `@Test` 메서드 구성은 `CmsPreviewTokenGenTest` 와 동일하게 26개
  (`test_genDTO` ~ `test_genAll`, `genDbml()` 포함)

### 2.3 `cms.dbml` 미대상 표기 추가 (D-5)

`docs/db/dbml/cms.dbml` 의 `Table now_cms_cnt_media_ref` 블록 내 `Note:` 를 다음과 같이 변경/추가

```
Note: '[현행화 미대상] entity 미존재'
```

(flm.dbml 의 `now_flm_chunk_embedding`, `now_flm_processing_job` 표기 형식과 동일)

### 2.4 Stage 1 검증

```bash
./gradlew :now-cm:now-cm-gen:compileTestJava
```

### 2.5 Stage 1 완료보고서

`aiworks/working/2026_10/task_m100_71_stage1.md` 작성 → 승인 요청

---

## 3. Stage 2 — 타입 결함 수정

### 3.1 `Ineger` 오타 (4건, 최우선)

`new FieldInfo("nodeDepth", "Ineger")` → `new FieldInfo("nodeDepth", "Integer")`

| 파일 | 라인 |
|---|---|
| `corp/mvc/CorpGroupGenTest.java` | 29 |
| `hr/mvc/HrGroupGenTest.java` | 32 |
| `am/mvc/AmResourceGenTest.java` | 40 |
| `share/mvc/ShareGroupGenTest.java` | 30 |

### 3.2 `cache_value` 타입 (1건)

`share/mvc/ShareDbCacheGenTest.java` — dbml `cache_value blob` → Java `byte[]`

현재 GenTest가 `String` 으로 선언되어 있으므로 `byte[]` 로 정정한다.
`clob` 플래그 및 길이 인자는 dbml 정의에 맞춰 조정한다.
(`now_share_solid_cache` 는 이미 `byte[]` 로 선언되어 있어 참조 모델)

### 3.3 Stage 2 검증

```bash
./gradlew :now-cm:now-cm-gen:compileTestJava
```
+ `Ineger` 문자열이 소스에 남지 않음을 grep으로 확인

### 3.4 Stage 2 완료보고서

`aiworks/working/2026_10/task_m100_71_stage2.md` 작성 → 승인 요청

---

## 4. Stage 3 — C1 컬럼 누락 보정 (46건)

dbml에 정의되어 있고 GenTest `fieldList` 에 없는 컬럼을 **dbml 정의 그대로** 추가한다.
위치·순서는 dbml 컬럼 정의 순서를 따른다.

| 도메인 | 파일 | 추가할 컬럼 |
|---|---|---|
| am | `AmEntityHashGenTest` | `update_user`, `update_time` |
| am | `AmPermHashGenTest` | `update_user`, `update_time` |
| am | `AmPermSubjectCondGenTest` | `cond_name` |
| am | `AmRoleGenTest` | `security_level` (→ Stage 5에서 `securit_level` rename과 함께 처리) |
| cms | `CmsContentTaxonGenTest` | `use_yn` |
| corp | `CorpSchemaGenTest` | `comp_oid` |
| flm | `FlmFileItemGenTest` | `version_no`, `source_type`, `source_id`, `source_version`, `source_uri`, `source_modified_time` |
| hr | `HrUserGenTest` | `dept_oid`, `user_email_enc`, `user_email_hash`, `hand_phone_enc`, `hand_phone_hash`, `personal_email_enc`, `personal_email_hash`, `home_phone_enc`, `home_phone_hash` |
| login | `LoginAlkGenTest` | `third_str` (→ Stage 5에서 `thire_str` rename과 함께 처리) |
| login | `LoginHistoryGenTest` | `success_yn` (→ Stage 5에서 `successYn` rename과 함께 처리) |
| login | `LoginInUserGenTest` | `third_str` (→ Stage 5에서 `thire_str` rename과 함께 처리) |
| share | `ShareAuthCodeGenTest` | `insert_user` |
| share | `ShareDbCacheGenTest` | `cache_id`, `key_hash`, `cache_key`, `cache_group`, `byte_size`, `expires_at` |
| share | `ShareHistoryGenTest` | `target_key2` |
| share | `ShareSolidCacheGenTest` | `cache_key` |
| sync | `SyncRunGenTest` | `scaned_count`, `moved_count`, `update_user` |
| sync | `SyncSourceMappingGenTest` | `insert_user`, `update_user` |

> `bigint` 컬럼은 `new FieldInfo("<fieldName>", "<column>", "Long")` 3-인자 형태를 사용한다.
> (2-인자 `FieldInfo(name, type)` 도 가능하나 컬럼명 명시적 표기가 이례를 줄인다)

### 4.1 Stage 3 검증

```bash
./gradlew :now-cm:now-cm-gen:compileTestJava
```
+ 대조 스크립트 재실행으로 C1 잔존 0건 확인

### 4.2 Stage 3 완료보고서

`aiworks/working/2026_10/task_m100_71_stage3.md` 작성 → 승인 요청

---

## 5. Stage 4 — C4 길이 불일치 보정 (22건)

dbml `max` 길이에 맞춘다. **min 길이는 GenTest 관례(0 또는 1)를 유지**한다.

| 파일 | 컬럼 | dbml | 현 GenTest max | 수정 |
|---|---|---|---|---|
| am | `AmRoleSubjectGenTest` | `subject_oid` VARCHAR(50) | 100 | → 50 |
| am | `AmRoleSubjectGenTest` | `subject_name` VARCHAR(50) | 100 | → 50 |
| cms | `CmsContentTaxonGenTest` | `update_user` VARCHAR(100) | 50 | → 100 |
| cms | `CmsContentTaxonGenTest` | `insert_user` VARCHAR(100) | 50 | → 100 |
| cms | `CmsPreviewTokenGenTest` | `oid` VARCHAR(50) | 250 | → 50 |
| cms | `CmsPreviewTokenGenTest` | `insert_user` VARCHAR(50) | 250 | → 50 |
| cms | `CmsTaxonGenTest` | `update_user` VARCHAR(100) | 50 | → 100 |
| cms | `CmsTaxonGenTest` | `insert_user` VARCHAR(100) | 50 | → 100 |
| cms | `CmsWebhookGenTest` | `webhook_secret` VARCHAR(256) | 250 | → 256 |
| corp | `CorpGroupGenTest` | `full_path` VARCHAR(500) | 2000 | → 500 |
| flm | `FlmFileFolderGenTest` | `full_path` VARCHAR(500) | 1000 | → 500 |
| hr | `HrGroupUserGenTest` | `insert_user` VARCHAR(50) | 100 | → 50 |
| hr | `HrGroupUserGenTest` | `update_user` VARCHAR(50) | 100 | → 50 |
| hr | `HrUserMetaGenTest` | `insert_user` VARCHAR(50) | 100 | → 50 |
| hr | `HrUserMetaGenTest` | `update_user` VARCHAR(50) | 100 | → 50 |
| login | `LoginUserInfoGenTest` | `user_id` VARCHAR(50) | 200 | → 50 |
| login | `LoginUserInfoGenTest` | `login_enc_value` VARCHAR(250) | 200 | → 250 |
| login | `LoginUserInfoGenTest` | `insert_user` VARCHAR(50) | 100 | → 50 |
| login | `LoginUserInfoGenTest` | `update_user` VARCHAR(50) | 100 | → 50 |
| share | `ShareGroupGenTest` | `full_path` VARCHAR(500) | 2000 | → 500 |
| share | `ShareHistoryGenTest` | `insert_user` VARCHAR(100) | 50 | → 100 |
| share | `ShareSolidCacheGenTest` | `cache_id` BINARY(16) | 250 | → 16 |

### 5.1 Stage 4 검증

```bash
./gradlew :now-cm:now-cm-gen:compileTestJava
```
+ 대조 스크립트 재실행으로 C4 잔존 0건 확인

### 5.2 Stage 4 완료보고서

`aiworks/working/2026_10/task_m100_71_stage4.md` 작성 → 승인 요청

---

## 6. Stage 5 — C2-a 컬럼명 오기 정정 및 최종 검증

### 6.1 정정 대상 (5건)

| 파일 | 현재 컬럼명 | 정정 |
|---|---|---|
| `am/mvc/AmRoleGenTest` | `securit_level` | `security_level` (Stage 3에서 추가한 컬럼과 통합) |
| `login/mvc/LoginAlkGenTest` | `thire_str` | `third_str` (Stage 3 추가분과 통합) |
| `login/mvc/LoginInUserGenTest` | `thire_str` | `third_str` (Stage 3 추가분과 통합) |
| `login/mvc/LoginHistoryGenTest` | `successYn` | `success_yn` (Stage 3 추가분과 통합) |
| `sync/mvc/SyncRunGenTest` | `scan_count` | `scaned_count` (Stage 3 추가분과 통합) |

**주의**: Stage 3에서 같은 테이블에 동일 의미의 컬럼을 추가하므로, Stage 5에서는
**중복 선언을 제거하고 하나로 통합**해야 한다. (두 컬럼이 동시에 존재하면 안 됨)

### 6.2 최종 검증

```bash
./gradlew :now-cm:now-cm-gen:compileTestJava
./gradlew :now-cm:now-cm-gen:test
git status --short        # 의도한 파일만 변경되었는지 확인
```

### 6.3 Stage 5 완료보고서

`aiworks/working/2026_10/task_m100_71_stage5.md` 작성 → 승인 요청

---

## 7. 최종 결과보고서

- `aiworks/report/2026_10/task_m100_71_report.md` 작성
- `aiworks/todos/2026_10/todo_20261023.md` 의 #71 상태 갱신
- 보고서 승인 후에만 커밋 및 `local/devel` merge 고려

---

## 8. Acceptance Criteria (구현 계획서 기준)

- [ ] Stage 1: `CmsPreviewTokenGenTest` 테이블명이 `now_cms_preview_token`, `CmsContentReviewGenTest` 신규 생성, `cms.dbml` `now_cms_cnt_media_ref` 미대상 표기
- [ ] Stage 2: `Ineger` 0건, `cache_value` `byte[]`
- [ ] Stage 3: C1 46건 반영, 대조 스크립트 C1 = 0
- [ ] Stage 4: C4 22건 반영, 대조 스크립트 C4 = 0
- [ ] Stage 5: C2-a 5건 통합, 중복 컬럼 선언 0건
- [ ] `./gradlew :now-cm:now-cm-gen:test` 통과
- [ ] 단계별 완료보고서 5건 작성 및 승인
- [ ] 최종 결과보고서 및 todo 갱신
- [ ] `commit` 은 승인 후에만 수행