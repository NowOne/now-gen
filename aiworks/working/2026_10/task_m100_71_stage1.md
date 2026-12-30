# 단계별 완료 보고서 — Task m100 / #71 (Stage 1)

| 항목 | 내용 |
|---|---|
| Task 번호 | #71 [COMMON] 소스 생성 설정 현행화 |
| 단계 | 1 — 구조 결함 수정 |
| 작업 브랜치 | `local/task71` |
| 작성일 | 2026-10-23 |
| 상태 | 완료 |

---

## 1. 단계 목표

dbml 테이블과 GenTest(소스 생성 Junit 코드)의 1:1 대응이 깨진 **구조적 결함**을 수정한다.

- A1: GenTest가 다른 테이블을 가리키는 **테이블명 오류**
- A2: dbml에 테이블이 있으나 **GenTest가 없는** 누락
- D-5: dbml의 `[현행화 미대상]` 표기 정합

## 2. 수행 내용

### 2.1 A1 — `CmsPreviewTokenGenTest` 테이블명 정정

파일: `now-cm/now-cm-gen/src/test/java/com/nowone/cm/gen/source/cms/mvc/CmsPreviewTokenGenTest.java`

```java
// 변경 전 — 다른 테이블을 가리키고 있었음
EntityInfo entityInfo = new EntityInfo("CmsPreviewToken", "now_cms_content_review", fieldList);
// 변경 후
EntityInfo entityInfo = new EntityInfo("CmsPreviewToken", "now_cms_preview_token", fieldList);
```

필드 정의(`cnt_oid`, `cnt_locale`, `cnt_path`, `token_hash`, `expire_time`)는 이미
`now_cms_preview_token` 정의에 대응하므로 **테이블명만** 변경함.

**영향**: `now-cms`의 `CmsContentReviewEntity.java` / `CmsPreviewTokenEntity.java` 생성 이력이
서로 뒤바뀐 상태를 해소. 재생성 시 각자 올바른 테이블로 생성됨.

### 2.2 A2 — `CmsContentReviewGenTest` 신규 작성

신규 파일: `now-cm/now-cm-gen/src/test/java/com/nowone/cm/gen/source/cms/mvc/CmsContentReviewGenTest.java`

- `AbstractCmsGenTest` 상속, `getProjectName()` 은 상속
- `EntityInfo("CmsContentReview", "now_cms_content_review", fieldList)`
- dbml `now_cms_content_review` 정의(9개 컬럼) 기준으로 9개 `FieldInfo` 선언
- `@Test` 메서드 25개 (`test_genDTO` ~ `test_genAll`, `test_genDbml()` 포함)

| fieldName | columnName | type | key | min | max | nullable | clob |
|---|---|---|---|---|---|---|---|
| oid | oid | String | true | 1 | 50 | false | false |
| contentOid | content_oid | String | false | 1 | 50 | false | false |
| reviewType | review_type | String | false | 1 | 20 | false | false |
| reviewerOid | reviewer_oid | String | false | 0 | 50 | true | false |
| feedback | feedback | String | false | 0 | 2000 | true | false |
| fromStatus | from_status | String | false | 0 | 20 | true | false |
| toStatus | to_status | String | false | 0 | 20 | true | false |
| insertUser | insert_user | String | false | 1 | 50 | true | false |
| insertTime | insert_time | Long | - | - | - | - | - |

### 2.3 D-5 — `cms.dbml` 미대상 표기 추가

파일: `docs/db/dbml/cms.dbml` (`Table now_cms_cnt_media_ref` 블록)

```dbml
// 변경 전
Note: '콘텐츠 리비전 기준 미디어 참조'
// 변경 후
Note: '[현행화 미대상] entity 미존재'
```

**근거**: 해당 테이블에 대응하는 `CmsContentMediaRefEntity` 가 `now-cms` 에 존재하지 않음.
동일 상태의 flm 3개 테이블(`now_ai_model`, `now_flm_chunk_embedding`, `now_flm_processing_job`)은
이미 `[현행화 미대상]` 으로 표기되어 있어 **표기 형식의 일관성**을 맞춘 것.
(작업지시자 D-5 결정: dbml 미대상 표시 추가)

## 3. 변경 파일

| 구분 | 파일 |
|---|---|
| 수정 | `now-cm/now-cm-gen/src/test/java/com/nowone/cm/gen/source/cms/mvc/CmsPreviewTokenGenTest.java` |
| 신규 | `now-cm/now-cm-gen/src/test/java/com/nowone/cm/gen/source/cms/mvc/CmsContentReviewGenTest.java` |
| 수정 | `docs/db/dbml/cms.dbml` |

## 4. 검증

```bash
.\gradlew.bat :now-cm:now-cm-gen:compileTestJava
# BUILD SUCCESSFUL in 53s
```

`git status --short` 로 변경 파일 3건 외 임의 변경 없음 확인.

## 5. 계획 대비 차이

| 항목 | 계획 | 실제 | 사유 |
|---|---|---|---|
| `CmsContentReviewGenTest` `@Test` 개수 | 26 | 25 | 참조 파일 `CmsPreviewTokenGenTest` 의 실제 개수가 25개. 임의 추가하지 않고 참조 파일과 동일하게 작성 |
| `CmsContentMediaRefGenTest` 신규 | 계획에 포함 | **미작성** | D-5 결정에 따라 dbml 미대상 표기 방식으로 대체 |

## 6. 잔여/후속

- `now_cms_cnt_media_ref` 는 미대상으로 확정되어 별도 작업 불필요
- dbml `Note` 의 기존 설명문('콘텐츠 리비전 기준 미디어 참조')은 표기 변경으로 대체되어 유실됨.
  필요시 `[현행화 미대상] entity 미존재` 앞에 병기할 수 있음 → 후속 이슈에서 고려

## 7. 승인 요청

Stage 1 결과를 확인하시고 승인해 주시면 Stage 2 를 진행하겠습니다.
