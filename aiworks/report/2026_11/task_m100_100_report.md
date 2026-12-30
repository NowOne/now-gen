# CMS 다국어 라우팅 구현 최종 결과보고서

## 1. 작업 식별·승인 상태

| 항목 | 값 |
| --- | --- |
| Provider / 프로젝트 | `github` / `NowOne/now-msa` |
| Issue | [#100](https://github.com/NowOne/now-msa/issues/100) `[CMS] 다국어 라우팅 구현` (상태 `OPEN`, 라벨 `feature`/`요구사항`/`CMS`, assignee `NowOne`) |
| 마일스톤 | GitHub `V1.0.0` (플랫폼 번호 2), 문서 식별자 `m100` |
| 작업 브랜치 | `local/task100` (기준 `c0b0aa424` = `devel` = `origin/devel`) — **로컬 전용, push 하지 않음** |
| 작업 유형 / 위험도 | `NEW_FEATURE` + `ARCHITECTURE` + `TEST` + `DOCUMENTATION` / `HIGH` |
| Task Tiering | **Full Task (HIGH)** — 수행계획·구현계획 분리, 4단계, 단계별 승인 |
| 시스템 날짜 | `2026-11-08` → `yyyy_mm = 2026_11`, `yyyymmdd = 20261108` |
| 승인 이력 | 수행계획 v1 APPROVED → 구현계획 v1 APPROVED → Stage 1~4 각 APPROVED → **최종 승인 대기** |
| 통합 상태 | **미merge · 미push · Issue 미종료** (각각 별도 승인 대상) |

## 2. 목표와 결과 요약

`now_cms_route` 테이블 위에 콘텐츠 다국어 URL 라우팅 규칙 계층을 구현했다.

1. 경로·로케일 **정규화**를 저장·조회 양쪽에 동일하게 적용한다(정규화된 raw path 저장).
2. `cnt_locale` 별 URL 매핑과 `primary_yn` **기본 라우트 단일성**을 보장한다.
3. `(comp_oid, cnt_locale, cnt_path)` **경로 중복**을 서비스 사전 검사와 DB UNIQUE 로 이중 차단한다.
4. `locale`/`path` 로 콘텐츠를 해석하는 **조회 API**를 GraphQL·InterService 로 제공한다.
5. 경로 정규화 순서·끝 슬래시·URL 인코딩 정책(`now-cms/GLOSSARY.md` §5.6.1~§5.6.5)을 코드로 고정한다.

**결과**: 신규 테스트 **60건**, now-cms 5모듈 테스트 **113건 → 173건**, 실패 0. DBML 무변경. GraphQL 계약 3개 operation 추가, InterService 계약 1개 추가.

## 3. 수락 조건 충족 현황 (수행계획 §6 의 17개)

| # | 수락 조건 | 충족 | 근거 |
| --- | --- | --- | --- |
| 1 | 경로는 정규화된 raw form 으로 저장 | ✅ | `CmsRoutePath.normalizePath` + `CmsRouteGuard.normalizeAndValidatePath`, `CmsRoutePathTest` 11건 |
| 2 | 정규화 순서가 GLOSSARY §5.6.1 과 일치하고 고정 | ✅ | percent-decode 를 query/fragment 제거 **앞으로** 이동. `CmsRoutePathTest` 가 8단계 순서를 고정 |
| 3 | `+` 보존 · `..` 세그먼트 해석 | ✅ | 자체 percent-decoder(`URLDecoder` 미사용), 세그먼트 스택 해석. `/a+b`→`/a+b`, `/a/../b`→`/b` 테스트로 확인 |
| 4 | 로케일 정규화(소문자 BCP-47, `_`→`-`, 10자) | ✅ | `normalizeLocale` + `CmsRouteGuard.validatePrimaryYn`·`normalizeAndValidateLocale`. `CmsRoutePathTest`·`CmsRouteGuardTest` |
| 5 | 빈 경로는 루트로 정규화되지 않고 거부 | ✅ | 유틸은 `null` 반환 → 서비스가 `DATA_VALIDATE_ERROR` + `{"cntPath"}` |
| 6 | 동일 `(comp_oid, cnt_locale, cnt_path)` 중복 불가 | ✅ | 사전 검사 + DB UNIQUE(`uq_now_cms_route_comp_locale_path`) + 위반 → `ALREADY_REGISTERED_VALUE`. `CmsRouteConstraintTest` 4건, 동시 등록 1건만 성공(동시성 테스트) |
| 7 | 기본 라우트 조합당 최대 1건 · 동시 요청에도 1건 | ✅ | **콘텐츠 행 우선 잠금**(D8 정정) + 조합 라우트 `oid` 오름차순 잠금 + 재조회 정리. 동시성 테스트가 2스레드 경합으로 입증 |
| 8 | 신규 라우트 기본 `primary_yn='N'` · Y/N 만 허용 | ✅ | 서비스가 명시적으로 `'N'` 저장(DBML default `'Y'` 미사용). `validatePrimaryYn` |
| 9 | 비활성화는 경로 점유 유지 · 재활성화 가능 | ✅ | `disable`/`enable` 이 `item_status` 만 전환. `TRASHED`/`DELETED` 전이는 `INVALID_STATUS` |
| 10 | 경로 해석이 규칙대로 동작 | ✅ | 활성 exact → 활성 primary → 최초 등록 활성. `CmsRouteResolveIntegrationTest` 15건 |
| 11 | 해석 결과가 route + content 동봉 | ✅ | `CmsRoute.ResolveResult`. 부재/`DELETED` 는 해석 실패(`null`), 회사 불일치는 `ACCESS_DENIED` 보존 |
| 12 | 해석 조회 API 가 공개 계약으로 제공 | ✅ | GraphQL `cmsRoute.resolve` + `CmsRouteInterService.resolve`. `CmsRouteGqlControllerTest` 6건·`DefaultCmsRouteInterServiceTest` 3건 |
| 13 | DBML 과 엔티티 대응 + DBML 제약이 실제 DB 에 반영 | ✅ (제약·인덱스) / ⚠️ 기본값은 알려진 갭 | `CmsRouteEntity` 에 `@UniqueConstraint`·`@Index` 반영 → H2 DDL 에 **실제 생성** 확인(`uq_now_cms_route_comp_locale_path_index_2`, `idx_now_cms_route_comp_cnt_locale_primary`, `CmsContentSchemaBaselineTest` 2건). **DDL 기본값(갭 2)은 CMS 13개 엔티티 공통 관례로 미매핑** — §7 참조 |
| 14 | 계층 경계 준수 | ✅ | 서비스는 JPA 직접 참조 없음, 정규화는 서비스 계층에서만 호출, 가드는 Repository 미참조. 스키마 테스트·단위 테스트로 고정 |
| 15 | 멀티테넌트 경계 준수 | ✅ | `comp_oid` 를 격리 조건으로 강제하지 않고 **업무 범위 지정**으로 사용(`multi-tenant.md` §4) |
| 16 | 회귀 없음 | ✅ | 5모듈 **173건 통과·실패 0**. 관리자 서버 테스트는 §7 참조(미실행) |
| 17 | `AGENTS.md` 절차 준수 | ✅ | Issue → 브랜치 → todo → 수행계획(승인) → 구현계획(승인) → 4단계 구현·보고·승인 → 최종 보고(승인 대기) |

## 4. 구현 내용 (Stage 요약)

### Stage 1 — 정규화 규칙 고정 + 엔티티 제약 (커밋 `1587a9a41`)
- `CmsRoutePath`: 처리 순서를 GLOSSARY 8단계로 정정, `+` 보존 percent-decoder, `..` 세그먼트 해석, `isLanguageTag` BCP-47 강화.
- `CmsRouteGuard` **신규**: 경로·로케일 정규화 검증, `primary_yn` Y/N, 소유권. JPA 미참조.
- `CmsRouteEntity`: DBML UNIQUE + index 반영(H2 가 Hibernate DDL 로 생성되어 필수).
- 테스트 19건.

### Stage 2 — 저장 규칙·기본 라우트 단일성·중복 차단 (커밋 `540ab5b1d`)
- SPI: `disable`/`enable`, `findByPath`/`findByOidForUpdate`/`findByCompOidAndCntOidAndCntLocaleForUpdate`.
- 서비스: 정규화 저장, `primary_yn` 기본 `'N'` + 기존 primary 강등, 중복 사전 검사, disable/enable 멱등, 콘텐츠 행 선잠금.
- JPAdapter: 즉시 flush 후 UNIQUE 위반 → `ALREADY_REGISTERED_VALUE`(route 한정), 목록·건수 상태 범위 SQL 필터.
- 테스트 15건(단위 7·DB 제약 4·**동시성 4** — 2스레드 `CyclicBarrier` 실제 H2).

### Stage 3 — 해석 + 공개 계약 (커밋 `4f3fd45c8`)
- `CmsRoute.ResolveResult` 신규, `resolve` 서비스 구현(읽기 전용), 해석 조회 SPI 2건(insertTime·oid 오름차순).
- GraphQL: `CmsRouteResolveResult` 타입, `cmsRoute.resolve`/`disable`/`enable`, 컨트롤러·서비스 위임.
- `CmsRouteInterService` 신규 + 구현체.
- `cms.route.gql.query.js` 등록만(dist 미생성).
- 테스트 24건(해석 15·GraphQL 계약 6·Inter 위임 3).

### Stage 4 — 스키마 기준·문서 현행화 (커밋 이 Stage)
- `CmsContentSchemaBaselineTest` 에 `now_cms_route` 케이스 2건(13개 컬럼·PK·UNIQUE·조회 인덱스 실제 DDL 검증).
- `now-cms/GLOSSARY.md` §5.6 현행화 + §5.6.6 신설.
- 최종 결과보고서 작성.

## 5. 변경 파일·커밋 이력

| 커밋 | 내용 | 파일 |
| --- | --- | --- |
| `99c3570c4` | 수행계획서·구현계획서·todo 작성 | 3 |
| `1587a9a41` | Stage 1 정규화 규칙 + 엔티티 제약 | 6 |
| `540ab5b1d` | Stage 2 저장 규칙·단일성·중복 차단 (+D8 정정 문서) | 12 |
| `4f3fd45c8` | Stage 3 해석 + 공개 계약 | 21 |
| (Stage 4) | 스키마 기준 테스트 + GLOSSARY 현행화 + 최종 보고서 | 6 |

- 신규 파일 8개: `CmsRouteGuard` · `CmsRoutePathTest` · `CmsRouteGuardTest` · `DefaultCmsRouteServiceTest` · `CmsRouteConstraintTest` · `CmsRouteConcurrencyIntegrationTest` · `CmsRouteResolveIntegrationTest` · `CmsRouteGqlControllerTest` · `DefaultCmsRouteInterServiceTest` · `CmsRouteInterService` · `DefaultCmsRouteInterService` (11개)
- **DBML 무변경** · **build.gradle 무변경** · **`now-cm-webui` `dist/` 미생성**

## 6. 검증 결과 총괄

| 검증 | 결과 |
| --- | --- |
| 신규 테스트 | **60건 통과** (11+8 / 7+4+4 / 15+6+3 / 2) |
| now-cms 5모듈 회귀 | cmm 16 · service-default 98 · persistence-jpa 23 · inter-default 10 · graphql-controller 26 = **173건 통과 · 실패 0** (기준선 113건 대비 +60) |
| 컴파일 | 관련 10개 모듈 `compileJava` 성공 |
| 동시성 | 2스레드 `CyclicBarrier` + 실제 H2: 빈 조합 동시 `'Y'` 2건 → 최종 `'Y'` 1건, 동일 경로 동시 등록 → 1건만 성공 |
| GraphQL 계약 | SDL 텍스트 + `@SchemaMapping`/`@Argument` 반사 + mock 위임 3중 검증 (6건) |
| 스키마 | H2 DDL 에 UNIQUE·조회 인덱스 실제 생성 확인 |
| Graphify | 44,869 노드 · 107,594 엣지 (비추적 산출물, 커밋 대상 아님) |
| **미실행** | 관리자 서버 테스트(작업지시자 승인 제외) · `:now-cm:now-cm-gen:test` 전체 · 루트 `build`/`test` · `spotlessApply` · GenTest 재실행 |

## 7. 설계 결정·정정 이력

| # | 항목 | 내용 |
| --- | --- | --- |
| D1~D20 | 수행계획 설계 결정 | §3.3 참조. D20 은 엔티티 제약 반영 |
| **정정 1** | D8 — primary 단일성 앵커 | 조합 라우트 행 잠금만으로는 **기존 행 없는 조합**에서 단일 `'Y'` 를 보장할 수 없다(에스컬레이션으로 발견). 앵커를 **항상 존재하는 콘텐츠 행**(`CmsContentRepository.getForUpdate` 재사용)으로 변경, 잠금 순서 "콘텐츠 행 → 라우트 행" 고정 |
| **정정 2** | 파생 규칙 2건 | 라우트는 존재하는 콘텐츠만 참조(`DATA_NOT_FOUND`), 라우트·콘텐츠 회사 정합(`ACCESS_DENIED`). **작업지시자 승인 완료** |
| **정정 3** | Stage 3 허용 파일 4개 추가 | Stage 2 에서 미룬 `resolve` SPI·해석 조회 |
| **정정 4** | 생성자 통일 | `DefaultCmsRouteService` 생성자는 **5인자 1개**. 호환 오버로드(부분 초기화 빈·Spring 주입 모호성) 대신 Stage 2 테스트 2개의 생성자 호출만 수정 |
| **정정 5** | GraphQL 테스트 전략 | `spring-web` 부재로 Spring GraphQL 런타임 바인딩 테스트 불가 → **build.gradle 무변경** + SDL 텍스트·반사·mock 3중 계약 검증으로 전환 |
| **정정 6** | Stage 4 관리자 서버 테스트 제외 | 작업지시자 승인. §8 참조 |
| **정정 7** | DDL 기본값 갭 | §3.3 갭 2 — 엔티티 미수정, CMS 공통 관례로 문서화 |

## 8. 잔여 위험·미해결 (다음 작업으로 이월)

1. **실제 Spring GraphQL 바인딩 미검증** — SDL 선언·컨트롤러 반사·mock 위임 수준까지만 검증했다. **관리자 서버 `:now-mvc-server:now-admin-mvc-server:test` 미실행**(작업지시자 승인 제외) 이므로 실제 스키마 빌딩과 리졸버 바인딩은 확인되지 않았다. #107 화면 구현 전에 반드시 실행해 기준선을 확정해야 한다.
2. **관리자 서버 잔존 실패 기준선 미확정** — #101~#106 operation 부재로 남는 잔존 실패의 정확한 상태를 이번 작업에서 확인하지 못했다.
3. **DDL 기본값 미매핑** — `cnt_locale` default `'ko'`, `primary_yn` default `'Y'`, `item_status` default `'ENABLED'` 가 Hibernate DDL 에 없다. CMS 13개 엔티티 공통 관례이므로 **route 만의 문제가 아니며**, 운영 DDL 반영은 별도 작업이다.
4. **운영 DB 검증 없음** — H2 기준의 입증이다. MySQL InnoDB 의 실제 잠금·갭 락 동작, 운영 collation(case-insensitive 이면 대소문자만 다른 경로가 중복 판정), **DB UNIQUE 위반 예외 메시지 형식**(현재 제약 이름 문자열 매칭 기반)에 대한 운영 확인이 필요하다.
5. **`edit` 는 라우트 행을 잠그지 않는다** — 동시 수정은 마지막 쓰기가 이긴다. `disable`/`enable` 은 잠근다. `cntOid` 를 바꾸는 경우 이전 콘텐츠 행도 잠기지 않는다.
6. **live 리비전이 없으면 본문 없는 메타 콘텐츠로 해석된다** — `getLiveContent` 의 기존 계약이며 공개 렌더링 관점의 운영 확인 대상이다.
7. **Graphify 가 `.graphqls` 를 그래프에 포함하지 못한다** — SDL 계약은 그래프 탐색으로 검증할 수 없다.
8. **`CmsRouteResolveResult` 의 Java/GraphQL 이중 이름** — GLOSSARY §5.6.4 에 근거해 의도적으로 구분했다. 신입 개발자가 혼동하지 않도록 §5.6.4 에 명시해 두었다.

## 9. 인수인계

- **#105 (DB 기반 미리보기 토큰)** — 경로 scope 정규화의 **선행 조건이 충족**되었다. `CmsRoutePath.normalizePath`·`normalizeLocale` 을 그대로 재사용하면 된다. 과거 #81 의 규칙(경로 scope 는 **정확 일치**, prefix 비교 금지, 양쪽 모두 정규화 후 비교, 발급 시 `cnt_path` 는 실제 라우트 경로여야 함) 을 현행 `CmsRouteService` 로 옮기면 된다. 해석 조회(`findByPath`)는 Stage 3 에 SPI 로 존재한다.
- **#107 (GraphQL·WebUI 화면)** — `cms.route.gql.query.js` 에 `resolveCmsRoute`·`disableCmsRoute`·`enableCmsRoute` 가 등록되어 있다. 화면·권한은 #107 범위다. **관리자 서버 테스트를 먼저 실행해 SDL 바인딩 기준선을 확정**할 것.
- **#108 (통합 실행 서버·운영 검증)** — §8 의 운영 검증 항목 4개(잠금·collation·예외 메시지·live 리비전 해석)를 처리할 것.
- **운영 DDL** — §8-3 의 기본값 반영이 필요하면 별도 승인 작업으로 진행할 것.

## 10. Skill Router 결과

| Workflow 단계 | 선택된 Skill | 이유 | 상태 |
| --- | --- | --- | --- |
| INTAKE·TASK_PLAN | `hyper-waterfall` `skill-router` `git` `verification-planning` `domain-modeling` | 승인 게이트·위험도 분류·검증 경로·용어 정합 | 완료 |
| STAGE_1~4 | `java-coding-standards` | 명시적 타입·JavaDoc·Palantir 포맷 | 완료 |
| STAGE_1~4 | `tdd` | 규칙·중복·단일성·해석·계약을 테스트로 고정(신규 60건) | 완료 |
| STAGE_2~3 | `diagnosing-bugs` | 동시성 설계 결함·컴파일 오류·런타임 부재 진단 | 완료 |
| — | `code-review` `simplify` `codebase-design` | 후속 후보 | 미실행 |
| 누락 | `grill-with-docs` | 미설치 — 요구사항은 Issue #100 본문과 GLOSSARY §5.6 에 이미 명시되어 중복 질문 불필요 | 보고 |

- Router 출력은 제안이며 승인 증거가 아니다.

## 11. 통합·Issue 종료 요청

- **최종 승인** 요청 — 본 보고서와 Stage 1~4 보고서를 검토해 최종 승인을 주신다. 승인 시 `FINAL_APPROVED` 로 전이한다.
- **통합(merge·push)은 별도 승인** — `local/task100` → `local/devel` → `devel` 병합과 `origin/devel` push 는 이번 승인 범위에 포함되지 않는다.
- **Issue 종료는 별도 승인** — GitHub Issue #100 종료는 이번 승인 범위에 포함되지 않는다.
- **미실행 상태 명시** — push·merge·PR·태그·Issue 종료·`now-cm-webui` `dist/` 번들 반영은 모두 미실행이며 승인 대상이다.
