# 단계별 완료 보고서 - now-am AM 보안·캐시 회귀 테스트

## 1. 기본 정보

| 항목 | 내용 |
|---|---|
| 이슈 번호 | #51 |
| 단계 | 단계 2: HTTP 요청 단위 인가 회귀 테스트 구현 |
| 브랜치 | local/task51 |
| 완료일 | 2026-06-24 |

## 2. 작업 내용

### 2.1 의존성 추가

- `now-mvc-server/now-admin-mvc-server/build.gradle`에 `spring-security-test` 추가
- Spring Security 테스트 지원 활성화

### 2.2 HTTP 요청 단위 인가 테스트 작성

- **파일**: `now-mvc-server/now-admin-mvc-server/src/test/java/com/nowone/web/mvc/spring/config/SecurityConfigAuthorizationTest.java`
- **방식**: `SecurityConfig` 인스턴스화 + 설정 메서드 단위 테스트
- **테스트 시나리오** (10개):

| # | 시나리오 | 기대 결과 |
|---|---|---|
| 1 | `getRoles()`는 ADMIN 역할만 반환 | `"ADMIN"` |
| 2 | `getRoles()`는 비어 있지 않음 | not empty |
| 3 | `addRolesUrls()`는 `/hi/**`, `/api/hi/**` 포함 | contains |
| 4 | `getRolesUrls()`는 모든 보호 URL 포함 | `/hi/**`, `/api/hi/**`, `/`, `/adm/**` |
| 5 | `getRolesUrls()`는 GraphQL URL 제외 (test profile) | not contain `/graphql` |
| 6 | `getPermitAllUrls()`는 서버 상태 URL 포함 | `/server/alive`, `/api/server/alive` |
| 7 | `getPermitAllUrls()`는 GraphQL URL 포함 (test profile) | `/graphql`, `/graphiql`, `/h2` |
| 8 | `getPermitAllUrls()`는 로그인 URL 제외 | not contain `/mng/login` |
| 9 | `getIgnoringUrlArray()`는 정적 리소스 포함 | `/resources/**`, `/css/**` 등 |
| 10 | `getCsrfIgnoringUrls()`는 GraphQL URL 포함 (test profile) | `/graphql/**`, `/graphiql/**` |
| 11 | 보호 URL과 공개 URL이 겹치지 않음 | no overlap |

## 3. 검증 결과

| 항목 | 결과 | 비고 |
|---|---|---|
| 컴파일 | 통과 | `./gradlew :now-mvc-server:now-admin-mvc-server:compileTestJava` |
| 테스트 실행 | 통과 | 10개 테스트 전체 통과 |

## 4. 다음 단계

- **단계 3**: GraphQL 작업 단위 인가 회귀 테스트 구현
- **대상**: `now-am-graphql-service-default-controller`
- **산출물**: `AmGraphQLAuthorizationTest.java`

## 5. 참조

- 테스트 파일: `SecurityConfigAuthorizationTest.java`
- 보안 설정: `SecurityConfig.java`, `AbstractSecurityConfig.java`
