# 최종 결과보고서 — [#105] [CMS] DB 기반 미리보기 토큰 구현

- Issue: https://github.com/NowOne/now-msa/issues/105
- Milestone: `V1.0.0` → `m100`
- 브랜치: `local/task105` (기준 `59da71cd2`)
- 작성일: 2026-11-09
- 실행 모드: **Interactive** (Stage 1~5 각 단계 승인)
- 대응 계획: `aiworks/plans/2026_11/task_m100_105.md` v1 (승인) · `aiworks/plans/2026_11/task_m100_105_impl.md` v1 (승인)

---

## 1. 목표와 결과 요약

`now_cms_preview_token` 기반의 **DB-backed 경로 범위 미리보기 토큰**을 구현했다.
원문 토큰은 DB에 저장하지 않고 SHA-256 해시만 저장하며, 발급·검증·폐기·만료 처리와
경로 scope 정확 일치 검증, 관리자 GraphQL 조작 4종과 **비인증 공개 REST 검증 경로**를 제공한다.

**Issue 수락 조건 4종 모두 충족** (Stage 4 에서 실제 H2 + 실제 JPA 어댑터로 검증).

| 수락 조건 | 결과 | 근거 |
|---|---|---|
| 유효한 토큰은 해당 콘텐츠/로케일/경로 범위에서만 미리보기가 가능 | ✅ | 정규화 후 정확 일치 비교, prefix 비교 없음 |
| 만료·폐기·변조된 토큰은 거부 | ✅ | 3가지 모두 동일한 `ACCESS_DENIED` |
| DB에 원문 토큰이 저장되지 않음 | ✅ | 저장 행 `token_hash` = SHA-256(원문), 원문 문자열 미잔존 |
| 동시 검증과 경로 범위 우회 시나리오 검증 | ✅ | 4스레드 동시 검증 일관성, 동일 해시 DB UNIQUE 차단, prefix 우회 차단 |

---

## 2. 구현 내용

### 2.1 계약·모델 (Stage 1)

| 파일 | 내용 |
|---|---|
| `CmsPreviewToken` DTO | `Issued`(원문 `token` + 대상 식별자 + 만료) · `Validated`(검증 결과) 추가. **둘 다 해시 미포함** |
| `CmsConst.PreviewToken` | `MAX_CNT_OID_LENGTH(50)` · `MAX_CNT_LOCALE_LENGTH(10)` · `MAX_CNT_PATH_LENGTH(300)` (DBML 일치) |
| `CmsPreviewTokenEntity` | DBML 인덱스 4종 `@Index` 반영 (DBML 스키마 무변경) |
| `CmsPreviewTokenGuard` (신규) | 로케일·경로 정규화, TTL 규칙, 토큰 형식 조기 거부, scope 정확 일치 판정 |

### 2.2 서비스 (Stage 2)

- `CmsPreviewTokenService` — `issue` / `validate` / `revoke` / `listActive` / `listExpired` 5종 계약.
- `DefaultCmsPreviewTokenService` — 발급(경로 검증 + 해시 저장 + 원문 반환), 검증(오류 통합), 폐기(비활성화 + 감사 기록), 목록(SearchParam 조회).
- `CmsRouteService.findOccupiedPath` (D3) — 상태 무관 exact 경로 조회. 폴백·콘텐츠 해석 없음.
- 조회는 **전부 서비스 계층 `SearchParam`** — JPA 저장소에 파생 쿼리 추가 없음(§10).

### 2.3 공개 계약 (Stage 3)

- **관리자 GraphQL**: `issue` · `revoke` Mutation, `listActive` · `listExpired` Query, `CmsPreviewTokenIssued` 타입(원문만). 회사와 사용자는 `CmRequestContext`·로그인 컨텍스트에서 주입.
- **공개 REST**: `POST /api/cms/preview/validate` (비인증). 요청 `{token, cntLocale, cntPath}` — **회사 미수신**. 응답 `{cntOid, cntLocale, cntPath, expireTime}` — **해시·원문 미노출**.
- **UI**: `issueCmsPreviewToken` · `revokeCmsPreviewToken` 쿼리 문서 등록(소스 JS 한정, `dist/` 미재생성).

### 2.4 검증 (Stage 4)

- `CmsPreviewTokenIntegrationTest` 10건 (실제 H2 + 실제 JPA 어댑터 + 실제 서비스)
- `CmsPreviewTokenConstraintTest` 2건 (DBML 인덱스 4종 실제 DDL 반영, 해시 UNIQUE 차단)

---

## 3. 확정된 설계 결정 (승인본 D1~D13)

| ID | 결정 | 상태 |
|---|---|---|
| D1 | 관리자 GraphQL / 공개 REST 분리, 클라이언트 `comp_oid` 미수신 | 적용 |
| D2 | 현재 선택된 스키마 안에서 `token_hash` UNIQUE 로 행 탐색, Schema 추정 금지 | 적용 |
| D3 | `CmsRouteService.findOccupiedPath` 추가 (기본 경로 폴백·콘텐츠 해석 없음) | 적용 |
| D4 | DBML 인덱스 4종을 JPA `@Index` 로 반영, DBML 스키마 무변경 | 적용 |
| D5 | 만료는 시간 판정(`expire_time <= now`), 배치 워커 없음 | 적용 |
| D6 | TTL 기본 24h · 최대 30d · 과거 시각 거부 | 적용 |
| D7 | 로케일·경로 정규화 후 정확 일치, prefix 비교 금지 | 적용 |
| D8 | 폐기는 `DISABLED` 전환 + 감사 기록, 물리 삭제 없음, 멱등 | 적용 |
| D9 | 해시 UNIQUE 충돌 시 새 난수 1회 재시도 (별도 트랜잭션 경계) | 적용 |
| D10 | 정리 작업 없음, `listActive`·`listExpired` 조회 계약만 제공 | 적용 |
| D11 | **(a) 관리자 `tokenHash` 노출 유지** — 공개 검증 응답만 해시 미노출 | 적용 (잔여 §14-26) |
| D12 | InterService 미추가 | 적용 |
| D13 | UI 쿼리 등록은 `now-cm-webui` 소스 JS 한정, `dist/` 재생성 금지 | 적용 |

### 계획 대비 조정 (승인 범위 내)

1. 서비스 API 에 `compOid` 를 **신뢰된 서버 값 파라미터**로 포함 (§9.2 서버 소유 값 강제를 컨트롤러→서비스 경계로 전달).
2. `CmsPreviewTokenService` 시그니처 선언을 Stage 1 → Stage 2 로 이관(구현과 동시 변경으로 컴파일 연속성 유지).
3. `saveIssuedToken` 을 public 으로 두어 자기 참조 `ObjectProvider` 경유 시 `@Transactional` 프록시가 적용되게 함.
4. `listActive` 에 `expire_time > now` 조건 추가 — 만료가 시간 판정이므로 활성 목록은 만료 행을 포함하지 않는다.
5. 해시 충돌 판정을 예외 사슬 전체로 확장 — Spring 밖 조립 환경에서도 재시도가 동일하게 동작.

---

## 4. 검증 결과 (최종)

| 대상 | 결과 | 근거 |
|---|---|---|
| CMS 7개 모듈 회귀 | **PASS** | **405건 / 실패 0** (기준선 351 + 신규 54) |
| `now-cms-cmm` | PASS | 32건 / 실패 0 |
| `now-cms-persistence-jpa` | PASS | 35건 / 실패 0 |
| `now-cms-service-default` | PASS | 233건 / 실패 0 |
| `now-cms-graphql-service-default` | PASS | 3건 / 실패 0 |
| `now-cms-graphql-service-default-controller` | PASS | 76건 / 실패 0 |
| `now-cms-inter-default` | PASS | 16건 / 실패 0 |
| `now-cms-webmvc-server` | PASS | 10건 / 실패 0 |
| 관리자 서버 `CmsGraphqlSchemaTest` | FAIL 1건 (잔존) | 4건 중 1건 — `'retry' operation 부재`. **#106(웹훅 전달 워커) 범위**. #105 범위인 `'issue'` 는 해소됨 |
| `spotlessApply` | PASS | `BUILD SUCCESSFUL` |
| 금지 항목 준수 | PASS | `:now-cm:now-cm-gen:test` 미실행 · 루트 `build`/`test` 미실행 · `now-cm-webui` `dist/` 미재생성 · 운영 DDL 없음 |

### 커밋 이력 (Stage별)

| Stage | 커밋 | 내용 |
|---|---|---|
| 1 | `d91718a70` | 계약·모델·규칙 계층 (+ `ad72f4c6a` 보고서) |
| 2 | `88fda2c85` | 발급·검증·폐기·목록 서비스 (+ `1b9c31f6b` 보고서) |
| 3 | `52abd49e4` | GraphQL 조작 4종 + SDL + 공개 REST + UI 쿼리 (+ `300b094cf` 보고서) |
| 4 | `47a7e8655` | 실제 H2 통합 검증 + 제약 검증 (+ `9cd3db307` 보고서) |
| 5 | (이 커밋) | GLOSSARY 현행화 + 최종 보고서 + todo 갱신 |

---

## 5. 문서 반영

- `now-cms/GLOSSARY.md`
  - §5.10.1~§5.10.8 — 구현 기준 현행화(Issued/Validated 계약, `findOccupiedPath` 로의 참조 정정, 검증 시 경로 재확인, 폐기 멱등성, 해시 충돌 재시도, 공개 REST 요청·응답 필드, 관리자 GraphQL 4종, `listActive`/`listExpired` 정의)
  - §9.2 — 미리보기 토큰 GraphQL 조작 루트 기록
  - §13.2 — #105 검증 범위 기록
  - §14 — 계약 공백 26~30번 추가
  - §15 — Q21~Q25 현행 결정 반영
- `aiworks/plans/2026_11/task_m100_105.md` · `task_m100_105_impl.md` — 수행·구현계획서
- `aiworks/working/2026_11/task_m100_105_stage1~4.md` — 단계별 보고서
- `aiworks/report/2026_11/task_m100_105_report.md` — 본 보고서
- `aiworks/todos/2026_11/todo_20261109.md` — 작업 기록

---

## 6. 잔여 위험 (5건)

1. **관리자 GraphQL `CmsPreviewToken` 타입이 `tokenHash` 를 노출한다.** 해시 노출 금지 규칙은 공개 검증 응답에 대한 것이고 관리자 조회 계약은 기존 그리드와 유지했다. 원문은 `Issued` 로만 노출된다. 감추려면 `now-cm-webui` 공통 모듈 변경이 필요해 별도 승인 대상(GLOSSARY §14-26).
2. **`CmsPreviewTokenEventListener` 가 Spring 빈으로 등록되어 있지 않아 이벤트 이력이 기록되지 않는다.** §14-12번과 동일 성격이며 등록은 런타임 이력을 바꾸므로 별도 승인 대상(§14-27).
3. **관리자 서버 `CmsGraphqlSchemaTest` 1건 실패(`'retry' operation 부재`)가 잔존한다.** #106 웹훅 전달 워커 범위이며 #105 완료 조건이 아니다.
4. **GraphQL 실제 요청 실행 E2E · 브라우저 세션 E2E · 다중 Schema 격리 검증 · 공개 REST 실제 기동 E2E 를 수행하지 않았다.** 통합 검증은 단일 스키마 인메모리 H2 다. 실제 요청·화면 검증은 #107·#108 범위다.
5. **발급 권한의 now-am resource/action 이 없다.** 서버 결정 tenant 와 소유권 검증까지만 수행한다(§15-25).

## 7. 다음 단계 (작업지시자 승인 대기)

1. 최종 보고서 승인
2. 승인 후 통합: `local/task105` → `local/devel` → `devel` merge · `origin/devel` push
3. Issue #105 종료(코멘트 + close) — 별도 승인 대상
4. `now-cm-webui` `dist/` 번들 반영은 별도 승인 작업으로 분리
