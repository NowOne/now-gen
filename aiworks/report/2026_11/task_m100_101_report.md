# CMS 예약 발행·발행 이벤트 워커 구현 최종 결과보고서

## 1. 작업 개요

- Provider / 프로젝트 / Issue: `github` / `NowOne/now-msa` / [#101](https://github.com/NowOne/now-msa/issues/101)
- Issue 제목: `[CMS] 예약 발행·발행 이벤트 워커 구현` (선행 #99 · 후속 #108)
- 마일스톤: `m100` / 작업 브랜치: `local/task101` (기준 `dcc6c084f` = `devel` = `origin/devel`)
- 수행계획: `aiworks/plans/2026_11/task_m100_101.md` v1 · 구현계획: `aiworks/plans/2026_11/task_m100_101_impl.md` v1
- 실행 모드: **BATCH**(Stage 1~4 사전 일괄 승인) · 작업 유형/위험도: `NEW_FEATURE` + `ARCHITECTURE` + `TEST` + `DOCUMENTATION` / **HIGH** · Task Tiering: **Full Task**

## 2. 결과 요약

`now_cms_cnt_pub_evt` 테이블 위에 **예약 발행 규칙 계층**과 **발행 이벤트 워커**를 구현했다.

1. 상태 전이 맵(`CmsConst.PubStatus`)을 단일 SSOT로 쓰는 **수동 operation 5종**(`schedule`·`publishNow`·`cancel`·`unpublish`·`requeue`) 구현
2. `@Scheduled` 기반 **워커**가 due 후보를 row lock 으로 선점(`SCHEDULED → RUNNING`)하고 **건별 독립 트랜잭션**으로 발행·실패를 격리
3. 발행 성공 시 `now_cms_cnt.live_rev_oid`·`cnt_status` 갱신과 이벤트 `PUBLISHED` 전이를 **같은 트랜잭션**에서 처리
4. GraphQL **공개 계약 5종**과 UI gql 등록 추가

| Stage | 내용 | 커밋 |
| --- | --- | --- |
| 1 | 기준선 산출 + 발행 이벤트 규칙 계층(가드·operation 5종·선점 조회·엔티티 제약) | `1be367bba` |
| 2 | 발행 이벤트 워커(선점·건별 트랜잭션·테넌트 컨텍스트) | `8973ba8b4` |
| 3 | 공개 계약(GraphQL 5 operation·SDL·UI 등록) | `043e8c962` |
| 4 | 회귀 검증 · GLOSSARY §5.3.6 현행화 · 최종 결과보고서 | (본 커밋) |

## 3. 검증 결과

| 시점 | 명령 | 결과 |
| --- | --- | --- |
| 착수 | now-cms 5모듈 회귀 | **173 tests / failures 0 / errors 0** (기준선) |
| Stage 1 | 신규 4개 테스트 + 회귀 | 신규 14건 통과, 회귀 **187 / 0** |
| Stage 2 | 워커 통합 테스트 + 회귀 | 신규 8건 통과, 회귀 **195 / 0** |
| Stage 3 | GraphQL 컨트롤러 테스트 + 회귀 | 신규 10건 통과, 회귀 **205 / 0** |
| Stage 4 | now-cms 5모듈 회귀 | **205 tests / failures 0 / errors 0** — **오케스트레이터가 각 회귀를 독립 재실행으로 확인** |

- 검증 명령 접두사(환경 확정): `JAVA_HOME=C:\dev\jdk\jdk25` · `GRADLE_USER_HOME=C:\gh2` · `-I fix-agent.init.gradle` · `--offline --no-daemon` · `jvmargs -Xmx640m` (구현계획 §4)
- 모듈별 최종: cmm 18 · persistence-jpa 27 · service-default 114 · graphql-controller 36 · inter-default 10

### 미실행 검증

| 항목 | 사유 |
| --- | --- |
| `spotlessCheck` / `spotlessApply` (palantirJavaFormat 2.100.0) | **수행 완료(2026-11-08)**. 포매터 jar 를 캐시에서 확보한 뒤 **저장소 전체 `spotlessCheck` = BUILD SUCCESSFUL**(포맷 게이트 통과). 작업지시자가 push 한 `786bfbea6 formatter 적용` 이 포맷 기준을 충족 |
| `:now-mvc-server:now-admin-mvc-server:test` | **수행 완료(2026-11-08)**. `now-cm-webui` 의 minify 태스크(`minifyJsBase`/`minifyJsLocales`/`minifyJsInfos`/`minifyJsUI`/`minifyJS`)를 **제외**해 `dist/` 재생성을 방지한 상태에서 `CmsGraphqlSchemaTest` 4건 실행 → 3건 통과(`cmsSchema_shouldAssembleFromPerEntityFiles` · `webuiQueries_shouldValidateAgainstCmsSchema` · `cmsSchema_shouldDeclareRootEntries`), 1건 실패. 실패 원인은 **#101 범위 밖** operation 부재(`setPrimary` = #100/#102, `connect`/`unlink`/`reorder`/`listTree` = #102, `issue`/`revoke` = #105, `retry` = #106). **#101 의 5개 operation(`schedule`/`publishNow`/`cancel`/`unpublish`/`requeue`)은 병합 스키마에 모두 존재** 확인. `git status` 깨끗함(dist 무변경) |
| `graphify update .` | Graphify 미설치(명령·`graphify-out/` 모두 없음) |
| `:now-cm:now-cm-gen:test`, 루트 `build`/`test` | 소스 덮어씀 금지(`source-generation-workflow.md`) |

## 4. 수락 조건(AC1~AC20) 충족 현황

| AC | 충족 | 근거 |
| --- | --- | --- |
| AC1 `schedule` 상태·키·retry_count | ✅ | `SCHEDULED` + `cntOid:scheduledTime`(`cntOid:immediate`) + `retry_count=0` |
| AC2 중복 예약 수렴 | ✅ | 사전 검사 + DB UNIQUE → `DUPLICATE_SCHEDULE` (H2 제약 테스트) |
| AC3 `publishNow` 허용 상태 | ✅ | `SCHEDULED`/`FAILED`만, 그 외 `INVALID_STATUS` |
| AC4 `cancel` | ✅ | `SCHEDULED → CANCELED`만, `RUNNING` 거부 |
| AC5 `unpublish` | ✅ | `PUBLISHED → UNPUBLISHED`, `now_cms_cnt` 미변경 |
| AC6 `requeue` | ✅ | `FAILED → SCHEDULED`, `retry_count` +1, 실패 정보 초기화 |
| AC7 전이 맵 외 거부 | ✅ | 모든 전이가 `CmsConst.PubStatus.isAllowedTransition` 통과 필수 |
| AC8 발행 원자성 | ✅ | `publishClaimed` 한 트랜잭션(테스트로 롤백 검증) |
| AC9 `REVIEW` 전이만 | ✅ | 아니면 `CONTENT_STATUS_INVALID` |
| AC10 콘텐츠·리비전 부재 | ✅ | `CONTENT_NOT_FOUND` / `REVISION_NOT_FOUND` |
| AC11 due 후보만 처리 | ✅ | `SCHEDULED` + (`scheduled_time <= now` 또는 null) |
| AC12 원자적 선점 | ✅ | `PESSIMISTIC_WRITE` + `SCHEDULED → RUNNING` |
| AC13 중복 발행 0건 | ✅(H2 재현) | 두 워커 동시 실행 시 발행 1회. **운영 DB 잠금 동작은 미검증** |
| AC14 건별 실패 격리 | ✅ | 실패 기록이 독립 트랜잭션, 배치 중단 없음 |
| AC15 `retry_count` 불변 | ✅ | 워커 실패 경로에서 미증가 |
| AC16 비활성 시 미동작 | ✅ | 기본 `enabled=false` |
| AC17 회사 격리·폴백 금지 | ✅ | `comp-oids` 외 미처리, 회사 단위 컨텍스트 바인딩, 폴백 없음 |
| AC18 GraphQL 5 operation | ✅ | SDL·서비스·컨트롤러·UI 등록, 오류 경로 검증 |
| AC19 UNIQUE·인덱스 생성 | ✅ | H2 스키마 검증 |
| AC20 회귀 기준선 초과 실패 0 | ✅ | 205 tests / 0 failures |

## 5. 구현 요약 (API 계약)

```java
// 서비스
CmsContentPubEvent.DTO schedule(String compOid, String cntOid, Long scheduledTime);
CmsContentPubEvent.DTO publishNow(String compOid, String oid);
CmsContentPubEvent.DTO cancel(String compOid, String oid);
CmsContentPubEvent.DTO unpublish(String compOid, String oid);
CmsContentPubEvent.DTO requeue(String compOid, String oid);
void processDue(String compOid, int limit);          // 워커 진입 계약 (비트랜잭션)
boolean claimDue(String compOid, String oid);        // 선점 (REQUIRES_NEW)
CmsContentPubEvent.DTO publishClaimed(String compOid, String oid); // 발행 (REQUIRES_NEW)
CmsContentPubEvent.DTO failDue(String compOid, String oid, String errorCode, String errorMessage);

// persistence
List<CmsContentPubEvent.DTO> findDue(String compOid, long now, int limit);
CmsContentPubEvent.DTO findByCntOidAndSchedKey(String cntOid, String schedKey);
CmsContentPubEvent.DTO getForUpdate(String oid);

// GraphQL mutation
schedule(cntOid: String!, scheduledTime: Long) / publishNow(oid: String!) / cancel(oid: String!)
unpublish(oid: String!) / requeue(oid: String!)  → CmsContentPubEvent
```

- DBML(`docs/db/dbml/cms.dbml`) **무변경**. 엔티티에 `uq_now_cms_cnt_pub_evt_cnt_oid_sched_key` UNIQUE + index 2건을 반영(소스 수준, 운영 DDL 아님).
- `now-cms/GLOSSARY.md` §5.3.6 신규 — 구현 기준 정리. 규칙 본문(§5.3~§5.3.5)은 변경하지 않았다.

## 6. 승인 기록 (자동 승인 / 직접 승인 구분)

| 대상 | 승인 종류 | 출처 |
| --- | --- | --- |
| 수행계획 v1 | 직접 승인 | 사용자 `승인` (2026-11-08) |
| Batch 사전 일괄 승인(Stage 1~4) | 직접 승인 | 사용자 `batch 모드로 승인 (권장)` (2026-11-08) |
| Stage 1~4 | **자동 승인** | 사전 일괄 승인(계획서 v1 §5) |
| 최종 승인 · 통합(merge/push) · Issue 종료 | **미승인** | 사용자 승인 대기 |

## 7. 잔여 위험·미해결 (후속 이슈 이월)

| # | 항목 | 권고 |
| --- | --- | --- |
| R1 | ~~Issue 본문 미확보~~ → **2026-11-08 `gh` 설치 후 확보**(Issue #101 본문·Milestone `V1.0.0`·라벨 `feature`/`요구사항`/`CMS`·담당 `NowOne` 확인). 본문 요구사항(상태 축·멱등·`sched_key` 중복 방지·실패 기록·원자 갱신·검증 항목)과 구현을 대조해 **수정 없이 충족** 확인 | Issue 본문 확보로 해소 |
| R2 | **멀티테넌트 실제 동작은 검증 범위에서 제외**(작업지시자 결정 2026-11-08: 앞으로는 단일 인스턴스·단일 스키마인 것처럼 검증). 회사→스키마 라우팅·운영 DB 잠금 동작은 미검증이며, 멀티테넌트 Hibernate 설정 결함(`multi_tenant_connection_provider` 오지정 등)은 `aiworks/tech/multi_tenant_hibernate_config_issue.md` 에 **기록만** 남기고 실제 수정은 별도 이슈로 분리한다 | #108 운영 검증 대상 |
| R3 | **운영 DB 잠금 동작 미검증** — 중복 발행 0건은 H2 로만 입증 | #108 운영 검증(병렬 워커 2实例) 필요 |
| R4 | **Spring GraphQL 자동 resolver 바인딩 미검증** — 컨트롤러 매핑만 선례 구조로 작성, 관리자 서버 부팅 미실행 | 관리자 서버 기동 검증(#108) |
| R5 | `spotless` 형식 게이트 미검증(포매터 jar 부재) | **해소**: 포매터 jar 확보 후 저장소 전체 `spotlessCheck` BUILD SUCCESSFUL |
| R11 | Spring GraphQL 자동 resolver 바인딩 미검증 | **해소**: 관리자 서버 `CmsGraphqlSchemaTest` 실행으로 SDL 조립·루트 엔트리·**WebUI gql 쿼리의 스키마 검증** 통과 확인(컨트롤러 자동 바인딩은 런타임 바인딩이 아닌 스키마 계약 검증이며, 실제 요청 경로는 #108 운영 검증 대상) |
| R6 | 저장소 `build.gradle` 의 Test `doFirst` 가 `mockito-core` jar 를 `-javaagent` 로 지정(워커 JVM 시작 실패 원인) | **2026-11-08 해결**: `build.gradle` 의 javaagent 선택을 `byte-buddy-agent` 로 한정(중복 `doFirst` 제거). 수정 후 **저장소 설정만으로** now-cms 회귀 205건/실패 0 확인 |
| R7 | `hibernate.multi_tenant_connection_provider` 가 resolver 클래스로 지정된 설정 결함 | 범위 밖. 별도 이슈 |
| R8 | stale `RUNNING` 자동 회수 정책 없음(§5.3.2 결정에 따름) | 향후 별도 이슈 |
| R9 | CMS 이벤트 리스너 `@Component` 미등록(저장소 공통 패턴, 14개 전부 동일) | #99 보고서와 동일 계열. 별도 이슈 |
| R10 | `now-cm-webui` `dist/` 에 폐기 #77 키 잔존 | 손대지 않음. `dist/` 재생성 금지 |

## 8. 통합·종료 결과 (작업지시자 승인: 2026-11-08 `승인`)

1. 최종 결과보고서 승인 완료
2. `local/task101` → `local/devel` 병합: `963f9653d` (`Merge local/task101: #101 예약 발행·발행 이벤트 워커 구현`)
3. `local/devel` → `devel` 병합: `7161c3b7b` (`Merge local/devel: #101 예약 발행·발행 이벤트 워커 구현 통합 결과`)
4. `origin/devel` push 완료
5. **Issue #101 종료: 완료** (2026-11-08). 구현 요약 코멘트 부착 후 종���(`https://github.com/NowOne/now-msa/issues/101#issuecomment-6720272504`). GitHub Milestone `V1.0.0`(번호 2) = 문서 식별자 `m100` 로 확인됨. Issue 본문도 이 시점에 확보하여 §6 완료 조건·공통 완료 조건과 대조 검증함(범위·상태 축·멱등·원자 갱신·실패 기록 모두 충족)

> Batch 모드에서도 통합(merge·push)과 Issue 종료는 별도 승인이 필요했으며, 최종 승인(2026-11-08)으로 위 범위에 대해 승인받았다.
