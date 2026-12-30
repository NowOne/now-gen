# now-msa 프로젝트 거시 구조 요약

## 1. 목적

이 문서는 `GLOSSARY.md` 또는 ADR이 아직 없는 상태에서, 기존 소스와 Gradle 설정을 기준으로 `now-msa`의 전체 패키지 구조, 핵심 기술 스택, 주요 의존성, 관찰된 아키텍처 패턴을 빠르게 파악하기 위한 초기 요약 문서다.

## 2. 조사 기준

- `settings.gradle`: Gradle 멀티모듈 구성
- `build.gradle`: 공통 플러그인, 버전, 의존성 관리
- 주요 하위 모듈의 `build.gradle`
- `src/main/java` 패키지 선언 패턴
- `AGENTS.md`의 프로젝트 설명

## 3. 전체 모듈 구조

루트 프로젝트는 `now-msa`이며, `group`은 `com.nowone`, 버전은 `1.0.0-SNAPSHOT`이다. `settings.gradle` 기준으로 총 141개 Gradle include 모듈이 등록되어 있다.

| 최상위 모듈 | 포함 모듈 수 | 역할 요약 |
| --- | ---: | --- |
| `now-cm` | 31 | 공통 라이브러리. 유틸, 검증, 암호화, 캐시, 토큰, 데이터, GraphQL, REST client, WebMVC, WebUI, 생성기 등을 포함한다. |
| `now-inter` | 6 | 서비스 간 공통 계약과 공통 구현. 로그인, 사용자 정보, 웹 공통, 보안 관련 인터페이스/구현이 위치한다. |
| `now-mvc-server` | 3 | 실행 가능한 Spring Boot 서버 조합 모듈. admin MVC, MSA, AI 서버를 포함한다. |
| `now-corp` | 16 | 회사/법인 관리 도메인. 표준 레이어 외 JPA entity/schema 모듈이 별도로 존재한다. |
| `now-hr` | 14 | 회사 사용자 그룹/부서 관리 도메인. |
| `now-share` | 14 | 여러 서비스에서 공유하는 도메인 서비스. |
| `now-ct` | 14 | 회사별 클라이언트 관리 도메인. |
| `now-login` | 14 | 사용자 로그인/인증 도메인. |
| `now-am` | 14 | 역할/권한 도메인. |
| `now-cms` | 14 | 콘텐츠 관리 도메인. |
| `now-ai` | 1 | AI 도메인. 현재 `now-ai-cmm` 중심의 초기 구조로 보인다. |

## 4. 도메인별 표준 레이어 패턴

`now-corp`, `now-hr`, `now-share`, `now-ct`, `now-login`, `now-am`, `now-cms`는 대체로 동일한 레이어형 모듈 패턴을 따른다.

```text
{domain}-cmm
{domain}-inter
{domain}-inter-default
{domain}-service
{domain}-service-default
{domain}-persistence
{domain}-persistence-jpa
{domain}-persistence-rest
{domain}-persistence-rest-controller
{domain}-graphql-service
{domain}-graphql-service-default
{domain}-graphql-service-default-controller
{domain}-webmvc
{domain}-webmvc-server
```

`now-corp`는 여기에 다음 모듈이 추가되어 더 세분화되어 있다.

- `now-corp-persistence-jpa-entity`
- `now-corp-persistence-jpa-entity-schema`

레이어별 의미는 다음과 같이 해석된다.

| 레이어 suffix | 역할 |
| --- | --- |
| `-cmm` | 도메인 공통 상수, DTO, 유틸리티, 기본 타입 |
| `-inter` | 도메인 인터페이스/계약 |
| `-inter-default` | 인터페이스 기본 구현 |
| `-service` | 비즈니스 서비스 계약 |
| `-service-default` | 비즈니스 서비스 기본 구현 |
| `-persistence` | 영속성 추상화 |
| `-persistence-jpa` | JPA 기반 영속성 어댑터 |
| `-persistence-rest` | REST client 기반 영속성 어댑터 |
| `-persistence-rest-controller` | REST client 요청을 받는 controller/endpoint 계층 |
| `-graphql-service` | GraphQL service 계약 |
| `-graphql-service-default` | GraphQL service 기본 구현 |
| `-graphql-service-default-controller` | GraphQL controller 계층 |
| `-webmvc` | Spring MVC 화면/웹 구성 요소 |
| `-webmvc-server` | 도메인별 실행 서버 또는 서버 조합 모듈 |

## 5. 주요 패키지 네이밍

Java 패키지는 대체로 `com.nowone.{domain}.{layer}` 형태를 사용한다.

대표 패키지 prefix 관찰 결과는 다음과 같다.

| 패키지 prefix | 관찰된 성격 |
| --- | --- |
| `com.nowone.cm` | 공통 모듈 패키지. `now-cm` 하위 라이브러리의 중심 namespace다. |
| `com.nowone.cms` | CMS 도메인. |
| `com.nowone.am` | 권한/역할 도메인. |
| `com.nowone.share` | 공유 서비스 도메인. |
| `com.nowone.hr` | HR/부서/사용자 그룹 도메인. |
| `com.nowone.login` | 로그인/인증 도메인. |
| `com.nowone.corp` | 회사/법인 도메인. |
| `com.nowone.ct` | 클라이언트 관리 도메인. |
| `com.nowone.ai` | AI 도메인. |
| `com.nowone.web`, `com.nowone.common` | 공통 웹/공통 계약 영역에서 함께 사용되는 패키지로 보인다. |

일부 `com.nowone`, `com.nowone.com` prefix도 관찰되므로, 향후 CONTEXT 문서화 시 의도된 namespace인지 확인이 필요하다.

## 6. 핵심 기술 스택

| 구분 | 기술 | 버전/비고 |
| --- | --- | --- |
| Language | Java | JDK 25 toolchain |
| Build | Gradle | `settings.gradle` 주석 기준 7.4.2 문서 참조 |
| Framework | Spring Boot | 4.1.0 |
| Framework | Spring Framework | 7.0.8 |
| Persistence | Spring Data JPA | 4.1.0 |
| ORM | Hibernate | 7.4.1.Final |
| API | Spring GraphQL | 2.0.4 |
| REST Client | OpenFeign QueryDSL 계열 | `querydsl-sql-spring` 5.1.1 사용 흔적 |
| Security | Spring Security | 7.1.0 |
| AI | Spring AI | 2.0.0-M2 |
| Cache | Caffeine | 3.2.4 |
| Template | Thymeleaf + layout dialect | WebMVC/WebUI 영역 |
| JS/UI | jQuery, Bootstrap, AdminLTE, DataTables, i18next 등 | `build.gradle` ext 버전으로 중앙 관리 |
| Test | JUnit Jupiter, Mockito, AssertJ | JUnit 6.0.3, Mockito 5.23.0 |

## 7. 주요 Gradle 구성과 의존성 관리

루트 `build.gradle`에서 다음 플러그인을 선언한다.

```gradle
plugins {
    id 'org.springframework.boot' version '4.1.0' apply false
    id 'io.spring.dependency-management' version '1.1.7' apply false
}
```

모든 subproject에는 공통적으로 다음 설정이 적용된다.

- `java-library`
- `maven-publish`
- `io.spring.dependency-management`
- Java toolchain: 25
- `withSourcesJar()`
- UTF-8 compile/test encoding
- `-parameters` compiler argument
- JUnit Platform 사용
- Spring Boot BOM: `org.springframework.boot:spring-boot-dependencies:4.1.0`

공통 의존성/버전은 루트 `build.gradle`의 `ext` 블록에서 중앙 관리한다. 주요 그룹은 다음과 같다.

- Jakarta: annotation, validation, persistence, servlet
- Spring: Boot, Data, Security, Batch, GraphQL, AI
- Persistence/DB: Hibernate, H2, MariaDB JDBC, MySQL connector, Oracle JDBC
- Utility: Lombok, Gson, Guava, Apache Commons, ModelMapper, ULID/UUID
- Security/Crypto: Jasypt, BouncyCastle, Nimbus OAuth/OIDC
- Logging: SLF4J, Log4j, Logback, log4jdbc
- UI/Web: jQuery, Bootstrap, AdminLTE, DataTables, i18next, DOMPurify 등
- Test: JUnit, Mockito, AssertJ

## 8. 관찰된 아키텍처 패턴

### 8.1 공통 기반 + 도메인 레이어 + 서버 조합

전체 구조는 다음 흐름으로 해석된다.

```text
now-cm        : 공통 기술 기반과 추상화
now-inter     : 서비스 간 공통 계약
now-{domain}  : 도메인별 계층형 모듈
now-mvc-server: 여러 도메인을 조합한 실행 서버
```

이는 단순한 레이어드 아키텍처라기보다, 도메인별 포트/어댑터 구조를 Gradle 모듈로 분리한 형태에 가깝다.

### 8.2 Interface-driven 통신

AGENTS.md와 모듈명 기준으로, 서비스 간 통신은 GraphQL을 도메인 API로 사용하고, persistence REST 계층에는 RestClient/Feign/QueryDSL 기반 인터페이스 호출 구조가 섞여 있다.

### 8.3 GraphQL 계층 분리

도메인별로 `-graphql-service`, `-graphql-service-default`, `-graphql-service-default-controller`가 분리되어 있다. 또한 AGENTS.md에 따르면 통합 GraphQL schema는 다음 위치에 모인다.

```text
now-cm/now-cm-webmvc-boot/src/main/resources/graphqlall
```

도메인별 작업 schema와 통합 schema의 동기화 방식은 별도 문서화가 필요하다.

### 8.4 WebUI 중앙화

AGENTS.md 기준으로 공통 Thymeleaf template과 JavaScript library는 `now-cm-webui`에 중앙화되어 있다.

```text
now-cm/now-cm-webui/src/main/resources/templates
now-cm/now-cm-webui/src/main/resources/META-INF/resources/nowjs/2.0.0/base
```

### 8.5 프로젝트 생성기 존재

`now-cm/now-cm-gen`에는 project template과 sample/source 형태의 생성기 관련 리소스가 포함되어 있다. 이 영역은 실제 운영 코드와 템플릿/샘플 코드가 혼재할 수 있으므로 분석 시 구분이 필요하다.

## 9. 문서화/설계 기록 작성 시 우선 확인할 항목

1. **도메인 경계 정의**
   - `corp`, `hr`, `share`, `ct`, `login`, `am`, `cms`, `ai`의 bounded context를 명확히 정리해야 한다.

2. **표준 레이어 의존 방향**
   - `cmm → inter → service → persistence → graphql/webmvc`의 실제 의존 방향을 Gradle dependency 기준으로 검증하고 문서화해야 한다.

3. **GraphQL schema 운영 방식**
   - 도메인별 schema와 `graphqlall` 통합 schema의 source of truth가 어디인지 결정 기록이 필요하다.

4. **REST persistence 계층의 의미**
   - `persistence-rest`와 `persistence-rest-controller`가 MSA 통신용 adapter인지, repository endpoint인지, fallback 구조인지 명확히 정리해야 한다.

5. **WebUI 공통화 원칙**
   - `now-cm-webui`의 공통 template/JS를 각 도메인 webmvc가 어떻게 소비하는지 문서화해야 한다.

6. **실행 서버 조합 전략**
   - `now-admin-mvc-server`, `now-admin-mvc-msa-server`, `now-admin-ai-server`의 조합 기준과 배포 단위를 정리해야 한다.

7. **보안 설정과 credential 관리**
   - Gradle publishing credential은 로컬/CI 환경 변수 또는 안전한 secret store로 분리하는 원칙을 문서화해야 한다. 문서에는 실제 credential 값을 기록하지 않는다.

8. **Spring Boot 4.1.0 / Spring 7 계열 사용 리스크**
   - milestone/snapshot repository 사용 여부, production 호환성, JDK 25와 라이브러리 호환성 검증 기록이 필요하다.

9. **`now-ai` 확장 계획**
   - 현재는 `now-ai-cmm`만 확인되므로, 기존 도메인 표준 레이어를 따를지 별도 구조를 둘지 결정이 필요하다.

10. **패키지 namespace 정리**
    - `com.nowone.web`, `com.nowone.common`, `com.nowone.com` 같은 예외 prefix가 의도된 것인지 확인해야 한다.

## 10. 다음 문서화 제안

이 문서를 출발점으로 다음 순서의 설계 문서를 작성하는 것이 적절하다.

1. `GLOSSARY-MAP.md`: 도메인별 `GLOSSARY.md` 위치와 읽기 순서 정의
2. 도메인별 `GLOSSARY.md`: `now-corp`, `now-hr`, `now-share`, `now-ct`, `now-login`, `now-am`, `now-cms`, `now-ai`
3. ADR 초안
   - Gradle 멀티모듈 레이어 구조 결정
   - GraphQL schema 통합 방식 결정
   - REST persistence adapter 사용 결정
   - WebUI 중앙화 결정
   - 실행 서버 조합/배포 단위 결정
