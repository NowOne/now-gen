# #184 Stage 1 — 기준선·검증 대상 확정

- **Issue / 마일스톤:** [NowOne/now-msa #184](https://github.com/NowOne/now-msa/issues/184) / `m100` (#176, #183 잔여 수락 조건).
- **브랜치 / Stage 1 시작 HEAD:** `local/task184` / `8c76e3705`(계획서 포함; 계획서의 `d056a6690`은 원래 기반). 시작 시 작업 트리는 깨끗했다.
- **승인·범위:** 사전 일괄 승인(수행계획서 v1 §6 승인), 이번 지시의 관리자 서버 단일 프로브 실행에 한정. 커밋은 오케스트레이터 담당이다.

## 1. 등록 기준선과 D3 대표 리스너

관리자 서버의 `now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/spring/config/bean/` 아래 `*BeanConfig.java` 6개를 직접 대조했다. **활성 리스너 `@Bean`은 15개(AM 9, HR 4, SHARE 2)**다. `CmsBeanConfig.java:12–20`은 주석이고 `LoginBeanConfig.java:20–35`, `PublicBeanConfig.java:29–49`는 리스너를 등록하지 않는다. 등록 목록은 정적 기준선이며 실제 격리 빈 목록 단언(S0)은 후속이다. 미등록 18개는 [타당성 분석 §2.2](../../tech/2026_12/task_m100_184_feasibility.md)의 기준선으로, 의도적 미등록을 결함이나 동작 검증 대상으로 보지 않는다.

| 실제 빈 이름(등록 메서드) | 타입 | `@Bean` 근거 | 생성자 인자 타입·한정자(선언 순서) | 대표 선정/배제 근거 |
| --- | --- | --- | --- | --- |
| `amPermEventListener` | `AmPermEventListener` | `AmBeanConfig.java:55–59` | `EventHistoryService`, `AmCacheInvalidationService` | 발행·공통 이력 있음(`DefaultAmPermService.java:68`, 리스너 `:61`); 캐시 빈 추가 필요. |
| `amPermHashEventListener` | `AmPermHashEventListener` | `AmBeanConfig.java:61–67` | `EventHistoryService`, `AmCacheInvalidationService`, `AmPermHashService` | 발행·공통 이력 있음(`DefaultAmPermHashService.java:131`, 리스너 `:67`); 캐시/해시 빈 추가 필요. |
| `amPermHashListEventListener` | `AmPermHashListEventListener` | `AmBeanConfig.java:69–73` | `EventHistoryService`, `AmCacheInvalidationService` | 발행·공통 이력 있음(`DefaultAmPermHashListService.java:60`, 리스너 `:61`); 캐시 빈 추가 필요. |
| `amPermSubjectEventListener` | `AmPermSubjectEventListener` | `AmBeanConfig.java:75–79` | `AmPermSubjectService`, `AmCacheInvalidationService` | 발행은 있으나 이력 체인이 없음(`DefaultAmPermSubjectService.java:78`, 리스너 `:49–80`). |
| `amPermSubjectCondEventListener` | `AmPermSubjectCondEventListener` | `AmBeanConfig.java:81–85` | `AmCacheInvalidationService` | 발행은 있으나 이력 체인이 없음(`DefaultAmPermSubjectCondService.java:58`, 리스너 `:44–77`). |
| `amResourceEventListener` | `AmResourceEventListener` | `AmBeanConfig.java:87–95` | `EventHistoryService`, `AmResourceService`, `AmCacheInvalidationService`, `AmPermHashService` | 발행·공통 이력 있음(`DefaultAmResourceService.java:90`, 리스너 `:69`); 협력 빈 3개 추가 필요. |
| `amRoleEventListener` | `AmRoleEventListener` | `AmBeanConfig.java:97–101` | `EventHistoryService`, `AmCacheInvalidationService` | 발행·공통 이력 있음(`DefaultAmRoleService.java:59`, 리스너 `:61`); 캐시 빈 추가 필요. |
| `amRolePermEventListener` | `AmRolePermEventListener` | `AmBeanConfig.java:103–109` | `EventHistoryService`, `AmCacheInvalidationService`, `AmRoleSubjectService` | 발행·공통 이력 있음(`DefaultAmRolePermService.java:57`, 리스너 `:68`); 캐시/역할 주체 빈 추가 필요. |
| `amRoleSbujectEventListener` | `AmRoleSubjectEventListener` | `AmBeanConfig.java:111–117` | `EventHistoryService`, `AmCacheInvalidationService`, `AmRoleSubjectService` | 발행·공통 이력 있음(`DefaultAmRoleSubjectService.java:114`, 리스너 `:70`); 캐시/역할 주체 빈 추가 필요. 이름의 오타를 단언에 그대로 사용한다. |
| `hrUserEventListener` | `HrUserEventListener` | `HrBeanConfig.java:40–47` | `EventHistoryService`, `HrUserRepository`, `CmCache<HrUser.DTO>`(`hrUserSolidCache`), `StringCmCache`(`idToOidCache`) | 발행·공통 이력 있음(`DefaultHrUserService.java:187`, 리스너 `:85`); 저장소/캐시 빈 추가 필요. |
| `hrUserMetaEventListener` | `HrUserMetaEventListener` | `HrBeanConfig.java:49–54` | `ShareEventHistoryInterService`, `CmCache<HrUser.DTO>`(`hrUserSolidCache`) | 발행·이력 있음(`DefaultHrUserMetaService.java:69`, 리스너 `:120`); 포트를 직접 호출하고 캐시도 필요. |
| `hrGroupEventListener` | `HrGroupEventListener` | `HrBeanConfig.java:56–62` | `HrGroupService`, `CmSolidCache<String>`(`stringSolidCache`), `ShareEventHistoryInterService` | 발행·이력 있음(`DefaultHrGroupService.java:79`, 리스너 `:124`); 포트를 직접 호출하고 그룹/캐시 빈도 필요. |
| `hrGroupMetaEventListener` | `HrGroupMetaEventListener` | `HrBeanConfig.java:64–70` | `HrGroupService`, `CmSolidCache<String>`(`stringSolidCache`), `ShareEventHistoryInterService` | 발행·이력 있음(`DefaultHrGroupMetaService.java:67`, 리스너 `:160`); 포트를 직접 호출하고 그룹/캐시 빈도 필요. |
| `shareConfigEventListener` | `ShareConfigEventListener` | `ShareBeanConfig.java:17–20` | `EventHistoryService` | 계획서 대표안이지만 `ShareConfig.Event` 선언·수신(`ShareConfig.java:35`, 리스너 `:37`)만 있고, 저장소 Java 소스에서 해당 이벤트 발행 지점은 찾지 못했다. |
| **`shareGroupEventListener`** | **`ShareGroupEventListener`** | **`ShareBeanConfig.java:22–25`** | **`EventHistoryService`(타입 주입, 한정자 없음)** | **선정.** 기존 발행 지점과 공통 이력 체인을 갖는 후보 중 생성자 협력 빈이 유일하게 1개다. |

AM/HR 행에서 인용한 서비스·리스너 소스는 각각 `now-am/now-am-service-default/src/main/java/com/nowone/am/service/` 및 `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/`의 `impl/`, `event/`에 있다. 한정자는 표에 적은 HR 캐시 3종뿐이다(AM 라우팅 이름은 아래 별도).

- **등록·생성자:** `now-share/now-share-service-default/src/main/java/com/nowone/share/service/event/ShareGroupEventListener.java:1–38`에 클래스 스테레오타입이 없으므로 관리자 서버에서 등록 근거는 위 명시적 `@Bean`뿐이다. 생성자는 `:26–32`, `@Async`/`REQUIRES_NEW`/`AFTER_COMMIT`은 `:34–38`.
- **이력:** `ShareGroupEventListener.java:40–42,62–64,131–137` → `DefaultEventHistoryService.java:23–25,45,65,68–88`(`now-inter/common-impl/src/main/java/com/nowone/common/service/impl/`) → `ShareEventHistoryInterService`. ADD의 캐시 처리는 키 계산으로 끝나 별도 빈이 필요하지 않다(`ShareGroupEventListener.java:77–101`).
- **기존 발행:** `now-share/now-share-service-default/src/main/java/com/nowone/share/service/impl/DefaultShareGroupService.java:57`에서 `eventPublisher.publish(new ShareGroup.Event(ShareGroup.Event.ADD, savedDTO, dto))`; EDIT/REMOVE도 `:83,104`에서 발행. 후속 테스트는 이 서비스 전체를 띄우지 않고 같은 타입을 실제 발행기로 발행한다.
- **테스트 클래스패스:** `ShareGroup.Event`는 `now-share/now-share-cmm/src/main/java/com/nowone/share/cmm/dto/ShareGroup.java:35–73`에 선언되어 있다. 관리자 `build.gradle:91` → `now-share/now-share-service-default/build.gradle:41` → `now-share/now-share-service/build.gradle:37`의 `api` 경로를 타며, 아래 의존성 보고서와 프로브가 이를 확인한다.
- **계획서 대표안과 차이:** 수행계획서 D3/구현계획서의 `ShareConfig.Event` 대신, Stage 1 지시의 기존 발행 지점 요건을 만족하는 `ShareGroup.Event`를 쓴다. 검증 모듈·등록 개수·공통 이력 체인·수락 조건은 바꾸지 않는다.

## 2. H2 스키마 프로브와 검증 결과

`RegisteredEventListenerIsolationTest.java`는 후속에도 남기는 **DDL 기준선 테스트**다. 운영 Spring 설정 없이 `DriverManagerDataSource(jdbc:h2:mem:...)`와 `ShareHistoryEntity` 단일 매핑만 사용하며, `hibernate.hbm2ddl.auto=create-drop`·`hibernate.hbm2ddl.halt_on_error=true`로 부팅한다. JDBC로 `public.now_share_history`의 27개 컬럼을 조회하고 같은 DB 연결을 유지한 채 SessionFactory 종료 후 테이블이 없어졌는지도 단언한다. `ShareHistoryEntity.java:37–40` 및 `ShareCacheJpaTestSupport.java:66–79`의 매핑/격리 H2 선례를 따른다. 관리자 서버 `src/main/resources/sql/h2/db-schema.sql`에는 `now_share_history`가 없으며, 운영 DB·운영 DDL·시드 SQL은 사용하지 않는다. `build.gradle` 변경 없음.

`testRuntimeClasspath` 보고서(`$env:LOCALAPPDATA/Temp/opencode/task184-stage1-deps.log`)에서 `project :now-share:now-share-cmm`(`:381`), `com.h2database:h2 -> 2.4.240`(`:1144`), `spring-boot-starter-test -> 4.1.2`(`:1177`), `hibernate-core:7.4.1.Final -> 7.4.13.Final`(`:362`)을 확인했다. 타당성 분석의 예상 버전이 아니라 이 실제 해석 결과를 기준으로 삼는다.

| 실행 명령(저장소 루트) | 종료 코드 | JUnit(전체/성공/실패/오류/건너뜀) |
| --- | ---: | --- |
| `.\gradlew.bat :now-mvc-server:now-admin-mvc-server:dependencies --configuration testRuntimeClasspath --console=plain` | 0 | 해당 없음 |
| `.\gradlew.bat :now-mvc-server:now-admin-mvc-server:test --tests "*RegisteredEventListenerIsolationTest*" --console=plain --dry-run` | 0 | 해당 없음. 관리자 서버의 `test`만 포함하며 다른 모듈 테스트·GenTest 없음. |
| `.\gradlew.bat :now-mvc-server:now-admin-mvc-server:test --tests "*RegisteredEventListenerIsolationTest*" --console=plain` | 0 | **1/1/0/0/0**. 단일 클래스 실제 실행. |
| `.\gradlew.bat :now-mvc-server:now-admin-mvc-server:compileJava --console=plain --dry-run` | 0 | 해당 없음. 테스트·GenTest 없음. |
| `.\gradlew.bat :now-mvc-server:now-admin-mvc-server:compileJava --console=plain` | 0 | 해당 없음. 프로브 실행에서 컴파일했고 이 명령에서는 `UP-TO-DATE`였다. |

**D4 결과: 성공.** DDL 실패 분기는 적용하지 않는다. S6는 이 Stage에서 실행하지 않았지만 후속 Stage 4의 실제 저장 검증 대상으로 유지한다. 프로브 실행 로그 `task184-stage1-probe.log`는 `BUILD SUCCESSFUL in 5m 18s`, `224 actionable tasks: 224 executed`; 별도 컴파일 로그 `task184-stage1-compile.log`는 `BUILD SUCCESSFUL in 23s`, `100 actionable tasks: 100 up-to-date`였다(두 로그 모두 의존성 로그와 같은 디렉터리).

관리자 모듈의 `build/test-results/test/TEST-com.nowone.web.mvc.spring.event.RegisteredEventListenerIsolationTest.xml`에는 테스트 1개와 다음 실행 증거가 있다(`:6–9`, CREATE 문만 축약):

```text
Hibernate: create table now_share_history (... hist_after clob, hist_before clob, primary key (oid))
Stage 1: PUBLIC.NOW_SHARE_HISTORY query succeeded (27 columns, H2 2.4.240 (2025-09-22), Hibernate 7.4.13.Final); DTO=com.nowone.share.cmm.dto.ShareGroup$Event
Hibernate: drop table if exists now_share_history cascade
Stage 1: PUBLIC.NOW_SHARE_HISTORY absent after SessionFactory close
```

## 3. Stage 2~4 최소 격리 컨텍스트

`AnnotationConfigApplicationContext`에 아래 구성만 명시적으로 등록한다. 관리자 서버 Boot 진입점, 컴포넌트 스캔, 운영 `JpaConfig`(`:18–22,24–51`), `CommonSettingConfig`(`:8–27`), `application.yml`의 `test-db`/스키마 멀티테넌시·SQL 초기화(`:99–132`)는 로드하지 않는다.

| 슬라이스/항목 | 실제 구현과 테스트 대역 | 소스 근거 |
| --- | --- | --- |
| S0 — 실제 등록 15개 | 실제 `AmBeanConfig`·`HrBeanConfig`·`ShareBeanConfig`를 가져온다. `com.nowone.cm.event.EventListener`의 빈 이름/대상 타입 집합을 위 표와 비교한다. S0은 발행·AOP·DB 없이 별도 실행한다. | 위 `@Bean` 전수 표 |
| S0 — SHARE 및 공통 stub | 타입 `EventHistoryService` 1개(예: `eventHistoryService`, 한정자 없음)를 SHARE 두 리스너와 AM/HR이 공유한다. | `ShareBeanConfig.java:17–25`, `AmBeanConfig.java:55–117`, `HrBeanConfig.java:40–47` |
| S0 — AM 추가 stub | `AmCacheInvalidationService`, `AmPermHashService`, `AmPermSubjectService`, `AmResourceService`, `AmRoleSubjectService` 각 1개(타입 주입). `AmRoleSubjectRepository` stub은 **`amRoleSubjectJPAdapterRepository`** 이름으로 제공한다. `@Primary amRoleSubjectRepository`는 실제 라우팅 빈이고, 기본 프로퍼티 값으로 stub을 선택한다. | `AmBeanConfig.java:31–37,55–117`, `AbstractRoutingConfigSupport.java:7–15` |
| S0 — HR 추가 stub | `HrUserRepository`, `HrGroupService`, `ShareEventHistoryInterService` 각 1개(타입 주입). 캐시 3개는 `hrUserSolidCache`의 반환 타입을 `CmCache<HrUser.DTO>`로 보존하고, `idToOidCache`는 `StringCmCache`, `stringSolidCache`는 `CmSolidCache<String>`으로 각 동일한 빈 이름/한정자를 쓴다. 실제 검증기 때문에 `HrGroupRepository`·`HrGroupUserRepository` stub도 제공한다. | `HrBeanConfig.java:40–70,76–101` |
| S1~S6 — 리스너·발행 | 실제 `ShareBeanConfig`에서 두 SHARE 빈을 로드하되 대표 동작은 `shareGroupEventListener`만 검증한다. 컨텍스트를 실제 `ApplicationEventPublisher`로 사용하고 실제 `SpringEventPublisher`를 명시 등록한다. 합성 `oid`를 갖는 DTO로 `ShareGroup.Event.ADD`를 발행하고 `actionType=ADD`, `targetType=ShareGroup`을 단언한다. 리스너의 `on()`을 직접 호출하지 않는다. | `ShareBeanConfig.java:17–25`, `SpringEventPublisher.java:8–20`, `ShareGroup.java:35–73`, `DefaultShareGroupService.java:57`, `DefaultEventHistoryService.java:78–80` |
| S1~S6 — 트랜잭션·DataSource | 실제 H2 `DriverManagerDataSource`(테스트별 인메모리 DB, `PUBLIC`)와 최소 `EntityManagerFactory`, 실제 `JpaTransactionManager` 빈 1개. 하네스에서 `@EnableTransactionManagement(proxyTargetClass = true)`를 선언한다. 발행 트랜잭션은 `TransactionTemplate`으로 제어하고, 리스너의 `REQUIRES_NEW`는 프록시가 처리한다. | `ShareCacheJpaTestSupport.java:66–79`, `CmsWebhookWorkerIntegrationTest.java:203–225`, `ShareGroupEventListener.java:34–38`, 관리자 `JpaConfig.java:18–22` |
| S1~S4·S6 — 동기 실행기(D2 a) | 테스트 구성 `@EnableAsync(proxyTargetClass = true)`와 실제 `SyncTaskExecutor`를 `taskExecutor`로 등록한다. 커밋 전 0회/후 1회, 롤백·무트랜잭션 0회 및 합성/바인딩 컨텍스트, S6 행 저장을 같은 스레드에서 결정적으로 검사한다. 실제 워커 전파는 주장하지 않는다. | `AsyncConfig.java:10–15`의 운영 이름과 `ShareGroupEventListener.java:34–38`; 수행계획서 §2.1 D2, 구현계획서 §3–4 |
| S5 — 실제 실행기(D2 b) | 테스트 동기 실행기와 그 `@EnableAsync` 구성은 빼고 실제 관리자 `AsyncConfig`의 `@EnableAsync`·`taskExecutor`(`ThreadPoolTaskExecutor` + `CmRequestContextTaskDecorator`)를 가져온다. 클래스 기반 트랜잭션 프록시는 유지한다. 바인딩/미바인딩 각각 커밋까지 스코프를 유지하고 기록용 포트에서 현재 스레드·원래 바인딩 여부·이력 DTO를 수집한다. `CountDownLatch.await(5, SECONDS)`로 기다리며 발행 스레드와 다른 워커인지 단언한다. | `AsyncConfig.java:10–35`, `CmRequestContextTaskDecorator.java:14–43`, `DefaultEventHistoryService.java:45,64–88`, `CmScopedHelper.java:7–34` |
| S1~S5 — 이력 관찰 | 생성자 주입에는 실제 `DefaultEventHistoryService`를 제공한다. 그 아래 `ShareEventHistoryInterService`만 기록용 stub으로 바꿔 `getNextTargetVersion`은 `1`을 반환하고 `addEvent`에서 호출 횟수/DTO를 기록한다. S5에서는 버전 조회 시점에 원래 `ScopedValue` 바인딩 여부를 관찰한다(`ctxOrSystem()`은 미바인딩에서 합성 값을 만들지만 스레드에 바인딩하지 않는다). | `ShareBeanConfig.java:22–25`, `ShareGroupEventListener.java:30–32,62–64`, `DefaultEventHistoryService.java:23–25,45,65,68–88`, `CmScopedHelper.java:7–34` |
| S6 — 실제 행 저장 | 이력 서비스/저장소는 대역 없이 `DefaultEventHistoryService` → `DefaultShareEventHistoryInterService` → `DefaultShareHistoryService` → `ShareHistoryJPAdapterRepository`를 조립한다. 실제 `ShareHistoryJPARepository`는 `SharedEntityManagerCreator` + `JpaRepositoryFactory`로 제공한다. 실 `ModelMapper`, 테스트용 `IdGenerator`, 범위 밖 `RollbackEventInterService` stub이 필요하다. 발행 종료 후 별도 조회로 행·식별자·checksum을 확인한다. | `DefaultEventHistoryService.java:65–88`, `DefaultShareEventHistoryInterService.java:13–31`, `DefaultShareHistoryService.java:34–41,50–64`, `ShareHistoryJPAdapterRepository.java:28–43,317–319`, `CmsWebhookWorkerIntegrationTest.java:227–246` |

## 4. Stage 2 진입 조건과 남은 위험

- 본 Stage는 정적 등록 대조와 DDL 프로브만 다룬다. S0 컨텍스트·S1~S4 커밋 연동·S5 실제 실행기 기동/전파·S6 실제 이력 행 저장은 아직 미실행이다. S6에서는 `oid`, `session_id`, `request_id`, `action_type`, `target_type`, `hist_checksum` 6개 NOT NULL 필드와 실제 행 수를 별도로 검사해야 한다. 운영 프록시 순서, 서블릿 스코프 수명, 재시도/포화/거부, 운영 트래픽·다중 서버는 이 슬라이스가 증명하지 않는다. H2 `create-drop`도 운영 방언·멀티테넌시·DBML 유니크/파티션을 재현하지 않는다.
- Stage 2는 오케스트레이터가 Stage 1 결과·허용 파일 범위·D3 선택을 확인하고 Stage 1 커밋 및 수행계획서 §6 게이트를 통과한 뒤 진입한다. `ShareGroup.Event` 픽스처와 위 stub 이름·타입을 사용해 S0 및 격리 하네스를 만든다. 저장 실패 또는 `void @Async` 예외 누락을 숨기지 않도록 호출/행 수를 단언한다.
- 관리자 서버 전체 테스트, 전체 스위트, GenTest, 운영·공유 DB/DDL, 포맷 검사(이번 Stage 1 미지정), Graphify 갱신, 커밋, push/merge 및 Issue 조작은 미실행이다.
