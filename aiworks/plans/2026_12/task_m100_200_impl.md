# #200 구현계획서 v1 — now-cm-multi-tenant 품질 평가 후속

- [GitHub NowOne/now-msa #200](https://github.com/NowOne/now-msa/issues/200), `V1.0.0`/`m100`, `local/task200`, 기준 `3d89ffca166836dcf5522552c3588d35ad1e3935`.
- 작업지시자 “batch 모드 승인”: [수행계획서 v1](task_m100_200.md) §3~§6 및 Stage 1~3 사전 일괄 승인. 승인된 수행계획의 SHA-256은 `C158031D5824ADF5AD521A1DE4B3F2D78A558FE77D05EB16E69C92ED49607C13`.
- 상태 `IMPL_PLAN_DRAFTED`. 이 문서는 소스 변경·빌드/테스트·단계별 로컬 커밋을 허용하지 않는다. 이 구현계획과 실행 범위를 작업지시자가 승인한 뒤에만 Stage 1에 들어간다.

## 1. Stage 1 — 반환 계약 수정 및 단위 회귀

1. Worktree에서 `./gradlew.bat :now-cm:now-cm-multi-tenant:build --dry-run --offline --console=plain`을 실행한다. `now-cm-gen` 또는 다른 모듈 테스트가 연결되지 않은 것을 확인한 후, 변경 전 `test`·`spotlessCheck`를 `--offline --console=plain`으로 실행한다. `NO-SOURCE`는 0건 기준선이지 통과 테스트가 아니다. 결과가 이전 평가와 다르면 작업 범위·기준선부터 확인한다.
2. `SchemaMultiTenantConnectionProvider.releaseConnection()`의 복원 분기 조건은 그대로 둔다. 두 오류를 독립적으로 보존하고 닫기는 한 번만 시도한다: 복원 성공 시 닫기 실패를 그대로 전달하고, 복원 실패 시 동일 원인 객체를 재전달하면서 서로 다른 닫기 오류를 suppressed로 추가한다. 동일 예외 인스턴스는 자기 자신에게 억제 예외로 추가하지 않는다. 복원 실패 경고는 유지하고 반환 실패를 DEBUG만 남기고 삼키지 않는다. `getConnection()`과 `releaseAnyConnection()`의 실행 동작은 변경하지 않는다.
3. `SchemaMultiTenantConnectionProviderTest`에서 정상, 닫기만 실패, 복원만 실패, 복합 실패(공통 예외 인스턴스 포함)를 독립적으로 검증한다. 예외 identity·suppressed 목록·닫기 1회 및 필요 분기를 확인한다. 대역 probe는 별도 연결로 두고, null/공백/`NO_SCHEMA`, probe 종료, 기본 연결 위임, `unwrap` 성공·실패를 검증한다. 스키마 복원 분기는 JDBC 대역에만 적용한다.
4. `SchemaCurrentTenantIdentifierResolverTest`는 미바인딩 sentinel/명시 기본값, 바인딩된 빈 컨텍스트 및 빈 맵에서 기존 식별자 보존, 세션 검증 플래그를 확인한다. 바인딩은 `CmScopedHelper`의 프로덕션 스코프를 사용하며 resolver 운영 소스는 수정하지 않는다.

허용 소스는 provider 1개와 위 단위 테스트 2개다. 단계별 보고서와 승인된 계획·todo 문서도 함께 기록할 수 있다. `:now-cm:now-cm-multi-tenant:test`·`spotlessCheck` 종료 0, 두 클래스의 XML, 변경 범위 검토 후 Stage 1 로컬 커밋. 실패한 검증을 정상 Stage로 표시하지 않는다.

## 2. Stage 2 — 단일 기본 스키마 Hibernate 통합

- 대상 `build.gradle`에만 `testImplementation 'com.zaxxer:HikariCP'`, `testRuntimeOnly 'com.h2database:h2'`를 선언한다. 기존 Spring Boot BOM 4.1.2의 로컬 POM은 각각 7.0.2와 2.4.240을 가리키며 해당 JAR은 로컬 캐시에 있다. 루트 `h2Version` 값으로 덮어쓰거나 버전을 새로 고정하지 않는다. 실제 오프라인 해석 실패 시 BLOCKED로 기록한다.
- `SingleSchemaHibernateIntegrationTest`에서 고유한 `jdbc:h2:mem:` URL과 고정된 소규모 Hikari 풀을 만든다. Hikari, Hibernate 서비스 레지스트리·`SessionFactory`, 세션의 자원 스코프를 분리해 테스트 종료 시 닫는다. 외부 URL, 애플리케이션 프로필, 서버·테넌트 전환을 사용하지 않는다.
- Hibernate 7.4.1.Final에서 확인한 `MultiTenancySettings.MULTI_TENANT_CONNECTION_PROVIDER`와 `MULTI_TENANT_IDENTIFIER_RESOLVER`로 실제 provider/resolver 객체를 등록한다. 미바인딩 `NO_SCHEMA`로 JDBC의 기본 스키마를 사용하며 `JdbcSettings.CONNECTION_HANDLING`은 로컬 리소스 트랜잭션의 `DELAYED_ACQUISITION_AND_RELEASE_AFTER_TRANSACTION`으로 명시한다. 테스트에서만 사용하는 작은 테이블은 H2 기본 스키마에 만들고, 운영 DDL이나 업무 엔티티는 사용하지 않는다.
- Hibernate 세션의 JDBC 작업으로 기본 스키마를 관찰하고 한 트랜잭션에서 여러 statement를 실행한다. 커밋 및 롤백 후 각각 별도 세션에서 커밋 데이터만 보이는지 확인한다. 준비 종료 후 활성 연결 0을 기준선으로 확인하고 정해진 횟수의 세션·트랜잭션 닫기 직후 `HikariPoolMXBean` 활성 연결이 매번 기준선으로 복귀하는지 검사한다. 임의의 sleep이나 외부 DB에 기대지 않는다.

허용 소스는 대상 `build.gradle`과 통합 테스트 1개다. 대상 `build`·`spotlessCheck` 종료 0, JUnit XML에서 기존 단위 테스트와 실제 통합 테스트 실행·무실패를 확인하고 보고서와 함께 Stage 2를 커밋한다.

## 3. Stage 3 — 지원 정책·문서 및 정착 검증

- Git의 관리자 서버 조립과 추적 설정에서 `AFTER_STATEMENT`·JTA 의존을 확인한다. 착수 분석의 저장소 Java/YAML/properties 검색에는 해당 구성의 명시적 사용 근거가 없었다. 소스·설정과 Hibernate SPI를 재대조해 운영 지원 여부와 구분한다. 동일 트랜잭션 연결 재획득 보장이 없는 범용 provider는 기본안대로 `supportsAggressiveRelease()`에서 `false`를 반환하도록 하고 단위 회귀로 고정한다. `AFTER_STATEMENT` 보장이 필요한 기존 구성이 확인되면 범위 밖 구성을 바꾸지 않고 중단한다.
- provider의 비실행 DB별 예제 주석을 제거하고, `getConnection()`의 `close()` 시도가 물리 폐기를 보장한다는 뜻이 아님을 주석에 정확하게 표현한다(동작 유지). `docs/architecture/multi-tenant.md`에는 기능을 새로 약속하지 않고 보수적 지원 선언과 검증 경계를 남긴다.
- 허용 소스는 provider와 `SchemaMultiTenantConnectionProviderTest`, 매뉴얼이다. 단계·최종 보고와 todo/상태를 갱신한다. 정착 상태에서 아래 명령과 독립 리뷰를 거친다. 리뷰는 P1 예외·커밋/롤백·풀 기준선, P2 증거와 가정, 범위 및 금지 작업을 각각 대조한다.

```powershell
./gradlew.bat :now-cm:now-cm-multi-tenant:build :now-cm:now-cm-multi-tenant:spotlessCheck --offline --console=plain
$env:GRAPHIFY_VIZ_NODE_LIMIT='0'
graphify update .
git diff --check
```

JUnit XML은 `now-cm/now-cm-multi-tenant/build/test-results/test/TEST-*.xml`에서 클래스별 통과·실패·오류·건너뜀과 실제 실행 근거를 확인한다. Graphify 갱신 성공과 HTML 미생성을 확인하되 생성물은 커밋하지 않는다. 최종 보고서에 단일 스키마만 입증한 범위와 운영 DB·호스트 기동·스키마 전환·풀 부하 미실행을 명시한다. 성공 시에만 Stage 3 로컬 커밋 후 최종 승인 요청으로 이동한다.

## 4. 실행 통제 및 승인 요청

- 오케스트레이터가 각 단계의 기록·Git 작업·검증을 소유한다. 작성이 위임되면 허용 파일을 분리하고, 정착된 코드와 로그를 대조한 뒤 커밋한다. Java 작성에는 `java-coding-standards`를 적용하며, 기존 Gradle Spotless 검사에 맞춘다.
- 전 단계 허용 경로는 수행계획 v1 §5에 한정한다. 120분·30파일·6커밋 예산은 이번 **구현계획과 실행 범위 승인 후 실제 착수 시점**부터 계산한다. 7개 강제 중단 조건은 수행계획 v1 §6을 따른다. 범위 초과·검증 실패 시 다음 단계·커밋·대안 조치를 중단하고 마지막 성공 커밋을 보존한다.
- **이번 승인 대상:** 구현계획서 v1, §1~3 허용 경로의 소스·테스트·문서 변경, 파일 한정 포맷과 지정 검증, Stage 1~3 로컬 커밋. 사전 일괄 승인된 단계 범위는 변경하지 않는다. 최종 보고 승인, 통합·push·Issue 종료는 포함하지 않는다.
