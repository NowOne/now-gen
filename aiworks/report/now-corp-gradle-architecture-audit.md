# Gradle 멀티프로젝트 아키텍처 및 리팩토링 진단 리포트

## 1. Executive Summary

`now-corp`는 회사·그룹 트리·회사–스키마 매핑을 관리하는 14개 Gradle 하위 모듈이다. JDK 25, Gradle Wrapper 9.1.0, Spring Boot 4.1.2, Spring Data JPA 및 GraphQL을 사용한다(`settings.gradle:67–80`, `build.gradle:25–30,81–87`, `gradle/wrapper/gradle-wrapper.properties:3`, `docs/db/dbml/corp.dbml:39–143`).

**건강도: 개선 필요.** 업무와 JPA 어댑터 사이에 저장소 계약은 있으나, 스키마 라우팅 데이터가 서로 다른 키와 캐시 경로로 관리되고 서버 조립 회귀 테스트가 없다. 우선순위는 **① 스키마 조회 일관성 [SAFE-01] ② 동일 FQCN 엔티티 변형의 배타적 조립 [BUILD-01] ③ 회사 변경 전 이미지 및 캐시 갱신 계약 [SAFE-02]**이다.

기준 HEAD `b9c4b6b67`. 등록된 모노레포 빌드 166개를 정적으로 읽고 관련 코드를 대조했다. `now-corp/GLOSSARY.md`는 없어서 `docs/specs/now-corp/GLOSSARY.md`와 Corp DBML을 사용했다. Graphify는 관련 관계 탐색에 사용했으며 수치와 판정은 원본 기준이다. 빌드·테스트·GenTest는 실행하지 않았다.

## 2. 서브모듈 토폴로지 및 의존성 매트릭스

모듈명에서 `now-corp-`, `CM:`에서 `:now-cm:now-cm-`를 생략했다. 라인은 각 모듈의 `build.gradle` 기준이며 A=`api`, I=`implementation`.

| 모듈명 | 책임 요약 | 주요 의존 모듈 | 주요 이슈 |
| --- | --- | --- | --- |
| `cmm` | 회사·그룹·스키마 DTO/이벤트 | A CM:cmm/event (32–33) | 같은 DTO가 관리·inter로 전달 |
| `inter` | 회사 및 스키마 조회 계약 | A cmm (31) | 일괄/단건 키 의미 불일치 |
| `inter-default` | 조회 구현과 L1/L2 캐시 | A CM:cache, service, inter (33–36) | 쓰기 경로와 무효화 미연결 |
| `service` | 회사·그룹·스키마 업무 계약 | A CM:service, cmm (35–37) | CRUD와 특화 트리 규칙의 진입점 |
| `service-default` | 회사 이벤트, 그룹 이동·상태, 스키마 CRUD | A CM:cache/crypto/event, persistence, service (36–41) | 직접 사용하지 않는 API 의존 후보 |
| `persistence` | 도메인 저장소 인터페이스 | A CM:repository, cmm (34–36) | 실제 JPA와 분리할 가치 있음 |
| `persistence-jpa` | 어댑터·JPA 저장소 | A CM:data-jpa, persistence; I persistence-jpa-entity (36–40) | 엔티티 변형을 고정 선택 |
| `persistence-jpa-entity` | 기본 JPA 엔티티 3종 | I CM:data-jpa (34) | 대체 모듈과 FQCN 동일 |
| `persistence-jpa-entity-schema` | `public_schema`를 명시한 변형 3종 | I CM:data-jpa (34) | 선언된 생산 유입 간선 없음 |
| `graphql-service` | GraphQL 계약과 스키마 | A CM:graphql-service, service (28–30) | 업무 계약이 전이 노출 |
| `graphql-service-default` | GraphQL 업무 위임 | A graphql-service (29) | 단순 위임 구현 별도 발행 |
| `graphql-service-default-controller` | 조회·변경 resolver | A CM:graphql-controller, graphql-service (31–33) | 통합 서버와 조립 차이 |
| `webmvc` | 현재 추적 소스 없는 MVC 자리 | I CM:data/webmvc, service (28–31) | WebFlux 전이 검증 필요 |
| `webmvc-server` | 독립 Boot 앱 | I CM:crypto-bc/data/graphql/webmvc/webmvc-boot, service-default, persistence-jpa, webmvc (62–73) | GraphQL 조립 비활성 선언 |

```text
webmvc-server --I--> service-default, persistence-jpa, webmvc
webmvc --I--> service
inter-default --A--> inter, service
service-default --A--> service, persistence
persistence-jpa --A--> persistence; --I--> persistence-jpa-entity
graphql-service-default, graphql-service-default-controller --A--> graphql-service
graphql-service --A--> service
inter, service, persistence --A--> cmm
persistence-jpa-entity-schema : Corp 내부 유입 없음
```

활성 `project(...)` 비테스트 선언 기준 내부 16·외부 송신 20·외부 수신 9개 간선이며 Corp가 포함된 순환은 없다. 내부 최장 3간선, 외부 포함 최장 6간선(`graphql-service-default → graphql-service → CM:graphql-service → CM:service → CM:repository → CM:data → CM:cmm`). 통합 관리 서버는 Corp 구현·JPA·GraphQL·MVC를 직접 조립한다(`now-mvc-server/now-admin-mvc-server/build.gradle:99–105`). `CM:cmm`은 모노레포 직접 소비 37개·직간접 159개인 공통 허브지만, Corp에서는 엔티티와 캐시 경계가 더 직접적인 리팩토링 대상이다.

**Git 이력:** `git log -50 --no-merges --name-only -- now-corp`로 얻은 45개(2026-05-30 `061854db9` ~ 2026-11-25 `df5bfd1f7`). 이름 변경은 경로별, 동시 변경은 커밋별 한 번씩 집계했다.

| 변경 집중 파일 | 커밋 수 |
| --- | ---: |
| `now-corp/now-corp-persistence-jpa/src/main/java/com/nowone/corp/persistence/jpa/CorpGroupJPAdapterRepository.java` | 19 |
| `now-corp/now-corp-service-default/src/main/java/com/nowone/corp/service/impl/DefaultCorpGroupService.java` | 17 |
| `now-corp/now-corp-persistence-jpa/src/main/java/com/nowone/corp/persistence/jpa/CorpSchemaJPAdapterRepository.java` | 11 |
| `now-corp/now-corp-inter-default/src/main/java/com/nowone/corp/inter/impl/DefaultCorpModelInterService.java` | 9 |

동시 변경 상위: `persistence-jpa/service-default` 9회(Jaccard 0.30), `cmm/service-default` 7회(0.35), `inter/inter-default` 6회(0.60). 빈도가 높은 그룹 트리 서비스와 어댑터는 공동 계약 테스트의 우선 대상이다. 이력상의 REST 경로는 현재 모듈 수에 포함하지 않았다.

## 3. 영역별 상세 진단 및 리팩토링 후보

### [BUILD-01] 엔티티의 이중 정의와 선택 규칙 부재
- **심각도 / 난이도:** High / M
- **근거 위치:** `now-corp/now-corp-persistence-jpa/build.gradle:36–40`, `now-corp/now-corp-persistence-jpa-entity/src/main/java/com/nowone/corp/persistence/jpa/entity/CorpSchemaEntity.java:11–37`, `now-corp/now-corp-persistence-jpa-entity-schema/src/main/java/com/nowone/corp/persistence/jpa/entity/CorpSchemaEntity.java:11–37`, `now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/spring/config/JpaConfig.java:18–20,40–51`.
- **현재 문제점:** 기본 모듈과 변형 모듈이 `CorpSchemaEntity` 등 3개 클래스를 동일 패키지명으로 제공한다. 한쪽은 기본 스키마, 다른 쪽은 `public_schema`를 하드코딩한다. 현재 빌드는 기본 모듈만 의존하고 변형은 include만 되어 있다. 둘을 함께 가져오는 후속 조립에서 클래스 중복을 차단하는 계약이 소스에 드러나지 않는다.
- **리팩토링 방향:** 현재 운영에서 요구하는 매핑을 확인해 기본 엔티티의 단일 출처를 만든다. 두 매핑을 계속 지원해야 한다면 서버가 하나만 선택하도록 같은 Gradle capability를 선언하고 JAR 중복 클래스 검사를 추가한다.
- **기대 효과 & 주의사항:** 엔티티와 DBML의 동기화 지점이 줄어든다. 변형 좌표를 외부에서 사용하는지는 미확인이므로 제거 전에 확인하고, 단일 스키마 검증에서 테이블 매핑과 CRUD를 확인한다.

### [BUILD-02] 내부 서비스의 재노출과 반복 빌드 설정
- **심각도 / 난이도:** Medium / M
- **근거 위치:** `now-corp/now-corp-graphql-service/build.gradle:26–37`, `now-corp/now-corp-graphql-service-default/src/main/java/com/nowone/corp/graphql/service/impl/DefaultCorpSchemaGqlService.java:13–26`, `now-corp/now-corp-service-default/build.gradle:30–51`, `now-corp/now-corp-webmvc/build.gradle:24–37`, `build.gradle:32–39,55–87,103–123,274–319`.
- **현재 문제점:** GraphQL 계약이 업무 서비스 모듈을 `api`로 가져오고 스키마 기본 구현은 생성자 위임만 한다. 소스 없는 `webmvc`가 WebFlux를 런타임에 전달하며, 루트의 JUnit 설정과 모듈별 JUnit 설정이 중복된다. 루트 `mavenLocal()` 우선 해석과 HTTP 허용 출판 설정은 CI/로컬 재현성 및 전송 정책에 영향을 줄 수 있다. 실제 버전 충돌·CVE 적용은 확인하지 않았다.
- **리팩토링 방향:** GraphQL 계약은 `api cmm`, 실제 위임 구현은 업무 서비스에 직접 의존하도록 분리한다. 공개 생성자 타입과 외부 소비자는 전수 확인한다. WebFlux는 양쪽 서버의 런타임 해석을 보고 줄이고, 발행/툴체인/테스트는 `build-logic` convention으로 옮긴다. `gradle/libs.versions.toml`은 현재 없다.
- **기대 효과 & 주의사항:** 계약 외 타입 유입을 줄인다. Gradle POM/메타데이터, 저장소 HTTPS 사용, 두 서버 기동을 기준선과 비교하고 간접 의존 사용 여부는 `dependencyInsight`로 확인한다.

### [MOD-01] 독립 서버와 통합 서버의 GraphQL 기능 계약 불일치
- **심각도 / 난이도:** Medium / M
- **근거 위치:** `now-corp/now-corp-webmvc-server/build.gradle:68–73`, `now-corp/now-corp-webmvc-server/src/main/resources/application.yml:21–30`, `now-mvc-server/now-admin-mvc-server/build.gradle:99–105`, `now-mvc-server/now-admin-mvc-server/src/main/resources/application.yml:41–47`, `now-corp/now-corp-graphql-service-default/src/main/java/com/nowone/corp/graphql/service/impl/DefaultCorpSchemaGqlService.java:19–26`.
- **현재 문제점:** 독립 서버의 GraphQL 구현·컨트롤러 의존은 주석 처리되었으나 스키마 경로는 설정되어 있다. 통합 서버는 resolver를 조립하고 다른 스키마 검색 위치를 갖는다. 순수 위임 클래스의 모듈을 따로 고치는 것만으로 두 서버의 스키마/빈 조합 정합성을 확인할 수 없다.
- **리팩토링 방향:** 독립 앱이 검증용인지 제품 배포 단위인지 먼저 확정한다. 서버에서 같은 출처의 스키마와 표준 조립 단위를 사용하고, 순수 CRUD 위임은 스키마 계약을 유지하면서 어댑터 내부로 옮긴다.
- **기대 효과 & 주의사항:** 스키마와 resolver를 한 경로로 검증한다. 독립 앱의 부팅 실패 여부는 관측하지 않았고, 기존 Bean 이름과 외부 Maven 소비자는 이동 전 확인한다.

### [SAFE-01] 회사–스키마 조회의 키 기준 및 캐시 일관성
- **심각도 / 난이도:** High / M
- **근거 위치:** `now-corp/now-corp-inter-default/src/main/java/com/nowone/corp/inter/impl/DefaultCorpModelInterService.java:57–119`, `now-corp/now-corp-service-default/src/main/java/com/nowone/corp/service/impl/DefaultCorpSchemaService.java:22–51`, `now-inter/common-impl/src/main/java/com/nowone/common/service/impl/DefaultSchemaInterService.java:16–29`, `docs/db/dbml/corp.dbml:112–143`.
- **현재 문제점:** `getSchemaMap()`은 스키마 레코드 `oid`를 키로, `getSchema(compOid)`는 회사 OID를 검색 조건으로 사용한다. 일괄 맵의 소비를 확인하지 못했으므로 두 메서드가 같은 의미여야 하는지는 계약 결정이 필요하다. 단건은 복수 활성 매핑에 대해 명시적 정렬/검증 없이 `getFirst()`로 선택하며, 전체/회사별 캐시를 작성하는 코드와 활성 매핑을 바꾸는 CRUD가 연결되지 않는다. 현재 단건 조회는 공통 스키마 해석에 실제 사용된다.
- **리팩토링 방향:** `회사 OID → 활성 스키마 ID`와 관리 목록의 식별자를 명명·타입으로 구분한다. 활성 매핑의 단일성 규칙을 승인 후 DBML 및 저장 경계에서 보장하고, 커밋 후 전체·회사별 키를 같이 무효화한다.
- **기대 효과 & 주의사항:** 활성 변경 후 오래된 매핑을 줄인다. 기존 복수 매핑을 조사하고 캐시 롤오버 및 매핑 없음의 기존 `defaultValue` 동작을 유지한다. 실제 스키마 오라우팅은 관측하지 않았다.

### [SAFE-02] 회사 수정 이벤트가 원본 대신 요청 DTO를 전달
- **심각도 / 난이도:** Medium / S
- **근거 위치:** `now-corp/now-corp-service-default/src/main/java/com/nowone/corp/service/impl/DefaultCorpCompanyService.java:50–102`, `now-corp/now-corp-service-default/src/main/java/com/nowone/corp/service/impl/DefaultCorpGroupService.java:67–85`, `now-corp/now-corp-inter-default/src/main/java/com/nowone/corp/inter/impl/DefaultCorpModelInterService.java:123–139`, `now-inter/common-impl/src/main/java/com/nowone/common/service/impl/DefaultEventHistoryService.java:28–43`.
- **현재 문제점:** 회사 `edit()`은 변경 요청을 이벤트의 이전 값 자리에 넣는 반면, 그룹 `edit()`과 회사 `remove()`는 저장 전 조회 DTO를 전달한다. 실제 회사 이벤트 구독은 생산 코드에서 확인하지 못했지만, 공통 감사 기록 구현에서 이 이벤트를 사용하면 `histBefore`가 실제 이전 값과 달라진다. 회사 읽기 캐시도 Corp 쓰기 경로의 무효화와 연결되지 않는다.
- **리팩토링 방향:** 저장 전 스냅샷과 결과를 이벤트 계약으로 고정하고, 필요한 경우 커밋 후 회사 데이터 캐시를 지운다. 대량 등록은 행별 이벤트를 유지하되 처리량을 측정해 전용 배치 경계를 설계한다.
- **기대 효과 & 주의사항:** 이벤트 재사용 시 변경 전후 값이 신뢰할 수 있게 된다. `addAll()`의 현재 단일 트랜잭션과 이벤트 건수는 유지하고, 이벤트 실패가 DB 쓰기에 미치는 영향도 검증한다.

### [SAFE-03] 통합 서버의 기본 스키마 조회가 JDBC 연결을 반환하지 않음
- **심각도 / 난이도:** Medium / S
- **근거 위치:** `now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/spring/config/JpaConfig.java:24–42`, `now-mvc-server/now-admin-mvc-server/build.gradle:99–105`.
- **현재 문제점:** Corp를 조립하는 통합 서버의 `tenantIdentifierResolver()`는 `ds.getConnection().getSchema()` 호출 후 얻은 연결을 닫지 않는다. 이 코드는 빈 초기화 경로이므로 요청마다 누수된다는 근거는 없지만 풀에서 빌린 연결이 반환되지 않을 수 있다. SQL 예외는 `printStackTrace()` 후 `NO_SCHEMA` 상태로 이어져 초기화 실패와 의도된 기본값을 구분하기 어렵다.
- **리팩토링 방향:** 스키마 확인 연결을 try-with-resources로 관리한다. 스키마 확인 실패의 허용 여부를 정하고, 허용한다면 구조화된 경고와 명시적 검증 결과로 남긴다.
- **기대 효과 & 주의사항:** 자원 수명과 초기화 실패가 명확해진다. 부팅 시 연결 반환을 대역으로 검사하고, 지원 DB의 `getSchema()` null 또는 예외 시 기존 설정 호환을 확인한다.

### [TEST-01] 트리의 동시 수정과 서버 매핑에 회귀 검증 부재
- **심각도 / 난이도:** High / M
- **근거 위치:** `now-corp/now-corp-service-default/build.gradle:43–51`, `now-corp/now-corp-service-default/src/main/java/com/nowone/corp/service/impl/DefaultCorpGroupService.java:67–145`, `now-corp/now-corp-persistence-jpa/src/main/java/com/nowone/corp/persistence/jpa/repository/CorpGroupJPARepository.java:33–62`, `docs/db/dbml/corp.dbml:100–101`, `docs/manual/source-generation-workflow.md:60–67`.
- **현재 문제점:** Corp 14개 모듈에 추적된 `src/test` 파일이 없다. 부모·형제 잠금, 일괄 순번 변경, 경로 재계산, 상태 전파는 한 업무 경로다. 두 요청이 같은 부모나 루트를 변경할 때 잠금과 유니크 제약이 어떻게 동작하는지 확인할 테스트가 없다. 부모 OID 잠금이 코드에 있고 일괄 UPDATE를 사용하므로 현재 증거로 N+1 또는 교착 상태를 단정할 수 없다.
- **리팩토링 방향:** 서비스에서는 실제 이전 DTO와 트리 명령, JPA에서는 두 트랜잭션의 순번/깊이/경로, 서버에서는 엔티티 선택과 GraphQL 등록을 별도로 검증한다.
- **기대 효과 & 주의사항:** JPA 어댑터를 유지하면서 부작용을 독립 검증할 수 있다. 루트 전체 테스트 대신 생성 테스트를 포함하지 않는 대상 태스크만 사용하고 운영 DB의 인덱스·잠금 방식은 별도로 확인한다.

## 4. 단계별 리팩토링 로드맵 (우선순위 실행 계획)

- **Phase 1 (Quick Wins - 낮은 리스크, 높은 효과):** 기본 스키마 확인용 연결 반환, 회사 이벤트 전후 이미지 계약 테스트, 중복 JUnit 설정 점검, 엔티티 중복 JAR 검사. 완료 기준은 기존 발행 좌표와 저장 경로가 유지되는 것이다.
- **Phase 2 (Structural Refactoring - 모듈 경계 재정비):** 스키마 조회 정합성과 캐시 무효화를 먼저 적용하고, 엔티티 변형의 배타적 선택 및 Gradle convention을 도입한다. 완료 기준은 선택된 엔티티 한 벌과 최신 매핑에 대한 일관된 조회다.
- **Phase 3 (Deep Architecture Improvement - 장기 과제):** 스키마/GraphQL 조립을 통합하고, 그룹 트리 명령의 변경·잠금·이벤트 동작을 하나의 업무 인터페이스로 캡슐화한다. 완료 기준은 두 서버 계약 및 트리 동시 변경 테스트다.

## 5. 다음 단계 제안

1. **회사–스키마 라우팅 RFC:** 일괄/단건 키 명세 → 복수 활성 데이터 확인 → 캐시 무효화 및 단일 스키마 계약 테스트.
2. **엔티티 아티팩트 선택 RFC:** 두 FQCN 집합 및 배포 소비자 인벤토리 → 기본/변형 배타성 → JAR·기동 검증.
3. **회사·그룹 이벤트 일관성 계획:** 회사 before-image 수정 → 이벤트/캐시 검증 → 트리 순번·경로 동시 변경 테스트.
