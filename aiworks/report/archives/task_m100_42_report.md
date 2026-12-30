# task_m100_42 최종 결과 보고서

## 1. 이슈 정보

- 이슈 번호: `#42`
- 이슈 제목: now-am 관리자 서버 HTTP 요청 단위 인가 정책
- 마일스톤: `m100`
- 브랜치: `local/task42`

## 2. 작업 개요

`now-am`의 역할·퍼미션·리소스 모델을 활용하여 관리자 서버의 HTTP 요청 단위 인가 정책을 구현했다. Spring Security는 관리자 경계 보호를 담당하고, 세부 리소스별 인가는 `AmResource.resUrl`과 `permHashOid`를 기준으로 `now-am` 정책 서비스에서 판단한다.

## 3. 주요 변경 사항

### Stage 1: 관리자 서버 보안 경계 정리
- `SecurityConfig.addRolesUrls()`에 `/hi/**`, `/api/hi/**`를 추가하여 `ROLE_ADMIN` 보호 대상으로 포함시켰다.

### Stage 2: AM 요청 접근 정책 계약 추가
- `AmModelInterService.checkAccess(userOid, requestPath)` 인터페이스 추가
- `DefaultAmModelInterService`에서 사용자 퍼미션과 리소스 권한 해시를 비교하여 접근 가능 여부 판단
- `AmResourceService.getByResUrl(resUrl)` 및 `DefaultAmResourceService` 구현 추가

### Stage 3: 관리자 HTTP action 및 템플릿 진입점 인가 적용
- `AbstractHttpActionController`에 기본적으로 `false`를 반환하는 `checkAccess(HttpServletRequest)` 메서드와, 인가 실패 시 `403 Forbidden`을 발생시키는 `requireAccess(HttpServletRequest)` 메서드를 추가했다.
- `AbstractHttpActionController`에서 `LoggedInfoInterService`와 `AmModelInterService` 의존성을 제거하여 공통 모듈(`now-cm-webmvc`)이 `now-am`/`now-inter`에 결합되지 않도록 했다.
- `DefaultHtmlActionController`와 `DefaultRestActionController`는 `LoggedInfoInterService`와 `AmModelInterService`를 직접 주입받고 `checkAccess`를 오버라이드하여 `/hi/**`, `/api/hi/**` 요청에 대해서만 인가를 판단한다.
- `DefaultSnsHtmlActionController`는 `checkAccess`를 오버라이드하여 공개 SNS 엔드포인트를 항상 허용한다.
- `DefaultAdminTemplateHtmlHttpAction`에서 `checkUrlAccessible`을 오버라이드하여 `/adm/**` 템플릿 요청에 동일한 정책을 적용한다.
- 모든 컨트롤러/템플릿은 `SecurityLoginUtil` 대신 `LoggedInfoInterService.loginUser()`를 통해 로그인 사용자 정보를 조회한다.

### Stage 4: 테스트 및 회귀 검증
- now-am 모듈은 테스트 소스가 없어 통합 빌드로 검증
- `:now-mvc-server:now-admin-mvc-server:test` 성공

## 4. 변경 파일 목록

- `now-cm/now-cm-webmvc/src/main/java/com/nowone/web/cm/controller/abst/AbstractHttpActionController.java`
- `now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/spring/config/SecurityConfig.java`
- `now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/controller/DefaultHtmlActionController.java`
- `now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/controller/DefaultRestActionController.java`
- `now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/controller/DefaultSnsHtmlActionController.java`
- `now-inter/web-admin-impl/src/main/java/com/nowone/web/admin/http/action/impl/DefaultAdminTemplateHtmlHttpAction.java`
- `now-am/now-am-inter/src/main/java/com/nowone/am/inter/AmModelInterService.java`
- `now-am/now-am-inter-default/src/main/java/com/nowone/am/inter/impl/DefaultAmModelInterService.java`
- `now-am/now-am-service/src/main/java/com/nowone/am/service/AmResourceService.java`
- `now-am/now-am-service-default/src/main/java/com/nowone/am/service/impl/DefaultAmResourceService.java`
- `aiworks/plans/task_m100_42.md`
- `aiworks/plans/task_m100_42_impl.md`
- `aiworks/working/task_m100_42_stage1.md`
- `aiworks/working/task_m100_42_stage2.md`
- `aiworks/working/task_m100_42_stage3.md`
- `aiworks/working/task_m100_42_stage4.md`
- `aiworks/report/task_m100_42_report.md`
- `aiworks/todos/todo_20260619.md`


## 5. 검증 결과

### 빌드
- `./gradlew :now-am:now-am-inter-default:compileJava :now-am:now-am-service-default:compileJava` BUILD SUCCESSFUL
- `./gradlew :now-cm:now-cm-webmvc:compileJava :now-inter:web-admin-impl:compileJava :now-mvc-server:now-admin-mvc-server:compileJava` BUILD SUCCESSFUL
- `./gradlew :now-mvc-server:now-admin-mvc-server:test` BUILD SUCCESSFUL

### LSP diagnostics
- `SecurityConfig.java`: No diagnostics found
- 그 외 수정 파일은 Lombok 생성 메서드(`getOid()`, `toBuilder()` 등)에 대한 미인식 경고가 있으나, Gradle 컴파일은 정상적으로 통과한다.

## 6. TODO 갱신

- `aiworks/todos/todo_20260619.md`의 `#42` 상태를 `완료`로 변경했다.

## 7. 후속 검토 사항

- 실제 운영 URL이 `AmResource.resUrl`로 등록되어 있는지 별도 인벤토리 점검이 필요하다.
- GraphQL mutation 단위 인가 정책은 별도 이슈로 분리한다.
- `resUrl`에 정규식/HTTP method 단위 정책이 필요해지면 `AmResource` 모델 확장을 검토한다.

## 8. 결론

`#42` 요구사항에 따라 관리자 서버의 HTTP 요청 단위 인가 정책을 구현 완료했다.
