# 단계별 완료 보고서 — Task m100 / #71 (Stage 3)

| 항목 | 내용 |
|---|---|
| Task 번호 | #71 [COMMON] 소스 생성 설정 현행화 |
| 단계 | 3 — C1 컬럼 누락 보정 |
| 작업 브랜치 | `local/task71` |
| 작성일 | 2026-10-23 |
| 상태 | 완료 |

---

## 1. 단계 목표

dbml에 정의되어 있고 GenTest `fieldList` 에 **누락된 컬럼**을 dbml 정의 그대로 추가한다.
누락 컬럼은 생성된 DTO / Entity / Repository / GraphQL / HTML 생성물에 반영되지 않아
**DB 스키마와 생성물의 불일치**를 야기한다.

## 2. 수행 내용

dbml `Table { }` 블록의 컬럼 정의와 GenTest `new FieldInfo(...)` 선언을 1:1 파싱 대조하여
누락 컬럼을 추출하고, dbml 정의(type / length / not null) 그대로 `FieldInfo` 로 추가했다.

### 2.1 파일별 추가 내역

| 도메인 | 파일 | 추가 컬럼 | 건수 |
|---|---|---|---|
| am | `AmEntityHashGenTest` | update_user, update_time | 2 |
| am | `AmPermHashGenTest` | update_user, update_time | 2 |
| am | `AmPermSubjectCondGenTest` | cond_name | 1 |
| am | `AmRoleGenTest` | security_level | 1 |
| cms | `CmsContentTaxonGenTest` | use_yn | 1 |
| corp | `CorpSchemaGenTest` | comp_oid | 1 |
| flm | `FlmFileItemGenTest` | version_no, source_type, source_id, source_version, source_uri, source_modified_time | 6 |
| hr | `HrUserGenTest` | dept_oid, user_email_enc, user_email_hash, hand_phone_enc, hand_phone_hash, personal_email_enc, personal_email_hash, home_phone_enc, home_phone_hash | 9 |
| login | `LoginAlkGenTest` | third_str | 1 |
| login | `LoginHistoryGenTest` | success_yn | 1 |
| login | `LoginInUserGenTest` | third_str | 1 |
| share | `ShareAuthCodeGenTest` | insert_user | 1 |
| share | `ShareDbCacheGenTest` | cache_id, key_hash, cache_key, cache_group, byte_size, expires_at | 6 |
| share | `ShareHistoryGenTest` | target_key2 | 1 |
| share | `ShareSolidCacheGenTest` | cache_key | 1 |
| sync | `SyncRunGenTest` | scaned_count, moved_count, update_user | 3 |
| sync | `SyncSourceMappingGenTest` | insert_user, update_user | 2 |
| **합계** | **17개 파일** | | **40** |

### 2.2 추가 규칙

- `FieldInfo(fieldName, columnName, fieldType, key, minLength, maxLength, nullable, clob)` 8-인자 사용
- `bigint` / `integer` 컬럼은 `new FieldInfo("<name>", "<col>", "Long")` 3-인자 형태 사용
- `minLength` : dbml `not null` 이면 1, nullable 이면 0
- `nullable` : dbml `not null` 여부를 그대로 반영
- `clob` : `varchar` 4000 초과인 경우에만 true (이번 건 해당 없음)
- `binary` / `varbinary` → `byte[]`

## 3. 변경 파일 (17건)

```
am/mvc/AmEntityHashGenTest.java        am/mvc/AmPermHashGenTest.java
am/mvc/AmPermSubjectCondGenTest.java   am/mvc/AmRoleGenTest.java
cms/mvc/CmsContentTaxonGenTest.java    corp/mvc/CorpSchemaGenTest.java
flm/mvc/FlmFileItemGenTest.java        hr/mvc/HrUserGenTest.java
login/mvc/LoginAlkGenTest.java          login/mvc/LoginHistoryGenTest.java
login/mvc/LoginInUserGenTest.java       share/mvc/ShareAuthCodeGenTest.java
share/mvc/ShareDbCacheGenTest.java      share/mvc/ShareHistoryGenTest.java
share/mvc/ShareSolidCacheGenTest.java   sync/mvc/SyncRunGenTest.java
sync/mvc/SyncSourceMappingGenTest.java
```

## 4. 검증

```bash
.\gradlew.bat :now-cm:now-cm-gen:compileTestJava
# BUILD SUCCESSFUL
```

대조 스크립트 재실행 결과:

| 항목 | Stage 3 이전 | Stage 3 이후 |
|---|---|---|
| C1 컬럼 누락 | 46 | **0** |

## 5. 계획 대비 차이

| 항목 | 계획 | 실제 | 사유 |
|---|---|---|---|
| 건수 | 46건 | 40건 | 초기 산출 때 `comment` 블록(`/* ... */`) 안의 `FieldInfo` 를 실제 선언으로 오인하여 6건이 중복 집계됨. 주석 제거 후 재산출한 값이 40건 |
| 파일 수 | 12개 | 17개 | 동일 사유 (파일별 집계 오류) |

> 즉 **실제 작업 대상은 처음부터 40건**이었고, 계획서의 46건은 산출 방식의 오류였다.

## 6. 잔여/후속

- `AmRoleGenTest` 의 `security_level` 추가와 기존 오타 `securit_level` 선언이 공존하는 상태.
  → **Stage 5에서 통합 처리** (완료)
- `LoginAlkGenTest` / `LoginInUserGenTest` 의 `third_str` 와 기존 `thire_str` 공존
  → **Stage 5에서 통합 처리** (완료)
- `LoginHistoryGenTest` 의 `success_yn` 와 기존 `successYn` 공존
  → **Stage 5에서 통합 처리** (완료)
- `SyncRunGenTest` 의 `scaned_count` 와 기존 `scan_count` 공존
  → **Stage 5에서 통합 처리** (완료)

## 7. 승인 요청

Stage 3 결과를 확인하시고 승인해 주시면 Stage 4 를 진행하겠습니다.
