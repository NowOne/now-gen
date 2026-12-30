# task_m100_42 Stage 1 완료 보고서

## 1. 단계 개요

- 이슈: `#42`
- 단계: Stage 1 - 관리자 서버 보안 경계 정리
- 대상: `now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/spring/config/SecurityConfig.java`

## 2. 완료 내용

- `SecurityConfig`에 `addRolesUrls()`를 오버라이드하여 `/hi/**`, `/api/hi/**`를 `ROLE_ADMIN` 보호 대상에 추가했다.
- 기존 `/adm/**`, `/`, `/graphql`, `/gpiq` 등의 보호 URL은 그대로 유지했다.
- 로그인, 정적 리소스, 헬스체크 등 공개 URL은 변경하지 않았다.
- `AbstractSecurityConfig`의 first-match 기반 matcher 순서를 존중하여, 보호 규칙과 공개 규칙이 충돌하지 않도록 했다.

## 3. 변경 파일

- `now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/spring/config/SecurityConfig.java`

## 4. 검증 결과

- `SecurityConfig.java` LSP diagnostics: No diagnostics found
- `:now-mvc-server:now-admin-mvc-server:compileJava` 빌드 성공
