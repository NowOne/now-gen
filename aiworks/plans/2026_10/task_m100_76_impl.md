# CMS 다국어 라우팅 구현 구현 계획서

## 1. 작업 식별

- GitHub 이슈: [#76](https://github.com/NowOne/now-msa/issues/76)
- 수행계획서: `aiworks/plans/2026_10/task_m100_76.md`
- 브랜치: `local/task76`
- 마일스톤: `m100`

## 2. 구현 목표

DBML의 기존 스키마를 변경하지 않고, 생성된 CMS route 레이어를 직접 수정하여 다국어 URL 라우팅·기본 라우트 관리·경로 해석을 구현한다.

## 3. 단계별 구현 계획

### 단계 1: 경로·로케일 계약 정의

- `now-cms-cmm`에 경로·로케일 정규화 유틸 `CmsRoutePath`를 추가한다(순수 함수).
  - `normalizePath(String)`: trim → `/` prefix 보장 → 연속 `/` 축약 → trailing `/` 제거(루트 `/` 유지) → `?`/`#`/스킴/`..` 제거 → 길이(300) 검증.
  - `normalizeLocale(String)`: trim → 소문자 → `_`→`-` → BCP-47 language tag 검증 → 길이(10) 검증.
  - `isPrimary(String)`: `Y`/`N` 판정.
- `CmsConst`에 `RoutePrimary`(Y/N) 상수를 추가한다.
- `cmm`에 `CmsRouteResolveResult`(route + content) DTO를 추가한다.
- `CmsRouteRepository` SPI를 확장한다.
  - `get(compOid, oid)`, `listByContent(compOid, cntOid)`, `findByPath(compOid, locale, cntPath)`, `findPrimary(compOid, cntOid, locale)`, `existsByPath(compOid, locale, cntPath, excludeOid)`, `clearPrimary(compOid, cntOid, locale)`, `countPrimary(compOid, cntOid, locale)`
- `CmsRouteEntity`에 DBML 제약 반영.
  - `@UniqueConstraint(name="uq_now_cms_route_comp_locale_path", columnNames={"comp_oid","cnt_locale","cnt_path"})`
  - `@Index(name="idx_now_cms_route_comp_cnt_locale_primary", columnList="comp_oid,cnt_oid,cnt_locale,primary_yn")`
- `CmsRouteJPARepository`에 tenant 범위 쿼리를 추가한다.
- `CmsRouteJPAdapterRepository`에 SPI 구현을 추가한다.

**검증**
- 관련 모듈 `compileJava`
- Entity 제약과 DBML 인덱스/유니크 대조
- Repository 쿼리의 tenant 조건 포함 여부 검토

### 단계 2: 서비스 도메인 규칙 구현

- `CmsRouteService`에 다음 operation을 추가한다.
  - `get(compOid, oid)`, `listByContent(compOid, cntOid)`, `getPrimary(compOid, cntOid, locale)`, `resolve(compOid, locale, path)`
  - `disable(compOid, oid)`, `enable(compOid, oid)`, `setPrimary(compOid, oid)`
- `DefaultCmsRouteService` 구현.
  - add/edit: tenant·locale·path·primary·cnt_oid 검증 → 정규화 → 중복 경로 사전 검사(`ALREADY_REGISTERED_VALUE`) → 콘텐츠 존재/tenant 검증.
  - `primary_yn='Y'` 저장/변경 시 같은 `(comp_oid, cnt_oid, cnt_locale)`의 기존 primary를 `N`으로 내린다(단일 primary 보장).
  - `disable`: `item_status=DISABLED`, `enable`: `ENABLED`.
  - `setPrimary`: 기존 primary 정리 후 해당 라우트 `Y`.
  - `resolve`: 수행계획서 5.4의 해석 순서대로 route를 찾고 콘텐츠를 조회해 `CmsRouteResolveResult` 반환.
- `DefaultCmsContentService`은 콘텐츠 조회를 위해 `CmsContentRepository.get(compOid, oid)`를 사용한다.

**검증**
- 서비스 단위 테스트: 정규화 매트릭스, 중복 경로, primary 단일성/해석 순서, 비활성 제외, tenant 불일치, 필수값 누락

### 단계 3: GraphQL·InterService·REST 계약 연결

- `CmsRouteGqlService`/`DefaultCmsRouteGqlService`에 `get`, `listByContent`, `primary`, `resolve`를 추가한다.
- GraphQL controller에서 `comp_oid`를 로그인 사용자 정보로 주입한다.
- `CmsContentInterService`/`DefaultCmsContentInterService`에 `resolveRoute(compOid, locale, path)` capability를 추가한다.
- persistence REST client/controller에 tenant 범위 조회·목록·해석 endpoint를 쌍으로 추가한다.
- GraphQL schema(`cms.graphqls`)에 `CmsRoute` 타입/input, `CmsRouteQuery`/`CmsRouteMutation` 타입과 필드를 추가한다.

**검증**
- controller/inter delegation 테스트
- 관련 graphql/inter/persistence-rest 모듈 `compileJava`
- CMS 서버 모듈 `compileJava`

### 단계 4: 회귀 검증 및 단계 보고

- persistence 통합 테스트로 UNIQUE 제약 위반과 tenant 범위 조회를 검증한다.
- GraphQL controller 테스트로 서버 소유 값 주입을 검증한다.
- 변경 범위 diff를 검토하고 범위를 벗어난 변경이 없는지 확인한다.
- `aiworks/working/2026_10/task_m100_76_stage1.md`를 작성하고 승인 요청한다.
- `now-cms/GLOSSARY.md`에 확정된 경로·로케일·primary 정책을 반영한다.

**검증**
- 범위 한정 테스트 전체 통과
- `git diff --check`
- 관련 모듈 compile 결과 기록

### 단계 5: 최종 보고서·할 일 갱신

- `aiworks/report/2026_10/task_m100_76_report.md`를 작성한다.
- `aiworks/todos/2026_10/todo_20261026.md`의 #76 상태를 완료로 갱신한다.
- 작업지시자의 최종 승인 후 commit 및 GitHub issue 종료를 수행한다.

## 4. 변경 범위

예상 파일/모듈:

- `now-cms/now-cms-cmm`
- `now-cms/now-cms-persistence`
- `now-cms/now-cms-persistence-jpa`
- `now-cms/now-cms-persistence-rest`
- `now-cms/now-cms-persistence-rest-controller`
- `now-cms/now-cms-service`
- `now-cms/now-cms-service-default`
- `now-cms/now-cms-inter`
- `now-cms/now-cms-inter-default`
- `now-cms/now-cms-graphql-service`
- `now-cms/now-cms-graphql-service-default`
- `now-cms/now-cms-graphql-service-default-controller`
- `now-cms/now-cms-webmvc-server/src/main/resources/graphqlall/cms.graphqls`
- 관련 테스트
- `now-cms/GLOSSARY.md`

이번 단계에서는 다음을 변경하지 않는다.

- `docs/db/dbml/cms.dbml` — 기존 엔티티 기능 개발이므로 schema 변경이 필요하지 않으면 그대로 유지한다.
- GenTest source 및 GenTest 실행
- `now-cms-webmvc` 화면 구현 — 별도 이슈 #83
- 미리보기 토큰의 경로 scope 검증 — 별도 이슈
- now-am 권한 resource/action 문자열 확정 — 후속 보안 이슈

## 5. 검증 예산

| 주장 | 책임 | 최소 증거 |
| --- | --- | --- |
| 동일 테넌트/로케일에서 경로가 유일하다 | 단계 1~2 | service 중복 검사 테스트 + persistence UNIQUE 제약 테스트 |
| 기본 라우트 규칙과 다중 경로 조회가 일관된다 | 단계 2 | primary 단일성 테스트 + primary 해석 우선순위 테스트 |
| 콘텐츠/로케일/경로 해석 API가 구현되고 검증된다 | 단계 2 | resolve 테스트(locale exact, primary fallback, 비활성 제외) |
| 경로 정규화 정책이 일관된다 | 단계 1~2 | 정규화 매트릭스 테스트 |
| tenant 경계를 넘을 수 없다 | 단계 1~3 | tenant mismatch 테스트 + tenant 조건 포함 쿼리 |
| API 계층은 동일한 도메인 규칙을 사용한다 | 단계 3 | delegation 테스트 + compile |

## 6. 완료 기준

- [ ] 단계 1~5가 완료된다.
- [ ] 관련 compile/test 및 회귀 검증이 통과한다.
- [ ] DBML과 Entity/constraint 대응을 확인한다.
- [ ] 단계별 완료보고서를 작성하고 승인을 받는다.
- [ ] 승인 전 Git commit 및 GitHub issue 종료를 수행하지 않는다.
