# now-msa 도메인 지도

## 1. 목적

작업 대상 도메인의 책임과 업무 지도, 공통 리소스의 실제 위치를 찾는 지도다. 3절에서 프로젝트를 찾고 4절에서 작업에 맞는 자료를 확인한다.

## 2. 전역 기준 문서

- 작업 및 승인 절차는 [AGENTS.md](AGENTS.md), 전체 아키텍처는 [아키텍처 매뉴얼](docs/design/architecture.md)을 따른다.
- [프로젝트 위키](docs/guide/README.md)에서 [시스템 구성](docs/design/architecture.md)과 [모듈 목록](docs/ref/index.md)을 확인한다. 현재 빌드에 포함되는 모듈과 의존성은 [모듈 등록부](gradle/modules.json)과 대상 모듈의 빌드 파일에서 확인한다.
- 화면 작업은 [WebUI 아키텍처](docs/design/web.md), 소스 생성·수정은 [소스 생성 절차](docs/design/patterns.md)를 함께 확인한다.

## 3. 도메인별 프로젝트와 업무 지도

| 프로젝트 경로 | 책임 | 업무 지도 또는 참고 자료 |
| --- | --- | --- |
| [components/authorization](components/authorization) | 역할·권한과 접근 제어 | [업무 지도](docs/design/map.md) |
| [platform](platform) | 공통 라이브러리와 A2UI 페이지 검증·저장 | [공통 모듈](docs/ref/now-cm.md) · [A2UI 페이지 서비스](docs/ref/now-cm.md) · [화면 작성](docs/design/web.md) |
| [components/chat](components/chat) | 1:1 대화와 카드 응답, 변경 순번에 따른 복구 | [채팅 PRD](docs/requirements/chat.md) · [데이터 모델](database/dbml/chat.dbml) |
| [components/content](components/content) | 콘텐츠 관리 | [도메인 계약](components/content/GLOSSARY.md) · [용어·약어](docs/design/map.md) |
| [components/company](components/company) | 회사 정보 관리 | [업무 지도](docs/design/map.md) |
| [components/client](components/client) | 회사별 클라이언트 관리 | 별도 업무 지도 없음. [클라이언트 데이터 모델](database/dbml/ct.dbml) 참조 |
| [components/file](components/file) | 파일·폴더·첨부 관리 | [파일 모듈](docs/ref/now-flm.md) |
| [components/notice](components/notice) | 사용자 알림 등록·전달·보관·읽음·확인·상위 보고·수신 설정 | [독립 조립](docs/requirements/product-04.md#알림만-설치하는-경우) |
| [components/organization](components/organization) | 사용자·조직 그룹 관리 | [업무 지도](docs/design/map.md) |
| [adapters/integration](adapters/integration) | 서비스 간 공통 계약과 내부 서비스 | [업무 지도](docs/design/map.md) |
| [components/identity](components/identity) | 로그인 및 인증 흐름 | [업무 지도](docs/design/map.md) |
| [solutions/admin](solutions/admin) | Spring MVC 서버 조합 | 별도 업무 지도 없음. [관리 서버 구성](solutions/admin/build.gradle) 참조 |
| [components/reference](components/reference) | 도메인 간 공유 서비스 | [업무 지도](docs/design/map.md) |

CMS의 상태·경계는 도메인 계약을, 명칭과 약어는 용어·약어 문서를 참고한다. 테이블·컬럼·제약은 [CMS DBML](database/dbml/cms.dbml)과 대조한다.

### 공통 리소스 경로

| 리소스 | 저장소 경로 | 확인할 때 |
| --- | --- | --- |
| 공통 GraphQL 스키마 | [platform/graphql/schema/src/main/resources/graphqlall](platform/graphql/schema/src/main/resources/graphqlall) | 공통 모듈의 `common.graphqls`와 `root.schema.graphqls`를 찾을 때 |
| 관리자 서버 GraphQL 스키마 | [업무별 컨트롤러 스키마](docs/ref/schema.md) | 관리 서버에 포함된 공통·도메인 스키마를 확인할 때. 로딩 경로는 [서버 설정](solutions/admin/src/main/resources/application.yml)의 `spring.graphql.schema.locations`를 확인한다. |
| 공통 Thymeleaf 템플릿 | [ui/components/src/main/resources/templates](ui/components/src/main/resources/templates) | 화면 템플릿과 공통 조각을 찾을 때 |
| 공통 JavaScript 라이브러리 | [ui/components/src/main/resources/META-INF/resources/webjars/nowjs/2.0.0/base](ui/components/src/main/resources/META-INF/resources/webjars/nowjs/2.0.0/base) | nowJS, 화면 스크립트, UI 설정과 GraphQL 질의를 찾을 때 |

## 4. 작업별 읽기 순서

공통으로 2절의 기준 문서와 3절의 대상 도메인 업무 지도을 확인한다. 별도 업무 지도이 없는 프로젝트는 표의 참고 자료와 실제 소스를 읽는다. 다른 도메인의 계약이 관련되면 해당 업무 지도도 함께 확인한다.

| 작업 | 대상 업무 지도 다음에 확인할 자료 |
| --- | --- |
| 도메인 기능 | 대상 컴포넌트의 api·application·persistence-jpa·graphql·starter. 예를 들어 CMS 기능은 CMS 도메인 계약부터 읽고 내부 서비스 호출은 now-inter, 권한 검사는 now-am에서 확인한다. |
| 인증·인가 | identity와 authorization 업무 지도 → adapters/integration의 보안 계약 → 관리 서버의 Spring Security 설정 |
| 회사·조직·사용자 그룹 | company 업무 지도 → client 데이터 모델 → organization 업무 지도. 공유 서비스나 로그인을 함께 변경하면 reference·identity·now-am 자료도 확인한다. |
| GraphQL API | 대상 도메인의 GraphQL 서비스·구현·컨트롤러 → 3절의 공통 스키마와 실행 서버 스키마 → 관련 아키텍처 결정 기록(ADR) |
| 영속성·어댑터 | [JPA 가이드](docs/design/persistence.md) → 도메인의 persistence 계약과 JPA 구현 → 필요한 어댑터의 실제 등록 여부. 회사 도메인은 [Entity 모듈](components/company/persistence-jpa/entity)과 [Schema 모듈](components/company/persistence-jpa/entity-schema)도 확인한다. |
| WebMVC·WebUI | WebUI 아키텍처 → 대상 도메인의 WebMVC 모듈 → 3절의 공통 템플릿과 JavaScript → 관리 서버의 화면 매핑 |
| 실행 서버·배포 | 조합 대상 도메인 업무 지도 → [관리 서버 모듈](solutions/admin)의 의존성과 프로필 → 관련 ADR |

## 5. 도메인 의존성 탐색 가이드

도메인 간 의존성을 조사할 때는 [코드 탐색 가이드](docs/guide/tools.md#lookup)에 따라 그래프를 먼저 조회하고, 다음 순서로 실제 소스와 대조한다.

1. 루트 `settings.gradle`의 include 구조
2. 대상 도메인 하위 `build.gradle`의 `api`, `implementation`, `compileOnly` 의존성
3. `src/main/java`의 package import 관계
4. GraphQL schema와 controller/service 연결
5. WebMVC template/JS와 GraphQL 호출 관계

## 6. ADR 확인 규칙

아키텍처 결정을 바꾸거나 새로 만들 때는 [주요 결정과 제안](docs/requirements/decisions.md)를 확인한다. 아래 도메인별 경로는 해당 디렉터리가 있을 때 확인할 위치다.

| 범위 | ADR 위치 |
| --- | --- |
| 시스템 전역 | `docs/requirements/decisions.md` |
| 공통 기반 | `now-cm/docs/requirements/decisions.md` |
| 공통 인터페이스 | `now-inter/docs/requirements/decisions.md` |
| 서버 조합 | `now-mvc-server/docs/requirements/decisions.md` |
| 도메인별 | `now-{domain}/docs/requirements/decisions.md` |

현재 ADR이 없으면, 결정이 필요한 작업 결과에 ADR 후보로 남긴다.

## 7. GLOSSARY.md 작성 원칙

각 도메인 `GLOSSARY.md`는 최소한 다음 항목을 포함한다.

1. 도메인 목적과 책임
2. 핵심 용어와 금지할 동의어
3. 도메인 경계와 소유 데이터
4. 하위 Gradle 모듈과 레이어별 책임
5. 외부/타 도메인 의존성
6. 주요 API: GraphQL, REST, WebMVC
7. persistence 전략
8. 보안/권한 관련 고려사항
9. 테스트와 검증 방식
10. 아직 결정되지 않은 설계 질문
