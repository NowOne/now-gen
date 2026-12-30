# CMS 다국어 라우팅 구현 Stage 2 완료보고서

## 1. 작업 식별·승인 상태

- Issue: GitHub `NowOne/now-msa` [#100](https://github.com/NowOne/now-msa/issues/100) `[CMS] 다국어 라우팅 구현` · 마일스톤 `V1.0.0`(플랫폼 번호 2, 문서 식별자 `m100`)
- 작업 브랜치: `local/task100` (기준 `c0b0aa424` = `devel` = `origin/devel`)
- Stage: **2 / 4** — 등록·수정·비활성화·기본 라우트 단일성·중복 차단
- 승인 상태: 구현계획서 v1 APPROVED · Stage 2 소스 수정·커밋 허용 범위 **APPROVED**(2026-11-08, `계획서 그대로 허용`)
  - 허용 파일 9개 · 허용 명령 3개(+ 회귀 1개) · 커밋 1건. **범위 밖 파일 변경 0건.**
- 직전 Stage: Stage 1 **APPROVED**(2026-11-08, 커밋 `1587a9a41`)
- 본 Stage 진행 중 **설계 정정 2건**(아래 §4)을 승인 범위 안에서 확정했다.

## 2. Stage 목표

1. `now_cms_route` 저장 경로에 §5.6.2(로케일) · §5.6.3(`primary_yn`) · §5.6.5(중복 차단) 규칙을 적용한다.
2. `primary_yn` 을 `(comp_oid, cnt_oid, cnt_locale)` 조합당 1건으로 보장하고, **동시 요청에서도 1건만 남는다**는 수락 조건 7을 실제로 입증한다.
3. 경로 중복을 서비스 사전 검사 + DB UNIQUE 로 이중 방어하고, DB 위반을 `ALREADY_REGISTERED_VALUE` 로 변환한다.
4. 비활성화(`disable`)·재활성화(`enable`) 를 제공하고 경로 점유를 유지한다.
5. 목록 조회의 상태 범위를 `ENABLED`/`DISABLED` 로 일관되게 제한한다(확정 (아)).

## 3. 변경 내용

### 3.1 서비스 SPI — `CmsRouteService`

```java
CmsRoute.DTO disable(String compOid, String oid);
CmsRoute.DTO enable(String compOid, String oid);
```
- `resolve` 는 **Stage 3** 으로 옮겼다(반환 타입 `CmsRoute.ResolveResult` 가 Stage 3 생성물이라 Stage 2 에서 컴파일 불가 — 구현계획서 §1.2 정정).

### 3.2 영속성 SPI — `CmsRouteRepository`

```java
CmsRoute.DTO findByPath(String compOid, String cntLocale, String cntPath);
CmsRoute.DTO findByOidForUpdate(String oid);
List<CmsRoute.DTO> findByCompOidAndCntOidAndCntLocaleForUpdate(String compOid, String cntOid, String cntLocale);
```
- `findByCompOidAndCntPath` 는 Stage 2 에서 쓰이지 않으므로 **만들지 않았다**(Stage 3 해석 단계에서 추가).
- JPA 구현(`CmsRouteJPARepository`): `findByCompOidAndCntLocaleAndCntPath`(상태 무관 경로 점유 조회), `findByOidForUpdate`(`@Lock(PESSIMISTIC_WRITE)`), `findByCompOidAndCntOidAndCntLocaleForUpdate`(`@Lock(PESSIMISTIC_WRITE)` + `order by r.oid asc`).

### 3.3 `DefaultCmsRouteService` — 저장 규칙

| 경로 | 동작 |
| --- | --- |
| `add` | 필수 입력(`compOid`·`cntOid`) → 정규화(경로·로케일) → `primaryYn` 미지정 시 **`'N'`** → 콘텐츠 행 잠금 → 경로 점유 중복 검사 → 기존 primary 강등 → 저장 → 이벤트(ADD) |
| `edit` | 소유권 확인 → `primaryYn` 미지정 시 기존 값 유지 → 정규화 → 콘텐츠 행 잠금 → **자기 자신은 제외한** 경로 중복 검사 → 기존 primary 강등 → 저장 → 이벤트(EDIT) |
| `disable` / `enable` | 라우트 행 잠금 → 소유권·콘텐츠 정합 확인 → 상태 전이 허용 확인 → 멱등 처리 → `itemStatus` 갱신 → 이벤트(EDIT, `beforeItemStatus`/`afterItemStatus` 담음) |
| `remove` | 기존 흐름 유지(미변경) |

- **잠금 순서**: 항상 **콘텐츠 행 → 라우트 행**. 콘텐츠 행은 `CmsContentRepository.getForUpdate(cntOid)`(기존 SPI 재사용)로 잠근다.
- **강등(demote)**: `primaryYn='Y'` 로 저장·변경할 때만, 동일 `(comp_oid, cnt_oid, cnt_locale)` 의 다른 `'Y'` 행을 `'N'` 으로 내린다(조합 행은 `oid` 오름차순 잠금 조회).
- **경합 정리 보조 장치**: 저장 후 재조회로 `'Y'` 가 2건 이상이면 현재 행만 `'Y'` 로 남긴다. 단, 이 장치는 **상대 트랜잭션의 미커밋 행을 볼 수 없으므로 단일성 보장의 근거가 아니다.** 근거는 저장 전 콘텐츠 행 잠금의 직렬화이며, 이 한계를 코드 주석에 명시했다.
- **새 의존성**: `CmsContentRepository` 를 생성자 주입으로 추가했다(필드명 `cmsContentRepository`). `now-cms-service-default` 는 이미 `api project(":now-cms:now-cms-persistence")` 를 참조하므로 **모듈 의존성 변경은 없다.**

### 3.4 `CmsRouteGuard` — 상태 전이 검증 추가

`assertStatusChangeAllowed(String itemStatus)` 추가. `TRASHED`/`DELETED` 면 `INVALID_STATUS` + `{"itemStatus"}` 로 거부한다. 가드는 Repository 를 참조하지 않는다.

### 3.5 `CmsRouteJPAdapterRepository` — 제약 검증·목록 상태 범위

1. **DB UNIQUE 즉시 검증 + 예외 변환**: `add`/`edit` 에서 저장 후 `flush()` 를 유발해 제약을 트랜잭션 반환 전에 검증하고, `DataIntegrityViolationException` 의 원인 메시지에 `uq_now_cms_route_comp_locale_path` 가 포함될 때만 `ALREADY_REGISTERED_VALUE` + `{"cntPath"}` 로 변환한다. **다른 무결성 오류는 보존**하며, 변환은 route 어댑터 저장 경로 **한정**이다(공통 `AbstractJPAAdapter`·타 서비스 코드 미변경).
2. **목록 상태 범위 일관 적용**: `getSpecification` 을 재정의해 `itemStatus in ('ENABLED','DISABLED')` 조건을 SQL 레벨에 추가했다. `getCountSpecification` 은 기본 구현이 `getSpecification` 을 위임하므로 `count(searchParam)` 이 자동으로 같은 조건을 쓰고, `count(null)`·`countAll()` 은 `countAllEntity` 재정의로 동일 조건을 적용한다. **후처리 필터링이 아니므로 N+1 이 없고, `list`·`listWithPage`·`count`·`countAll` 이 모두 일관된다.**
3. 생성자 파라미터명을 `jpaRepository` → `cmsRouteJPARepository` 로 바꿨다(AGENTS.md 생성자 주입 네이밍 규칙).

## 4. 설계 정정 2건 (승인 범위 안에서 확정)

### 4.1 D8 정정 — primary 단일성 직렬화 앵커

- **문제(에스컬레이션으로 발견)**: 승인된 D8("조합 라우트 행을 `PESSIMISTIC_WRITE` 로 잠그고 저장 후 재조회")만으로는 **기존 행이 없는 조합**에서 단일 `'Y'` 를 보장할 수 없다. 경쟁 트랜잭션의 미커밋 행은 보이지 않으므로 두 건이 모두 `'Y'` 로 커밋될 수 있다 → **승인된 수락 조건 7 미달**.
- **결정**: 직렬화 앵커를 **항상 존재하는 콘텐츠 행**으로 바꾼다. `CmsContentRepository.getForUpdate(cntOid)` 재사용(신규 SPI 없음), 잠금 순서 **콘텐츠 → 라우트** 고정(데드락 방지). `DefaultCmsContentService` 도 콘텐츠 행을 먼저 잠그므로 순서가 일관된다.
- **영향**: 신규 파일 0 · DBML 변경 0 · 공개 API 변경 0. Stage 2 허용 범위 안에서 구현된다.

### 4.2 파생 규칙 2건 (D8 정정의 불가피한 결과)

| 규칙 | 동작 | 근거 |
| --- | --- | --- |
| 라우트는 존재하는 콘텐츠만 참조 | 콘텐츠가 없으면 `DATA_NOT_FOUND` | 잠금 앵커가 반드시 존재해야 한다 + DBML FK `now_cms_route.cnt_oid → now_cms_cnt.oid` 정합 |
| 라우트·콘텐츠 회사 정합 | 콘텐츠의 `compOid` 가 다르면 `ACCESS_DENIED` + `{"compOid"}` | 타 회사 콘텐츠에 라우트를 묶는 것을 차단 |

- **두 규칙은 승인된 D8 정정의 파생 결과이며, 구현계획서·수행계획서에 D8-1 로 기록**했다. Stage 2 승인 요청에 명시해 함께 승인받는다.

## 5. 구현계획서 대비 조정 사항

1. `resolve` SPI 를 Stage 3 으로 이동(§3.1).
2. `findByCompOidAndCntPath` SPI 를 Stage 3 으로 이동(Stage 2 미사용).
3. `graphify update .` 실행을 Stage 2 에 포함했다(AGENTS.md §9 "소스 변경 후 실행" 우선). `graphify-out/` 은 `.gitignore` 53행으로 **비추적**이므로 커밋 대상이 아니다.
4. `disable`/`enable` 은 콘텐츠 행을 잠그지 않고 **라우트 행만** 잠근다. 콘텐츠는 일반 조회(`get`)로 확인하여 잠금 순서 역전(라우트 → 콘텐츠)을 피했다. primary 를 바꾸지 않으므로 콘텐츠 직렬화는 불필요하다.

## 6. 검증 결과

Orchestrator 가 **직접 재실행**해 확인한 값이다.

| # | 명령 | 종료 코드 | 결과 |
| --- | --- | --- | --- |
| 1 | `./gradlew :now-cms:now-cms-service-default:test --tests "com.nowone.cms.service.impl.DefaultCmsRouteServiceTest" --tests "com.nowone.cms.service.impl.CmsRouteConcurrencyIntegrationTest"` | `0` | **11건 통과 · 실패 0** (`DefaultCmsRouteServiceTest` 7 + `CmsRouteConcurrencyIntegrationTest` 4) |
| 2 | `./gradlew :now-cms:now-cms-persistence-jpa:test --tests "com.nowone.cms.persistence.jpa.CmsRouteConstraintTest"` | `0` | **4건 통과 · 실패 0** |
| 3 | `./gradlew :now-cms:now-cms-service:compileJava :now-cms:now-cms-persistence:compileJava :now-cms:now-cms-persistence-jpa:compileJava :now-cms:now-cms-service-default:compileJava` | `0` | 컴파일 성공 |
| 4 (회귀) | `./gradlew :now-cms:now-cms-cmm:test :now-cms:now-cms-service-default:test :now-cms:now-cms-persistence-jpa:test` | `0` | cmm **16건** · service-default **83건** · persistence-jpa **21건** = **120건 통과 · 실패 0** |
| 5 | `graphify update .` | `0` | 44,755 노드 · 107,110 엣지 · 3,616 communities · 3,517 파일 (85% EXTRACTED). `graphify-out/graph.json`(70.6MB)·`GRAPH_REPORT.md` 갱신 확인. **비추적 파일이라 커밋 대상 아님** |

- JUnit XML `tests`/`failures`/`errors` 속성으로 건수를 직접 확인했다.
- **미실행**: `:now-cm:now-cm-gen:test` 전체 · 루트 `build`/`test` · `spotlessApply` · `:now-mvc-server:now-admin-mvc-server:test` · GenTest 재실행 · push·merge·Issue 종료.
- Graphify 경고(무결성 검산·부분 추출): 그래프 보고서 기준 `.graphqls` 160개 등 **521개 파일이 그래프에 미포함**이다. SDL 계약 검증은 그래프가 아니라 SDL 텍스트·스키마 테스트로 수행해야 한다.

### 동시성 검증의 실제 내용 (수락 조건 7 의 근거)

`CmsRouteConcurrencyIntegrationTest` 는 실제 H2 + 실제 JPAdapter + 실제 서비스를 **2개 스레드 + `CyclicBarrier`** 로 경합시킨다.

| 테스트 | 검증 사실 |
| --- | --- |
| 빈 조합의 동시 `'Y'` 등록 2건 | 두 건 **모두 성공**하되(경로가 다름) **최종 `'Y'` 는 1건**, 전체 행은 2건 |
| 동일 경로의 동시 등록 2건 | **1건만 성공**, 나머지는 `ALREADY_REGISTERED_VALUE` |
| 콘텐츠가 없을 때 등록 | `DATA_NOT_FOUND` |
| 다른 회사 콘텐츠로 등록 | `ACCESS_DENIED` |

- 즉 **콘텐츠 행 잠금이 빈 조합의 경쟁까지 직렬화**함을 실제로 입증했다. H2 의 잠금·제약 동작이 운영 DB 와 동일하다고 단정하지 않는다(테스트 주석에 명시).

## 7. 변경 파일

| 구분 | 파일 | 상태 |
| --- | --- | --- |
| 수정 | `now-cms/now-cms-service/src/main/java/com/nowone/cms/service/CmsRouteService.java` | `disable`·`enable` 추가 |
| 수정 | `now-cms/now-cms-service-default/src/main/java/com/nowone/cms/service/impl/DefaultCmsRouteService.java` | 저장 규칙·잠금·강등·비활성화 |
| 수정 | `now-cms/now-cms-service-default/src/main/java/com/nowone/cms/service/util/CmsRouteGuard.java` | `assertStatusChangeAllowed` 추가 |
| 수정 | `now-cms/now-cms-persistence/src/main/java/com/nowone/cms/persistence/CmsRouteRepository.java` | SPI 3건 |
| 수정 | `now-cms/now-cms-persistence-jpa/src/main/java/com/nowone/cms/persistence/jpa/repository/CmsRouteJPARepository.java` | 조회·잠금 쿼리 |
| 수정 | `now-cms/now-cms-persistence-jpa/src/main/java/com/nowone/cms/persistence/jpa/CmsRouteJPAdapterRepository.java` | UNIQUE 변환·목록 상태 범위·네이밍 |
| 신규 | `now-cms/now-cms-service-default/src/test/java/com/nowone/cms/service/impl/DefaultCmsRouteServiceTest.java` | 7건 |
| 신규 | `now-cms/now-cms-persistence-jpa/src/test/java/com/nowone/cms/persistence/jpa/CmsRouteConstraintTest.java` | 4건 |
| 신규 | `now-cms/now-cms-service-default/src/test/java/com/nowone/cms/service/impl/CmsRouteConcurrencyIntegrationTest.java` | 4건 |
| 문서 | `aiworks/plans/2026_11/task_m100_100.md` · `aiworks/plans/2026_11/task_m100_100_impl.md` | D8 정정·D8-1 기록(Orchestrator) |
| 문서 | `aiworks/working/2026_11/task_m100_100_stage2.md` | 본 보고서 |

- 커밋: `feat(cms): #100 Stage 2 라우트 저장 규칙·기본 라우트 단일성·중복 차단 구현` (허용 9개 소스 파일 + 정정된 계획 문서 2개 + 본 보고서)

## 8. 위험·미해결 사항

1. **DB UNIQUE 위반 판별이 예외 메시지 기반이다.** 제약 이름 `uq_now_cms_route_comp_locale_path` 가 메시지에 포함될 때만 `ALREADY_REGISTERED_VALUE` 로 변환한다. DB 나 드라이버가 다른 형식으로 제약명을 표기하면 변환이 일어나지 않고 원래 예외가 전파된다. **운영 DB(MySQL)에서의 실제 메시지 형태를 Stage 4 이후 운영 검증에서 확인할 것.**
2. **`edit` 는 라우트 행을 잠그지 않는다.** 동시 수정은 마지막 쓰기가 이긴다. `disable`/`enable` 은 라우트 행을 잠근다. 승인 범위 밖의 판단이며 Stage 3 해석 단계에서 필요하면 다룬다.
3. **`edit` 로 `cntOid` 를 바꾸면 이전 콘텐츠 행은 잠기지 않는다.** 새 콘텐츠 행만 잠근다. 콘텐츠 간 이동의 동시성 보장은 별도 과제로 남긴다.
4. **운영 DB 의 실제 잠금 동작은 미검증이다.** H2 에서 입증한 것은 H2 의 동작이다. MySQL InnoDB 차이(갭 락, 격리 수준)는 운영 검증 대상이다.
5. **운영 DB collation 미확인**(확정 (마) 관련) — 대소문자만 다른 경로의 중복 판정 여부는 운영 스키마 collation에 좌우된다.
6. **Graphify 가 `.graphqls` 160개를 그래프에 포함하지 못한다.** SDL 계약은 그래프 기반 탐색으로 검증할 수 없다.
7. **관리자 서버 스키마 테스트 기준선**은 Stage 4 에서 재확인한다.

## 9. Skill Router 결과

| Workflow 단계 | 선택된 Skill | 선택 이유 | 상태 |
| --- | --- | --- | --- |
| STAGE_2 | `java-coding-standards` | 명시적 타입·JavaDoc·Palantir 포맷(허용 9개 파일만 포맷) | 적용 완료 |
| STAGE_2 | `tdd` | 저장 규칙·중복·primary 단일성·동시성을 테스트로 고정(신규 15건) | 적용 완료 |
| STAGE_2 | `diagnosing-bugs` | 초기 컴파일 상수 오류·`count(null)` 상태 필터 누락의 원인 진단과 재검증 | 적용 완료(수정 2건) |
| STAGE_2 | `hyper-waterfall` | 허용 범위 준수·검증 증거 기록·단계 보고 | 적용 완료 |
| — | `code-review` · `simplify` | Stage 3 이후 후보 | 미실행 |

- Router 출력은 제안이며 승인 증거가 아니다. 누락 Skill 없음.

## 10. 다음 단계 진입 조건

Stage 3(경로 해석 + 공개 계약)로 진입하려면 **Stage 2 승인이 필요**하다. Stage 3 는 아래를 포함한다.

- `CmsRoute.ResolveResult`(cmm) 신규 + `CmsRouteService.resolve(compOid, locale, path)` **선언·구현**(Stage 2 에서 SPI 를 뺀 이유)
- 해석 순서: 정규화 → locale 지정 시 exact match → 없으면 `primary_yn='Y'` 우선 → 없으면 `ENABLED` 중 먼저 등록된 것. `item_status='ENABLED'` 인 라우트만 사용.
- 해석된 route 의 `cnt_oid` 로 `CmsContentService.getLiveContent` 호출(확정 (나): live 리비전). 콘텐츠가 없거나 `DELETED` 면 해석 실패.
- `CmsRouteInterService`(now-cms-inter) 신규 + `now-cms-inter-default` 구현(확정 (다): 해석 결과 전체 노출)
- GraphQL: `cms.route.graphqls` 에 `CmsRouteResolveResult` 타입 · `CmsRouteQuery.resolve` · `CmsRouteMutation.disable`/`enable` 추가 + 컨트롤러 매핑
- `cms.route.gql.query.js` 에 해석 쿼리·비활성화/재활성화 mutation 등록(`dist/` 재생성 금지)

## 11. 이번 Stage 결과 및 요청할 승인

- **수행**: Stage 2 허용 범위(소스 9개 파일) 안에서 저장 규칙·기본 라우트 단일성·중복 차단·비활성화/재활성화·목록 상태 범위를 구현하고 신규 테스트 15건을 추가했다.
- **검증**: 5개 명령(허용 3개 + 회귀 1개 + graphify 1개) 전부 종료 코드 0. 신규 테스트 **15건 통과**, 3모듈 회귀 **120건 통과**, 실패 0.
- **설계 정정**: D8(직렬화 앵커 → 콘텐츠 행) + 파생 규칙 2건(콘텐츠 존재 필수·회사 정합)을 확정했다(§4). **신규 파일·DBML·공개 API 변경 없음.**
- **미실행**: GenTest 실행, 루트 `build`/`test`, `spotlessApply`, 관리자 서버 테스트, push·merge·Issue 종료.
- **현재 상태**: `STAGE_REVIEW_PENDING` (stage 2/4). `current_stage` 승인 `PENDING`.

### 요청할 승인

1. **Stage 2 결과 승인** — §3 변경 내용·§4 설계 정정 2건·§6 검증 결과·§8 위험을 검토해 승인해 주신다.
2. **승인 범위 밖 파생 규칙 2건 승인** — ① 라우트는 존재하는 콘텐츠만 참조(`DATA_NOT_FOUND`) ② 라우트·콘텐츠 회사 정합(`ACCESS_DENIED`). D8 정정의 불가피한 결과이며 Stage 2 안에서 구현되었다.
3. **Stage 3 소스 수정·커밋 허용 범위 지정** — 기본안: 구현계획서 `aiworks/plans/2026_11/task_m100_100_impl.md` Stage 3 표 그대로(허용 파일 11개 · 커밋 1건).
4. **미승인 사항 유지** — push·merge·PR·태그·Issue 종료·`now-cm-webui` `dist/` 반영은 별도 승인 대상이며 이번 승인 범위에 포함되지 않는다.
