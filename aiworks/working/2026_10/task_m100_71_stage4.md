# 단계별 완료 보고서 — Task m100 / #71 (Stage 4)

| 항목 | 내용 |
|---|---|
| Task 번호 | #71 [COMMON] 소스 생성 설정 현행화 |
| 단계 | 4 — C4 길이 불일치 보정 |
| 작업 브랜치 | `local/task71` |
| 작성일 | 2026-10-23 |
| 상태 | 완료 |

---

## 1. 단계 목표

dbml 의 컬럼 길이와 GenTest `FieldInfo` 의 `maxLength` 가 다른 항목을 dbml 기준으로 맞춘다.
길이는 생성된 DTO/Entity 의 validation 과 DB 컬럼 정의에 직접 영향을 준다.

## 2. 대조 기준

**`maxLength` 만 비교**했다. `minLength` 는 GenTest 기존 관례(min = 0 또는 1)가 있어
dbml 과 형식상 항상 다르므로 대조 대상에서 제외했다. (초기 573건이 대부분 이 때문이었음)

## 3. 수행 내용

| 파일 | 컬럼 | dbml | 변경 전 | 변경 후 |
|---|---|---|---|---|
| `am/mvc/AmRoleSubjectGenTest` | subject_oid | VARCHAR(50) | 100 | **50** |
| `am/mvc/AmRoleSubjectGenTest` | subject_name | VARCHAR(50) | 100 | **50** |
| `cms/mvc/CmsContentTaxonGenTest` | update_user | VARCHAR(100) | 50 | **100** |
| `cms/mvc/CmsContentTaxonGenTest` | insert_user | VARCHAR(100) | 50 | **100** |
| `cms/mvc/CmsPreviewTokenGenTest` | oid | VARCHAR(50) | 250 | **50** |
| `cms/mvc/CmsPreviewTokenGenTest` | cnt_oid | VARCHAR(50) | 250 | **50** |
| `cms/mvc/CmsPreviewTokenGenTest` | cnt_locale | VARCHAR(10) | 250 | **10** |
| `cms/mvc/CmsPreviewTokenGenTest` | cnt_path | VARCHAR(300) | 250 | **300** |
| `cms/mvc/CmsPreviewTokenGenTest` | token_hash | VARCHAR(128) | 250 | **128** |
| `cms/mvc/CmsPreviewTokenGenTest` | use_yn | VARCHAR(1) | 250 | **1** |
| `cms/mvc/CmsPreviewTokenGenTest` | insert_user | VARCHAR(50) | 250 | **50** |
| `cms/mvc/CmsPreviewTokenGenTest` | update_user | VARCHAR(50) | 250 | **50** |
| `cms/mvc/CmsTaxonGenTest` | update_user | VARCHAR(100) | 50 | **100** |
| `cms/mvc/CmsTaxonGenTest` | insert_user | VARCHAR(100) | 50 | **100** |
| `cms/mvc/CmsWebhookGenTest` | webhook_secret | VARCHAR(256) | 250 | **256** |
| `corp/mvc/CorpGroupGenTest` | full_path | VARCHAR(500) | 2000 | **500** |
| `flm/mvc/FlmFileFolderGenTest` | full_path | VARCHAR(500) | 1000 | **500** |
| `hr/mvc/HrGroupUserGenTest` | insert_user | VARCHAR(50) | 100 | **50** |
| `hr/mvc/HrGroupUserGenTest` | update_user | VARCHAR(50) | 100 | **50** |
| `hr/mvc/HrUserMetaGenTest` | insert_user | VARCHAR(50) | 100 | **50** |
| `hr/mvc/HrUserMetaGenTest` | update_user | VARCHAR(50) | 100 | **50** |
| `login/mvc/LoginUserInfoGenTest` | user_id | VARCHAR(50) | 200 | **50** |
| `login/mvc/LoginUserInfoGenTest` | login_enc_value | VARCHAR(250) | 200 | **250** |
| `login/mvc/LoginUserInfoGenTest` | insert_user | VARCHAR(50) | 100 | **50** |
| `login/mvc/LoginUserInfoGenTest` | update_user | VARCHAR(50) | 100 | **50** |
| `share/mvc/ShareGroupGenTest` | full_path | VARCHAR(500) | 2000 | **500** |
| `share/mvc/ShareHistoryGenTest` | insert_user | VARCHAR(100) | 50 | **100** |
| `share/mvc/ShareSolidCacheGenTest` | cache_id | BINARY(16) | 250 | **16** |

**총 28건 / 13개 파일**

## 4. 변경 규칙

- `FieldInfo` 의 `maxLength` 인자(8-인자 형태의 7번째)만 변경
- `minLength` / `nullable` / `clob` / `key` 인자는 **일절 변경하지 않음**
- 2-인자 형태 `new FieldInfo("x", "Long")` 는 대상 아님
- 한 줄이 길어져도 줄을 새로 나누지 않음 (최소 diff)

## 5. 검증

```bash
.\gradlew.bat :now-cm:now-cm-gen:compileTestJava
# BUILD SUCCESSFUL
```

대조 스크립트 재실행 결과:

| 항목 | Stage 4 이전 | Stage 4 이후 |
|---|---|---|
| C4 길이 불일치 | 22 | **0** |

## 6. 계획 대비 차이

| 항목 | 계획 | 실제 | 사유 |
|---|---|---|---|
| 건수 | 22건 | 28건 | 초기 산출 시 `CmsPreviewTokenGenTest` 의 컬럼 매핑이 잘못된 테이블(`now_cms_content_review`) 기준으로 계산되어 그 8건이 누락됨. Stage 1 의 테이블명 정정으로 실제 대상이 드러나 28건이 확인됨 |
| 파일 수 | 12개 | 13개 | 동일 사유 |

## 7. 잔여/후속

- `CmsPreviewTokenGenTest` 의 8건이 이번에 함께 정정되면서, 이 파일은 Stage 1~4 를 통틀어
  dbml `now_cms_preview_token` 정의에 완전히 정합하게 됨
- `cache_id` 의 `BINARY(16)` → maxLength 16 은 `byte[]` 타입과 함께 사용됨
  (Stage 3 에서 `cache_id` 를 `byte[]` 로 추가, Stage 4 에서 길이 보정)

## 8. 승인 요청

Stage 4 결과를 확인하시고 승인해 주시면 Stage 5 를 진행하겠습니다.
