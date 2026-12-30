# 최종 결과 보고서 — Task m100 / #71

| 항목 | 내용 |
|---|---|
| Task 번호 | #71 [COMMON] 소스 생성 설정 현행화 |
| 영역 | now-cm / now-cm-gen (소스 생성 Junit 코드) |
| 수행계획서 | `aiworks/plans/2026_10/task_m100_71.md` (2026-10-23 승인) |
| 구현계획서 | `aiworks/plans/2026_10/task_m100_71_impl.md` (2026-10-23 승인) |
| 작업 브랜치 | `local/task71` |
| 작성일 | 2026-10-23 |
| 상태 | 완료 (커밋 대기) |

---

## 1. 목표

`docs/db/dbml/*.dbml`(DB 스키마 정본)을 기준으로
`now-cm/now-cm-gen/src/test/java/com/nowone/cm/gen/source/**/mvc/*GenTest.java`(소스 생성기 입력)를 현행화한다.

GenTest 의 `EntityInfo` / `FieldInfo` 선언은 DTO / JPA Entity / Repository / Service /
GraphQL / HTML / SQL 등 **전체 생성 결과물**을 결정하므로,
dbml 과의 어긋남은 곧 **생성된 도메인 소스가 실제 DB 스키마와 불일치**하는 결과가 된다.

## 2. 결과 요약

| 지표 | 작업 전 | 작업 후 | 상태 |
|---|---|---|---|
| dbml 테이블 | 61 | 61 | - |
| GenTest | 63 | 64 | +1 (신규) |
| **C1 컬럼 누락** | 46 | **0** | ✅ |
| **C3 타입 불일치** | 5 | **0** | ✅ |
| **C4 길이 불일치** | 22 | **0** | ✅ |
| C2 GenTest 전용 컬럼 | 51 | 8 | 보류 (D-4) |
| nullability 불일치 | 332 | 332 | Out of Scope (D-1) |

## 3. 단계별 결과

| 단계 | 내용 | 결과 | 보고서 |
|---|---|---|---|
| 1 | 구조 결함 수정 | 테이블명 오류 1건 정정, GenTest 1건 신규, dbml 표기 1건 | `aiworks/working/2026_10/task_m100_71_stage1.md` |
| 2 | 타입 결함 수정 | `Ineger` 4건, `cache_value` BLOB 1건 | `..._stage2.md` |
| 3 | C1 컬럼 누락 보정 | 17개 파일 40건 | `..._stage3.md` |
| 4 | C4 길이 보정 | 13개 파일 28건 | `..._stage4.md` |
| 5 | C2-a 오기 정정 + 최종 검증 | 5개 파일 5건 | `..._stage5.md` |

## 4. 주요 발견 — 조용한 결함(silent defect)

### 4.1 `Ineger` 오타 4건 (가치 최상)

`FieldInfo(String fieldName, String fieldType)` 2-인자 생성자는 타입 문자열을 **그대로 통과**시킨다.

```java
// now-cm-data/.../FieldInfo.java:75-87
if ("int".equals(fieldType))      this.fieldType = "Integer";
else if ("long".equals(fieldType)) this.fieldType = "Long";
...
else                               this.fieldType = fieldType;   // "Ineger" 도 여기로 통과
```

`"Ineger"`(오타)는 정규화를 통과해 **타입 문자열 그대로 생성물에 출력**된다.
`fieldType` 이 `String` 이라 **GenTest 컴파일은 성공**하며,
오직 **생성된 도메인 소스만 컴파일되지 않는다.**

영향 파일: `CorpGroupGenTest`, `HrGroupGenTest`, `AmResourceGenTest`, `ShareGroupGenTest`
→ 전부 `"Integer"` 로 정정.

**시사점**: 이 유형의 결함은 `compileTestJava` 로 검출할 수 없다.
생성물 컴파일이 필수 검증 단계이며, `FieldInfo` 에 타입 화이트리스트 검증을 넣으면
생성 단계에서 차단할 수 있다 → **후속 이슈 분리 권장**.

### 4.2 테이블 뒤바뀜 (cms)

`CmsPreviewTokenGenTest` 의 `EntityInfo` 테이블명이 `now_cms_content_review` 로 지정되어,
`now-cms` 의 `CmsContentReviewEntity` / `CmsPreviewTokenEntity` 생성 이력이 서로 뒤바뀐 상태였다.
테이블명 정정 + `CmsContentReviewGenTest` 신규 작성으로 해소.

### 4.3 대조 방법론 — 오탐 제거

초기 산출치는 그대로 쓰면 과대 계상되었다. 다음 3가지를 반영해 정확도를 확보했다.

| 항목 | 초기 | 보정 | 사유 |
|---|---|---|---|
| min length | 불일치 573건 | **대조 제외** | GenTest 관례(min = 0 또는 1). max 만 비교 |
| comment 블록 | C2 51건 | C2 8건(실제) | `/* ... */` 안의 `FieldInfo` 는 실제 선언이 아님 |
| 공통 컬럼 | 누락으로 집계 | **대조 제외** | `item_status` / `delete_user` / `delete_time` 은 `AbstractEntity` 상속 |

→ 초기 계획서의 "C1 46건 / C4 22건 / C2 51건"은 **산출 오류**였고,
실제 작업 대상은 C1 40건 / C4 28건 / C2 5건(오류분)이었다.

## 5. 변경 파일 요약 (32건)

| 구분 | 경로 | 건수 |
|---|---|---|
| 신규 | `.../gen/source/cms/mvc/CmsContentReviewGenTest.java` | 1 |
| 수정 | `.../gen/source/**/mvc/*GenTest.java` | 30 |
| 수정 | `docs/db/dbml/cms.dbml` | 1 |

도메인 서비스 소스(`now-cms`, `now-hr` 등)는 **직접 수정하지 않았다.**

## 6. 검증

### 6.1 컴파일

```bash
.\gradlew.bat :now-cm:now-cm-gen:compileTestJava
# BUILD SUCCESSFUL
```

### 6.2 전체 테스트

```bash
.\gradlew.bat :now-cm:now-cm-gen:test
# 1598 tests completed, 1 failed
```

실패 1건 `DtoToGenInfo > gen_infoFormDTO()` 은 **기존 결함**으로 확인함.

- 해당 파일은 본 작업에서 **수정하지 않음** (`git status` 에 없음)
- `DtoToGenInfo.java:12` 의 `Class<?> cls = null;` 하드코딩으로 16행에서 NPE
- `git stash` 로 원본 상태에서 동일 실패 재현 → **회귀 아님**

### 6.3 오타 잔존

`Ineger` / `securit_level` / `thire_str` / `scan_count` / `FieldInfo` 컬럼명 `"successYn"` → **각 0건**

## 7. 결정 사항 반영 결과

| ID | 결정 | 반영 |
|---|---|---|
| D-1 | nullability 332건 Out of Scope | 손대지 않음. 별도 이슈 |
| D-2 | `*ModelCacheGenTest` 5건 유지 | 유지 |
| D-3 | `now_hr_hier` / `now_passwd_history` 보류 | 손대지 않음 |
| D-4 | C2 3분류 (a 오기 5건 / b·c 보류) | a 만 정정, b·c 8건 보류 |
| D-5 | `now_cms_cnt_media_ref` dbml 미대상 표기 | `cms.dbml` Note 변경 |

## 8. 잔여 항목 (후속 이슈 분리 권장)

| # | 항목 | 건수 | 사유 |
|---|---|---|---|
| 1 | nullability 불일치 | 332 | D-1. 전부 `dbml nullable ↔ GenTest NOT NULL` 한 방향이며 반대 방향은 0건. 일괄 변경 시 생성 validation 전반에 영향 |
| 2 | C2-b / C2-c 전용 컬럼 | 8 | 실제 DB 정의 확인 필요 (`preview_token`, `comp_id`, `group_oid`, `group_id`, `cache_name`, `update_time`, `target_key3`, `cache_hash`) |
| 3 | `now_hr_hier` / `now_passwd_history` | 2 | dbml 미정의. `now_passwd_history` 는 login 도메인 prefix 도 없음. 운영 DB 존재 여부 확인 필요 |
| 4 | `DtoToGenInfo` NPE | 1 | `cls = null` 하드코딩. 기존 결함 |
| 5 | `AbstractSourceGenTest.getBasePath()` macOS 경로 하드코딩 | 1 | Windows 개발환경에서 생성 실패 |
| 6 | `FieldInfo` 타입 화이트리스트 검증 부재 | - | `Ineger` 류 오타를 생성 단계에서 차단 불가 |
| 7 | `now_ai_model` / `now_flm_chunk_embedding` / `now_flm_processing_job` | 3 | dbml `[현행화 미대상]` 명시. 이슈 #68 범위 |

## 9. Acceptance Criteria 점검

- [x] Stage 1: `CmsPreviewTokenGenTest` 테이블명이 `now_cms_preview_token`
- [x] Stage 1: `CmsContentReviewGenTest` 신규 생성 (dbml 9개 컬럼 일치)
- [x] Stage 1: `cms.dbml` `now_cms_cnt_media_ref` 미대상 표기
- [x] Stage 2: `Ineger` 0건, `cache_value` `byte[]`
- [x] Stage 3: C1 반영, 대조 스크립트 C1 = 0
- [x] Stage 4: C4 반영, 대조 스크립트 C4 = 0
- [x] Stage 5: C2-a 5건 통합, 중복 컬럼 선언 0건
- [x] `:now-cm:now-cm-gen:test` 실행 — 실패 1건은 기존 결함으로 확인
- [x] 단계별 완료보고서 5건 작성
- [x] 최종 결과보고서 작성 및 todo 갱신
- [ ] **`git commit` — 승인 후 수행**

## 10. 다음 단계

1. 작업지시자 승인 → `git commit` (태스크 브랜치 `local/task71` 에서 커밋)
2. `local/devel` merge 고려
3. §8 의 잔여 항목은 별도 이슈로 등록

## 11. 비고

- AGENTS.md 규칙 준수: 이슈 → 브랜치 → 할일 → 수행계획서 → 구현계획서 → 단계별 구현/보고
- `commit` 은 작업지시자 승인 후에만 수행 (AGENTS.md 규칙)
- 작업 시간의 시작과 종료는 작업지시자가 결정함
- 작업지시자 피드백은 `aiworks/feedback/`에 기록
