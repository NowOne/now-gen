# Stage 02 · 아키텍처 및 공통 기반 평가

관리 서버에서 **Corp 회사 조회와 AM 역할 조회가 같은 GraphQL → 서비스 → 저장소 계약 → JPA 경로를 사용한다.** 두 도메인 모두 엔티티 변환을 JPA 어댑터 안에 두므로 업무 서비스가 영속성 구현을 직접 알 필요가 없다. 이 패턴은 새 조회 기능의 기준으로 삼을 수 있다. 원격 저장소 교체, 이름으로 선택할 수 있는 Bean, 편집할 GraphQL 스키마의 범위는 도메인마다 별도 확인이 필요하다.

| 항목 | 기준 |
|---|---|
| 회차 · 단계 · 대상 · 상태 | 2026-12-12 (KST) · 02 · 전체 저장소 · COMPLETED |
| 저장소 · 브랜치 · 커밋 | `D:/nowworks/now-msa` · `local/devel` · `e26e1cea5cb3deafe58508c3d45ec4f566e34ecb` |
| 시작 작업 트리 | 현재 회차의 Stage 01 보고서와 README만 미추적. Stage 01 이후 기준 커밋 및 추적 파일 변경 없음 |
| 검토 수준 | [Stage 01](01-project-discovery.md)의 Gradle 의존성 전수 분석, 대표 도메인·구성·테스트 소스 정적 추적. 이전 회차 [Stage 02](../2026-12-02/02-architecture-foundation.md)의 9개 발견 재검토 |
| 실행 기록 | Git 상태·변경 목록과 추적 파일, 빌드 선언, 소스·리소스를 조회했다. 133개 노드와 356개 직접 의존 쌍을 위상 정렬했다. Gradle·서버·테스트·생성기는 실행하지 않았다. |

## 영역별 판정

공통 평가 규칙의 0–4점을 적용했다. 3점은 해당 목적에 적합하며 제한적인 개선이 필요하다는 뜻이다.

| 영역 | 점수 | 판단 근거 | 발견 | 검증 한계 |
|---|---:|---|---|---|
| A 아키텍처 | 3 | 전체 선언 그래프는 비순환이며 Corp와 AM 모두 업무 서비스가 저장소 계약에 의존한다. 실행 SDL과 사본이 다르고 Bean 교체 가능 범위가 균일하지 않다. | 001–004, 006 | 프로젝트 선언 그래프와 코드 경로 기준. 실행 시 주입 그래프 미확인 |
| L 공통 프레임워크 | 3 | now-cm에서 업무 모듈로의 Gradle 역의존 0건. 트랜잭션, 조회 위임, DTO 변환과 요청 컨텍스트를 재사용한다. 원격 트리 연산과 테넌트 전환에는 구현별 제약이 있다. | 001, 002, 004–006, 009 | 컨텍스트 기동·DB 연결 반환·예외 응답은 정적 근거 |
| N 기술 지속 가능성 | 3 | toolchain·Wrapper·BOM 기준이 있고 생성 테스트도 분리됐다. 모듈별 버전 예외와 공개 SDL 변경의 영향 범위가 남는다. | 003, 007–009 | 실제 의존성 해석, 과거 소비자 호환, 운영 패치 수준 미검증 |

## 전체 구조의 이점과 비용

| 항목 | 현재 구조 | 이점 | 비용 및 판단 |
|---|---|---|---|
| 모듈 경계 | 122개 명시적 모듈 및 루트·상위 11개. 테스트·컴파일 전용을 포함한 선언 쌍 356개 모두 위상 정렬 성공 | 프로젝트 간 빌드 순서를 정할 수 있다 | 리플렉션·런타임 Bean 순환까지 입증하지 않는다 |
| 업무 경계 | 서비스·저장소·inter 계약을 구현에서 분리한다. 도메인 cmm은 공개 타입 소유자가 관리한다 | AM·Corp 양쪽에서 공통 CRUD를 재사용하고 별도 조회와 변환을 확장한다 | DTO 공개 시 필드 변경이 다른 도메인의 직렬화 계약에 전파된다 |
| 서버 조립 | 관리 서버가 58개 내부 프로젝트를 직접 참조하여 한 실행 JAR를 구성한다 | 조립 대상과 실제 구현의 위치가 명확하다 | 새 도메인은 빌드 의존, Bean, 스키마와 UI 연결을 함께 검토해야 한다. 도메인 독립 배포 증거는 없다 |
| 추상화 비용 | 조회 컨트롤러·GraphQL 서비스·업무 서비스가 같은 DTO로 위임한다 | 트랜잭션과 매핑 코드를 반복하지 않는다 | 단순 조회에도 여러 모듈을 거친다. 빈 WebMVC 모듈은 조립 역할을 명시해야 한다 |
| 스택·공존 | Boot 4.1.2, Java 25, Gradle 9.1.0. Hibernate/JPA 의존은 어댑터에, Spring RestClient는 원격 기반에 집중된다 | 대다수 호출자는 계약을 유지할 수 있다 | 공통 어댑터의 변환·잠금·예외 의미가 다르면 교체 시 영향이 생긴다 |
| 기술 의사결정 | HR·Login ADR은 경계 및 이벤트 결정을 기록한다. 모듈 매뉴얼은 공개 타입에 대한 api 사용을 설명한다 | 구현과 문서를 함께 검토할 기준이 있다 | 전체 공개 스키마의 변경 약속과 의존 버전 예외에는 별도 근거가 필요하다 |

Java 25의 Gradle 실행 및 toolchain 지원은 9.1.0부터다. Spring Boot 4.1 계열의 공식 요구 사항도 Gradle 9.x를 포함한다. 이는 선언 조합의 호환 근거다. 실제 해석된 라이브러리 및 조직의 유지보수 계약은 미검증이다. [Gradle 호환성 표](https://docs.gradle.org/current/userguide/compatibility.html) · [Spring Boot 4.1 시스템 요구 사항](https://docs.spring.io/spring-boot/4.1/system-requirements.html)

기존 코드와 신규 코드의 공존 사례로 `HttpUrlConnService:507–514`에 이전 호출자용 deprecated 메서드가 남아 있다. 이전 보고서의 deprecated 0건 집계는 현행 코드에 적용되지 않는다. 외부 라이브러리의 deprecated API 호출 전수 판정에는 컴파일 경고가 필요하다. [HttpUrlConnService](../../../../../now-cm/now-cm-web-http-client/src/main/java/com/nowone/cm/web/http/client/HttpUrlConnService.java)

## 대표 호출 흐름과 계약 호환성

| 흐름 | 코드에서 확인한 호출과 구현 | 교체 조건·검증 한계 |
|---|---|---|
| ① Corp GraphQL → JPA | `CorpCompanyQueryGqlController:25–27`이 조회 서비스를 전달한다. 공통 컨트롤러 `get:103` → `AbstractGqlService.get:35` → `AbstractCmService.get:46` → `DefaultCorpCompanyService.getRepository:43` → `CorpCompanyJPAdapterRepository`. 공통 어댑터 `get:620`이 엔티티를 읽고 도메인 어댑터가 DTO로 변환한다. | 서비스 계약은 엔티티를 노출하지 않는다. 실제 SQL과 직렬화 결과는 미확인. [CorpCompanyQueryGqlController](../../../../../now-corp/now-corp-graphql-service-default-controller/src/main/java/com/nowone/corp/graphql/controller/CorpCompanyQueryGqlController.java) · [DefaultCorpCompanyService](../../../../../now-corp/now-corp-service-default/src/main/java/com/nowone/corp/service/impl/DefaultCorpCompanyService.java) · [CorpCompanyJPAdapterRepository](../../../../../now-corp/now-corp-persistence-jpa/src/main/java/com/nowone/corp/persistence/jpa/CorpCompanyJPAdapterRepository.java) |
| ① AM 비교 | `AmRoleQueryGqlController:25` → `DefaultAmRoleGqlService:22` → `DefaultAmRoleService:33–42` → `AmRoleRepository` → `AmRoleJPAdapterRepository:35–54`. 전용 조회 `listRoleByUser:108`도 저장소 계약에 위임한다. | 동일 공통 기반 위에서 역할별 조회를 추가할 수 있다. [AmRoleQueryGqlController](../../../../../now-am/now-am-graphql-service-default-controller/src/main/java/com/nowone/am/graphql/controller/AmRoleQueryGqlController.java) · [DefaultAmRoleGqlService](../../../../../now-am/now-am-graphql-service-default/src/main/java/com/nowone/am/graphql/service/impl/DefaultAmRoleGqlService.java) · [DefaultAmRoleService](../../../../../now-am/now-am-service-default/src/main/java/com/nowone/am/service/impl/DefaultAmRoleService.java) · [AmRoleJPAdapterRepository](../../../../../now-am/now-am-persistence-jpa/src/main/java/com/nowone/am/persistence/jpa/AmRoleJPAdapterRepository.java) |
| ② Persistence 계약 → REST | `AbstractRestRepository`가 `AbstractCmRestClient`를 상속한다. `get:52`는 요청 DTO와 서비스 이름을 조립하고 `AbstractRestClient`에서 HTTP POST 및 응답 변환으로 이어진다. | 내부 직접 소비자 0개로 활성 원격 서버까지의 연결을 확인할 수 없다. `AbstractTreeRestRepository:68–80`은 루트 이동과 배타 잠금을 거부한다. 로컬 트랜잭션에 의존하는 호출자의 대체 구현으로 사용하려면 연산별 계약 검증이 필요하다. [AbstractRestClient](../../../../../now-cm/now-cm-restclient-service/src/main/java/com/nowone/cm/restclient/AbstractRestClient.java) · [AbstractTreeRestRepository](../../../../../now-cm/now-cm-restclient-service/src/main/java/com/nowone/cm/restclient/AbstractTreeRestRepository.java) · [AbstractTreeRestRepositoryTest](../../../../../now-cm/now-cm-restclient-service/src/test/java/com/nowone/cm/restclient/AbstractTreeRestRepositoryTest.java) |
| ③ 도메인 간 inter | 회사 변경 액션 `getCompany:56` → `CorpModelInterService` → `DefaultCorpModelInterService.getCompany:123` → 캐시 또는 `corpCompanyService.get:131`. 같은 액션이 스키마 계약을 통해 회사 매핑을 얻는다. | 동일 프로세스에서 계약을 호출한다. 원격 호출의 재시도·부분 실패 의미는 별도다. [DefaultChangeCompanyRestHttpAction](../../../../../now-inter/web-admin-impl/src/main/java/com/nowone/web/admin/http/action/impl/DefaultChangeCompanyRestHttpAction.java) · [DefaultCorpModelInterService](../../../../../now-corp/now-corp-inter-default/src/main/java/com/nowone/corp/inter/impl/DefaultCorpModelInterService.java) · [DefaultSchemaInterService](../../../../../now-inter/common-impl/src/main/java/com/nowone/common/service/impl/DefaultSchemaInterService.java) |
| ④ 공통 기능 → 소비 프로젝트 | Corp·AM 조회가 같은 `@SchemaMapping`, 서비스 위임, 읽기 전용 트랜잭션 및 JPA 변환을 사용한다. REST 예외는 관리 서버가 공통 추상 핸들러를 상속하고 REST advice의 대상 패키지·타입을 지정한다. | 공통 형식 `CmmResponse`와 HTTP·GraphQL 응답 경계를 구분해야 한다. 등록 범위 밖의 응답 형식은 컨트롤러별 확인이 필요하다. [AbstractBaseQueryGqlController](../../../../../now-cm/now-cm-graphql-controller/src/main/java/com/nowone/cm/graphql/controller/AbstractBaseQueryGqlController.java) · [AbstractCmService](../../../../../now-cm/now-cm-service/src/main/java/com/nowone/cm/service/abst/AbstractCmService.java) · [GlobalErrorRestExceptionHandler](../../../../../now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/spring/exception/GlobalErrorRestExceptionHandler.java) |
| ⑤ 서버 → Bean → 구현 | `AmBeanConfig:31–36`의 primary 저장소가 타입별 후보 맵을 받고 설정 키의 기본값으로 `amRoleSubjectJPAdapterRepository`를 선택한다. `pickBean`은 이름이 없으면 예외를 낸다. JPA 구현의 `@Repository` 이름도 일치한다. | 이 교체 방법은 해당 설정 키에 한정된다. `test/test-db`는 DB 프로필이고 AM 구현 선택은 별도 설정이다. [AmBeanConfig](../../../../../now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/spring/config/bean/AmBeanConfig.java) · [AbstractRoutingConfigSupport](../../../../../now-cm/now-cm-webmvc-boot/src/main/java/com/nowone/web/mvc/spring/config/AbstractRoutingConfigSupport.java) · [AmRoleSubjectJPAdapterRepository](../../../../../now-am/now-am-persistence-jpa/src/main/java/com/nowone/am/persistence/jpa/AmRoleSubjectJPAdapterRepository.java) |

## 공통 프로젝트별 평가

표의 점수는 해당 모듈에서 추적한 책임 범위에 적용한다. 나머지 공통 모듈은 아래 소비 관계표로 영향 범위를 제시한다. 개별 모듈의 품질 평가는 Stage 03 대상이다.

| 프로젝트 | 주요 책임 | A | L | N | 강점과 제약 |
|---|---|---:|---:|---:|---|
| now-cm-service / repository | 트랜잭션 CRUD와 저장 계약 | 3 | 3 | 3 | 업무 서비스가 getRepository로 교체점을 제공한다. 원격 구현은 연산 의미를 별도로 확인해야 한다. |
| now-cm-data-jpa | JPA 조회·DTO 변환 | 3 | 3 | 3 | 직접 소비자 13개. 한 곳의 변환 변경이 여러 저장소에 전파된다. |
| now-cm-graphql-controller / graphql-service | GraphQL 입출력·서비스 위임 | 3 | 3 | 3 | 두 도메인에서 동일 조회를 추적했다. 별도 SDL 사본과의 일치는 보장하지 않는다. |
| now-cm-restclient-service | HTTP 저장소 어댑터 | 3 | 2 | 3 | 미지원 트리 연산이 명시돼 있다. 실행 서버와의 호환 검증이 추가로 필요하다. |
| now-cm-multi-tenant | 요청별 스키마 선택·연결 반납 | 3 | 3 | 3 | resolver 단위 테스트가 있다. 서버 실제 연결과 프로필 우선순위는 미확인이다. |
| now-cm-webmvc / webmvc-boot | 요청 컨텍스트·Bean 선택·예외 | 3 | 3 | 3 | 설정 책임이 명확하다. 실제 advice 범위와 세션 경계는 소비자가 결정한다. |
| now-inter/common / common-impl | 도메인 간 계약·기본 서비스 | 3 | 3 | 3 | 구현 모듈 없이 공개 DTO 사용 가능. 공개 타입과 내부 의존을 나눠 검토해야 한다. |
| now-inter/web-common / web-common-impl / web-admin-impl | 공통 웹 계약 조립·액션 구현 | 3 | 3 | 3 | 공통 액션에서 Corp 계약을 호출한다. 빈 계약 모듈의 목적은 빌드 선언으로 확인해야 한다. |
| now-cm-gen | 엔티티 초기 소스 생성 | 3 | 3 | 3 | 전용 실행 경로와 태그가 있다. IDE 직접 실행은 Gradle 제외 규칙 밖이다. |
| now-cm-webui | 화면 리소스·번들 | 3 | 3 | 3 | 관리 서버가 소비하며 CMS 질의 대조 테스트가 있다. 다른 도메인 계약 호환은 별도다. |
| now-admin-mvc-server | 7개 업무 도메인 조립 | 3 | 3 | 3 | Bean 선택 및 SDL 로딩 위치를 추적할 수 있다. 추가 모듈·프로필의 조립 비용이 집중된다. |

### 공통 모듈별 변경 영향

직접 소비 수는 내부 Gradle 선언을 기준으로 한다. 0인 생성기 등은 작업자가 태스크로 사용할 수 있다. 전체 소비자는 [Stage 01 의존성 표](01-project-discovery.md)에 있다.

| 공통 Gradle 프로젝트 | 직접 소비 수 | 대표 소비 프로젝트 (최대 2개) |
|---|---:|---|
| `:now-cm:now-cm-action` | 4 | `:now-cm:now-cm-http-service` · `:now-cm:now-cm-webmvc-upload` |
| `:now-cm:now-cm-cache` | 14 | `:now-am:now-am-inter-default` · `:now-am:now-am-service-default` |
| `:now-cm:now-cm-client` | 0 | 내부 직접 선언 없음 |
| `:now-cm:now-cm-cmm` | 28 | `:now-am:now-am-cmm` · `:now-cm:now-cm-action` |
| `:now-cm:now-cm-crypto` | 15 | `:now-cm:now-cm-crypto-bc` · `:now-cm:now-cm-crypto-jasypt` |
| `:now-cm:now-cm-crypto-bc` | 6 | `:now-cm:now-cm-client` · `:now-cm:now-cm-crypto-jasypt` |
| `:now-cm:now-cm-crypto-jasypt` | 1 | `:now-mvc-server:now-admin-mvc-server` |
| `:now-cm:now-cm-data` | 17 | `:now-am:now-am-webmvc` · `:now-cm:now-cm-data-jpa` |
| `:now-cm:now-cm-data-jpa` | 13 | `:now-am:now-am-persistence-jpa` · `:now-cms:now-cms-persistence-jpa` |
| `:now-cm:now-cm-event` | 15 | `:now-am:now-am-cmm` · `:now-am:now-am-service-default` |
| `:now-cm:now-cm-event-spring` | 1 | `:now-mvc-server:now-admin-mvc-server` |
| `:now-cm:now-cm-gen` | 0 | 내부 직접 선언 없음 |
| `:now-cm:now-cm-graphql` | 2 | `:now-cm:now-cm-graphql-controller` · `:now-mvc-server:now-admin-mvc-server` |
| `:now-cm:now-cm-graphql-controller` | 8 | `:now-am:now-am-graphql-service-default-controller` · `:now-cms:now-cms-graphql-service-default-controller` |
| `:now-cm:now-cm-graphql-service` | 9 | `:now-am:now-am-graphql-service` · `:now-cm:now-cm-graphql-controller` |
| `:now-cm:now-cm-http-service` | 1 | `:now-cm:now-cm-webmvc` |
| `:now-cm:now-cm-multi-tenant` | 1 | `:now-mvc-server:now-admin-mvc-server` |
| `:now-cm:now-cm-passwd` | 3 | `:now-inter:common-impl` · `:now-inter:security-impl` |
| `:now-cm:now-cm-repository` | 10 | `:now-am:now-am-persistence` · `:now-cm:now-cm-data-jpa` |
| `:now-cm:now-cm-restclient-service` | 0 | 내부 직접 선언 없음 |
| `:now-cm:now-cm-security-cert-bc` | 0 | 내부 직접 선언 없음 |
| `:now-cm:now-cm-service` | 14 | `:now-am:now-am-service` · `:now-cm:now-cm-graphql-service` |
| `:now-cm:now-cm-sns` | 3 | `:now-inter:common-impl` · `:now-inter:web-common-impl` |
| `:now-cm:now-cm-token` | 1 | `:now-cm:now-cm-token-jwt` |
| `:now-cm:now-cm-token-jwt` | 1 | `:now-cm:now-cm-client` |
| `:now-cm:now-cm-validator` | 3 | `:now-hr:now-hr-service-default` · `:now-inter:common` |
| `:now-cm:now-cm-web` | 1 | `:now-cm:now-cm-webmvc` |
| `:now-cm:now-cm-web-http-client` | 2 | `:now-cm:now-cm-client` · `:now-cm:now-cm-crypto-bc` |
| `:now-cm:now-cm-webmvc` | 12 | `:now-am:now-am-webmvc` · `:now-cm:now-cm-webmvc-boot` |
| `:now-cm:now-cm-webmvc-boot` | 1 | `:now-mvc-server:now-admin-mvc-server` |
| `:now-cm:now-cm-webmvc-upload` | 2 | `:now-inter:web-common-impl` · `:now-mvc-server:now-admin-mvc-server` |
| `:now-cm:now-cm-webui` | 1 | `:now-mvc-server:now-admin-mvc-server` |
| `:now-inter:common` | 8 | `:now-cms:now-cms-service-default` · `:now-inter:common-impl` |
| `:now-inter:common-impl` | 1 | `:now-mvc-server:now-admin-mvc-server` |
| `:now-inter:security-impl` | 1 | `:now-mvc-server:now-admin-mvc-server` |
| `:now-inter:web-admin-impl` | 1 | `:now-mvc-server:now-admin-mvc-server` |
| `:now-inter:web-common` | 4 | `:now-inter:security-impl` · `:now-inter:web-admin-impl` |
| `:now-inter:web-common-impl` | 1 | `:now-mvc-server:now-admin-mvc-server` |

### 공통 기능의 사용 조건

| 기능 | 제공 → 실제 소비 | 분류 | 적용 조건 |
|---|---|---|---|
| 조회·DTO 변환 | cm-service / data-jpa → Corp·AM 기본 서비스·JPA | 안정적인 기반 | 공통 조회를 사용하고 도메인 변환만 어댑터에서 확장한다. |
| 스키마 전환·인증 | cm-multi-tenant / inter:security-impl → 관리 서버 | 제한 조건 필요 | 요청 컨텍스트와 로그인·인가 구성, 연결의 기본 스키마 복귀를 함께 확인한다. |
| 예외·응답 처리 | cm-webmvc-boot → 관리 서버 advice | 제한 조건 필요 | REST advice의 패키지와 타입 선택자를 확인한 뒤 응답 계약을 재사용한다. |
| SDL 변경 | 도메인 GraphQL 서비스와 관리 서버 스키마 → 관리 서버·WebUI | 개선 필요 | 서버가 실제 읽는 경로를 편집하고 도메인 사본 소비처를 확인한다. |
| 원격 트리 저장소 | cm-restclient-service → 내부 직접 소비자 0, 모듈 테스트 있음 | 신규 구현 사용 제한 | 루트 이동·배타 잠금이 필요한 호출에는 사용을 제한한다. 원격 읽기·쓰기 계약은 별도 검증한다. |
| 소스 생성 | cm-gen → 개발자의 전용 태스크 | 제한 조건 필요 | 일반 테스트는 생성 태그를 제외한다. 전용 생성은 대상 하나와 기존 매뉴얼의 승인이 필요하다. |

## 기존 발견 재평가 및 전파 경로

9개 ID를 재사용했다. 신규 ID 발급은 0건이다. 아래 상태는 발견의 해결 여부를 나타낸다. F-02-001·003·004·007은 선언·리소스·호출 코드가 일치해 정적 판정 확신도가 높다. F-02-002·005·006·008·009는 외부 소비, 환경별 동작 또는 실행 검증에 의존하는 부분이 있어 영향 판정 확신도는 중간이다. 코드·설정의 존재는 정적으로 확인했으며 영향이 실행에 좌우되는 경우 별도로 표시했다.

### F-02-001 · 공개 계약의 전이 의존 범위

| 원인 프로젝트 | 영역 | 심각도 | 복제 위험 | 우선순위 | 상태 |
|---|---|---|---|---|---|
| now-inter/common·common-impl | A·L | Medium | R3 | P2 | PARTIAL |

공개 타입과 내부 구현 의존을 구분한다. `now-inter/common/build.gradle:42–48`은 5개 도메인 cmm 및 Share inter를 공개하고 `common-impl/build.gradle:46–50`도 5개 inter를 공개한다. common의 직접 소비자는 8개다.

`module-structure.md:30–38`은 `UserInfoInterService.add(HrUser.DTO)`의 공개 타입을 명시적으로 허용한다. 이전 회차의 일괄 축소 권고를 수정한다. 구현 내부의 캐시와 외부 API에 노출되는 타입의 구분이 남는다.

**최소 개선 및 완료 확인**　공개 시그니처·전이 소비처를 대조한 의존만 조정하고, 대표 소비자가 계약과 직렬화 모델을 그대로 사용할 수 있는지 확인한다.

### F-02-002 · 구현이 없는 조립 모듈과 소비 근거

| 원인 프로젝트 | 영역 | 심각도 | 복제 위험 | 우선순위 | 상태 |
|---|---|---|---|---|---|
| 도메인 webmvc·web-common·REST 기반 | A·L | Low | R2 | P2 | PARTIAL |

도메인 WebMVC 7개 및 `now-inter/web-common`의 추적 `src/main`은 비어 있다. `web-common/build.gradle:35–38`의 계약 재노출처럼 의존성을 제공하는 역할이 있다. REST 저장소의 내부 직접 소비자는 0개다.

이전 회차의 WebUI 빌드 지적은 현재 `now-cm-webui/build.gradle:77–118`의 minifyJS·Closure 실행 구성으로 보완됐다. 외부 배포·외부 소비는 미확인이다.

**최소 개선 및 완료 확인**　모듈별 조립 전용·선택 기능·외부 소비 여부를 표시하고 새 도메인 예시에서 필요한 모듈만 제시한다. 내부 소비자 0만으로 삭제를 결정할 수 없다.

### F-02-003 · 실행 SDL과 모듈 사본의 내용 차이

| 원인 프로젝트 | 영역 | 심각도 | 복제 위험 | 우선순위 | 상태 |
|---|---|---|---|---|---|
| Corp·CT·Login·Share GraphQL 서비스 | A·N | Medium | R3 | P2 | OPEN |

도메인 리소스 `graphql/`에서 Corp 16, CT 8, Login 14, Share 16개를 확인했다. `mvc.LoginAlk.graphqls` 사본에는 서버 `graphqlall/login/login.alk.graphqls:20,42`의 `itemStatus`가 없다. 사본만 고치면 관리 서버 계약에 반영되지 않는다.

관리 서버 `application.yml:42–43`은 `graphqlall` 및 `graphqlcstm`을 로드한다. 외부 소비자가 도메인 사본을 별도로 읽는지는 미확인이다.

**최소 개선 및 완료 확인**　활성 SDL을 수정 기준으로 명시한다. 외부 소비처를 확인한 뒤 사본을 정리하거나 자동 대조하고, 동일 필드와 WebUI 질의가 활성 SDL에서 검증되는지 확인한다.

### F-02-004 · Bean 이름 설정으로 교체할 수 있는 범위

| 원인 프로젝트 | 영역 | 심각도 | 복제 위험 | 우선순위 | 상태 |
|---|---|---|---|---|---|
| 관리 서버·HR 서비스 계약 | A·L | Medium | R3 | P2 | OPEN |

`AmBeanConfig:31–36`은 실제 설정 키로 저장소를 고른다. `HrGroupService:18`의 `bean.hr.group.service`는 현재 코드 검색에서 Javadoc에만 나타난다. 예시를 다른 서비스에 적용하면 설정값만으로 구현을 전환한다고 오해할 수 있다.

관리 서버의 명시적 조립은 기본 구현의 출처를 찾기 쉽다. 조건부 Bean이나 자동 구성이 모든 서비스에 필요한 것은 아니다.

**최소 개선 및 완료 확인**　실제 지원하는 선택 키만 계약에 명시한다. 키를 유지하려면 기본값·대체값·존재하지 않는 이름의 컨텍스트 테스트로 선택 결과를 확인한다.

### F-02-005 · 테넌트 선택 경로와 Hibernate 설정의 불일치

| 원인 프로젝트 | 영역 | 심각도 | 복제 위험 | 우선순위 | 상태 |
|---|---|---|---|---|---|
| 관리 서버 JpaConfig·프로필 | L | Medium (잠재) | R2 | P2 | PARTIAL |

`application.yml:140`의 provider 항목은 resolver 클래스를 가리키지만 `JpaConfig:45–50`은 Hibernate에 실제 provider와 resolver 인스턴스를 각각 전달한다. 설정만 읽는 소비자는 적용 경로를 오판할 수 있다.

회사 변경 액션은 스키마를 세션에 기록하고 다음 요청에서 필터가 이를 복구한다. resolver는 매핑에 없는 명시적 식별자도 그대로 반환한다. 빈 `schemaMap`만으로 전환 실패를 뒷받침할 수 없다.

**최소 개선 및 완료 확인**　YAML과 Java 설정의 책임을 일치시킨 뒤 두 스키마로 순차 요청하여 선택·반납 시 연결 스키마와 기본값 복귀를 검증한다.

### F-02-006 · compOid의 전달과 DB 조건을 구분할 필요

| 원인 프로젝트 | 영역 | 심각도 | 복제 위험 | 우선순위 | 상태 |
|---|---|---|---|---|---|
| CMS 및 비예외 도메인 모델 | A·L | Medium (잠재) | R3 | P2 | RECHECK |

`CmsContentGraphQlInput:48–56,120,149`는 요청 컨텍스트·사용자 일치 여부를 확인하고 actor의 회사 값을 입력에 전달한다. AM·HR·Share DTO에도 필드 전달이 남는다. 그대로 복제하면 조회 조건으로 쓸 위험이 있다.

테넌트 가이드 §5.0은 DTO·GraphQL에 남는 값을 허용하고 DB 컬럼 조회를 금지한다. 이번 표본에서 금지된 DB 조건으로 이어지는 근거는 확인되지 않았다. 기존 P1을 P2 재검증으로 조정했다.

**최소 개선 및 완료 확인**　Stage 03·04에서 실제 쿼리·캐시·이력 소비를 추적한다. 전달 전용 값과 금지된 저장 조건을 구분한 회귀 근거가 있을 때 판정한다.

### F-02-007 · 플랫폼 BOM과 개별 버전 지정의 병행

| 원인 프로젝트 | 영역 | 심각도 | 복제 위험 | 우선순위 | 상태 |
|---|---|---|---|---|---|
| 루트 및 소비 모듈의 Gradle 설정 | N | Medium | R2 | P2 | OPEN |

루트 `build.gradle:127–130,317`은 Spring 버전 변수와 Boot BOM을 두고 Corp 서비스 `build.gradle:32–33`은 Spring 버전을 직접 지정한다. 루트 및 설정 파일에는 milestone 저장소도 있다. 업그레이드 시 여러 선언을 함께 검토해야 한다.

toolchain과 Wrapper는 중앙 고정돼 있고 BOM으로 관리하는 모듈도 있다. 현재 실제 해석 버전 충돌은 미확인이다.

**최소 개선 및 완료 확인**　명시 버전이 필요한 예외를 기록하고 대표 서비스의 dependencyInsight 결과를 승인된 Stage 05 검증에서 BOM과 대조한다.

### F-02-008 · 공개 계약의 하위 호환성 검증 범위

| 원인 프로젝트 | 영역 | 심각도 | 복제 위험 | 우선순위 | 상태 |
|---|---|---|---|---|---|
| 서버 GraphQL 및 스키마 엔티티 모듈 | N | Medium | R2 | P2 | PARTIAL |

서버 활성 SDL에서 `@deprecated` 사용을 찾지 못했다. corp·ct·login의 `persistence-jpa-entity-schema` 3개는 내부 직접 소비자가 없다. 변경 전 계약과의 호환 및 선택 모듈 사용 범위를 추적하기 어렵다.

`CmsGraphqlSchemaTest:42–77`은 WebUI 질의와 현재 CMS SDL을 대조한다. 폐기 필드가 없는 것 자체는 결함이 아니며 현재 스키마 검증과 과거 소비자 호환 검증은 범위가 다르다.

**최소 개선 및 완료 확인**　공개 필드 변경 시 대표 기존 질의와 이전 스키마를 검증하고 선택 엔티티 모듈의 조립 조건을 문서화한다. 외부 소비는 별도 확인한다.

### F-02-009 · 생성 테스트의 Gradle 격리 및 경로 검증

| 원인 프로젝트 | 영역 | 심각도 | 복제 위험 | 우선순위 | 상태 |
|---|---|---|---|---|---|
| now-cm-gen | L·N | Medium (잔여 검증) | R3 | P2 | PARTIAL |

생성기 `build.gradle:36–53`은 일반 test에서 생성 태그를 제외하고 전용 generateSources에서 단일 대상을 요구한다. `AbstractSourceGenTest:9–16`과 `AbstractProjectGenTest:9`는 태그를 부여하며 엔티티 생성기 기준 경로는 현재 체크아웃에서 찾는다.

이전 회차의 무가드·고정 엔티티 경로 판정은 수정한다. IDE 직접 실행과 쓰기 작업인 전용 태스크에는 별도 통제가 필요하다. `SourceGenerationPathTest:12`는 파일 생성 없이 경로를 확인하는 테스트다.

**최소 개선 및 완료 확인**　Stage 05에서 승인된 일반 테스트만으로 소스 변경이 없는지 및 생성 태그 제외를 검증한다. 실행 증거를 확보하면 잔여 판정을 갱신한다.

## 후속 평가 전달

1. **Stage 04 공통 보안·무결성**에서 회사 변경 → 세션 → 다음 요청의 컨텍스트 → Hibernate 연결 선택·반납 경로를 확인한다. 요청 회사와 권한의 일치, 기본 스키마 복귀를 서로 다른 회사 데이터로 검증해야 한다. F-02-005·006을 재사용한다. [CmRequestContextFilter](../../../../../now-cm/now-cm-webmvc/src/main/java/com/nowone/web/mvc/cm/filter/impl/CmRequestContextFilter.java) · [SchemaCurrentTenantIdentifierResolver](../../../../../now-cm/now-cm-multi-tenant/src/main/java/com/nowone/cm/tenant/SchemaCurrentTenantIdentifierResolver.java) · [SchemaMultiTenantConnectionProvider](../../../../../now-cm/now-cm-multi-tenant/src/main/java/com/nowone/cm/tenant/SchemaMultiTenantConnectionProvider.java)
2. **Stage 05 공통 테스트·운영**에서 기본/대체 Bean 선택과 누락 키, SDL 호환, 격리된 일반 테스트, BOM 해석을 확인한다. 이미 있는 resolver·SDL·경로 테스트의 존재는 확인했고 실행 결과는 미확인이다. [SchemaCurrentTenantIdentifierResolverTest](../../../../../now-cm/now-cm-multi-tenant/src/test/java/com/nowone/cm/tenant/SchemaCurrentTenantIdentifierResolverTest.java) · [CmsGraphqlSchemaTest](../../../../../now-mvc-server/now-admin-mvc-server/src/test/java/com/nowone/web/mvc/spring/config/CmsGraphqlSchemaTest.java) · [SourceGenerationPathTest](https://github.com/NowOne/now-gen/blob/5eaf2ab3892bfe329dbf380b0772f95f442c6ec1/aiworks/archive/sources.md#sourcegenerationpathtest-e26e1cea5)
3. **Stage 03 도메인 평가**에서는 Corp와 AM의 조회 경로를 비교 기준으로 사용한다. 직접 도메인 DTO 공개는 현행 매뉴얼이 허용하는 계약이며, 노출 타입·직렬화 영향·도메인 내부 구현 의존을 개별 판정한다. F-01-002의 모듈 명명 문제와 F-02-003의 SDL 사본을 새 ID로 중복 등록하지 않는다.

다음 권장 명령은 `$evaluate 2026-12-12 04 shared`다. 점수와 결론의 유효 범위는 이 커밋의 정적 구조까지다.
