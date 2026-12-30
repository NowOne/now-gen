# #112 최종 결과보고서 — compOid 컬럼 제거 및 테넌트=스키마 원칙 재정립

작성일: 2026-11-13 / 브랜치: `devle/task112` / Issue: #112 / 마일스톤: m100
계획서: `aiworks/plans/2026_11/task_m100_112.md`, `aiworks/plans/2026_11/task_m100_112_impl.md`
단계 보고서: `aiworks/working/2026_11/task_m100_112_stage1.md`

## 1. 결과 요약

작업지시자 지시(2026-11-12/13)를 반영해 **`now-corp`·`now-ct`·`now-login` 을 제외한 모든 테이블에서 `comp_oid` 컬럼을 제거**하고, **테넌트(회사) 변경은 항상 스키마(schema) 변경으로 처리**한다는 원칙을 소스·문서에 반영했다.

- 변경 파일: 369건(소스·리소스) + 신규 문서 6건
- 검증: 관련 모듈 컴파일 성공, cms·flm·share·sync 테스트 전부 통과, am·hr은 기준선 대비 신규 실패 0건(5건 해소), 포맷 검사 통과
- 잔여 `comp_oid` 참조는 예외 3개 도메인과 레거시 `now_cm_code_*` 뿐

## 2. 결정 요약

| # | 결정 |
| --- | --- |
| D1 | `comp_oid` 예외 보존 도메인은 `now-corp`(회사→스키마 매핑 원천)·`now-ct`(OAuth 클라이언트 회사 범위)·`now-login`(테넌트 선택 이전 단계의 로그인) 3개 |
| D2 | **테넌트 변경 = 스키마 변경.** 회사 변경 시 세션의 `SESS_COMP_OID`·`SESS_SCHEMA_ID` 가 함께 갱신되고(`DefaultChangeCompanyRestHttpAction`), 요청 컨텍스트(`CmRequestContextFilter`) → 스키마 식별(`SchemaCurrentTenantIdentifierResolver`) → 커넥션 전환(`SchemaMultiTenantConnectionProvider`)으로 처리된다 |
| D3 | CMS 서비스의 "다른 회사 거부" 소유권 검증 제거 — 같은 스키마 = 같은 회사이므로 무의미. 남는 검증: 존재·상태·필수값·중복·경로 정규화 |
| D4 | DTO·GraphQL 의 `compOid` 는 호환 필드로 유지(공통 `CmmDTO` 정의), DB 컬럼으로는 조회하지 않음 |
| D5 | inter service 캐시 키의 `compOid` 접두어 유지(`multi-tenant.md` §5.4 판정) |
| D6 | CMS 인덱스·유니크 이름에서 `_comp_` 인픽스 제거하고 DBML↔엔티티 정합 |

## 3. 반영 문서

- `AGENTS.md` §5 — 테넌트 변경=스키마 변경, 격리용 `comp_oid` 컬럼 금지(예외 3 도메인)
- `docs/architecture/multi-tenant.md` — §1·§2·§3.2, **§4.3 테넌트 변경 처리 절차(신설)**, §5.0 예외 도메인, §5.1·§5.3·§5.6, §11 MUST/MUST NOT, §12 체크리스트, §13 최우선 규칙
- `now-cms/GLOSSARY.md` — #112 개정 박스, §4 소유 데이터, §6 테넌트 경계, UNIQUE·인덱스 조합 현행화
- `docs/db/dbml/*.dbml` — 이력(제거 도메인 1.2, 예외 도메인 "예외 유지" 명시)
- 신규: `aiworks/plans/2026_11/task_m100_112.md`, `..._impl.md`, `aiworks/working/2026_11/task_m100_112_stage1.md`, `aiworks/report/2026_11/task_m100_112_report.md`, `aiworks/todos/2026_11/todo_20261113.md`

## 4. 검증 결과

| 항목 | 결과 |
| --- | --- |
| `compileJava compileTestJava --continue` | 관련 모듈 성공. 실패는 작업 시작 전과 동일한 기존 결함(`now-*-webmvc-server` spring-graphql 8개 모듈, `now-cm-token-jwt` 테스트 1개) |
| cms(persistence-jpa·service-default·graphql-controller) | BUILD SUCCESSFUL |
| flm·share·sync | BUILD SUCCESSFUL |
| am·hr | 기준선 67건 실패 → 현재 62건. **신규 실패 0건**, 5건 해소 |
| `spotlessCheck` (변경 모듈 16개) | BUILD SUCCESSFUL |
| `grep 'comp_oid'` | 예외 도메인·레거시만 잔존 |

## 5. 미검증·후속

1. 스키마 전환·회사별 라우팅·운영 DB 잠금(검증 범위 외)
2. `now-*-webmvc-server` spring-graphql 컴파일 결함 — 별도 이슈 필요
3. `docs/specs/content-flow/*` NCF 명세의 `comp_oid` 전제 — NCF 구현 시 `comp_oid` 미사용 규칙 적용
4. 소스 재생성(GenTest) 시 GraphQL 에서 `compOid` 가 제거될 수 있음(호환 필드)

## 6. 요청 사항

작업지시자 승인 요청:

1. 본 작업 결과(소스·문서) 승인
2. 커밋·통합(`local/devel` → `devel` push) 진행 여부 결정
3. Issue #112 종료 여부 결정

push·merge·Issue 종료는 위 승인 없이는 수행하지 않는다.
