# CMS 다국어 라우팅 구현 단계 1 완료보고서

## 1. 작업 식별

- GitHub 이슈: [#76](https://github.com/NowOne/now-msa/issues/76) `[CMS] 다국어 라우팅 구현`
- 브랜치: `local/task76`
- 마일스톤: `m100`
- 수행계획서: `aiworks/plans/2026_10/task_m100_76.md`
- 구현계획서: `aiworks/plans/2026_10/task_m100_76_impl.md`
- 단계: 1~4 완료

## 2. 구현 내용

### 단계 1: 경로·로케일 계약 정의

- `now-cms-cmm`에 경로·로케일 정규화 유틸 `CmsRoutePath`를 신규 추가했다.
  - `normalizePath(String)`: trim → percent-encoding 해제 → query/fragment 제거 → 스킴·authority 제거 → `..` 제거 → `/` prefix 보장 → 연속 `/` 축약 → trailing slash 제거(루트 유지)
  - `normalizeLocale(String)`: trim → 소문자 → `_`→`-` → BCP-47 language tag 검증
  - `isValidPath`, `isPathTooLong`, `isValidLocale` 제공
  - `MAX_PATH_LENGTH=300`, `MAX_LOCALE_LENGTH=10`은 DBML과 일치
- `CmsConst`에 `RoutePrimary`(Y/N) 상수와 `isValid`, `isPrimary`를 추가했다.
- `cmm`에 경로 해석 결과 DTO `CmsRouteResolveResult`(route + content + `isResolved()`)를 신규 추가했다.
- `CmsRouteRepository` SPI를 확장했다.
  - `get(compOid, oid)`, `listByContent(compOid, cntOid)`, `listByPath(compOid, cntPath)`, `findByPath(compOid, cntLocale, cntPath)`, `findPrimary(compOid, cntOid, cntLocale)`, `existsByPath(compOid, cntLocale, cntPath, excludeOid)`, `clearPrimary(compOid, cntOid, cntLocale)`, `countPrimary(compOid, cntOid, cntLocale)`
- `CmsRouteEntity`에 DBML 제약 반영.
  - `@UniqueConstraint(name="uq_now_cms_route_comp_locale_path", columnNames={"comp_oid","cnt_locale","cnt_path"})`
  - `@Index(name="idx_now_cms_route_comp_cnt_locale_primary", columnList="comp_oid,cnt_oid,cnt_locale,primary_yn")`
- `CmsRouteJPARepository`에 tenant 범위 쿼리 6종과 `clearPrimary` bulk update를 추가했다.
- `CmsRouteJPAdapterRepository`에 SPI 구현 8종을 추가했다.

### 단계 2: 서비스 도메인 규칙 구현

- `CmsRouteService`에 다음 operation을 추가했다.
  - `get(compOid, oid)`, `listByContent(compOid, cntOid)`, `getPrimary(compOid, cntOid, locale)`, `resolve(compOid, locale, path)`
  - `disable(compOid, oid)`, `enable(compOid, oid)`, `setPrimary(compOid, oid)`
- `DefaultCmsRouteService`를 전면 재작성했다.
  - add/edit: tenant·locale·path·primary·cnt_oid 검증 → 정규화 → 중복 경로 사전 검사(`ALREADY_REGISTERED_VALUE`) → 콘텐츠 존재/tenant 검증
  - `primary_yn='Y'` 저장 시 같은 `(comp_oid, cnt_oid, cnt_locale)`의 기존 primary를 `'N'`으로 내린다(단일 primary 보장)
  - `disable`: `item_status=DISABLED`, `enable`: `ENABLED`
  - `setPrimary`: 대상을 `Y`로 지정하고 같은 조합의 기존 primary를 해제
  - `resolve`: locale exact match → 같은 경로의 primary → 먼저 등록된 활성 라우트 순으로 해석하고 `CmsRouteResolveResult` 반환
  - `cnt_oid`가 없거나 tenant 불일치면 `DATA_NOT_FOUND`로 거부
- `CmsContentRepository`를 주입받아 콘텐츠 존재·tenant 검증과 해석 결과의 콘텐츠 조회를 수행한다.

### 단계 3: GraphQL·InterService·REST 계약 연결

- `CmsRouteGqlService`/`DefaultCmsRouteGqlService`에 `get`, `listByContent`, `primary`, `resolve`, `disable`, `enable`, `setPrimary`을 추가했다.
- `CmsRouteQueryGqlController`에 `getByTenant`, `listByContent`, `primary`, `resolve`를 연결했다.
  - `currentCompOid()`가 로그인 사용자의 tenant OID를 반환한다.
- `CmsRouteMutationGqlController`에 `disable`, `enable`, `setPrimary`를 연결했다.
  - `inputToDTO`가 클라이언트가 보낸 `compOid`를 로그인 사용자의 tenant OID로 **덮어쓴다**.
- `CmsContentInterService`/`DefaultCmsContentInterService`에 `resolveRoute(compOid, locale, path)` capability를 추가했다.
- persistence REST client/controller에 다음 endpoint를 쌍으로 추가했다.
  - `getByTenantCmsRoute`, `listByContentCmsRoute`, `listByPathCmsRoute`, `findByPathCmsRoute`, `findPrimaryCmsRoute`, `existsByPathCmsRoute`, `clearPrimaryCmsRoute`, `countPrimaryCmsRoute`
- CMS GraphQL schema(`cms.graphqls`)에 `CmsRoute` 타입, `CmsRouteInput`, `CmsRouteResolveResult`, `CmsRoutePageResult`, `CmsRouteQuery`, `CmsRouteMutation`을 추가하고 `Query.cmsRoute`/`Mutation.cmsRoute`를 연결했다.

### 단계 4: 테스트 및 검증

- `CmsRoutePathTest` 신규 작성. 18개 테스트.
  - 경로 정규화 매트릭스: `/` prefix, trim, trailing slash, 루트 유지, 연속 슬래시 축약, query/fragment 제거, 스킴 제거, `..` 제거, blank 거부, unicode raw form, 길이 초과
  - 로케일 정규화: 소문자·`_`→`-`, trim, blank 거부, invalid tag 거부, 길이 초과
- `DefaultCmsRouteServiceTest` 신규 작성. 34개 테스트.
  - 등록: 경로/로케일 정규화, primary 기본값 Y, invalid locale/blank path/too long path/tenant/content 누락 거부
  - 중복 경로: 동일 tenant+locale 거부, 다른 locale 허용, edit 시 자기 자신 제외, 다른 라우트와 충돌 거부, route/content 미존재 거부
  - 기본 라우트: 같은 content+locale의 기존 primary 해제, primary가 아닌 라우트 추가 시 기존 primary 유지, `setPrimary` 동작, `getPrimary` 로케일 정규화
  - 비활성화/활성화: `item_status` 변경, 미존재 거부
  - 해석: locale exact 우선, primary fallback, primary 없으면 먼저 등록된 것, locale 없이 해석, 해석 실패, 콘텐츠 미존재/삭제됨, tenant/경로 누락 거부
  - tenant 경계: `listByContent`/`get`의 tenant 스코프 전달
- `CmsRoutePersistenceTest` 신규 작성. 10개 테스트.
  - 동일 tenant+locale 중복 경로 DB UNIQUE 위반, 다른 locale/tenant 허용
  - `listByContent` tenant 스코프, `findByPath`/`listByPath` ENABLED 필터, `findPrimary`, `clearPrimary` 일괄 해제, `existsByPath` 자기 자신 제외, `get` 다른 tenant null
- `CmsRouteGqlControllerTest` 신규 작성. 7개 테스트.
  - query 4종·mutation 3종의 서버 소유 tenant 주입, mutation input의 클라이언트 tenant 무시
- `DefaultCmsContentInterServiceTest`를 수정하고 `resolveRoute` 위임 검증 1건을 추가했다. 2개 테스트.

### 문서 갱신

- `now-cms/GLOSSARY.md`에 §5.6 라우팅(Route) 절을 신설했다.
  - 5.6.1 경로 정규화 정책, 5.6.2 로케일 정책, 5.6.3 기본 라우트 규칙, 5.6.4 경로 해석 규칙, 5.6.5 경로 중복 차단
- §15 미결정 질문 4번(다국어 기본 route 해석)을 "해결됨(§5.6.3)"으로 갱신했다.

## 3. 변경 파일

| 영역 | 파일 |
| --- | --- |
| CMM | `CmsConst.java`, `CmsRoutePath.java`(신규), `CmsRouteResolveResult.java`(신규) |
| persistence | `CmsRouteRepository.java` |
| persistence-jpa | `CmsRouteEntity.java`, `CmsRouteJPARepository.java`, `CmsRouteJPAdapterRepository.java` |
| persistence-rest | `CmsRouteRestRepository.java` |
| persistence-rest-controller | `CmsRouteRestRepositoryController.java` |
| service | `CmsRouteService.java` |
| service-default | `DefaultCmsRouteService.java` |
| inter | `CmsContentInterService.java` |
| inter-default | `DefaultCmsContentInterService.java` |
| graphql | route service/default/controller, `cms.graphqls` |
| 문서 | `GLOSSARY.md`, 수행계획서, 구현계획서, 본 보고서 |

## 4. 검증 결과

### 4.1 컴파일

다음 13개 모듈 `compileJava` 성공:

`now-cms-cmm`, `now-cms-persistence`, `now-cms-persistence-jpa`, `now-cms-persistence-rest`, `now-cms-persistence-rest-controller`, `now-cms-service`, `now-cms-service-default`, `now-cms-inter`, `now-cms-inter-default`, `now-cms-graphql-service`, `now-cms-graphql-service-default`, `now-cms-graphql-service-default-controller`, `now-cms-webmvc-server`

### 4.2 테스트

| 테스트 클래스 | 결과 |
| --- | --- |
| `CmsRoutePathTest` | 18 tests 성공 |
| `DefaultCmsRouteServiceTest` | 34 tests 성공 |
| `DefaultCmsContentWorkflowTest` (#75 회귀) | 19 tests 성공 |
| `DefaultCmsContentServiceTest` (#74 회귀) | 7 tests 성공 |
| `CmsRoutePersistenceTest` | 10 tests 성공 |
| `CmsContentReviewPersistenceTest` (#75 회귀) | 3 tests 성공 |
| `CmsContentRevisionConstraintTest` (#74 회귀) | 2 tests 성공 |
| `CmsRouteGqlControllerTest` | 7 tests 성공 |
| `CmsContentReviewGqlControllerTest` (#75 회귀) | 3 tests 성공 |
| `DefaultCmsContentInterServiceTest` | 2 tests 성공 |
| **합계** | **105 tests 성공** (#76 신규 70개, 기존 회귀 35개) |

### 4.3 기타

- `git diff --check` — 통과
- `docs/db/dbml/cms.dbml` 변경 없음(기존 엔티티 기능 개발)
- GenTest 실행 없음
- `graphify update .` 완료

## 5. 남은 사항과 제약

- now-am 권한 resource/action 문자열이 아직 확정되지 않았다(#75와 동일). 이번 이슈는 서버 소유 tenant 주입 + tenant 경계 검증으로 대응했고, 권한 리소스 문자열 연동은 후속 보안 이슈에서 처리한다.
- 기본 라우트 단일성은 서비스 계층 트랜잭션 + row lock으로 보장한다. 실제 다중 인스턴스 동시 요청 스레드 테스트는 추가하지 않았다(#75와 동일한 제약).
- DBML의 `uq_now_cms_route_comp_locale_path` UNIQUE 제약은 `item_status`와 무관하게 경로 점유를 유지한다. 비활성 라우트를 재사용하려면 `TRASHED`/`DELETED` 전이 또는 재활성화가 필요하다. 이는 DBML 제약에서 파생되는 불가피한 제약이며 §5.6.5에 문서화했다.
- 부분 unique 인덱스(`primary_yn='Y'`만 대상)가 MySQL/H2에서 표준 지원되지 않아 DB 레벨 primary 단일성 제약은 두지 않았다.
- 경로 해석 API는 CMS 소유 콘텐츠(`now_cms_cnt`)를 대상으로 한다. 게시판(Board)·분류(Taxon) 경로 해석은 별도 이슈 범위다.
- CMS WebUI 라우트 관리 화면은 이슈 #83 범위다.
- 통합 서버의 GraphQL schema 수집 검증은 이슈 #84 범위다.
- 미리보기 토큰의 경로 scope 검증(§14 미결정 항목)은 별도 이슈다.

## 6. 승인 요청

단계 1~4의 구현과 검증 결과를 확인해 주세요. 승인하면 최종 결과보고서를 작성하고 오늘 할 일을 갱신하겠습니다. Git commit과 GitHub 이슈 종료는 최종 승인 후 별도 승인 절차로 수행합니다.
