# task_m100_42 Stage 3 완료 보고서

## 1. 단계 개요

- 이슈: `#42`
- 단계: Stage 3 - 관리자 HTTP action 및 템플릿 진입점 인가 적용
- 대상: `AbstractHttpActionController`, `DefaultHtmlActionController`, `DefaultRestActionController`, `DefaultAdminTemplateHtmlHttpAction`

## 2. 완료 내용

- `AbstractHttpActionController`에 기본적으로 `false`를 반환하는 `checkAccess(HttpServletRequest)` 메서드를 추가했다.
- `AbstractHttpActionController`에 인가 실패 시 `403 Forbidden`을 발생시키는 `requireAccess(HttpServletRequest)` 메서드를 추가했다.
- `AbstractHttpActionController`에서 `HttpLoggedInfoInterService`와 `AmModelInterService` 의존성을 제거하여 공통 모듈이 `now-am`/`now-inter`에 결합되지 않도록 했다.
- `DefaultHtmlActionController`와 `DefaultRestActionController`에서 `HttpLoggedInfoInterService`와 `AmModelInterService`를 직접 주입받고 `checkAccess`를 오버라이드하여 `/hi/**`, `/api/hi/**` 요청에 대해서만 인가를 판단한다.
- `DefaultSnsHtmlActionController`에서는 `checkAccess`를 오버라이드하여 공개 SNS 엔드포인트를 항상 허용하도록 했다.
- 컨트롤러는 `SecurityLoginUtil` 대신 `HttpLoggedInfoInterService.loginUser()`를 통해 로그인 사용자 정보를 조회한다.
- `/cm/**`, `/cm/sns/**` 및 관리자(`AbstractAdminHttpActionController`) 경로는 별도의 세부 인가 호출 없이 Spring Security 경계 보호에 의존한다.

## 3. 변경 파일

- `now-cm/now-cm-webmvc/src/main/java/com/nowone/web/cm/controller/abst/AbstractHttpActionController.java`
- `now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/controller/DefaultHtmlActionController.java`
- `now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/controller/DefaultRestActionController.java`
- `now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/controller/DefaultSnsHtmlActionController.java`
- `now-inter/web-admin-impl/src/main/java/com/nowone/web/admin/http/action/impl/DefaultAdminTemplateHtmlHttpAction.java`

## 4. 검증 결과

- `:now-cm:now-cm-webmvc:compileJava` 빌드 성공
- `:now-mvc-server:now-admin-mvc-server:compileJava` 빌드 성공
- `:now-inter:web-admin-impl:compileJava` 빌드 성공
- `:now-mvc-server:now-admin-mvc-server:test` BUILD SUCCESSFUL
