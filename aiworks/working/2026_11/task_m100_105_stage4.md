# Stage 4 완료보고서 — [#105] [CMS] DB 기반 미리보기 토큰 구현

- Issue: https://github.com/NowOne/now-msa/issues/105
- Milestone: `m100`
- 브랜치: `local/task105`
- Stage: 4 / 5 — 통합·경계 검증
- 작성일: 2026-11-09
- 대응 계획: `aiworks/plans/2026_11/task_m100_105.md` v1 (승인) · `aiworks/plans/2026_11/task_m100_105_impl.md` v1 (승인)

---

## 1. 목표

**실제 H2 + 실제 JPA 어댑터 + 실제 서비스**로 Issue #105 수락 조건 4종을 검증한다.

## 2. 변경 파일

| 파일 | 변경 내용 |
|---|---|
| `now-cms/now-cms-service-default/src/test/.../impl/CmsPreviewTokenIntegrationTest.java` | **신규** 10건 — 실제 DB 통합 검증 |
| `now-cms/now-cms-service-default/src/test/.../impl/PreviewTokenTestSupport.java` | **신규** — 실제 H2·JPA 어댑터·선언적 트랜잭션 조립(선행 테스트 관례와 동일) |
| `now-cms/now-cms-persistence-jpa/src/test/.../CmsPreviewTokenConstraintTest.java` | **신규** 2건 — DBML 인덱스 4종 실제 DDL 반영 + 해시 UNIQUE 차단 |
| `now-cms/now-cms-service-default/.../impl/DefaultCmsPreviewTokenService.java` | (1) `listActive` 에 `expireTime > now` 조건 추가 (2) 해시 충돌 판정을 예외 사슬 전체로 확장 |
| `now-cms/now-cms-service-default/src/test/.../impl/DefaultCmsPreviewTokenServiceTest.java` | `listActive` 조건 검증 보강 |

## 3. Issue 수락 조건별 검증 결과

| 수락 조건 | 검증 내용 | 결과 |
|---|---|---|
| **DB에 원문 토큰이 저장되지 않는다** | 발급 후 실제 row 의 `token_hash` = SHA-256(original) 이고 원문 문자열이 포함되지 않음. DB 조회로 저장 컬럼 전체를 확인 | PASS |
| **만료·폐기·변조된 토큰은 거부된다** | 만료(과거 `expire_time`)·폐기(`DISABLED`)·변조(원문 1자 변경) 3가지가 **모두 같은 `ACCESS_DENIED`** 로 거부됨을 오류 코드로 확인 | PASS |
| **유효한 토큰은 해당 콘텐츠/로케일/경로 범위에서만 가능** | `/news/private` 토큰으로 `/news/private/deeper`·`/news`·다른 로케일 요청 → 모두 `ACCESS_DENIED`. 동일 경로·로케일 → 성공 | PASS |
| **동시 검증과 경로 범위 우회 시나리오** | 4스레드 동시 검증 → 모두 동일한 결과. 동일 해시 행 추가 시도 → DB UNIQUE 로 차단 | PASS |

### 추가 검증

- **발급 시 경로 검증**: 경로 미존재 → `DATA_VALIDATE_ERROR`, 다른 콘텐츠의 경로 → `ACCESS_DENIED`.
- **발급 TTL**: 미지정 → 기본 24h, 최대 30d 제한, 과거 시각 거부(Stage 1 단위 테스트 + 통합).
- **폐기**: `DISABLED` 전환 + `delete_user`/`delete_time` 기록, 물리 삭제 없음, 검증 거부.
- **DBML 인덱스 4종**: `information_schema` 로 `uq_now_cms_preview_token_hash`(UNIQUE) + 인덱스 3종이 **실제 H2 DDL 에 생성**됨을 확인(§13.3 의 영속성 담당).

## 4. 통합 검증에서 발견해 수정한 사항 (2건)

1. **`listActive` 가 만료된 토큰을 포함하고 있었다.**
   구현계획서 §5.10.8 계약은 `listActive(compOid)` 를 “아직 유효한 토큰” 목록으로 읽었다. 구현은 `item_status='ENABLED'` 만 조건으로 두어 **만료된 행도 활성 목록에 들어갔다.** 만료는 시간 판정이므로 `expire_time > now` 조건을 추가해 정의를 맞췄다.(`OpType.GT`)
2. **해시 충돌 판정이 특정 예외 타입에만 의존했다.**
   `DataIntegrityViolationException` 만 잡으면 Spring 트랜잭션 환경에서는 맞지만, Spring 밖 조립 환경(단위·통합 테스트)에서는 Hibernate·JDBC 제약 예외가 그대로 올라와 재시도가 동작하지 않았다. 예외 사슬 전체를 훑어 제약 위반을 판정하도록 바꿨다. 판정 근거는 **동일한 제약 위반**이며 재시도 규칙은 동일하다.

## 5. 검증 결과

| 명령 | 결과 | 근거 |
|---|---|---|
| `:now-cms:now-cms-service-default:test --tests *CmsPreviewTokenIntegrationTest*` | PASS | 10건 / 실패 0 |
| `:now-cms:now-cms-service-default:test --tests *DefaultCmsPreviewTokenServiceTest*` | PASS | 13건 / 실패 0 |
| `:now-cms:now-cms-persistence-jpa:test --tests *CmsPreviewTokenConstraintTest*` | PASS | 2건 / 실패 0 |
| CMS 7개 모듈 회귀 | PASS | **405건 / 실패 0** (기준선 393 + 신규 12) |
| `spotlessApply` | PASS | `BUILD SUCCESSFUL` |

- 금지 항목 준수: `:now-cm:now-cm-gen:test` 미실행 · 루트 `build`/`test` 미실행 · `now-cm-webui` `dist/` 미재생성 · 운영 DDL 없음.

## 6. 잔여 위험·미해결

- **미실행**: GraphQL **실제 요청** 실행 E2E · 브라우저 세션 E2E(#107) · 다중 스키마 격리 검증(#108) · `graphify update .`(Stage 5).
- 통합 검증은 **단일 스키마 인메모리 H2** 다. 운영 DB 의 잠금·격리 동작과 동일함을 보장하지 않는다(§13.2 주의와 동일).
- 동시 발급의 실제 해시 충돌(256비트 난수)은 현실적으로 발생하지 않아 **재시도 경로는 mock 으로 검증**했고, DB UNIQUE 차단은 실제 DB 로 검증했다.
- 관리자 서버 `CmsGraphqlSchemaTest` 잔존 실패 1건(`'retry' operation 부재`)은 **#106 범위**로 그대로 남는다.
- `CmsPreviewTokenEventListener` Spring 빈 미등록(이력 미기록) · 발급 권한 now-am resource/action 미정(§15-25) — Stage 5 문서 반영 대상.

## 7. 다음 단계

Stage 5 — 문서 현행화(GLOSSARY §5.10·§13.2·§14·§15) + 최종 결과보고서 + `aiworks/todos` 갱신.
