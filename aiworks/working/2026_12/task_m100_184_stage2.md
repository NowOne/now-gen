# #184 Stage 2 — 격리 Spring 컨텍스트 하네스·S0 빈 등록 검증

- **Issue / 마일스톤:** [NowOne/now-msa #184](https://github.com/NowOne/now-msa/issues/184) / `m100`.
- **워크트리 / 시작 기준:** `local/task184` / `f9e9b6d0e` (Stage 1), 작업 시작 시 변경 없음. 검증 중 오케스트레이터가 Stage 1 포맷 기준선을 `de02bbbea`에서 별도 정정했다.
- **범위:** 사전 일괄 승인([수행계획서 §6](../../plans/2026_12/task_m100_184.md#6-중단-조건롤백승인-게이트)). 신규 Stage 2 테스트 클래스만 실행하고 Stage 1 DDL 프로브는 변경하거나 재실행하지 않는다. `build.gradle`, 운영 코드 및 운영 설정은 변경하지 않았다.

## 1. 격리 컨텍스트와 빈 목록

`RegisteredEventListenerTestConfig`의 테스트 설정을 두 개의 `AnnotationConfigApplicationContext`에 명시적으로 조합한다. 관리자 서버 전체 기동은 시도하지 않았다. Boot 진입점, 컴포넌트 스캔, 운영 `JpaConfig`·`CommonSettingConfig`·`AsyncConfig`, `test-db` 프로필/시드, 운영 및 공유 DB를 사용하지 않는다.

| 슬라이스 | 빈 이름/역할 | 구현체 | 구분 |
| --- | --- | --- | --- |
| 등록 목록 | `amPermEventListener`, `amPermHashEventListener`, `amPermHashListEventListener`, `amPermSubjectCondEventListener`, `amPermSubjectEventListener`, `amResourceEventListener`, `amRoleEventListener`, `amRolePermEventListener`, `amRoleSbujectEventListener` | 각 이름의 첫 글자를 대문자로 바꾼 운영 리스너 타입(마지막은 `AmRoleSubjectEventListener`) | 실구현, `AmBeanConfig` |
| 등록 목록 | `hrGroupEventListener`, `hrGroupMetaEventListener`, `hrUserEventListener`, `hrUserMetaEventListener` | `HrGroupEventListener`, `HrGroupMetaEventListener`, `HrUserEventListener`, `HrUserMetaEventListener` | 실구현, `HrBeanConfig` |
| 공통 | `shareConfigEventListener`, **`shareGroupEventListener`** | `ShareConfigEventListener`, **`ShareGroupEventListener`** | 실구현, `ShareBeanConfig`; SHARE 동작용 슬라이스는 클래스 기반 프록시 사용 |
| 공통 | `eventHistoryService` | `RegistrationOnlyEventHistoryService` | 테스트 stub. `add` 호출은 허용하지 않음 |
| 등록 목록 | `amCacheInvalidationService`, `amPermHashService`, `amPermSubjectService`, `amResourceService`, `amRoleSubjectService` | 각 대응 서비스 인터페이스의 Mockito 대역 | 테스트 stub |
| 등록 목록 | `amRoleSubjectJPAdapterRepository`, `amRoleSubjectRepository` | `AmRoleSubjectRepository`의 Mockito 대역, 이 대역을 기본 후보로 선택하는 운영 `@Primary` 팩터리 | 첫 빈은 테스트 stub, 둘째 등록 정의는 실구현(반환 객체는 동일 stub) |
| 등록 목록 | `hrUserRepository`, `hrGroupRepository`, `hrGroupUserRepository`, `hrGroupService`, `shareEventHistoryInterService` | 각 대응 저장소·서비스 인터페이스의 Mockito 대역 | 테스트 stub |
| 등록 목록 | `hrUserSolidCache`, `idToOidCache`, `stringSolidCache` | `CmCache<HrUser.DTO>`, `StringCmCache`, `CmSolidCache<String>`의 Mockito 대역 | 테스트 stub, 운영 `@Qualifier` 이름·제네릭 유지 |
| 등록 목록 | `hrUserValidator`, `hrGroupValidator`, `hrUserMetaValidator`, `hrGroupMetaValidator`, `hrGroupUserValidator` | 각 대응 운영 HR 검증기 | 실구현, `HrBeanConfig` 전체 import에 따라 같이 등록 |
| SHARE 동작용 | `ApplicationEventPublisher`(주입 지점) | 현재 `AnnotationConfigApplicationContext` | Spring 실구현, 별도 이름 있는 빈 아님 |
| SHARE 동작용 | `springEventPublisher` | `SpringEventPublisher` (`now-cm-event-spring`) | 운영 실구현, 테스트에서 명시 등록 |
| SHARE 동작용 | `dataSource` | `EmbeddedDatabaseBuilder`가 만든 H2 `EmbeddedDatabase` | 실구현, 컨텍스트마다 별도 인메모리 DB·단일 `PUBLIC` 스키마, 종료 시 `shutdown` |
| SHARE 동작용 | `entityManagerFactory` | `LocalContainerEntityManagerFactoryBean`이 생성하는 Hibernate JPA `EntityManagerFactory` | 실구현, `ShareHistoryEntity`만 매핑, `create-drop` 및 `halt_on_error` |
| SHARE 동작용 | `transactionManager` | `JpaTransactionManager` | 실구현, `@EnableTransactionManagement(proxyTargetClass = true)` |
| SHARE 동작용 | `taskExecutor` | `SyncTaskExecutor` | Spring 실구현, 테스트용 동기 설정(D2 a), `@EnableAsync(proxyTargetClass = true)` |

등록 목록 슬라이스는 `InventoryConfig` 하나를 시작한다. SHARE 동작용 슬라이스는 `ShareEventJpaConfig`, `SynchronousAsyncConfig`, `HistoryStubConfig`를 조합한다. **운영 리스너의 `@Bean` 메서드를 복제하지 않고 실제 `AmBeanConfig`·`HrBeanConfig`·`ShareBeanConfig`를 import**한다. SHARE 동작용은 이 중 `ShareBeanConfig`만 import한다. 대표 리스너는 [Stage 1 결정](task_m100_184_stage1.md#1-등록-기준선과-d3-대표-리스너)대로 기존 발행 지점이 있는 `ShareGroupEventListener`이며, `ShareConfigEventListener`는 목록에만 포함한다.

## 2. S0 단언과 의미

- `listsExactlyTheFifteenListenersFromProductionBeanFactories`: 시작된 컨텍스트에서 `EventListener` 빈을 모두 조회하고 이름 및 대상 클래스의 전체 맵이 AM 9·HR 4·SHARE 2의 기준 맵과 일치해야 한다. 이 단언은 미등록 18개를 포함한 예상 외 리스너 빈 및 누락·이름/타입 변경을 검출한다.
- `registersTheRepresentativeListenerInTheReusableShareHarness`: H2/JPA/동기 실행기와 함께 시작된 컨텍스트에서 SHARE 리스너 두 개만 존재하며 대표 리스너가 클래스 기반 프록시인지 확인한다. 실제 `SpringEventPublisher` 및 `SyncTaskExecutor` 빈을 조회하고 `JpaTransactionManager`의 EMF·DataSource가 컨텍스트의 해당 빈과 동일한 객체인지 확인한다. 이는 인프라 조립 증거이지 전달·트랜잭션 동작 증거는 아니다.
- **두 슬라이스 공통:** 빈 정의의 팩터리 메서드 메타데이터에서 운영 구성 선언 클래스와 메서드명(대표: `ShareBeanConfig#shareGroupEventListener`)을 각각 단언한다. 대표 리스너의 실제 대상 객체에서 `eventHistoryService` 필드를 읽어 등록된 `RegistrationOnlyEventHistoryService`와 동일한 인스턴스인지 단언한다. stub이 컨텍스트에 존재한다는 사실만 검사하는 것이 아니다.

## 3. 검증 명령과 실행 기록

명령은 워크트리 루트에서 실행했다. 최초 세 검증 명령은 동일 인자에 `--dry-run`을 붙여 먼저 실행했으며 모두 종료 0이다. 태스크 그래프에서 테스트는 관리자 서버의 필터 지정 `test`만 대상으로 확인했다.

### 최초 실행

| 실행 명령 | 종료 코드 | JUnit(전체/성공/실패/오류/건너뜀) |
| --- | ---: | --- |
| `.\gradlew.bat :now-mvc-server:now-admin-mvc-server:test --tests "*RegisteredEventListenerIsolationS0Test*" --console=plain` | 0 | **2/2/0/0/0**, 신규 클래스 실제 실행 |
| `.\gradlew.bat :now-mvc-server:now-admin-mvc-server:compileJava --console=plain` | 0 | 해당 없음, `UP-TO-DATE` |
| `.\gradlew.bat :now-mvc-server:now-admin-mvc-server:spotlessJavaCheck --console=plain` | 1 | 해당 없음, 신규 두 파일과 기존 Stage 1 프로브에 포맷 위반 |
| `.\gradlew.bat :now-mvc-server:now-admin-mvc-server:spotlessApply "-PspotlessIdeHook=<신규 Java 2개의 쉼표 구분 절대경로>" --console=plain` | 0 | 해당 없음, `--dry-run`도 종료 0 |

최초에 Stage 1 프로브의 `DriverManagerDataSource` 선언 줄바꿈 위반도 함께 보고되었다. Stage 2의 포맷 명령은 신규 Java 두 파일만 대상으로 했으며, Stage 1 프로브는 수정하지 않았다. 오케스트레이터가 `de02bbbea`에서 기존 위반을 별도 정정했다. 정정 직후 모듈 `spotlessJavaCheck`와 동일 필터의 S0 테스트를 각각 재실행해 두 명령 모두 종료 0을 확인했다.

### 최종 확인 (`de02bbbea` 기준)

| 실행 명령 | 종료 코드 | JUnit(전체/성공/실패/오류/건너뜀) |
| --- | ---: | --- |
| `.\gradlew.bat :now-mvc-server:now-admin-mvc-server:test --tests "*RegisteredEventListenerIsolationS0Test*" --console=plain` | 0 | `UP-TO-DATE`, 이 호출에서 신규 실행 없음 |
| `.\gradlew.bat :now-mvc-server:now-admin-mvc-server:test --tests "*RegisteredEventListenerIsolationS0Test*" --rerun --console=plain` | 0 | **2/2/0/0/0**, 동일 필터를 유지하고 해당 태스크만 실제 재실행 |
| `.\gradlew.bat :now-mvc-server:now-admin-mvc-server:compileJava --console=plain` | 0 | 해당 없음, `UP-TO-DATE` |
| `.\gradlew.bat :now-mvc-server:now-admin-mvc-server:spotlessJavaCheck --console=plain` | 0 | 해당 없음, 정정 직후 실제 검사 성공, 최종 호출은 `UP-TO-DATE` |

### JUnit 실행 증거

최종 `--rerun`이 생성한 관리자 모듈의 `build/test-results/test/TEST-com.nowone.web.mvc.spring.event.RegisteredEventListenerIsolationS0Test.xml`(`2026-12-04T23:27:41.110Z`)에서 `tests="2" skipped="0" failures="0" errors="0"` 및 두 `<testcase>`를 직접 확인했다. 이 디렉터리의 JUnit XML은 해당 클래스 1개뿐이었다. 두 테스트 모두 컨텍스트 시작과 단언을 마친 뒤 `<system-out>`에 다음 결과를 남겼다(첫 줄 축약).

```text
S0 목록 (15): {amPermEventListener=class com.nowone.am.service.event.AmPermEventListener, ..., shareGroupEventListener=class com.nowone.share.service.event.ShareGroupEventListener}
S0 SHARE: 운영 ShareBeanConfig#shareGroupEventListener, 클래스 기반 프록시, 동일 EventHistoryService stub 주입 및 H2/JPA/동기 실행기 빈 확인
```

## 4. 미구현·남은 위험·Stage 3 진입 조건

- **Stage 3(S1~S4) 미구현·미실행:** 커밋 전 0회/후 1회, 롤백·무트랜잭션 0회 및 바인딩/미바인딩 요청 값 비교. Stage 3에서는 `ShareEventJpaConfig`와 `SynchronousAsyncConfig`를 재사용하고 `HistoryStubConfig` 대신 실제 `DefaultEventHistoryService`와 기록용 `ShareEventHistoryInterService`를 조합한다. `ShareGroup.Event.ADD`를 실제 발행기로 보내고 호출 횟수·전달 DTO를 단언한다.
- **Stage 4(S5~S6) 미구현·미실행:** 실제 `AsyncConfig`의 워커 전파 및 H2 이력 행 저장. S5에서는 동기 설정을 운영 `AsyncConfig`로 교체하고, S6에서는 이력 서비스/저장소 체인을 실구현으로 조립한다. S0는 이벤트·리스너 `on()` 호출, 커밋/롤백 시나리오, H2 행 쓰기를 하지 않는다.
- **증명 한계:** 관리자 전체 컨텍스트에서의 최종 등록·주입, 운영 프록시 순서, 서블릿 스코프 수명, 실제 운영 스레드풀(포화·거부)·재시도, 운영 트래픽·다중 서버는 증명하지 않는다. H2는 운영 방언·멀티테넌시·유니크/파티션 제약의 대체 증거가 아니다.
- **Stage 3 진입:** 사전 일괄 승인 범위, 검증 종료 코드 0·신규/기준선 초과 실패 0, 허용 파일 준수 및 강제 중단 조건 미해당을 오케스트레이터가 확인하고 Stage 2 커밋을 생성해야 한다. 이 작업에서는 커밋하지 않으므로 자동 진입하지 않는다.
- **범위 외 미실행:** 관리자 서버 전체 테스트, 전체 스위트, GenTest, 운영/공유 DB·DDL, Graphify 갱신, 커밋·push·merge·Issue 조작.
