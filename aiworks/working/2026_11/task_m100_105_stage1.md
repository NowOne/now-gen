# Stage 1 완료보고서 — [#105] [CMS] DB 기반 미리보기 토큰 구현

- Issue: https://github.com/NowOne/now-msa/issues/105
- Milestone: `m100`
- 브랜치: `local/task105`
- Stage: 1 / 5 — 계약·모델·규칙 계층
- 작성일: 2026-11-09
- 대응 계획: `aiworks/plans/2026_11/task_m100_105.md` v1 (승인) · `aiworks/plans/2026_11/task_m100_105_impl.md` v1 (승인)

---

## 1. 목표

미리보기 토큰의 **원문·해시 노출 경계**, **입력/범위 규칙**, **DBML 인덱스 정합**을 확정한다.
서비스 구현(발급·검증·폐기)은 Stage 2 에서 다룬다.

## 2. 변경 파일

| 파일 | 변경 내용 |
|---|---|
| `now-cms/now-cms-cmm/.../dto/CmsPreviewToken.java` | `Issued`(원문 `token` + `cntOid`/`cntLocale`/`cntPath`/`expireTime`) · `Validated`(검증 결과 4필드) DTO 추가. **양쪽 모두 `tokenHash` 미포함** |
| `now-cms/now-cms-cmm/.../constant/CmsConst.java` | `PreviewToken` 에 `MAX_CNT_OID_LENGTH(50)` · `MAX_CNT_LOCALE_LENGTH(10)` · `MAX_CNT_PATH_LENGTH(300)` 추가 (DBML 컬럼 길이와 일치) |
| `now-cms/now-cms-persistence-jpa/.../entity/CmsPreviewTokenEntity.java` | `@Table(indexes=...)` 로 DBML 인덱스 4종 반영 (D4). DBML 스키마 자체는 무변경 |
| `now-cms/now-cms-service-default/.../util/CmsPreviewTokenGuard.java` | **신규** 규칙 계층 (입력 정규화·범위 판정) |
| `now-cms/now-cms-service-default/src/test/.../util/CmsPreviewTokenGuardTest.java` | **신규** 13건 |
| `now-cms/now-cms-cmm/src/test/.../dto/CmsPreviewTokenDtoTest.java` | **신규** 4건 |

## 3. 반영한 도메인 결정

| 절 | 반영 지점 |
|---|---|
| §5.10.2 | `Issued` DTO 에만 원문. 저장 DTO·검증 DTO 에 해시·원문 없음 |
| §5.10.3 | `validateScope(...)` 가 양쪽 정규화 후 **정확 일치** 비교. prefix 비교 없음 |
| §5.10.5 | `resolveExpireTime(...)` — 기본 24h · 최대 30d 제한 · 과거 시각 거부 |
| §5.10.6 | 발급 시점 형식 오류 = `DATA_VALIDATE_ERROR`, 검증 시점(형식·범위 불일치) = `ACCESS_DENIED` |

## 4. 검증 결과

| 명령 | 결과 | 근거 |
|---|---|---|
| `:now-cms:now-cms-cmm:compileJava` `:now-cms:now-cms-persistence-jpa:compileJava` `:now-cms:now-cms-service:compileJava` `:now-cms:now-cms-service-default:compileJava` | PASS | `BUILD SUCCESSFUL` |
| `:now-cms:now-cms-cmm:test --tests *CmsPreviewTokenDtoTest*` | PASS | 4건 / 실패 0 |
| `:now-cms:now-cms-service-default:test --tests *CmsPreviewTokenGuardTest*` | PASS | 13건 / 실패 0 |
| CMS 7개 모듈 회귀 (`cmm`·`persistence-jpa`·`service-default`·`graphql-service-default`·`graphql-service-default-controller`·`inter-default`·`webmvc-server`) | PASS | **368건 / 실패 0** (기준선 351 + 신규 17) |
| `spotlessApply` (cmm·persistence-jpa·service-default) | PASS | `BUILD SUCCESSFUL` |

- 금지 항목 준수: `:now-cm:now-cm-gen:test` 미실행 · 루트 `build`/`test` 미실행 · `now-cm-webui` `dist/` 미재생성 · 운영 DDL 없음 · GenTest 재실행 없음.

## 5. 계획 대비 조정 (승인 범위 내)

- `CmsPreviewTokenService` 시그니처 선언은 **Stage 2 로 이관**했다. 인터페이스에 추상 메서드를 먼저 추가하면 `DefaultCmsPreviewTokenService` 가 컴파일되지 않으므로, 구현과 인터페이스를 같은 단계에 묶는 편이 안전하다. 허용 파일 목록·단계 범위는 변경되지 않는다.

## 6. 잔여 위험·미해결

- **미실행**: GraphQL 실행 E2E · 브라우저 세션 E2E (#107·#108 범위) · 실제 REST 호출 E2E(Stage 3·4 대상) · `graphify update .`(Stage 5).
- `now-cms-webmvc-server` 컨텍스트 부팅 실패(`CryptoService` 빈 부재)는 #104 §14-23 의 **선기존 결함**이며 이번 변경과 무관하다. Stage 3·4 에서 동일하게 표기한다.
- `CmsPreviewTokenHash` 는 이미 §5.10.2 규칙대로 구현되어 있어 변경하지 않았다.

## 7. 다음 단계

Stage 2 — 서비스 구현(`DefaultCmsPreviewTokenService` 의 `issue`/`validate`/`revoke`/`listActive`/`listExpired` + D3 경로 조회 operation).
