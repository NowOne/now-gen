# AM 이슈 01: 관리자 서버 HTTP 요청 단위 인가 정책

## 1. 이슈 개요

- 대상 도메인: `now-am`, `now-admin-mvc-server`
- 우선순위: P0
- 작업 유형: HTTP 요청 단위 보안 정책 이슈
- 참조 문서: `aiworks/tech/now_am_authority_permission_gap_refactor_analysis.md`

실제 관리자 실행 서버는 `now-mvc-server/now-admin-mvc-server`이다. 이 서버는 `spring-boot-starter-security`와 `:now-inter:security-impl`을 사용하고, `SecurityConfig`가 공통 `AbstractSecurityConfig`를 확장한다.

본 이슈는 Spring Security 6의 `AuthorizationManager<RequestAuthorizationContext>`를 이용해 관리자 서버의 HTTP 요청 단위 외곽 인가 정책을 검토하는 작업이다.

## 2. 문제 배경

HTTP 요청 단위 인가는 GraphQL Query/Mutation 세부 권한을 대체하지 못한다. 그러나 관리자 서버로 들어오는 요청의 외곽 방어선으로는 필요하다. 따라서 HTTP 요청 단위 인가와 GraphQL 작업 단위 인가를 분리해 설계해야 한다.

## 3. 작업 범위

### 3.1 분석 범위

- `now-admin-mvc-server`의 `SecurityConfig` 확인
- `AbstractSecurityConfig`의 `SecurityFilterChain`, `authorizeHttpRequests` 흐름 확인
- `AuthorizationManager<RequestAuthorizationContext>` 적용 가능한 request matcher 범위 확인
- 기존 `getRolesUrls()`, `getPermitAllUrls()` 정책과 충돌 여부 확인

### 3.2 설계 범위

- 관리자 서버 HTTP 요청 단위 보호 대상 정의
- `AuthorizationManager<RequestAuthorizationContext>` 적용 여부 결정
- 기존 `hasAnyRole(getRoles())` 방식 유지 또는 custom manager 전환 기준 정의
- local/test profile에서 보안 정책 완화 여부 결정

### 3.3 구현 후보

- `now-admin-mvc-server` 또는 `now-inter/security-impl`에 custom `AuthorizationManager<RequestAuthorizationContext>` 추가
- `authorizeHttpRequests`에서 보호 대상 request matcher에 `.access(...)` 적용
- 기존 URL role 정책과 custom manager의 우선순위 정리

## 4. 제외 범위

- GraphQL Query/Mutation 작업 단위 인가는 `am_issue_02.md`에서 다룬다.
- 권한 캐시 무효화는 `am_issue_03.md`, `am_issue_08.md`, `am_issue_09.md`에서 다룬다.
- `now-am-webmvc-server`는 내부 repository 분리 서버이므로 본 이슈 대상이 아니다.

## 5. 확인 대상 소스

| 구분 | 경로 또는 대상 | 확인 내용 |
| --- | --- | --- |
| 관리자 서버 보안 설정 | `now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/spring/config/SecurityConfig.java` | 실제 관리자 서버 보안 구성 |
| 관리자 서버 의존성 | `now-mvc-server/now-admin-mvc-server/build.gradle` | Spring Security 및 `security-impl` 의존성 |
| 공통 보안 설정 | `now-inter/security-impl/src/main/java/com/nowone/web/mvc/spring/config/AbstractSecurityConfig.java` | `SecurityFilterChain`, `authorizeHttpRequests` 확장 지점 |

## 6. 수용 기준

- 관리자 서버 HTTP 요청 단위 인가 범위가 문서화되어야 한다.
- `AuthorizationManager<RequestAuthorizationContext>` 적용 여부와 적용 위치가 결정되어야 한다.
- 기존 role 기반 URL 정책과의 관계가 정리되어야 한다.
- GraphQL 작업 단위 인가와 책임이 분리되어야 한다.
- `now-am-webmvc-server`가 제외 대상임이 명확해야 한다.

## 6.1 검증 시나리오

| 시나리오 | 기대 결과 |
| --- | --- |
| 비권한 사용자가 관리자 보호 요청 호출 | HTTP 요청 단위 인가에서 거부된다. |
| 관리자 사용자가 보호 요청 호출 | 정상 접근된다. |
| 허용 URL 호출 | 정책에 따라 접근된다. |
| GraphQL 세부 작업 권한 | 본 이슈가 아니라 `am_issue_02.md`에서 검증한다. |

## 7. 의존 관계

- 선행: 없음
- 후속: `am_issue_02.md` GraphQL 작업 단위 인가 정책과 함께 전체 보안 경계를 완성한다.

## 8. 리스크

- HTTP 요청 단위 인가만 적용하면 GraphQL Query/Mutation 내부 권한 공백이 남을 수 있다.
- 기존 URL role 정책과 custom manager 순서가 잘못되면 의도하지 않은 허용 또는 차단이 발생할 수 있다.
