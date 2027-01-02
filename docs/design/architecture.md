---
type: Reference
title: "시스템 구조와 책임"
description: "공식 설계 원칙과 소스 배치, 모듈 의존성 및 솔루션 조립의 책임 경계를 정리한다."
tags: [아키텍처, 모듈, 조립]
---
# 02 · 시스템 구조와 책임

[목차](../guide/contents.md) · [모듈별 의존성과 소스](../ref/index.md)

<a id="design-principles"></a>
## 공식 설계 기준

모든 신규 솔루션은 now-msa의 공통 코어를 그대로 사용한다. 플랫폼은 여러 솔루션이 공유할 계약과 기본 구현을 제공하고, 솔루션은 필요한 업무 모듈과 구현체를 선택해 Spring Boot 실행 앱으로 조립한다. 아래 기준은 [제품 방향과 맞춤화 원칙](../requirements/product-01.md)의 REQ-001, REQ-002, REQ-003, REQ-006을 설계에 적용하는 방법이다.

| 원칙 | 설계할 때 내릴 결정 | 확인할 결과 |
|---|---|---|
| 재사용성(Reusability) | 인증·권한·로깅·데이터 접근은 전사 공통 컴포넌트를 사용한다. 여러 솔루션이 같은 규칙을 요구할 때 공통화를 검토한다. | 새 솔루션이 기반 기능을 복제하지 않고 조립할 수 있다. 공통 모듈에서 특정 솔루션을 참조하지 않는다. |
| 규모에 따른 확장성(Scalability) | 모듈형 모놀리식으로 시작한다. 부하에 따라 서버 자원을 늘리거나 인스턴스를 추가하고, 독립 배포나 확장이 필요한 서비스만 분리한다. | 단일 서버의 기본 요청에 외부 브로커·Redis·컨테이너가 필요하지 않다. 배포 규모가 달라져도 업무 규칙이 유지된다. |
| 구현 교체(Pluggability) | 호출자는 `GqlService`, `Service`, `Repository` 등 계층별 인터페이스를 사용한다. 빌드 의존성으로 구현 후보를 정하고 Spring DI로 실행 앱에 연결한다. | 구현체를 바꿔도 호출자 코드가 그대로이며 같은 입력에 대해 응답, 저장 결과와 오류 처리가 계약을 지킨다. |
| 솔루션 확장(Extensibility) | 개방·폐쇄 원칙(OCP)에 따라 설정과 메타데이터를 먼저 활용한다. 필요한 동작은 솔루션 모듈에서 인터페이스를 구현하거나 기존 빈을 데코레이터로 감싸서 조립한다. | 파생 솔루션이 공통 원본을 수정하지 않는다. 기본 구성으로 실행하면 다른 솔루션의 특화 동작이 나타나지 않는다. |
| 이식성(Portability) | 하나의 Spring Boot 코드베이스로 OpenJDK(JVM)와 GraalVM Native Image를 모두 지원하는 것을 목표로 한다. 대상 환경에 맞춰 실행 JAR, Docker 컨테이너 또는 독립 실행 파일(Windows EXE 등)을 만든다. | 온프레미스와 클라우드에서 대상 OS·런타임·배포 형식별로 기동과 동일한 핵심 업무를 확인하고 검증한 조합을 기록한다. |

### 예시 · 캐시 구현 교체

사용자 1,000명 규모의 솔루션에서 RDBMS 기반 캐시를 주입했다고 가정한다. 인스턴스를 늘린 뒤 부하 시험에서 공유 캐시가 필요하다고 확인되면 실행 앱의 의존성과 Spring 빈 설정을 바꿔 같은 인터페이스의 Redis 구현을 주입한다. 업무 서비스와 공통 코어에는 저장 방식에 따른 분기를 추가하지 않는다. 두 구성에서 같은 키로 조회하고 원본을 변경한 뒤 다시 조회해 만료·무효화 규칙과 회사별 데이터 격리가 유지되는지 확인한다.

사용자 1,000명부터 1억 명 이상까지는 **목표 규모**다. 등록 사용자 수만으로 동시 부하나 구현 교체 시점을 결정하지 않는다. 같은 업무와 데이터로 동시 요청 수, 초당 처리량, p95 응답 시간, 오류율을 배포 구성별로 비교한다. 캐시 교체 예시와 JVM·Native Image 지원 목표는 실제 부하 시험이나 배포 검증 결과로 간주하지 않는다.

<a id="current-assembly"></a>
## 현재 실행 구조

기본 인증 앱, 자료실 앱과 관리자 앱이 같은 공통 기반을 사용한다. 아래는 관리자 앱의 호출 흐름이다. 모듈 하나마다 네트워크 호출이 발생한다고 가정하지 않는다. [애플리케이션 진입점](../../solutions/admin/src/main/java/com/nowone/NowAdminMvcServerApplication.java)과 [서버 의존성](../../solutions/admin/build.gradle)이 실제 조립의 출발점이다.

```mermaid
flowchart LR
  UI["now-js · A2UI"] --> MVC["관리자 MVC 서버"]
  MVC --> HTTP["화면·세션·파일·액션"]
  MVC --> GQL["GraphQL 매핑"]
  HTTP --> INT["연동 계약과 구현"]
  GQL --> GS["GQL 서비스"]
  GS --> S["업무 서비스"]
  INT --> S
  S --> R["저장소 계약"]
  R --> J["JPA 어댑터와 저장소"]
  J --> DB["선택된 회사의 DB 스키마"]
  S --> E["이벤트와 이력·캐시"]
```

그림은 대표적인 런타임 흐름이다. 실제 모듈의 컴파일 의존성 방향은 반대일 수 있다. 예를 들어 서비스가 저장소 계약을 호출하고 어댑터가 그 계약을 구현한다.

<a id="source-layout"></a>
## 소스 배치와 수정 위치

새 기능이 들어갈 곳을 결정할 때는 **업무 규칙을 소유한 컴포넌트**와 **그 기능을 사용할 앱**을 먼저 고른다. 자료실에서 게시판과 폴더를 함께 저장해야 한다면 두 서비스를 호출하는 코드는 `solutions/sample`이 소유한다. 게시판 이름 검증처럼 모든 앱에 적용되는 규칙은 `components/content/application`에 둔다.

```text
now-msa/
├── platform/       공통 계약과 기술 기반
│   ├── core/       공통 타입, 액션, 검증
│   ├── data/       검색 모델과 저장소 계약
│   ├── transaction/ 공통 서비스와 트랜잭션 경계
│   ├── security/   인증, 암호화, 토큰과 접근 제어
│   ├── event/      이벤트 발행 계약
│   ├── batch/      선택 설치형 분할 배치
│   ├── scheduler/  선택 설치형 내장 스케줄러
│   ├── cache/      캐시 계약과 기본 구현
│   ├── web/        HTTP, MVC, A2UI 서비스
│   └── graphql/    공통 SDL, 컨트롤러와 CRUD
├── components/     공개 계약, 업무 규칙, 저장소와 선택 조립
│   ├── approval/       공통 결재 계약과 구현
│   ├── chat/           1:1 채팅 계약, 참여자 검증과 변경 복구
│   ├── notice/         사용자 알림 발송·보관·재시도와 양식
│   ├── identity/       로그인과 인증 상태
│   ├── authorization/  역할과 권한
│   ├── organization/   사용자, 조직과 소속
│   ├── company/        회사와 스키마
│   ├── client/         클라이언트와 접속 설정
│   ├── file/           파일과 첨부 폴더
│   ├── content/        게시판, 콘텐츠와 발행
│   └── reference/      기준정보, 이력과 공유 업무
├── adapters/       외부 기술과 여러 업무를 연결하는 구현
│   ├── persistence/    공통 JPA, 회사별 스키마 선택
│   ├── messaging/      Spring 이벤트 전달
│   ├── storage/        파일 업로드 처리
│   └── integration/    여러 업무의 공개 계약을 조합하는 연동
├── ui/
│   ├── chat/          공통 대화 화면
│   ├── runtime/     React 실행기, 화면 선언과 업무 동작
│   ├── catalog/     A2UI 카탈로그와 Express 정의
│   └── components/  공통 화면 템플릿과 WebJar 패키징
├── solutions/
│   ├── chat/          독립 채팅 앱
│   ├── chat-host/     채팅 조립 시험 호스트
│   ├── minimal/     인증과 역할 확인
│   ├── admin/       인사 관리자와 CMS 포함 관리자
│   └── sample/      콘텐츠와 파일 컴포넌트를 쓰는 자료실
├── tools/
│   ├── ai/            DBML 기반 소스 생성기와 템플릿
│   ├── architecture/  컴파일된 코드의 경계 검사
│   └── verification/  회귀, 화면, 외부 소비자와 문서 검사
└── docs/           개발자 가이드와 업무별 색인
```

위 트리는 소스 책임을 표시한다. [인사 데이터 모델 예시](../../database/dbml/hr.dbml)과 Gradle Wrapper, [모듈 등록부](../../gradle/modules.json) 등 공용 입력은 루트에서 관리한다. Java 프로젝트 112개 중 플랫폼 31개, 업무 60개, 어댑터 11개, UI 2개가 배포할 라이브러리다. 실행 앱 5개와 도구·테스트 지원 3개는 BOM에서 제외한다. UI 런타임과 카탈로그는 WebJar의 빌드 입력이다.

### 폴더에서 실행 명령 찾기

| 어떤 일을 하는가 | 열어 볼 파일 | 실행할 명령 |
|---|---|---|
| 인사 소속 기간 변경 | [인사 업무 규칙](../../components/organization/application/src/main/java/com/nowone/hr/service/impl/HrGroupUserPeriodPolicy.java) | `./gradlew :now-hr-application:test` |
| 특정 응답만 교체 | [기본 빈](../../components/organization/graphql/src/main/java/com/nowone/hr/graphql/service/HrCrudConfiguration.java) | `./gradlew :now-hr-graphql:test --tests '*HrGraphqlAssemblyTest'` |
| 두 업무를 한 앱에서 조합 | [자료실 설정](../../solutions/sample/src/main/java/com/nowone/solutions/content/ContentComponents.java) | `./gradlew :now-content:build` |
| 화면과 질의 변경 | [화면 등록부](../../ui/runtime/src/data/screens.json) · [A2UI 카탈로그](../../ui/catalog/a2ui-admin.catalog.json) | `pnpm --dir ui/runtime run catalog:check` |
| 새 컴포넌트 설계 확인 | [생성 템플릿](../../tools/ai/project_template/component/README.md) · [설계 검사](../../gradle/component-check.gradle) | `./gradlew checkComponents` |

**폴더, 프로젝트 ID, Java 패키지**는 용도가 다르다. 인사 업무 구현의 위치는 `components/organization/application`, 루트 Gradle 태스크 접두사는 `:now-hr-application`, 발행 좌표는 `com.nowone:now-hr-application`이다. 기존 소비자가 사용하는 라이브러리 이름과 업무 패키지는 가능한 범위에서 유지했다. 이전의 `:now-hr:now-hr-application:test` 같은 2단계 경로는 사용할 수 없다. [등록부](../../gradle/modules.json)에서 디렉터리를 검색하면 실행할 프로젝트 이름이 나온다.

### 의존 규칙과 검사 방법

- **플랫폼**은 플랫폼 안의 계약과 구현만 참조한다. 예를 들어 [이벤트 계약](../../platform/event/build.gradle)과 [Spring 발행 구현](../../adapters/messaging/spring/build.gradle)은 분리돼 있다. 앱이 후자를 선택한다.
- **업무**는 다른 업무의 `api`만 참조한다. 공용 검색 모델과 저장소 계약은 플랫폼에서 가져오고 각 업무의 JPA 구현만 [공통 JPA](../../adapters/persistence/jpa/build.gradle)를 사용한다. 여러 업무를 함께 호출하는 [연동 모듈](../../adapters/integration/common/build.gradle)은 해당 업무들의 API에 의존한다. 업무가 이 연동 모듈에 다시 의존하면 검사가 실패한다.
- **알림**은 JDK만 쓰는 `api`, 전달·수신·확인·보고·양식 정책을 담당하는 `application`, [OID 기반 모델](../../database/dbml/notice.dbml)과 잠금을 담당하는 `persistence-jpa`, Spring Boot가 조립하는 `starter`로 구성한다. 다른 업무가 없어도 동작하며 플랫폼의 회사별 실행 문맥과 OID 생성기를 사용한다.
- **솔루션**은 사용할 구현을 결정한다. 관리자 앱은 스타터를 런타임에만 추가한다. 자료실은 게시판과 파일 폴더 구현을 직접 선택한다. 운영 코드에서 다른 앱 또는 시험 전용 모듈을 가져오지 않는다.
- **검증**은 `./gradlew checkArchitectureLayout`으로 실제 디렉터리와 등록 경로를 대조하고 `./gradlew checkComponents`로 의존 방향, 순환, 스타터 구성, 중복 엔티티와 BOM을 확인한다. 두 검사 모두 루트 `build`에 연결돼 있다. 패키지와 실제 클래스 참조는 `./gradlew :now-quality:qualityArchitecture -Pdomain=all`로 확인한다.

<a id="solution-assembly"></a>
## 솔루션 조립

**실행할 업무부터 고른다.** Java 25, Spring Boot 4.1.2, Gradle 9.1.0을 사용한다. 기본 배포 단위는 실행 JAR 하나다. 다음 네 구성은 각각 별도로 기동할 수 있다.

| 원하는 결과 | 시작 프로젝트와 확인할 요청 | 조립 범위 |
|---|---|---|
| 계정과 역할만 확인 | [now-minimal](../../solutions/minimal/build.gradle)에서 `GET /api/me` | 공통 접근 제어만 사용한다. DB와 업무 모듈이 없다. |
| 단일 회사의 자료실 | [now-content](../../solutions/sample/build.gradle)에서 `POST /api/manage/spaces` 후 응답의 `Location` 조회 | 같은 인증 모듈에 CMS 게시판·파일 폴더 서비스와 JPA를 연결한다. 인사·관리자·GraphQL이 필요 없다. |
| 조직과 파일을 관리 | [관리자 앱](../../solutions/admin/build.gradle)의 `minimalBootJar`에서 `/adm/hr-dept-user` | 공유·회사·클라이언트·인사·권한·로그인·파일 기본 스타터 7개와 [선택형 알림 스타터](../requirements/product-04.md#알림만-설치하는-경우)를 포함한다. |
| 콘텐츠까지 관리 | 같은 관리자 앱의 `bootJar`에서 `/adm/cms-content` | 위 구성에 CMS 스타터와 해당 화면·데이터가 추가된다. |

`now-minimal`은 DB가 없는 독립 앱이고 `now-admin-mvc-server-minimal`은 인사가 포함된 관리자 배포판이다. 두 이름을 구분한다. [독립 앱 실행법과 요청 예제](../../solutions/README.md) · [관리자 실행법](../guide/run.md) · [전체 의존성 색인](../ref/index.md)

### 처음 코드를 읽는 순서

자료실을 하나 만드는 요청을 따라가면 공통 기능과 솔루션의 책임을 구분할 수 있다.

1. [인증 설정](../../platform/security/access/src/main/java/com/nowone/solutions/access/SolutionAccess.java)이 쓰기 요청의 편집자 권한을 검사한다. 계정이나 인증 방식이 달라지면 앱에서 사용자 저장소를 제공한다.
2. [HTTP 컨트롤러](../../solutions/sample/src/main/java/com/nowone/solutions/content/SpaceController.java)가 요청 이름을 검증하고 로그인한 계정명을 서비스에 전달한다. 소유자를 요청 본문으로 지정할 수 없다.
3. [자료실 서비스](../../solutions/sample/src/main/java/com/nowone/solutions/content/SpaceService.java)가 게시판과 첨부 폴더를 한 트랜잭션으로 만든다. 두 업무를 어떤 순서로 묶을지는 이 솔루션이 결정한다. 폴더 연결에 실패하면 앞서 저장한 게시판도 남지 않아야 한다.
4. [조립 설정](../../solutions/sample/src/main/java/com/nowone/solutions/content/ContentComponents.java)에서 업무 구현과 저장 어댑터를 고른다. [HTTP 통합 시험](../../solutions/sample/src/test/java/com/nowone/solutions/content/ContentApplicationTest.java)에서 거절·생성·재조회·충돌·롤백을 확인한다.

### 업무 모듈의 의존 방향

기본 8개 업무의 모듈 40개와 엔티티 변형 6개, 승인 관련 모듈 6개, 채팅 4개로 업무 모듈은 모두 56개다. 아래 화살표는 컴파일 또는 실행에 필요한 모듈을 가리킨다. 서비스는 저장소 인터페이스를 호출하고, JPA가 그 인터페이스를 구현한다.

```mermaid
flowchart TB
  APP[실행 앱] -->|기본 조립| ST[starter]
  ST --> A[application]
  ST --> J[persistence-jpa]
  ST --> G[graphql]
  A --> API[api]
  J --> API
  G --> API
  A -->|연동 인터페이스| OTHER[다른 업무 api]
  API --> CORE[now-cm 공통 기반]
```

| 변경 대상 | 인사 모듈 예시 | 담당 범위 |
|---|---|---|
| 호출자가 알아야 할 것 | [api](../../components/organization/api/build.gradle) | DTO·입력·이벤트, Service·Repository와 다른 업무에 제공할 inter 인터페이스. JPA·GraphQL 구현에 의존하지 않는다. |
| 저장 전후의 업무 판단 | [application](../../components/organization/application/build.gradle) | 기간·중복·상태 검증, 트랜잭션, 이벤트와 연동 구현. 다른 업무의 서비스 구현이나 테이블에 직접 접근하지 않는다. |
| 저장 기술 | [persistence-jpa](../../components/organization/persistence-jpa/build.gradle) | 엔티티·질의·변환과 저장소 구현. 회사·클라이언트·로그인의 일반 엔티티와 고정 스키마 엔티티는 같은 클래스명을 쓰므로 한 구성에 하나만 선택한다. |
| 외부에 보일 응답 | [graphql](../../components/organization/graphql/build.gradle) | SDL, 컨트롤러, 표준 CRUD 빈, 별도 응답 조합이 필요한 GqlService. |
| 기본 구현 한 묶음 | [starter](../../components/organization/starter/build.gradle) | 같은 업무의 기본 구현·리스너 설정·예제 SQL. 실행 앱에서 `runtimeOnly`로 선택한다. |

새 업무는 필요한 역할만 둔다. 예를 들어 REST만 쓰는 자료실은 GraphQL과 전체 스타터 없이 구현을 직접 선택한다. 기본 스타터도 다른 업무의 구현을 자동으로 가져오지 않는다. 인사처럼 공유 이력·캐시를 요구하는 업무는 실행 앱에서 의존 빈까지 연결해야 한다.

### 채팅 조립 계약

[채팅 스타터](../../components/chat/starter/build.gradle)는 GraphQL 없이 동작한다. 호스트는 인증된 회사와 사용자 및 상대의 자격을 확인하는 `ChatIdentity`, 회사별 `ChatRepository`와 트랜잭션 관리자를 공급한다. [저장 모델](../../database/dbml/chat.dbml)은 회사별 스키마를 전제로 한다. HTTP 세션과 WebSocket 연결은 호스트의 웹 어댑터에서 관리한다.

[기본 서비스](../../components/chat/application/src/main/java/com/nowone/chat/service/impl/DefaultChatService.java)는 방 개설 시 상대 자격을 확인하고 방과 참여자를 한 번에 확보한다. 전송·응답은 같은 트랜잭션에서 방 잠금과 참여 자격 확인, 요청 중복 또는 기존 응답 조회, 순번과 데이터 저장을 거친다. 커밋 후에만 `ChatNotifier`로 재조회 신호를 보낸다. 기본 전달은 Spring 이벤트다. 호스트가 서비스나 알림 빈을 제공하면 해당 기본 빈은 생략한다. 예/아니오 처리기는 `yesNoCardHandler` 이름으로 교체하고, 다른 유형은 별도 이름의 `ChatCardHandler`로 추가한다. [채팅 PRD](../requirements/chat.md)에 복구와 시험 범위를 정리했다.

### 기존 모듈을 옮기는 법

| 이전 업무 모듈의 접미사 | 현재 역할 | 필요한 변경 |
|---|---|---|
| `-cmm`, `-inter`, `-service`, `-persistence` | `-api` | 동일 업무의 계약 의존성 한 개로 합친다. Java 패키지의 cmm, inter, service, persistence 구분은 유지한다. |
| `-service-default`, `-inter-default` | `-application` | 구현과 검증기, 업무 이벤트 처리를 이곳에서 찾는다. |
| `-graphql-service`, `-graphql-service-default`, `-graphql-service-default-controller` | `-graphql` | 스키마는 이 JAR의 graphqlall 아래에서 읽는다. [스키마 배치](web.md)를 확인한다. |
| `-persistence-jpa`와 두 엔티티 변형 | 기존 좌표 | 저장 전략을 선택할 수 있도록 유지했다. |
| 업무별 `-webmvc` | `-starter` | 관리자 기본 조립은 스타터를 선택하고 중복된 개별 구현 의존을 제거한다. |

기존 좌표를 새 라이브러리로 자동 변환하지 않는다. 소비 프로젝트의 빌드 파일과 타입을 함께 변경하고 다시 컴파일한다. 관리자용 통합 모듈인 `adapters/integration/common`은 여러 업무를 참조한다. 로그인 GraphQL에서는 [로그인 전용 계약](../../platform/security/login-support/build.gradle)만 사용하고, 복원 요청은 [공유 업무의 인터페이스](../../components/reference/api/src/main/java/com/nowone/share/inter/RollbackEventInterService.java)를 통해 전달한다. 기존 com.nowone.common.inter 패키지의 해당 복원 인터페이스를 가져오던 코드는 com.nowone.share.inter로 변경한다.

### 기본 조회를 솔루션에서 교체하기

단순 위임 27종은 DTO별로 비어 있던 전용 인터페이스와 기본 클래스를 걷어내고 [공통 CRUD 구현](../../platform/graphql/service/src/main/java/com/nowone/cm/graphql/service/CrudGqlService.java)을 사용한다. 이전 기본 빈 이름은 유지했다. 컨트롤러의 주입 타입을 예전 전용 인터페이스에서 `GqlService<HrUserMeta.DTO, String>`처럼 명시한다. [인사 기본 빈](../../components/organization/graphql/src/main/java/com/nowone/hr/graphql/service/HrCrudConfiguration.java)의 `@Fallback` 덕분에 같은 타입의 솔루션 빈 하나가 우선한다. 두 DTO를 같은 타입으로 취급하는 원시 타입 빈은 등록하지 않는다.

[교체 시험](../../components/organization/graphql/src/test/java/com/nowone/hr/graphql/controller/HrGraphqlAssemblyTest.java)은 사용자 메타데이터만 바꿔도 그룹 메타데이터는 기본 업무 서비스를 사용하는지 확인한다. 직무 코드를 직무명으로 바꾸는 [소속 응답 조합](../../components/organization/graphql/src/main/java/com/nowone/hr/graphql/service/impl/DefaultHrGroupUserGqlService.java)처럼 실제 처리가 다른 경우에는 전용 구현을 유지한다.

새 구현은 솔루션의 설정 클래스에서 `@Bean`으로 등록한다. 반환 타입에 DTO와 ID를 모두 명시하고 기본 빈과 다른 이름을 쓴다. 예를 들어 인사 조회에 솔루션별 후처리가 있으면 `AbstractGqlService<HrUserMeta.DTO, String>`을 상속하고 필요한 메서드만 구현한다. 목록과 페이지도 같은 처리가 필요한지 각각 확인한다. 다음 명령은 공통 기본값과 특정 타입의 교체를 함께 검증한다.

```sh
./gradlew :now-hr-graphql:test --tests '*HrGraphqlAssemblyTest'
```

### 외부 솔루션에서 CMS 추가

[독립 소비 예제](../../tools/verification/minimal-server-consumer/build.gradle)는 최소 관리자 한 개를 기준으로 한다. 같은 프로젝트에 `-PwithCms=true`를 전달하면 [CMS 스타터](../../components/content/starter/build.gradle)가 추가된다. 두 구성은 같은 진입점을 사용한다. CMS 설정 XML과 예제 SQL은 CMS 스타터가, 스키마는 CMS GraphQL 모듈이 제공한다. 최소판은 파일 제외 목록 없이 구성한다.

```groovy
dependencies {
    runtimeOnly enforcedPlatform(org.springframework.boot.gradle.plugin.SpringBootPlugin.BOM_COORDINATES)
    runtimeOnly 'com.nowone:now-admin-mvc-server-minimal:1.0.0'
    runtimeOnly 'com.nowone:now-cms-starter:1.0.0'
}
```

이 예제는 Spring Boot 플러그인과 Maven 저장소를 지정한 소비 빌드용이다. 로컬 소스 조립에는 [복합 빌드 설정](../../tools/verification/minimal-server-consumer/settings.gradle)과 소비 예제의 최소 서버 capability 선택도 적용한다.

### 구현 교체와 이전 시 주의점

- [공통 CRUD](../../platform/transaction/src/main/java/com/nowone/cm/service/abst/AbstractCmService.java)의 하위 클래스는 `AbstractCmService<DTO, ID, 전용저장소>`, 트리와 공유 캐시는 `AbstractTreeService<DTO, 전용저장소>`, `AbstractSolidCacheService<DTO, 전용저장소>`를 사용한다. 생성자에서 `super(idGenerator, repository)`를 호출한다. 기존 저장소 반환 메서드와 중복 필드를 제거하고 상속한 `repository`를 사용한다. 외부 하위 클래스는 재컴파일해야 한다. 53개 업무 구현의 공개 생성자와 서비스 계약은 유지했다.
- 쿠키와 ModelMapper는 [MVC 자동 구성](../../platform/web/boot/src/main/java/com/nowone/web/mvc/spring/config/CmWebMvcAutoConfiguration.java)이 제공한다. 이전 공통 빈 설정 상속은 제거한다. 솔루션이 같은 타입의 빈을 제공하면 해당 기본 빈을 생략한다. 이름으로 구현을 고를 때는 라우팅 설정 상속 대신 [BeanSelector](../../platform/core/base/src/main/java/com/nowone/cm/context/BeanSelector.java)의 `select`를 사용한다.
- 최초 GET과 메뉴 전환은 같은 [MenuHtmlAction](../../platform/web/mvc/src/main/java/com/nowone/web/mvc/cm/http/action/MenuHtmlAction.java)을 쓴다. 솔루션에서 이 계약을 구현하고 `bean.admin.template-action`에 빈 이름을 지정한다. 인증·권한·미등록 경로 거절을 유지해야 한다. 기본값은 `defaultAdminTemplateHtmlHttpAction`이다. 없는 이름으로 설정하면 기동에 실패한다. [교체 검증](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/SolutionAssemblyTest.java)을 참고한다.
- AM·HR·SHARE의 리스너 설정은 각 스타터에 있다. HR은 앱이 주입한 이벤트 발행기를 쓴다. 공유 캐시는 `solid.cache.hr.user.max.size`처럼 설정한다. [키·기본값](../../tools/verification/contracts/cache.jsonl)과 이전 오타 키가 함께 있으면 표준 키가 우선한다.

### 버전과 계약만 사용하기

[now-platform](../../gradle/platform/build.gradle)은 플랫폼 31개, 업무 60개, 어댑터 11개, UI 2개 라이브러리의 버전과 Spring Boot BOM을 제공한다. 실행 앱, 테스트 보조 모듈, 생성기와 품질 도구는 따로 둔다. 예를 들어 JPA 저장소 계약만 쓰는 외부 Java 25 프로젝트는 다음 두 줄로 컴파일한다.

```groovy
dependencies {
    implementation platform('com.nowone:now-platform:1.0.0')
    implementation 'com.nowone:now-cm-data-jpa'
}
```

실행 시에는 앱이 JPA 제공자와 DB 드라이버를 공급한다. 실행 앱의 조립 예제는 [관리자 서버](../../solutions/admin/build.gradle)다. 서비스, 저장소 구현, 스키마, 빈, 선택 리소스까지 확인한다. BOM을 넣는 것만으로 앱에 업무가 등록되지는 않는다.

| 수정할 곳 | 한 곳에서 결정할 사항 |
|---|---|
| [모듈 등록부](../../gradle/modules.json) · [설정](../../settings.gradle) | 모듈 이름과 디렉터리를 한 쌍으로 등록한다. 모듈명이 발행 좌표이므로 중복을 피한다. |
| [루트](../../build.gradle) · [버전](../../gradle/versions.gradle) | Java 25, 테스트, 포맷, 공통 의존성, 발행 설정. 일반 라이브러리는 BOM에 자동 포함된다. |
| 각 모듈의 build.gradle | 공개 타입은 `api`, 내부 코드는 `implementation`, 실행 시 선택하는 제공자는 `runtimeOnly`, 실행 환경이 공급할 공개 타입은 `compileOnlyApi`에 둔다. |
| [경계 검사](../../gradle/component-check.gradle) | 공통에서 업무로의 참조, 업무 계약에서 구현으로의 참조, 순환 참조를 막는다. 실행 코드에 다른 앱이나 시험 전용 모듈을 넣으면 검사에 실패한다. 다른 업무를 호출할 때는 해당 api의 연동 계약을 쓴다. 내장 관리자 앱은 스타터를 런타임에서만 선택한다. |

### 검증 범위 선택

```powershell
.\gradlew.bat checkComponents
.\gradlew.bat checkAffected "-PchangedModules=now-cm-client,now-cm-restclient-service" --dry-run
.\gradlew.bat checkAffected "-PchangedModules=now-cm-client,now-cm-restclient-service"
.\gradlew.bat build :now-admin-mvc-server:minimalBootJar
```

영향 검사는 컴파일·실행·테스트의 프로젝트 의존을 역추적한다. 설정 파일 경로, 동적 빈, SQL, 화면 계약은 자동 추적하지 않는다. 공통 설정·버전·조립을 바꾸면 전체 빌드와 관련 [통합 검사](../review/checks.md)를 함께 수행한다.

### 별도 소비 프로젝트 검증

다음 명령은 임시 파일 저장소에만 발행하고 [소비 프로젝트](../../tools/verification/consumer-compile-check/build.gradle)에서 JPA 예제를 컴파일한다. BOM의 97개 라이브러리를 API와 실행에 각각 단독으로 불러와 194개 구성을 확인하고 8개 구성의 필수·금지 의존과 8개 스타터의 공개·실행 의존을 추가로 검사한다. 두 번째 명령은 첫 번째가 성공했을 때 실행한다.

```powershell
$repo = Join-Path $PWD "build/verification-$([guid]::NewGuid())"
.\gradlew.bat -I tools/verification/minimal-server-consumer/staging.init.gradle "-PconsumerVerificationRepository=$repo" publishAllPublicationsToConsumerVerificationRepository
if ($LASTEXITCODE -ne 0) { throw '검증 파일 발행 실패' }
.\gradlew.bat -p tools/verification/consumer-compile-check "-PplatformRepository=$repo" verifyComponents
```

**검증한 조합** · macOS와 OpenJDK 25.0.2, 임시 H2에서 관리자 전체판과 최소판을 기동했다. 저장소 밖에 복사한 [소비 예제](../../tools/verification/minimal-server-consumer/README.md)의 로컬 소스와 파일 Maven 최소판은 플랫폼 좌표 72개가 일치했다. Maven 최소판에 CMS를 추가하면 77개가 된다. 다섯 실행 JAR에서 로그인, HR 조회, 접근 거부, 로그아웃과 퇴직 후 접속 차단을 확인했다. 외부 Maven 서버와 운영 규모의 부하는 이 검증에 포함하지 않았다.

**실행 형식별 검증** · [재현 명령](../guide/run.md)과 [출시 시나리오](../requirements/release.md)를 함께 확인한다.

| 실행 대상 | 확인한 범위 |
|---|---|
| 독립 최소 앱 | JVM과 GraalVM Native Image에서 비로그인 401, 일반 계정의 관리 API 403, 편집자 본인 조회와 허용 경로 200을 확인했다. |
| 독립 콘텐츠 앱 | JVM과 Native Image에서 위 접근 제어와 CSRF 차단, 자료실 생성·조회, 중복 409, 오류 요청 ID, 파일 H2 백업 복구를 확인했다. |
| HR 최소 서버 | JVM 실행 JAR에서 HR 조회·로그아웃·접속 차단·부하를 확인했다. 독립 최소 앱과 조립 모듈이 다르며 HR 서버의 네이티브 기동은 미검증이다. |
| CMS 포함 관리자 | JVM 실행 JAR과 Spring AOT를 적용한 JVM에서 로그인·HR 조회와 권한 차단을 확인했다. macOS ARM64 16GB, GraalVM Community JDK 25, 컴파일 힙 6GiB와 병렬도 2에서 Native Image 분석 중 힙이 부족했다. 10GiB에서는 분석과 메서드 컴파일 뒤 스레드 대기 객체 저장 오류로 중단됐다. 관리자 Native Image 검증은 1.0 이후로 보류한다. |

**의존성 검사** · [빈 주입 검사](../../tools/architecture/src/test/java/quality/BeanDependencyTest.java)는 선택한 도메인의 생성자, 주입 메서드, 빈 팩토리와 필드에 구현 클래스가 들어오는지 제네릭 인수까지 확인한다. 업무 간 서비스는 공개 연동 계약을 사용한다. 예를 들어 HR은 공유 코드의 유효성을 확인할 때 공유 서비스의 구현을 선택하지 않고 `ShareCodeInterService`만 호출한다. 앱에서 교체할 수 있는 인터페이스를 유지하고 도메인 규칙과 업무 구현을 분리한다.

**이전 소비자 확인 사항** · `now-cm-client`의 JWT·BC, REST 서비스의 업무 서비스, HTTP 서비스의 이벤트, 권한 JPA의 인사 JPA와 콘텐츠·파일 서비스의 `common`을 직접 사용한다면 해당 의존성을 명시한다. `security-impl`은 기본 JAR를 사용한다. 로컬 Maven에 설치할 때는 `publishToMavenLocal`을 명시한다. 원격 발행과 분리했다.

## 호출자 역추적

`python -X utf8 -B docs/tools/atlas.py now-hr-api`의 ‘참조’에서 직접 소비자를 찾는다. 변경한 메서드명을 `git grep -n -F`로 검색해 실제 구현과 사용처를 좁힌다. 컴파일이 성공해도 빈 이름, XML 키, GraphQL 타입명, 화면 경로 문자열은 따로 대조한다.

관리자 서버의 `spring/config`에서 `CommonSettingConfig`는 XML 설정, `JpaConfig`는 영속성, `GraphQlConfig`는 스칼라와 스키마, `SecurityConfig`는 세션과 접근 검사, `EventListenerConfig`는 이벤트 연결을 추적할 출발점이다. 구현이 있어도 실제 빈과 리소스가 배포에 포함됐는지 확인한다.
