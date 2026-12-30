# #184 격리 Spring 컨텍스트 기반 이벤트 리스너 커밋 연동 검증 — 타당성 분석

- 작성일: 2026-12-05
- 대상 브랜치/워크트리: `local/task184`, `D:\now_works\wt\task184\now-msa`
- 상위 이슈: NowOne/now-msa #184 (#176 / #183 잔여 수락 조건)
- 성격: **읽기 전용 조사 + 분석 문서 1개**. 소스 코드·빌드 스크립트를 수정하지 않았고, Gradle/테스트/DB를 실행하지 않았다(정적 조사 + 기존 테스트 자산 열람만).
- 결정 전제: #182 종결 코멘트에 따라 **"리스너는 필요에 따라 등록"**이며 미등록 자체는 결함이 아니다. 이 문서는 **등록된 리스너의 커밋 연동**만 검증 대상으로 삼고, 등록 여부의 당부는 판단하지 않는다.

---

## 1) 조사 범위·방법

### 범위
- `now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/spring/config/bean/*BeanConfig.java` 6개 전수.
- `AbstractEventListener`를 상속하는 운영 리스너 클래스 전수(테스트 픽스처 1건 제외).
- 관리자 서버의 비동기·트랜잭션·엔티티 매니저·필터·이벤트 발행/이력 배선.
- 격리 Spring 컨텍스트 테스트를 둘 수 있는 모듈 후보와 각 `build.gradle`.
- 이력 저장 경로(`EventHistoryService` → `ShareEventHistoryInterService` → `ShareHistoryService` → JPA 어댑터)와 `now_share_history` 스키마 정의.

### 방법
- `grep`/`glob` 정적 검색 + 파일 직접 열람. 모든 판정에 `파일:라인`을 붙였다.
- 실행 증거가 필요한 항목은 실행하지 않고 **"확인 필요"**로 분리했다(§8).
- Spring 프레임워크 동작은 공식 문서를 근거로 인용했다(§5).
- 근거가 된 기존 문서: `aiworks/report/2026_12/task_m100_183_report.md`, `aiworks/working/2026_12/task_m100_176_consumer_audit.md`, `aiworks/agents/evaluation/reports/projects/now-cm/now-cm-event/2026-12-02.md`.

### 한계
- Gradle을 실행하지 않았으므로 `testRuntimeClasspath`의 실제 전이 의존성, H2 DDL 생성 결과, Spring 컨텍스트 기동 여부는 **정적으로만** 판단했다.
- 관리자 서버 테스트(`:now-mvc-server:now-admin-mvc-server:test`)는 금지 범위라 실행하지 않았다.

---

## 2) 빈 등록 리스너 현황

### 2.1 등록 방식에 대한 사실
- 리스너 구현체에는 `@Component`/`@Service`가 **하나도 없다**(`*EventListener.java` 대상 `@Component|@Service|@Repository|@Configuration` 검색 결과 0건). 따라서 컴포넌트 스캔으로는 등록되지 않고, **관리자 서버의 명시적 `@Bean` 선언만** 등록 근거다.
- 리스너 구현체는 모두 `AbstractEventListener<E>`를 상속하고 `on(E)`을 직접 오버라이드하며, 그 메서드에 `@Async` + `@Transactional(propagation = REQUIRES_NEW)` + `@TransactionalEventListener(phase = AFTER_COMMIT)`를 **각자 선언**한다. 추상 기본 `on`에는 스프링 애노테이션이 없다(`now-cm/now-cm-event/src/main/java/com/nowone/cm/event/abst/AbstractEventListener.java:13-15`, `:22`, `:37-51`).

### 2.2 전수 대조표 (운영 구현체 33개)

등록 근거 경로 약어: 모두 `now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/spring/config/` 하위.

| # | 도메인 | 리스너 (선언 근거) | 빈 등록 | 등록 근거 (`파일:라인`) |
|---:|---|---|---|---|
| 1 | AM | `AmPermEventListener` (`now-am/now-am-service-default/.../event/AmPermEventListener.java:26`) | 등록 | `bean/AmBeanConfig.java:55-59` |
| 2 | AM | `AmPermHashEventListener` (`.../AmPermHashEventListener.java:27`) | 등록 | `bean/AmBeanConfig.java:61-67` |
| 3 | AM | `AmPermHashListEventListener` (`.../AmPermHashListEventListener.java:26`) | 등록 | `bean/AmBeanConfig.java:69-73` |
| 4 | AM | `AmPermSubjectEventListener` (`.../AmPermSubjectEventListener.java:16`) | 등록 | `bean/AmBeanConfig.java:75-79` |
| 5 | AM | `AmPermSubjectCondEventListener` (`.../AmPermSubjectCondEventListener.java:15`) | 등록 | `bean/AmBeanConfig.java:81-85` |
| 6 | AM | `AmResourceEventListener` (`.../AmResourceEventListener.java:19`) | 등록 | `bean/AmBeanConfig.java:87-95` |
| 7 | AM | `AmRoleEventListener` (`.../AmRoleEventListener.java:26`) | 등록 | `bean/AmBeanConfig.java:97-101` |
| 8 | AM | `AmRolePermEventListener` (`.../AmRolePermEventListener.java:28`) | 등록 | `bean/AmBeanConfig.java:103-109` |
| 9 | AM | `AmRoleSubjectEventListener` (`.../AmRoleSubjectEventListener.java:30`) | 등록 | `bean/AmBeanConfig.java:111-117` |
| 10 | AM | `AmEntityHashEventListener` (`.../AmEntityHashEventListener.java:32`) | **미등록** | `bean/AmBeanConfig.java` import(`:9-17`)·`@Bean` 없음 |
| 11 | HR | `HrUserEventListener` (`now-hr/now-hr-service-default/.../event/HrUserEventListener.java:15`) | 등록 | `bean/HrBeanConfig.java:40-47` |
| 12 | HR | `HrUserMetaEventListener` (`.../HrUserMetaEventListener.java:21`) | 등록 | `bean/HrBeanConfig.java:49-54` |
| 13 | HR | `HrGroupEventListener` (`.../HrGroupEventListener.java:26`) | 등록 | `bean/HrBeanConfig.java:56-62` |
| 14 | HR | `HrGroupMetaEventListener` (`.../HrGroupMetaEventListener.java:27`) | 등록 | `bean/HrBeanConfig.java:64-70` |
| 15 | HR | `HrGroupUserEventListener` (`.../HrGroupUserEventListener.java:14`) | **미등록** | `bean/HrBeanConfig.java:18-21` import·`@Bean` 없음 |
| 16 | SHARE | `ShareConfigEventListener` (`now-share/now-share-service-default/.../event/ShareConfigEventListener.java:25`) | 등록 | `bean/ShareBeanConfig.java:17-20` |
| 17 | SHARE | `ShareGroupEventListener` (`.../ShareGroupEventListener.java:26`) | 등록 | `bean/ShareBeanConfig.java:22-25` |
| 18 | CMS | `CmsBoardEventListener` (`now-cms/now-cms-service-default/.../event/CmsBoardEventListener.java:25`) | **미등록** | `bean/CmsBeanConfig.java:6-21` 전체 주석(`:12-20`) |
| 19 | CMS | `CmsContentEventListener` (`.../CmsContentEventListener.java:25`) | **미등록** | 상동 |
| 20 | CMS | `CmsContentBoardEventListener` (`.../CmsContentBoardEventListener.java:25`) | **미등록** | 상동 |
| 21 | CMS | `CmsContentMediaRefEventListener` (`.../CmsContentMediaRefEventListener.java:25`) | **미등록** | 상동 |
| 22 | CMS | `CmsContentPubEventEventListener` (`.../CmsContentPubEventEventListener.java:25`) | **미등록** | 상동 |
| 23 | CMS | `CmsContentRevisionEventListener` (`.../CmsContentRevisionEventListener.java:25`) | **미등록** | 상동 |
| 24 | CMS | `CmsContentReviewEventListener` (`.../CmsContentReviewEventListener.java:25`) | **미등록** | 상동 |
| 25 | CMS | `CmsContentTaxonEventListener` (`.../CmsContentTaxonEventListener.java:25`) | **미등록** | 상동 |
| 26 | CMS | `CmsPreviewTokenEventListener` (`.../CmsPreviewTokenEventListener.java:25`) | **미등록** | 상동 |
| 27 | CMS | `CmsRouteEventListener` (`.../CmsRouteEventListener.java:25`) | **미등록** | `bean/CmsBeanConfig.java:12-20` 주석 |
| 28 | CMS | `CmsTaxonEventListener` (`.../CmsTaxonEventListener.java:25`) | **미등록** | 상동 |
| 29 | CMS | `CmsWebhookEventListener` (`.../CmsWebhookEventListener.java:25`) | **미등록** | 상동 |
| 30 | CMS | `CmsWebhookEventEventListener` (`.../CmsWebhookEventEventListener.java:25`) | **미등록** | 상동 |
| 31 | CT | `CtClientEventListener` (`now-ct/now-ct-service-default/.../event/CtClientEventListener.java:25`) | **미등록** | `bean/`·`config/`에 `Ct*EventListener` `@Bean` 없음 |
| 32 | CT | `CtClientUriEventListener` (`.../CtClientUriEventListener.java:25`) | **미등록** | 상동 |
| 33 | CT | `CtClientUserEventListener` (`.../CtClientUserEventListener.java:25`) | **미등록** | 상동 |

합계: **등록 15개**(AM 9 + HR 4 + SHARE 2), **미등록 18개**(AM 1 + HR 1 + CMS 13 + CT 3).

### 2.3 나머지 `*BeanConfig` 사실
- `bean/CmsBeanConfig.java:6-21`: CMS 리스너 등록 블록 전체가 주석이다.
- `bean/PublicBeanConfig.java:1-50`, `bean/LoginBeanConfig.java:1-36`: 리스너 `@Bean` 없음(HTTP 서비스·액션 빈만).
- `config/EventListenerConfig.java:1-6`: 본문 없는 `@Configuration("eventListenerConfig")`다.
- 위 표의 "등록"은 **관리자 서버(`now-admin-mvc-server`) 기준**이다. `now-cm/now-cm-gen/source/**`의 생성기 샘플 서버는 `settings.gradle`에 포함되지 않아 판정에서 제외했다.

### 2.4 #184 검증 대상 축소
- **커밋 연동 검증 대상은 등록된 15개**다. 이 중 의존성이 가장 단순한 것이 `ShareConfigEventListener` / `ShareGroupEventListener`(생성자 인자 `EventHistoryService` 1개)다(`bean/ShareBeanConfig.java:17-25`).
- 미등록 18개는 #182 결정에 따라 검증 대상이 아니다. 다만 `ShareConfigEventListener`는 **발행 지점이 저장소에 0건**이므로(감사 문서 §3.3), 검증 시 이벤트를 테스트에서 직접 생성해 발행해야 한다.

---

## 3) 관리자 서버 컨텍스트 구성

### 3.1 구성 요소와 위치

| 요소 | 위치 | 비고 |
|---|---|---|
| Boot 진입점 | `now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/NowAdminMvcServerApplication.java:15-21` | `@SpringBootApplication` |
| JPA 의존성 | `now-mvc-server/now-admin-mvc-server/build.gradle:50` | `spring-boot-starter-data-jpa` |
| 엔티티/리포지토리 스캔 | `.../config/JpaConfig.java:18-22` | `@EntityScan(basePackages={"com.nowone"})`, `@EnableJpaRepositories(basePackages={"com.nowone"})` |
| 트랜잭션 관리 | `.../config/JpaConfig.java:21` | `@EnableTransactionManagement`는 **주석 처리**되어 있음. Boot JPA 자동 구성이 `JpaTransactionManager`를 제공하고 `@Transactional`을 활성화한다(별도 `PlatformTransactionManager` `@Bean` 없음). 공식 문서상 커스텀 `EntityManagerFactory` 빈을 정의하면 Boot 기본 구성이 꺼진다([Spring Boot 4.1 docs, data-access/how-to](https://github.com/spring-projects/spring-boot/blob/v4.1.0/documentation/spring-boot-docs/src/docs/antora/modules/how-to/pages/data-access.adoc)). |
| 멀티테넌시(스키마) | `.../config/JpaConfig.java:24-52` | `MULTI_TENANT_CONNECTION_PROVIDER`/`IDENTIFIER_RESOLVER` 커스터마이저 |
| `@EnableAsync` | `.../config/AsyncConfig.java:10-12` | |
| 실행기 | `.../config/AsyncConfig.java:14-35` | 빈 이름 `taskExecutor`, `ThreadPoolTaskExecutor`(core 10/max 50/queue 100), `CallerRunsPolicy` |
| 컨텍스트 전파 | `.../config/AsyncConfig.java:25` | `new CmRequestContextTaskDecorator()` |
| 데코레이터 구현 | `now-cm/now-cm-webmvc/src/main/java/com/nowone/web/mvc/cm/ctx/CmRequestContextTaskDecorator.java:12-51` | 제출 시 `ctx` 캡처(`:18`), 없으면 원본 task 반환(`:23`), 있으면 `ScopedValue.where(...).run(task)`(`:39`) |
| 요청 컨텍스트 필터 등록 | `.../config/WebConfig.java:43-49` | `FilterRegistrationBean<CmRequestContextFilter>`, order `HIGHEST_PRECEDENCE+1` |
| 필터 구현/바인딩 | `now-cm/now-cm-webmvc/src/main/java/com/nowone/web/mvc/cm/filter/impl/CmRequestContextFilter.java:15`, `:47` | `ScopedValue.where(CmScopedHelper.CTX, cmCtx).call(...)` |
| 필터 제외 URL | `.../filter/AbstractWebmvcFilter.java:69-82` | `WebConfig:46`은 인자 없는 생성자 → `excludeUrlList` 없음(전 구간 바인딩) |
| 이벤트 발행 | `now-cm/now-cm-event-spring/src/main/java/com/nowone/cm/event/impl/SpringEventPublisher.java:8-20` | `@Service("springEventPublisher")` → `ApplicationEventPublisher.publishEvent` |
| 공통 이력 서비스 | `now-inter/common-impl/src/main/java/com/nowone/common/service/impl/DefaultEventHistoryService.java:16`, `:34-89` | `@Service("defaultEventHistoryService")` |
| Share 이력 inter | `now-share/now-share-inter-default/.../impl/DefaultShareEventHistoryInterService.java:10`, `:19-27` | `@Service("defaultShareEventHistoryInterService")` |
| Share 이력 서비스 | `now-share/now-share-service-default/.../impl/DefaultShareHistoryService.java:26`, `:50-58` | `@Service("defaultShareHistoryService")` |
| Share 이력 JPA 어댑터 | `now-share/now-share-persistence-jpa/.../ShareHistoryJPAdapterRepository.java:28-43` | `@Repository("shareHistoryJPAdapterRepository")` |

### 3.2 프로필·설정: 최소 재현에 실제로 필요한 것
- `application.yml:15-18`은 `spring.profiles.active: test` + 그룹 `test → test-db`다. `test-db`는 H2 데이터소스(`:113-122`), `ddl-auto: create`(`:132`), `multi_tenancy: SCHEMA`(`:129-131`), 시드 SQL(`:99-112`)을 켠다.
- **격리 슬라이스 테스트에는 이 프로필이 필요 없다.** 다음이면 충분하다.
  1. H2 드라이버(테스트 런타임) — 관리자 서버는 이미 `runtimeOnly 'com.h2database:h2'`(`build.gradle:190`)이고, Gradle의 `testRuntimeOnly extends runtimeOnly` 규칙으로 테스트 런타임에 포함된다.
  2. `EntityManagerFactory` + `JpaTransactionManager`(또는 `TransactionTemplate`) — 커스텀 구성으로 직접 만든다.
  3. `@EnableAsync` + `TaskExecutor` 빈.
  4. `@TransactionalEventListener`가 붙은 리스너 빈 + `ApplicationEventPublisher`.
- `AmBeanConfig:35`의 `@Value("${bean.am.rolesubject.repository:...}")`처럼 **기본값이 있는 `@Value`**만 쓰이므로 프로퍼티 파일 없이도 뜬다. `HrBeanConfig`에는 `@Value`가 없다. 단, `CommonSettingConfig:8-27`을 함께 로드하면 `custapp.dbname`·`custapp.extprop.path` 등이 필요해지므로 **슬라이스에서는 로드하지 않는다**.
- `JpaConfig`도 슬라이스에서 로드하지 않는 편이 좋다. `@EntityScan("com.nowone")` + 스키마 멀티테넌시가 전체 엔티티/스키마 전환을 끌어들여 격리성과 결정성을 해친다.
- `CommonBeanConfig`/`AdminBeanConfig`는 `AbstractCommonBeanConfig`를 상속해 `ModelMapper`(`AbstractCommonBeanConfig.java:58-70`)와 `CmCookieService`를 만든다. 이력 저장에 `ModelMapper`가 필요하므로 슬라이스에서는 `new ModelMapper()`를 직접 제공하면 된다.

---

## 4) 격리 테스트 모듈 후보 비교

전제: 루트 `build.gradle:296-312`가 **모든 subproject**에 `junit-jupiter`, `mockito-junit-jupiter`, `assertj-core`, `junit-platform-launcher`를 제공한다. 따라서 아래 "추가 의존성"은 root 제공분을 제외한 것이다. `h2Version`, `mockitoVersion`, `junitVersion`, `hibernateVersion`은 루트 `ext`(`build.gradle:186`, `:192`, `:261-264`)에 있다. **`awaitility`는 루트 `ext`와 저장소 어디에도 없다**(전체 검색 1건은 `docs/...`의 제안 문구뿐).

### 후보 A — `now-admin-mvc-server` (권장)
- 근거: `build.gradle:50`(data-jpa), `:83`(event-spring), `:90-95`(share inter/service/persistence), `:148`(common-impl), `:189-192`(h2 + starter-test).
- 장점
  - **등록된 15개 리스너의 실제 `@Bean` 정의가 이 모듈에만 있다**(§2.2). "등록 상태"를 실행 증거로 만들려면 이 모듈이 유일하다.
  - 실제 `AsyncConfig`(`:10-35`)와 실제 `CmRequestContextTaskDecorator`를 그대로 로드할 수 있다.
  - 이력 체인(`DefaultEventHistoryService` → `DefaultShareEventHistoryInterService` → `DefaultShareHistoryService` → JPA 어댑터)과 `now_share_history` 엔티티가 모두 클래스패스에 있다.
  - H2·`spring-boot-starter-test`가 이미 있다.
- 단점 / 주의
  - 전체 컨텍스트는 security/graphql/thymeleaf까지 포함해 무겁다. **`@SpringBootTest`가 아니라 `@SpringJUnitConfig`/`AnnotationConfigApplicationContext` 슬라이스**로 `ShareBeanConfig` + `AsyncConfig` + 테스트 JPA 구성만 로드해야 한다.
  - `AmBeanConfig`/`HrBeanConfig`를 함께 로드하면 협력 빈이 많이 필요하다(AM: `AmCacheInvalidationService`, `AmPermHashService`, `AmPermSubjectService`, `AmResourceService`, `AmRoleSubjectService`, `AmRoleSubjectRepository`; HR: `HrUserRepository`, `CmCache<HrUser.DTO>`, `StringCmCache`, `CmSolidCache<String>`, `HrGroupService`, 각종 리포지토리). 등록 15개 전체를 한 번에 단언하려면 이들을 Mock/stub으로 제공해야 한다.
  - 이 작업에서 관리자 서버 테스트 **실행**은 금지다. 후속 승인에서 **단일 테스트 클래스만** `--tests`로 실행하는 별도 승인이 필요하다.
- 추가 의존성: **없음**(정적 판단).

### 후보 B — `now-cms-service-default`
- 근거: `build.gradle:35`(now-cm-event), `:41-45`(starter-test, starter-data-jpa, now-cms-persistence-jpa, modelmapper, h2).
- 장점
  - **격리 Spring 컨텍스트 선례가 이미 있다**: `src/test/java/com/nowone/cms/service/worker/CmsWebhookWorkerIntegrationTest.java:203-224`가 `AnnotationConfigApplicationContext` + Hibernate `Configuration` H2 + `JpaTransactionManager` + `@EnableTransactionManagement(proxyTargetClass = true)`를 조립한다. 같은 방식으로 `@EnableAsync` + `SyncTaskExecutor`를 추가하면 **빌드 스크립트 변경 없이** 리스너 커밋/롤백 테스트가 가능하다.
  - CMS 리스너 13개의 클래스가 같은 모듈에 있다.
- 단점
  - **CMS 리스너는 관리자 서버에서 등록되지 않았다**(§2.2). 이 후보에서 리스너를 `@Bean`으로 등록하면 "테스트가 선언한 컨텍스트"를 검증할 뿐, **관리자 서버의 실제 등록 상태를 증명하지 못한다.**
  - `SpringEventPublisher`(now-cm-event-spring)가 의존성에 없다. `EventPublisher` 인터페이스는 있으므로 3줄짜리 동등 구현을 테스트 구성에 둘 수 있으나, 실제 클래스 사용을 원하면 `testImplementation project(":now-cm:now-cm-event-spring")` 추가가 필요하다.
  - 실제 `CmRequestContextTaskDecorator`(now-cm-webmvc)가 없어, 실제 데코레이터 전파 시나리오는 불가능하다(동등 데코레이터를 테스트에 복제해야 함).
  - `now_share_history` 저장 경로(share 모듈)가 클래스패스에 없다.
- 추가 의존성: 선택(§위 `event-spring`). 실제 데코레이터 검증까지 하려면 `testImplementation project(":now-cm:now-cm-webmvc")`.

### 후보 C — `now-hr-service-default`
- 근거: `build.gradle:30-45`. 리스너 5개와 `ShareEventHistoryInterService` 포트가 있고, 리스너 단위 테스트 선례가 이미 5개 있다(`src/test/java/com/nowone/hr/service/event/HrUserMetaEventListenerTest.java` 등).
- 장점: `HrUserMetaEventListener`가 `ShareEventHistoryInterService`에 **직접** 이력을 넣어(`HrUserMetaEventListener.java:120`) 체인이 짧다. 기존 리스너 테스트 자산과 같은 모듈이다.
- 단점
  - `build.gradle`에 **테스트 의존성이 전혀 없다**(루트 제공 junit/mockito/assertj만). `@SpringJUnitConfig`/`AnnotationConfigApplicationContext`는 되지만, 실제 JPA/H2/트랜잭션에는 `spring-boot-starter-test`(또는 spring-test), `spring-boot-starter-data-jpa`/`spring-orm`, `com.h2database:h2`, `now-share-persistence-jpa`, `now-cm-event-spring`, `modelmapper`를 **추가**해야 한다.
  - 관리자 서버의 실제 `@Bean` 등록을 볼 수 없다(의존 방향상 admin → hr).
- 추가 의존성: 위 5~6개.

### 후보 D(보조) — `now-share-persistence-jpa`
- 근거: `build.gradle:40-45`(junit-bom/junit-jupiter/mockito/`spring-boot-starter-data-jpa`/h2).
- 장점: `ShareHistoryEntity` + `ShareHistoryJPAdapterRepository` + H2 `create-drop` 선례(`ShareCacheJpaTestSupport.java:66-79`)가 있어 **이력 저장/스키마 leg만** 검증하기에 가장 가볍다.
- 단점: 리스너·발행 경로가 없고 `spring-boot-starter-test`(spring-test)도 없다. 커밋 연동 검증에는 부적합하고 §6 전용이다.
- 추가 의존성: spring-test가 필요하면 `spring-boot-starter-test`(또는 `spring-test`)만.

### 비교 요약

| 후보 | 실제 등록 상태 증명 | 커밋/롤백 | 실제 AsyncConfig·데코레이터 | 이력 DB 저장 | 추가 의존성 | 판정 |
|---|---|---|---|---|---|---|
| A `now-admin-mvc-server` | **가능(유일)** | 가능 | **가능** | 가능 | 없음 | **권장** |
| B `now-cms-service-default` | 불가(테스트 선언) | 가능 | 불가(복제) | 불가 | 선택 1개 | 대안 |
| C `now-hr-service-default` | 불가 | 가능 | 불가 | 부분 | 5~6개 | 비권장 |
| D `now-share-persistence-jpa` | 불가 | 불가 | 불가 | **가능** | 선택 | 보조 |

**추천: 후보 A(`now-admin-mvc-server`).** 이유는 "등록된 리스너"의 실제 `@Bean` 정의와 실제 `AsyncConfig`/데코레이터가 이 모듈에만 있고, H2·starter-test·이력 체인이 이미 갖춰져 있어 **추가 의존성 없이** #184의 세 축(등록·커밋 연동·이력 기록)을 한 곳에서 검증할 수 있기 때문이다. 단, 후속 작업에서 관리자 서버 테스트 실행에 대한 별도 승인이 필요하다(§8).

---

## 5) 검증 시나리오 설계

### 5.1 기술 제약 (근거 포함)

| 제약 | 내용 | 근거 |
|---|---|---|
| 트랜잭션 없는 발행 | `@TransactionalEventListener`는 기본 `phase=AFTER_COMMIT`이며, 진행 중 트랜잭션이 없으면 **호출되지 않는다**(`fallbackExecution` 기본 `false`). | 공식 문서: [Spring Framework 7.0 Transaction-bound Events — Fallback Execution](https://github.com/spring-projects/spring-framework/blob/v7.0.5/framework-docs/modules/ROOT/pages/data-access/transaction/event.adoc) |
| 리스너 등록 형태 | 리스너 빈은 `com.nowone.cm.event.EventListener` 구현체다. JDK 동적 프록시면 구체 클래스 타입 조회가 실패하므로 **`proxyTargetClass=true`(CGLIB)** 로 구성하거나 인터페이스 타입으로 조회한다. Spring 7은 `@EnableAsync`도 통합 프록시 설정에 참여한다. | 공식 문서: [Spring Framework 7.0 Proxying Mechanisms](https://github.com/spring-projects/spring-framework/blob/v7.0.5/framework-docs/modules/ROOT/pages/core/aop/proxying.adoc) |
| `@Async` 실행기 선택 | 기본은 `AsyncConfigurer` 또는 컨테이너의 `Executor`/`TaskExecutor` 빈이다. `@Async`에 이름을 지정할 수도 있다. | 공식 문서: [Spring Framework 7.0 Executor Qualification with @Async](https://github.com/spring-projects/spring-framework/blob/v7.0.5/framework-docs/modules/ROOT/pages/integration/scheduling.adoc) |
| 결정적 실행기 | `SyncTaskExecutor`는 **호출 스레드에서 동기 실행**하며 "간단한 테스트 상황"에 쓰라고 명시돼 있다. | 같은 문서의 `TaskExecutor Types` |
| `@Async` + `@Transactional` 순서 | 같은 메서드에 둘 다 있으면 프록시 순서에 따라 트랜잭션 시작 위치가 달라진다. **`SyncTaskExecutor`를 쓰면 같은 스레드에서 실행되어 순서 차이가 결과에 영향을 주지 않는다.** | 위 프록시 문서 + `SyncTaskExecutor` 특성 |
| `void @Async` 예외 | 반환형이 `void`인 `@Async` 메서드의 예외는 호출자에게 전파되지 않고 `AsyncUncaughtExceptionHandler`로 간다. 테스트는 예외가 아니라 **부수 효과**로 판정해야 한다. | `@Async` 계약(공식 문서 동일 절) |
| `ScopedValue` 바인딩 | `CmScopedHelper.CTX`는 `ScopedValue.newInstance()`이며 `ScopedValue.where(...).run/call`로만 바인딩된다. 바인딩은 **스레드 + 어휘 스코프 한정**이다. | `now-cm/now-cm-cmm/.../CmScopedHelper.java:7`, `CmRequestContextFilter.java:47`, `CmRequestContextTest.java:31`, `:96-105` |
| 컨텍스트 캡처 시점 | 데코레이터는 **제출 시점**에 `ctx`를 캡처하고, 없으면 원본 task를 그대로 실행한다. | `CmRequestContextTaskDecorator.java:18`, `:23`, `:36-40` |
| 대기 라이브러리 | **Awaitility 없음**. `CountDownLatch` + `await(timeout)`로 대기한다. | 루트 `build.gradle` 전체 및 저장소 검색 |

### 5.2 시나리오 (결정적)

공통 픽스처:
- H2 인메모리 + `create-drop`(Hibernate `Configuration`) + `JpaTransactionManager`.
- 리스너는 `@Bean`으로 등록하고 **직접 `on()`을 호출하지 않는다**(그러면 `@TransactionalEventListener`가 동작하지 않는다). 반드시 `ApplicationEventPublisher.publishEvent(...)`로 발행한다.
- 발행은 `TransactionTemplate.execute(...)` 안에서 수행한다(테스트가 트랜잭션 경계를 직접 소유 → 커밋/롤백 시점이 결정적).
- 이력 포트는 호출 횟수·전달 DTO를 기록하는 테스트 빈(또는 실제 체인)으로 둔다.

| ID | 시나리오 | 구성 | 기대 결과 (단언) | 결정성 |
|---|---|---|---|---|
| S0 | **등록 상태** | `AnnotationConfigApplicationContext`에 `ShareBeanConfig` 등록(필요 빈은 `registerBean`으로 stub). 전체 15개를 보려면 `AmBeanConfig`/`HrBeanConfig` + 협력 빈 stub 추가 | `getBeansOfType(com.nowone.cm.event.EventListener.class).size() == 2`(Share만) / == 15(전체). 미등록 클래스 이름은 목록에 없음 | 완전 결정적. JPA·스레드 불필요 |
| S1 | **커밋 시 호출** | `@EnableAsync` + **`SyncTaskExecutor`**(빈 이름 `taskExecutor`) + 리스너 빈 + `TransactionTemplate` | `execute` 정상 종료 후 이력 포트 호출 **1회**, 전달 DTO의 `actionType`/`targetType` 일치 | 완전 결정적(동기) |
| S2 | **롤백 시 미호출** | S1과 동일, `execute` 안에서 `status.setRollbackOnly()` | 이력 포트 호출 **0회** | 완전 결정적 |
| S3 | **트랜잭션 없이 발행** | S1과 동일하되 `TransactionTemplate` 없이 `publishEvent` | 호출 **0회** (`fallbackExecution=false`) | 완전 결정적 |
| S4 | **요청 컨텍스트 바인딩** | `ScopedValue.where(CmScopedHelper.CTX, ctx).run(() -> txTemplate.execute(...))` | 저장 DTO `sessionId="session-1"`, `requestId="request-1"`, `requestSeq=1` | 완전 결정적 |
| S5 | **컨텍스트 유실(실 실행기)** | 실제 `AsyncConfig` + `ThreadPoolTaskExecutor` + `CmRequestContextTaskDecorator`, `CountDownLatch`로 대기 | (a) 바인딩 후 제출 → 워커에서 동일 `ctx` 값으로 저장. (b) 미바인딩 제출 → `NO-SESSION`/`NO-REQUEST` sentinel로 저장 | latch 기반 결정적(시간 폴링 아님). 단 스레드 스케줄은 JVM에 의존 |
| S6 | **이력 DB 저장** | S1 구성 + 실제 `DefaultEventHistoryService` → `DefaultShareEventHistoryInterService` → `DefaultShareHistoryService` → `ShareHistoryJPAdapterRepository` + H2 | `now_share_history` row **1건**, `hist_checksum` 비어 있지 않음, `session_id`/`request_id` NOT NULL 충족 | 완전 결정적(동기) |

> S1~S4·S6은 `SyncTaskExecutor`를 써서 `@Async` 경계를 제거한다. 이는 **애노테이션 배선과 커밋 연동**을 증명하지만 **실제 비동기 실행**은 증명하지 않는다. 실제 비동기·전파는 S5가 담당한다. 두 축을 분리해야 "결정적으로 통과"와 "실제 실행기 검증"을 동시에 만족한다.

### 5.3 결정성 확보 방법
1. **`SyncTaskExecutor`**: `@Async`를 같은 스레드에서 실행. 커밋/롤백 truth table(S1~S4)에 사용. 공식 문서가 테스트 용도로 명시한 구현이다.
2. **`CountDownLatch`**: 실제 `ThreadPoolTaskExecutor`(S5)에서 이력 포트가 latch를 count down하고 테스트는 `await(5, SECONDS)`. Awaitility가 없으므로 이 방식이 유일한 표준 대안이다.
3. **`TransactionTemplate`**: `@Transactional` 서비스 프록시에 의존하지 않고 커밋/롤백을 테스트가 직접 제어. `@TransactionalEventListener`의 동기화 등록 조건을 명확히 만족한다.
4. **`proxyTargetClass = true`**: `@EnableAsync(proxyTargetClass = true)`, `@EnableTransactionManagement(proxyTargetClass = true)`. 선례: `CmsWebhookWorkerIntegrationTest.java:205`.
5. **`ScopedValue`는 `run`/`call` 범위 안에서 커밋까지 수행**: `transactionTemplate.execute`가 `run` 스코프 안에 있어야 AFTER_COMMIT 콜백 시점에 바인딩이 살아 있다. 스코프 밖으로 나간 뒤에는 `ctx()`가 `null`이다(`CmRequestContextTest.java:96-105`).
6. **부수 효과 단언**: `void @Async` 예외는 전파되지 않으므로 "예외 없음"이 아니라 "이력 1건"으로 판정한다.

### 5.4 구성 스케치(의사 코드, 실행하지 않음)

```java
@Configuration
@EnableAsync(proxyTargetClass = true)
@EnableTransactionManagement(proxyTargetClass = true)
static class ListenerCommitTestConfig {
    @Bean(name = "taskExecutor") TaskExecutor taskExecutor() { return new SyncTaskExecutor(); } // S1~S4
    @Bean EntityManagerFactory emf() { /* H2 + create-drop + ShareHistoryEntity */ }
    @Bean PlatformTransactionManager tm(EntityManagerFactory emf) { return new JpaTransactionManager(emf); }
    @Bean ModelMapper modelMapper() { return new ModelMapper(); }
    @Bean IdGenerator idGenerator() { return () -> "NOW" + UUID.randomUUID(); }
    @Bean ShareHistoryRepository shareHistoryRepository(EntityManagerFactory emf) { /* SharedEntityManagerCreator + JpaRepositoryFactory */ }
    @Bean ShareEventHistoryInterService shareEventHistoryInterService(ShareHistoryService s) { return new DefaultShareEventHistoryInterService(s); }
    @Bean ShareHistoryService shareHistoryService(IdGenerator g, ShareHistoryRepository r) { return new DefaultShareHistoryService(g, r, mock(RollbackEventInterService.class)); }
    @Bean EventHistoryService eventHistoryService(ShareEventHistoryInterService s) { return new DefaultEventHistoryService(s); }
    @Import(ShareBeanConfig.class) // 실제 등록 빈 재사용 (S0·S1)
}
```

- S0만 필요하면 위 JPA 빈 없이 `ShareBeanConfig` + `EventHistoryService` stub만으로 충분하다.
- 실제 `AsyncConfig`(S5)를 쓰려면 `@Import(AsyncConfig.class)`로 바꾸고 **`SyncTaskExecutor` 빈을 제거**한다(같은 `taskExecutor` 이름 충돌).

---

## 6) 이력 저장 경로 검증 가능성

### 6.1 경로
```
[등록 리스너]  ShareConfigEventListener.on(...)                     (now-share-service-default:33-49)
   └ EventHistoryService.add(event)                                  (now-cm-event:16,30)
      └ DefaultEventHistoryService.add                              (now-inter/common-impl:34-89)
         └ ShareEventHistoryInterService.addEvent(dto)              (now-share-inter:10-16)
            └ DefaultShareEventHistoryInterService.addEvent         (now-share-inter-default:19-27)
               └ ShareHistoryService.add                            (now-share-service:20)
                  └ DefaultShareHistoryService.add                  (now-share-service-default:50-58)
                     └ ShareHistoryJPAdapterRepository.add          (now-share-persistence-jpa:29, 상속 AbstractJPAAdapter:591-599)
                        └ now_share_history
```
- HR/AM 리스너 4개는 `DefaultEventHistoryService`를 거치지 않고 `ShareEventHistoryInterService`에 직접 넣는다(예: `HrUserMetaEventListener.java:120`). checksum 생성은 `DefaultShareEventHistoryInterService.addEvent`가 공통으로 수행한다(`DefaultShareEventHistoryInterService.java:20-24`, `AbstractShareEventHistoryInterService.java:20-33`).

### 6.2 스키마 정의 위치
- DBML(설계 SSOT): `docs/db/dbml/share.dbml:371-433` (`Table now_share_history`), 컬럼 `:372-400`, 인덱스 `:402-432`, 유니크 `(target_type, target_oid, target_version)` `:416`, 파티션 정책 `:435-478`.
- 엔티티: `now-share/now-share-persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/entity/ShareHistoryEntity.java:37-40`, `@Table(name="now_share_history")`.
- H2 DDL 파일: `now-mvc-server/now-admin-mvc-server/src/main/resources/sql/h2/db-schema.sql`에는 **`now_share_history`가 없다**(파일 내 `share` 검색 결과 0건, 파일 크기 5,455B). 따라서 H2 스키마는 `hbm2ddl.auto=create`(운영 서버, `application.yml:132`) 또는 테스트의 Hibernate `create-drop`(선례 `CmsWebhookWorkerIntegrationTest.java:214`)에 의존한다.

### 6.3 실제 컬럼 정의 (엔티티 기준)

| 컬럼 | Java 타입 | 길이/매핑 | Nullable | 비고 |
|---|---|---|---|---|
| `oid` | String | 50 | **NOT NULL** | `@Id`, 서비스가 생성(`DefaultShareHistoryService.java:53-55`) |
| `session_id` | String | 100 | **NOT NULL** | `ctxOrSystem` sentinel 가능(`CmScopedHelper.java:9-13`) |
| `request_id` | String | 100 | **NOT NULL** | 상동 |
| `request_seq` | Integer | — | NULL | `nextRequestSeq()`(`:52-54`) |
| `client_oid` | String | 50 | NULL | |
| `event_time` | Long | — | NULL | epoch millis |
| `actor_user_oid` | String | 50 | NULL | |
| `actor_client_ip` | String | 50 | NULL | |
| `actor_user_agent` | String | 250 | NULL | |
| `action_type` | String | 50 | **NOT NULL** | 이벤트 유형 |
| `target_type` | String | 50 | **NOT NULL** | blank면 저장 생략(`DefaultEventHistoryService.java:36-40`) |
| `target_oid` | String | 50 | NULL | |
| `target_key1` | String | 250 | NULL | |
| `target_key2` | String | 250 | NULL | |
| `target_version` | Integer | — | NULL | `getNextTargetVersion`(`:65`) |
| `hist_summary` | String | 500 | NULL | |
| `hist_reason` | String | 500 | NULL | |
| `hist_before` | String | `@JdbcTypeCode(LONG32VARCHAR)` | NULL | DBML은 `TEXT`(`share.dbml:389`) |
| `hist_after` | String | `@JdbcTypeCode(LONG32VARCHAR)` | NULL | DBML은 `TEXT`(`:390`) |
| `hist_system` | String | 20 | NULL | |
| `hist_checksum` | String | 100 | **NOT NULL** | null이면 서비스가 SHA-256 생성(`DefaultShareEventHistoryInterService.java:22-24`) |
| `rollback_oid` | String | 50 | NULL | |
| `first_str` | String | 250 | NULL | |
| `second_str` | String | 250 | NULL | |
| `third_str` | String | 250 | NULL | |
| `insert_user` | String | 100 | NULL | |
| `insert_time` | Long | — | NULL | 필드 초기화 `DateUtil.currentTime()`(`Entity:152`), DB 기본값 없음 |

### 6.4 H2에서 `now_share_history` 생성 가능성
- **구조상 가능성이 높다.**
  - PK는 애플리케이션이 채우는 `String oid`이고 시퀀스/identity가 없다.
  - NOT NULL 6개(`oid`, `session_id`, `request_id`, `action_type`, `target_type`, `hist_checksum`)는 모두 저장 경로에서 채워진다(§6.3 비고).
  - `LONG32VARCHAR`는 Hibernate가 CLOB 계열로 매핑하므로 H2에서 큰 문자열을 담을 수 있다.
  - DBML의 인덱스/유니크/파티션은 **엔티티에 선언돼 있지 않다**. 따라서 `create-drop`으로 만든 H2 테이블에는 `uk_share_history_target_version` 같은 제약이 **생기지 않는다**.
- **리스크/한계**
  - H2 2.5.252 + Hibernate 7.4.1 조합의 실제 DDL 생성 결과는 **실행 확인 필요**(이 작업에서 Gradle 미실행).
  - H2에는 운영의 유니크 제약·파티션이 없으므로 **중복 `target_version` 충돌, 파티션 프루닝, MySQL 파티션 제약**은 재현되지 않는다(`share.dbml:412-416`, `:435-478`).
  - 멀티테넌시 `SCHEMA` 모드(`application.yml:129-131`)를 켜면 H2 스키마 전환이 개입한다. 슬라이스에서는 `JpaConfig`를 로드하지 않아 회피한다.
  - `share.dbml`에는 `comp_oid` 컬럼이 없고 엔티티에도 없다. DTO의 `compOid`는 `convertToEntity`에서 매핑되지 않는다(`ShareHistoryJPAdapterRepository.java:113-141`). 이는 스키마 설계와 일치한다.

---

## 7) 증명되는 것 / 증명되지 않는 것

### 이 검증 설계로 증명되는 것
1. 관리자 서버의 실제 `*BeanConfig`가 등록하는 `com.nowone.cm.event.EventListener` 빈의 **정확한 목록**(15개)과, 미등록 18개가 목록에 없다는 사실(S0).
2. 등록된 리스너가 **커밋 후 정확히 1회** 호출되고, **롤백 시 0회**, **트랜잭션 없이 발행 시 0회**라는 `@TransactionalEventListener(AFTER_COMMIT)` 동작(S1~S3).
3. 요청 컨텍스트가 바인딩된 경우 `session_id`/`request_id`/`request_seq`가 그 컨텍스트에서 채워지고, 미바인딩이면 `NO-SESSION`/`NO-REQUEST` sentinel로 저장된다는 #183 정책(S4·S5).
4. 실제 `AsyncConfig` + `CmRequestContextTaskDecorator`가 **제출 시점 컨텍스트를 워커로 전파**하는지(S5).
5. 이력 체인이 실제 H2 `now_share_history`에 row를 남기고, NOT NULL·checksum이 충족된다는 사실(S6).

### 이 검증으로 증명되지 않는 것
1. **미등록 18개 리스너의 동작** — #182 결정에 따라 대상이 아니며, 이 검증으로 "이력이 유실된다/안 된다"를 말할 수 없다.
2. **운영 DB/방언/파티션/유니크 제약** — H2에는 `uk_share_history_target_version`과 월별 파티션이 없다.
3. **운영 트래픽에서의 실제 비동기 순서·풀 포화·거부 정책** — `SyncTaskExecutor` 시나리오는 비동기 경계를 제거하고, S5도 단일 제출만 본다.
4. **`AFTER_COMMIT` 콜백 스레드와 서블릿 필터 스코프의 실제 관계** — S4/S5는 테스트가 `ScopedValue` 스코프를 직접 만들므로, 실제 요청 스레드에서 커밋 콜백 시점에 스코프가 살아 있는지는 별개다.
5. **`@Async` + `@Transactional` 프록시 순서의 운영 구성별 차이** — 동기 실행기로 우회한 부분이다.
6. **`void @Async` 예외 처리(AsyncUncaughtExceptionHandler)의 운영 로그/알림** — 호출 횟수만 본다.
7. **전체 스위트/GenTest/관리자 서버 전체 회귀** — 금지 범위다.
8. **`DefaultEventHistoryService`를 거치지 않는 4개 리스너의 별도 체인** — S6은 Share 경로 1개만 본다.

---

## 8) 미해결·확인 필요 항목

| # | 항목 | 상태 | 근거/메모 |
|---:|---|---|---|
| 1 | H2 2.5.252 + Hibernate 7.4.1에서 `ShareHistoryEntity` DDL 생성 성공 여부 | **확인 필요(실행)** | `LONG32VARCHAR`→CLOB 매핑, `@Table` 이름. 이 작업에서 Gradle 미실행 |
| 2 | 관리자 서버 단일 테스트 클래스 실행 승인 | **확인 필요(정책)** | 금지 범위가 "전체 스위트/관리자 서버 테스트 실행"이므로, 후속에서 `--tests` 단일 클래스 실행 승인이 필요 |
| 3 | `testRuntimeClasspath`에 H2가 실제로 포함되는지 | **확인 필요(실행)** | `runtimeOnly` + Gradle `testRuntimeOnly extends runtimeOnly` 규칙으로 포함될 것으로 보나, `dependencyInsight`/`dependencies` 미실행 |
| 4 | 실제 요청 스레드에서 AFTER_COMMIT 콜백 시 `ScopedValue` 스코프 유지 여부 | **확인 필요(실행)** | `CmRequestContextFilter.java:47-50` + `@TransactionalEventListener` 조합. #183 보고서도 미검증으로 기록 |
| 5 | `@Async` + `@Transactional(REQUIRES_NEW)` 실제 프록시 순서 | **확인 필요(실행)** | 33개 공통 패턴. `SyncTaskExecutor`로 우회 가능하나 운영 순서는 별개 |
| 6 | `AsyncConfig`의 `ThreadPoolTaskExecutor`가 `initialize()` 없이도 테스트에서 기동하는지 | **확인 필요(실행)** | `AsyncConfig.java:16-34`는 `initialize()`를 호출하지 않음. Spring이 `InitializingBean`으로 호출할 것으로 보나 실행 미확인 |
| 7 | 시드 SQL(`init-share-data.sql`)이 `now_share_history`에 데이터를 넣는지 | 확인됨(무관) | `sql/h2` 내 `now_share_history` 검색 0건. 시드는 이력 테이블을 건드리지 않음 |
| 8 | `share.dbml`과 엔티티의 타입 차이(`TEXT` vs `LONG32VARCHAR`) | 확인됨(차이) | `share.dbml:389-390` vs `ShareHistoryEntity:113-119`. H2 검증은 엔티티 기준 |
| 9 | DBML 인덱스/유니크가 엔티티에 없음 | 확인됨(차이) | `share.dbml:402-432` vs 엔티티 전체. H2는 이 제약을 재현하지 못함 |
| 10 | 후보 B에서 실제 `CmRequestContextTaskDecorator` 사용 | **확인 필요(의존성)** | `now-cm-webmvc` 미의존. 추가 시 `testImplementation` 필요 |
| 11 | 후보 C의 spring-orm/spring-test 전이 포함 여부 | **확인 필요(실행)** | `now-hr-service-default/build.gradle:30-45`에 테스트 의존성 없음 |
| 12 | 등록 15개 전체를 한 컨텍스트에서 단언할 때 필요한 stub 빈 목록 | **확인 필요(구성)** | `AmBeanConfig:55-117`, `HrBeanConfig:40-70`의 생성자 인자 전체를 stub으로 제공해야 함 |
| 13 | `AmRoleSubjectRepository` `@Primary` 라우팅 빈 | 확인됨(주의) | `AmBeanConfig:31-37` `pickBean`은 기본 이름 `amRoleSubjectJPAdapterRepository` 빈이 없으면 기동 실패(`AbstractRoutingConfigSupport.java:7-15`) |
| 14 | `share.dbml`이 운영 SSOT인지, H2 DDL을 별도로 관리하는지 | **확인 필요(정책)** | `sql/h2/db-schema.sql`에 이력 테이블 없음. `application.yml:103-104`의 `schema-locations`는 주석 처리 |
| 15 | 후보 A에서 `JpaConfig`를 로드하지 않고 리포지토리를 쓰는 방식의 정합성 | 확인됨(가능) | 선례 `CmsWebhookWorkerIntegrationTest.java:203-246`가 `JpaRepositoryFactory` + `SharedEntityManagerCreator`로 동일 방식 사용 |

---

## 부록: 주요 근거 명령(읽기 전용)
- `extends AbstractEventListener` 전수 검색 → 운영 33건(+테스트 1건).
- `@TransactionalEventListener|@Async|@EventListener` 검색 → 리스너 33개 모두 `AFTER_COMMIT` + `@Async` + `REQUIRES_NEW`.
- `*EventListener.java` 대상 `@Component|@Service|@Repository|@Configuration` 검색 → 0건.
- `now_share_history` 검색 → `ShareHistoryEntity`, `ShareHistoryJPAdapterRepository`, `share.dbml`, GenTest 1건.
- `awaitility|Awaitility` 검색 → 문서 1건 외 0건.
- `AnnotationConfigApplicationContext|SpringJUnitConfig|ApplicationContextRunner` 검색 → `now-cms-service-default` 테스트 3건(선례).
