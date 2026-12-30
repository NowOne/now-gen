# Stage 5 완료보고서 — 관리자 서버 E2E (rename 최종 검증)

| 항목 | 값 |
|---|---|
| Issue / 마일스톤 | [#123](https://github.com/NowOne/now-msa/issues/123) (재개 OPEN) / m100 (V1.0.0) |
| 브랜치 | `local/task123` |
| 구현계획서 | `aiworks/plans/2026_11/task_m100_123_impl_v2.md` v1 §1 Stage 5 |
| Stage | 5 / 6 (rename 작업) |
| 검증 환경 | `now-admin-mvc-server` · `http://localhost:8021` · 프로필 `test`(H2 `nowone_db`, `ddl-auto: create` + 시드 SQL) · 로그인 `test` / `12345` · 브라우저 실기동 |
| 작성일 | 2026-11-26 |

## 1. 검증 결과

| # | 항목 | 결과 | 근거 |
|---|---|---|---|
| E1 | 서버 기동 + H2 스키마/시드 | **PASS** | `Started NowAdminMvcServerApplication in 10.93 seconds` · DDL 로그에 `create table now_share_config (... group_oid varchar(50) ...)` · `Failed to execute SQL script` **0건** (과거 `config_group` 불일치 실패 재발 없음) |
| E2 | GraphQL `groupOid` / `configGroup` | **PASS** | `shareConfig.list` → **34건**, 각 row 에 `groupOid` 값(`sharegroup0011` 등) 존재 · `configGroup` 요청 시 `Validation error (FieldUndefined@[shareConfig/list/configGroup]) : Field 'configGroup' in type 'ShareConfig' is undefined` · `columnList groupOid EQUAL 'sharegroup0011'` → **7건** |
| E3 | #123 화면 회귀(트리\|목록) | **PASS** | 좌측 CONFIG 트리 7노드(`설정`+6 하위) · 초기 자동 선택 → hidden 필터 `groupOid=sharegroup0010` · `캐시 설정` 클릭 → `groupOid=sharegroup0011` → **7건** · 목록 헤더 `Id\|Title\|Value\|itemStatus\|Action`(Group 열 숨김 = 개발자 변경) · **등록 폼 `groupOid=sharegroup0011` 자동 입력**(hidden input) · 저장 → 8건 반영 · 상세 모달 정상 · 삭제(Confirm) → 7건 복원 · 검색(`configId`+hidden `groupOid` 동시 적용) → 1건 |
| E4 | `ShareModelInterService.getConfig()` 회귀 | **PASS** | inter service 가 쓰는 동일 경로(`shareConfigService.list(searchParam: itemStatus=ENABLED)` → `configId→configValue` Map) 를 GraphQL 로 동일 실행 → **34건**, `cache.use.cm.config=true` 등 Map 정상 구성. `DefaultShareModelInterService` 는 `getConfigId`/`getConfigValue` 만 사용 → `groupOid` 비의존(grep 확인) |
| E5 | ShareGroup 화면 회귀 | **PASS** | 트리 6노드 정상 · 루트 추가 폼 `groupType` 선택지 `ROLE:Role, PERM:Permission, CONFIG:Config` |
| E6 | 콘솔·서버 로그 신규 오류 | **PASS** | 브라우저 콘솔 오류 0건 · 서버 로그 ERROR 중 `ShareSolidCacheJPAdapterRepository` 캐시 미적중 4건은 **1차 라운드(변경 전) 로그에도 동일 발생**하는 기존 동작(무관) · SQL 초기화 실패 0건 |
| — | 운영 DDL | **NOT_RUN (의도적)** | 문서만 제공(`docs/db/dbml/share.dbml` 마이그레이션 1.3) |

## 2. 데이터 정합성 확인 (시드 34건)

| groupOid | 건수 | 해당 ShareGroup |
|---|---|---|
| `sharegroup0011` | 7 | `config_cache` / 캐시 설정 |
| `sharegroup0012` | 2 | `config_mail` / 메일 설정 |
| `sharegroup0013` | 3 | `config_client` / 클라이언트 설정 |
| `sharegroup0014` | 11 | `config_sso` / SSO 설정 |
| `sharegroup0015` | 4 | `config_oauth` / OAUTH 설정 |
| `sharegroup0016` | 7 | `config_agent` / AGENT 설정 |
| (`sharegroup0010` = CONFIG 루트) | 0 | 루트 직속 config 없음 (F2=(a) 동작과 일치) |

## 3. E2E 중 생성·정리한 데이터

- 검증용 config `e2e.rename.config` 생성 → 상세 확인 → 삭제 완료(잔여 0건, 목록 7건 복원).

## 4. 수락 조건 대비

| 수락 조건 | 결과 |
|---|---|
| AC1 `now_share_config` 관련 `configGroup`/`config_group` 잔존 0건 (DBML·코드·스키마·시드·JS) | **충족** — `now_login_config.config_group`(별개 엔티티)·`now_corp_config.config_group` 만 잔존(범위 밖) |
| AC2 #123 화면 동작 유지 | **충족** (E3) |
| AC3 GraphQL `groupOid` 동작 / `configGroup` 요청 시 오류 | **충족** (E2) |
| AC4 `ShareModelInterService.getConfig()` 정상 | **충족** (E4) |
| AC5 ko/en 로케일 1:1 + 번들 반영 | **충족** (Stage 3 V5~V7) |
| AC6 운영 DDL 문서 제공(미실행) | **충족** (Stage 4) |

## 5. 위험 · 남은 사항

| 항목 | 상태 | 비고 |
|---|---|---|
| 운영 DB | 미적용 | 코드 동시 배포 후 DDL 적용(문서화 완료) |
| `now_login_config.config_group` / `now_corp_config.config_group` | 범위 밖 | 동일 명명 통일 원하면 **별도 이슈** |
| E2E 절차 | 완료 | 검증용 데이터 삭제까지 완료, 서버는 종료 |

## 6. 작업지시자 승인 요청

- Stage 5(E2E 6항목 전부 PASS) 승인 → Stage 6(최종 결과보고서 v2 + todos 갱신 + Issue #123 본문 갱신) 착수
