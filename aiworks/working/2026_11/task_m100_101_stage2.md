# #101 Stage 2 완료보고서 — 발행 이벤트 워커

## 1. 작업 식별

- Provider / 프로젝트 / Issue: `github` / `NowOne/now-msa` / [#101](https://github.com/NowOne/now-msa/issues/101)
- 마일스톤: `m100` / 작업 브랜치: `local/task101` (기준 `dcc6c084f`)
- Workflow 상태: `STAGE_IMPLEMENTING` (stage 2) → 완료 후 자동 승인
- 실행 모드: **BATCH** — Stage 2 승인 출처: **사전 일괄 승인(계획서 v1 §5)**

## 2. 구현계획 정정 기록

| 시각 | 정정 내용 | 사유 | 승인 |
| --- | --- | --- | --- |
| 2026-11-08 (Stage 2 착수 중) | **D9 실행 형태 변경**: 워커 활성화 게이트를 `@ConditionalOnProperty` → **`@Value` 기반 런타임 게이트**로 변경(`enabled=false` 면 즉시 no-op) | `now-cms-service-default` 의 의존성이 `spring-context`·`spring-tx` 뿐이라 Boot `spring-boot-autoconfigure` 가 없고, 저장소 내 다른 라이브러리 모듈도 `@ConditionalOnProperty` 를 쓰지 않는다. 모듈 `build.gradle` 변경은 허용 목록 밖이므로 **수정하지 않음** | 허용 파일 범위 내 동일 관측 동작(비활성 시 처리 0건, AC16) — **범위 확장 아님** |

## 3. 변경 파일 및 내용 (허용 목록 §5.1 #8·#10·#11·#18, §5.2 T5)

| 파일 | 변경 내용 |
| --- | --- |
| `now-cms/now-cms-service/.../CmsContentPubEventService.java` | 워커 SPI 4종 추가: `processDue(compOid, limit)` · `claimDue(compOid, oid)` · `publishClaimed(compOid, oid)` · `failDue(compOid, oid, errorCode, errorMessage)` |
| `now-cms/now-cms-service-default/.../impl/DefaultCmsContentPubEventService.java` | `processDue`(`@Transactional(NOT_SUPPORTED)`) 는 후보를 순회하며 `ObjectProvider` 로 자기 프록시를 조회해 건별 트랜잭션 호출. `claimDue`(`REQUIRES_NEW`) 는 이벤트 행 `PESSIMISTIC_WRITE` 잠금 후 `SCHEDULED → RUNNING` 선점(이미 RUNNING/최종 상태면 `false`), `publishClaimed`(`REQUIRES_NEW`) 는 `RUNNING → PUBLISHED` 전이와 `publishRevision` 호출을 **같은 트랜잭션**에서 수행, `failDue`(`REQUIRES_NEW`) 는 `RUNNING → FAILED` + `error_code`/`error_message`(500자 절단)/`failed_time` 기록. `retry_count` 는 변경하지 않음 |
| `now-cms/now-cms-service-default/.../worker/CmsContentPubEventWorker.java` | **신규.** `@Component` + `@Scheduled(fixedDelayString = "${now.cms.pub-event.worker.fixed-delay:60000}")`. `enabled`·`comp-oids`·`limit` 를 `@Value` 로 주입. 회사마다 `CmRequestContext`(schemaId=compOid) 를 `ScopedValue.where(CmScopedHelper.CTX, ctx).run(...)` 으로 바인딩해 `processDue` 호출, 회사 단위 예외 격리·로그, **기본 스키마 폴백 없음**, `comp-oids` 외 회사 미처리 |
| `now-cms/now-cms-webmvc-server/src/main/resources/application.yml` | `now.cms.pub-event.worker.enabled=false` · `comp-oids`(공란) · `fixed-delay=60000` · `limit=100` 추가 |
| `now-cms/now-cms-service-default/src/test/.../worker/CmsPubEventWorkerIntegrationTest.java` | **신규 8건.** 실제 H2 + JPA 어댑터 + Spring 트랜잭션 프록시 기반 |

## 4. 트랜잭션 경계

| 단계 | 전파 | 커밋 시점 |
| --- | --- | --- |
| `processDue` | `NOT_SUPPORTED` | 트랜잭션 없음(외부 트랜잭션도 중단) |
| `claimDue` | `REQUIRES_NEW` | 선점(`RUNNING`)이 **독립 커밋** — 다른 인스턴스가 선점 실패로 건너뛰게 됨 |
| `publishClaimed` | `REQUIRES_NEW` | 콘텐츠 `live_rev_oid`·`cnt_status` 갱신과 이벤트 `PUBLISHED` 전이가 **같은 트랜잭션**(AC8) |
| `failDue` | `REQUIRES_NEW` | 실패 기록이 **독립 커밋**(AC14) |

- self-invocation 회피: `ObjectProvider<DefaultCmsContentPubEventService>` 로 자기 프록시를 조회 → 각 호출이 실제 프록시를 경유.
- 서비스 계층 `TransactionTemplate` 사용 **0건**(AGENTS.md §5 준수). `TransactionTemplate` 은 **테스트 코드에만** 사용.
- `publishClaimed` 의 `published_user` 는 워커 경로에 로그인 컨텍스트가 없으므로 `null` (Stage 1 보고서 S3 정책).

## 5. 실행한 검증

환경 접두사: `JAVA_HOME=C:\dev\jdk\jdk25` · `GRADLE_USER_HOME=C:\gh2` · `-I fix-agent.init.gradle` · `--offline --no-daemon` · `jvmargs -Xmx640m`

| # | 명령 | 종료 코드 | 결과 |
| --- | --- | --- | --- |
| 1 | `:now-cms:now-cms-service-default:test --tests "com.nowone.cms.service.worker.CmsPubEventWorkerIntegrationTest"` | 0 | 8건 통과 |
| 2 | 회귀 5모듈 전체 | 0 | **195 tests / failures 0 / errors 0** (cmm 18 · persistence-jpa 27 · service-default 114 · graphql-controller 26 · inter-default 10) — 기준선 187 대비 **+8**, 초과 실패 0 |

- 2번은 **오케스트레이터가 독립 재실행**으로 확인(BUILD SUCCESSFUL, 종료 코드 0).
- 신규 테스트가 검증하는 항목: due 후보만 처리·상한 준수·미래 시각 건너뜀·타 회사 제외 / **두 워커가 동일 후보를 조회해도 발행 1회**(조회 지점 `CyclicBarrier` 로 동시 진입 재현) / 발행 중 예외 시 원자적 롤백 / 실패 건의 독립 커밋 / 외부 트랜잭션 롤백 시 발행 유지 / 비활성·빈 회사 목록 no-op / 회사별 컨텍스트 바인딩·정리.

### 미실행 검증

`spotless`(포매터 jar 부재) · `:now-admin-mvc-server:test`(dist 재생성 부작용) · `:now-cm:now-cm-gen:test`·루트 `build`(소스 덮어씀) — Stage 1 보고서와 동일 사유.

## 6. 수락 조건 충족 (AC8, AC11~AC17)

| AC | 충족 근거 |
| --- | --- |
| AC8 | `publishClaimed` 한 트랜잭션에서 `publishRevision` + 이벤트 `PUBLISHED` 전이 (테스트로 원자적 롤백 확인) |
| AC11 | `findDue` 는 `SCHEDULED` + (`scheduled_time <= now` 또는 null) 만 조회. 테스트에서 미래 시각·타 회사 제외 확인 |
| AC12 | `claimDue` 가 이벤트 행을 `PESSIMISTIC_WRITE` 로 잠그고 `SCHEDULED → RUNNING` 선점, 이미 선점된 건은 `false` 반환 |
| AC13 | 두 워커 동시 실행 시 **발행 1회**(H2 재현). 운영 DB 잠금 동작은 미검증(#108) |
| AC14 | 한 건 실패가 배치 전체를 중단시키지 않음. 실패 건은 `FAILED` + 오류 정보로 독립 커밋 |
| AC15 | `failDue` 가 `retry_count` 를 변경하지 않음 |
| AC16 | `enabled=false` 기본값에서 처리 0건 |
| AC17 | `comp-oids` 외 회사 미처리, 회사별 컨텍스트 바인딩, 기본 스키마 폴백 없음 |

## 7. 위험·미해결

| # | 항목 | 처리 |
| --- | --- | --- |
| S3 | 워커 경로 `published_user` 는 `null` | 정책 확정(요청 사용자 컨텍스트 부재). 운영 표시는 #108 검증 대상 |
| S7 | **실제 다중 스키마 라우팅 미검증** — 워커는 `schemaId = compOid` 로 바인딩하고, 최종 스키마 결정은 공통 인프라(`SchemaCurrentTenantIdentifierResolver` 의 schemaMap)에 의존한다. 현재 저장소에는 회사→스키마 매핑 설정이 없다 | 기본안 유지(매핑 부재 시 해당 회사만 건너뜀). **운영 다중 스키마 동작은 #108 운영 검증 대상**으로 최종 보고서 이월 |
| S8 | `hibernate.multi_tenant_connection_provider` 설정 결함(Stage 1 S1과 동일 계열) | 범위 밖 |
| S2 | `spotless` 형식 게이트 미검증 | Stage 1 S2와 동일. 잔여 위험 |
| S9 | `processDue` 의 `findDue` 는 `item_status` 를 필터하지 않음 | `SCHEDULED` 이벤트는 정상 `ENABLED` 이므로 실무 영향 없음 |

## 8. 다음 단계 진입 조건

Batch 자동 진행 조건 5개 모두 충족(허용 범위 내 변경, 검증 exit 0, 신규 실패 0, 기준선 초과 실패 0, 강제 중단 조건 미해당) → **Stage 3 자동 진행**(GraphQL 공개 계약 5개 operation · SDL · UI JS 등록 · 컨트롤러 테스트).
