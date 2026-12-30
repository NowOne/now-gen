# #112 Stage 1 완료보고서 — compOid 컬럼 제거 및 테넌트=스키마 원칙 재정립

작성일: 2026-11-13 / 브랜치: `devle/task112` / Issue: #112 / 마일스톤: m100
대응 계획서: `aiworks/plans/2026_11/task_m100_112.md`, `aiworks/plans/2026_11/task_m100_112_impl.md`

## 1. 수행 범위

작업지시자 지시(2026-11-12/13):

> now-corp, now-ct, now-login 이외의 모든 table에서 compOid 제거
> 테넌트 변경한 항상 schema 변경. 소스 수정 문서 변경

Stage 1 = 소스 정리(선행 작업분 포함 잔여 정리), Stage 2 = 문서 반영, Stage 3 = 검증·보고.

## 2. 변경 내용

### 2.1 DBML(`docs/db/dbml/`)

| 파일 | 변경 |
| --- | --- |
| `am/flm/hr/share/sync/cms.dbml` | 전 테이블 `comp_oid` 컬럼 제거, 인덱스·유니크 컬럼 목록에서 `comp_oid` 제거, 이력 1.2(2026-11-12) 추가 |
| `cms.dbml` | 인덱스·유니크 **이름**에서 `_comp_` 인픽스 제거(엔티티와 일치화): `uq_now_cms_route_locale_path`, `uq_now_cms_cnt_board_cnt_board` 등 28건 |
| `corp/ct/login.dbml` | 예외 유지. 이력에 "#112 예외 도메인" 명시 |

### 2.2 JPA·서비스·리포지토리

- am·cms·flm·hr·share·sync 엔티티의 `compOid` 필드 제거
- 리포지토리·서비스의 `compOid` 인자·`SearchParam` 조건·JPQL 조건 제거
- 공통 `AbstractTreeService` 의 미사용 `compOid` 오버로드 2종 삭제
- `AbstractBaseMutationGqlController.isCompOid()` 기본값 `false → true`: 예외 도메인(corp·ct·login)의 `comp_oid` NOT NULL 저장을 세션 회사로 채우기 위해 필요. 비예외 도메인에서는 저장 컬럼이 없어 무해
- CMS 서비스의 **회사 소유권 비교 제거**(라우트 `assertContentOwned` → `assertContentExists`): 같은 스키마 = 같은 회사이므로 회사 비교는 무의미
- CMS 콘텐츠 저장 필수값 검증에 `compOid` 누락 검증 추가 → `save()` NPE(리비전 저장 결과 null) 대신 `CmException(DATA_VALIDATE_ERROR)`

### 2.3 공통·리소스

- `now-cm-gen` sync GenTest `compOid` 정의 삭제
- H2 `db-schema.sql`(admin·corp) `now_hr_user.comp_oid` 삭제, `init-data.sql` 비예외 테이블 INSERT 의 `comp_oid` 컬럼·값 삭제(16개 구문)
- `db.query.common.xml` 의 `now_hr_user/now_hr_group.comp_oid` 참조 삭제
- flm `DefaultFlmFileService`·sync `SyncFlmDocumentSynchronizer` 의 `addColumn("compOid", …)` 삭제

### 2.4 GraphQL·UI

- GraphQL `compOid: String!` → `compOid: String` (am·hr·share)
- UI pagejs 의 compOid 고정 필터·초기값 제거
- `base/ui/cm/cm.cms.js` 의 compOid 조회 필터·입력값 제거, 회사 미선택 가드는 테넌트(스키마) 선택용으로 유지
- `minifyJS` 로 dist 번들 재생성(`nowjs.ui.min.js` 의 compOid 참조 0건)

### 2.5 코드 포맷

`palantirJavaFormat` 미적용 파일(cods 생성 산출물 포함) 모듈별 `spotlessApply` 반영. 신규 변경 파일은 없음(모두 기존 변경 파일).

## 3. 검증 결과

| 항목 | 명령 | 결과 |
| --- | --- | --- |
| 컴파일 | `./gradlew compileJava compileTestJava --continue` | 관련 모듈 성공. 실패는 `now-*-webmvc-server` 의 `DataFetcherExceptionResolverAdapter` 미존재(8개 모듈)·`now-cm-token-jwt` `JwtTokenGeneratorTest` 2건으로 **작업 시작 전과 동일한 기존 결함** |
| cms 테스트 | `:now-cms:now-cms-persistence-jpa:test :now-cms:now-cms-service-default:test :now-cms:now-cms-graphql-service-default-controller:test` | BUILD SUCCESSFUL (36/277/89건 통과) |
| flm·share·sync | `:now-flm:now-flm-service-default:test :now-share:now-share-service-default:test :now-sync:now-sync-persistence-jpa:test` | BUILD SUCCESSFUL |
| am·hr 회귀 | `:now-am:now-am-service-default:test :now-hr:now-hr-service-default:test` | 실패 62건 = **기준선(HEAD) 67건과 비교 신규 0건**, 5건은 해소 |
| 포맷 | `spotlessCheck` (변경 모듈 16개) | BUILD SUCCESSFUL |
| 잔여 참조 | `grep -rn 'comp_oid'` (소스·SQL·XML·DBML) | 예외 도메인(corp·ct·login)·레거시 `now_cm_code_*`·GenTest(예외)만 잔존 |
| UI | `node --test scripts/test-cms-page.cjs` | compOid 미전송 단언 통과. 잔여 4건은 본 작업 범위 밖(pagejs/info 기대값) |

## 4. 미검증·잔여 위험

- **스키마 전환·회사별 라우팅·운영 DB 잠금**은 검증 범위 밖(`multi-tenant.md` §10). 단일 스키마(H2 기본 스키마) 기준만 검증.
- `docs/specs/content-flow/*` NCF 명세는 여전히 `comp_oid` 를 전제한다. NCF 테이블이 DBML 에 없으므로 현행 무관하나, NCF 구현 시 `comp_oid` 미사용 규칙을 적용해야 한다.
- GraphQL·DTO 에 남은 `compOid` 는 호환 필드다. 소스 재생성(GenTest 기반) 시 GraphQL 에서 `compOid` 가 사라질 수 있다.
- `now-*-webmvc-server` 의 spring-graphql 컴파일 결함은 별도 이슈로 다뤄야 한다.

## 5. 다음 단계

Stage 2(문서)·Stage 3(최종 보고) 완료 후 작업지시자 최종 승인 요청 예정. push·merge·Issue 종료는 승인 범위 밖.
