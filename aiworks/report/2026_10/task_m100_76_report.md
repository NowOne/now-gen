# CMS 다국어 라우팅 구현 최종 결과보고서

## 1. 작업 식별

- GitHub 이슈: [#76](https://github.com/NowOne/now-msa/issues/76) `[CMS] 다국어 라우팅 구현`
- 브랜치: `local/task76`
- 마일스톤: `m100`
- 수행계획서: `aiworks/plans/2026_10/task_m100_76.md`
- 구현계획서: `aiworks/plans/2026_10/task_m100_76_impl.md`
- 단계별 완료보고서: `aiworks/working/2026_10/task_m100_76_stage1.md`

## 2. 목표와 결과

콘텐츠별 다국어 URL 라우팅과 기본 라우트 선택을 구현하는 것이 목표였다.

최종적으로 다음 동작을 구현했다.

1. `now_cms_route`의 생성/수정/비활성화/목록/상세 조회가 제공된다.
2. `cnt_locale`별 URL 매핑과 `primary_yn` 기본 라우트 관리가 일관되게 동작하며, 기본 라우트는 locale별 1건으로 유지된다.
3. 동일 테넌트/로케일에서 경로가 유일하다(서비스 사전 검사 + DB UNIQUE 이중 방어).
4. locale/path로 콘텐츠를 해석하는 조회 API가 구현되었다.
5. 경로 정규화, 끝 슬래시, URL 인코딩, trailing slash 정책이 확정되고 코드와 문서에 반영되었다.

## 3. 이슈 완료 조건 충족 여부

| 완료 조건 | 결과 | 근거 |
| --- | --- | --- |
| 동일 테넌트/로케일에서 경로가 유일하다 | 완료 | 서비스 사전 검사(`ALREADY_REGISTERED_VALUE`) + DB UNIQUE `uq_now_cms_route_comp_locale_path` 이중 방어. persistence 통합 테스트로 UNIQUE 위반 검증 |
| 기본 라우트 규칙과 다중 경로 조회가 일관된다 | 완료 | 기본 라우트는 `(comp_oid, cnt_oid, cnt_locale)`당 1건으로 단일성 보장. 해석 순서가 locale exact → primary → 먼저 등록된 활성 라우트로 통일됨 |
| 콘텐츠/로케일/경로 해석 API가 구현되고 검증된다 | 완료 | `resolve(compOid, locale, path)` → `CmsRouteResolveResult`. 서비스 테스트 8종 + GraphQL·InterService 연결 검증 |

## 4. 확정된 정책

### 4.1 경로 정규화

순서: trim → percent-encoding 해제 → query/fragment 제거 → 스킴·authority 제거 → `..` 제거 → `/` prefix 보장 → 연속 `/` 축약 → trailing slash 제거(루트 `/` 유지).

- 저장 형태는 **raw(인코딩 미적용)**. `/한글`과 `/%ED%95%9C%EA%B8%80`은 같은 경로로 취급한다.
- 최대 300자(DBML `cnt_path VARCHAR(300)`). 초과 시 `DATA_VALIDATE_ERROR`.
- 빈 경로는 루트로 정규화하지 않고 검증 오류로 거부한다.
- 인코딩은 URL 조합 시점에 수행(`UrlUtil.encodeURIComponent`).

### 4.2 로케일

- 소문자 BCP-47 language tag만 허용. `_` → `-` 정규화.
- 최대 10자(DBML `cnt_locale VARCHAR(10)`).

### 4.3 기본 라우트

- **locale별 1건**으로 해석(근거: DBML 인덱스 `idx_now_cms_route_comp_cnt_locale_primary`가 `(comp_oid, cnt_oid, cnt_locale, primary_yn)` 순서).
- 새 primary 지정 시 같은 조합의 기존 primary를 자동 `'N'`으로 내린다.
- DB 레벨 부분 unique는 MySQL/H2 표준 미지원으로 두지 않고, 서비스 트랜잭션 + row lock으로 단일성 보장.

### 4.4 경로 해석

1. 입력 정규화
2. locale exact match
3. 없으면 같은 경로의 `primary_yn='Y'` 라우트
4. 없으면 `item_status='ENABLED'` 라우트 중 먼저 등록된 것
5. 해석된 라우트의 콘텐츠 조회. 콘텐츠가 없거나 `DELETED`면 해석 실패

## 5. 주요 변경

### 5.1 CMM

- `CmsRoutePath`(신규): 경로·로케일 정규화 순수 유틸, 최대 길이 상수
- `CmsRouteResolveResult`(신규): route + content 해석 결과
- `CmsConst.RoutePrimary`: Y/N 상수와 `isValid`, `isPrimary`

### 5.2 Persistence

- `CmsRouteRepository`: tenant 범위 조회 SPI 8종
- `CmsRouteEntity`: DBML UNIQUE 제약 + INDEX 반영
- `CmsRouteJPARepository`: tenant 범위 쿼리 6종 + `clearPrimary` bulk update
- `CmsRouteJPAdapterRepository`: SPI 구현 8종
- `CmsRouteRestRepository` / `CmsRouteRestRepositoryController`: 조회·해석 endpoint 8쌍

### 5.3 Service

- `CmsRouteService`: 조회·해석·비활성화·활성화·primary 지정 operation
- `DefaultCmsRouteService`: 정규화·중복 차단·primary 관리·해석 규칙 구현

### 5.4 API

- GraphQL: `CmsRouteQuery`(getByTenant/listByContent/primary/resolve), `CmsRouteMutation`(disable/enable/setPrimary), `CmsRoute`·`CmsRouteInput`·`CmsRouteResolveResult`·`CmsRoutePageResult` 타입, `Query.cmsRoute`/`Mutation.cmsRoute` 연결
- GraphQL controller: tenant을 로그인 사용자 정보로 서버 소유 값 주입(클라이언트 입력 무시)
- InterService: `CmsContentInterService.resolveRoute(compOid, locale, path)`

### 5.5 문서

- `now-cms/GLOSSARY.md` §5.6 라우팅(Route) 절 신설(5.6.1~5.6.5)
- `now-cms/GLOSSARY.md` §15 미결정 질문 4번 해결 처리

## 6. 검증 결과

### 6.1 컴파일

`now-cms`의 cmm, persistence, persistence-jpa, persistence-rest, persistence-rest-controller, service, service-default, inter, inter-default, graphql-service, graphql-service-default, graphql-service-default-controller, webmvc-server 모듈 `compileJava` 성공.

### 6.2 테스트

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

검증 내용:

- 경로 정규화: prefix/trim/trailing slash/루트 유지/연속 슬래시/query·fragment/스킴/`..`/blank 거부/unicode raw/길이 초과
- 로케일 정규화: 소문자·`_`→`-`/trim/blank 거부/invalid tag/길이 초과
- 중복 경로: 동일 tenant+locale 거부, 다른 locale·tenant 허용, edit 자기 자신 제외, route·content 미존재 거부
- 기본 라우트: 같은 content+locale의 기존 primary 해제, primary 아닌 라우트 추가 시 기존 primary 유지, `setPrimary`, `getPrimary` 로케일 정규화
- 해석: locale exact 우선, primary fallback, primary 없으면 먼저 등록된 것, locale 없는 해석, 해석 실패, 콘텐츠 미존재/삭제됨
- 비활성화/활성화: `item_status` 변경 및 미존재 거부
- tenant 경계: `listByContent`/`get` 스코프 전달, persistence 쿼리 tenant 조건, GraphQL 서버 소유 tenant 주입
- DB 제약: 동일 tenant+locale 중복 UNIQUE 위반, 다른 locale·tenant 허용, `clearPrimary` 일괄 해제, `existsByPath` 자기 자신 제외

### 6.3 기타

- `git diff --check` 통과
- `docs/db/dbml/cms.dbml` 변경 없음(기존 엔티티 기능 개발)
- GenTest 실행 없음
- `graphify update .` 완료

## 7. 남은 범위와 후속 연결

1. now-am 권한 resource/action 문자열 확정 및 CMS 권한 연동: 후속 보안 이슈. 현재는 서버 소유 tenant 주입 + tenant 경계 검증으로 대응
2. 기본 라우트 단일성의 다중 인스턴스 실제 동시 요청 스레드 테스트: 현재 서비스 트랜잭션 + row lock + 검증 로직으로 구현, 별도 동시성 시나리오로 확장 가능
3. 게시판(Board)·분류(Taxon) 경로 해석: 별도 이슈
4. CMS WebUI 라우트 관리 화면: 이슈 #83
5. 통합 서버 GraphQL schema 수집 검증: 이슈 #84
6. 미리보기 토큰의 경로 scope 검증: 별도 이슈
7. 비활성 라우트의 경로 점유 해제 정책(물리 삭제 vs `TRASHED`): DBML UNIQUE 제약에서 파생되는 제약으로 §5.6.5에 문서화, 향후 정책 결정 필요

## 8. 최종 상태

- 이슈 #76 요구사항: 완료
- 소스/테스트 변경: 완료
- 관련 컴파일/테스트: 통과
- 단계별·최종 보고서: 작성 완료
- 오늘 할 일: 완료로 갱신
- Git commit: 작업지시자 승인 후 수행
- GitHub Issue 종료: 작업지시자 승인 후 수행
