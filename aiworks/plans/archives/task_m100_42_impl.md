# now-am 관리자 서버 HTTP 요청 단위 인가 정책 구현 계획서

## 1. 개요

`#42` 작업은 관리자 서버의 HTTP 요청이 인증된 관리자 경계 안에서만 처리되도록 Spring Security 보호 범위를 정리하고, `now-am`의 사용자 퍼미션과 리소스 권한 모델을 활용해 요청 경로 단위 접근 가능 여부를 판단하도록 보강하는 작업이다.

## 2. 구현 원칙

- Spring Security는 로그인/관리자 경계 보호만 담당하고, 리소스별 세부 인가는 `now-am` 정책 서비스에서 판단한다.
- 기존 Interface-First 구조를 유지하여 `now-am-inter`, `now-am-service`, `now-am-persistence` 계약을 먼저 확장한다.
- `SecurityAuthenticationProvider`의 role authority 생성 방식은 변경하지 않는다.
- `AmResource.resUrl`과 `permHashOid`를 요청 단위 정책의 기준 데이터로 사용한다.
- `permHashOid`가 없는 리소스는 인증된 관리자에게 허용되는 공용 리소스로 처리한다.
- 보호 대상 URL에 매칭되는 `AmResource.resUrl`이 없으면 기본 거부를 원칙으로 하되, 필요한 공개 URL은 Spring Security permit-all 목록으로 명시한다.

## 3. 단계별 구현 계획

### Stage 1: 관리자 서버 보안 경계 정리

**작업 대상**

- `now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/spring/config/SecurityConfig.java`
- `now-inter/security-impl/src/main/java/com/nowone/web/mvc/spring/config/AbstractSecurityConfig.java`

**세부 내용**

- 현재 `getRolesUrls()`, `getPermitAllUrls()`, `anyRequest()` 적용 순서를 확인한다.
- 관리자 보호 URL에 `/adm/**`, `/hi/**`, `/api/hi/**`가 포함되도록 정리한다.
- 로그인, 로그아웃, 정적 리소스, 오류 페이지 등 공개 URL은 명시적으로 유지한다.
- local/test/prod 설정 차이로 인해 보호 URL이 우회되지 않도록 matcher 순서를 고정한다.

### Stage 2: AM 요청 접근 정책 계약 및 조회 경로 추가

**작업 대상**

- `now-am/now-am-inter/src/main/java/com/nowone/am/inter/AmModelInterService.java`
- `now-am/now-am-inter-default/src/main/java/com/nowone/am/inter/impl/DefaultAmModelInterService.java`
- `now-am/now-am-service/src/main/java/com/nowone/am/service/AmResourceService.java`
- `now-am/now-am-service-default/src/main/java/com/nowone/am/service/impl/DefaultAmResourceService.java`
- `now-am/now-am-persistence/src/main/java/com/nowone/am/persistence/AmResourceRepository.java`
- `now-am/now-am-persistence-jpa/src/main/java/com/nowone/am/persistence/jpa/AmResourceJPAdapterRepository.java`

**세부 내용**

- `userOid`와 `requestPath` 기준 접근 가능 여부를 반환하는 메서드를 인터페이스에 추가한다.
- `AmResource.resUrl` 기준 리소스 조회 메서드를 서비스와 저장소 계약에 추가한다.
- 구현체는 사용자 퍼미션 목록, 리소스의 `permHashOid`, 권한 해시 목록을 비교하여 접근 가능 여부를 판단한다.
- `useYn = Y`인 리소스만 정책 판단 대상으로 사용한다.
- 리소스가 없거나 권한 해시가 있으나 사용자 퍼미션과 교집합이 없으면 접근을 거부한다.

### Stage 3: 관리자 HTTP action 및 템플릿 진입점 적용

**작업 대상**

- `now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/controller/DefaultHtmlActionController.java`
- `now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/controller/DefaultRestActionController.java`
- `now-inter/web-admin-impl/src/main/java/com/nowone/web/admin/http/action/DefaultAdminTemplateHtmlHttpAction.java`

**세부 내용**

- HTML action 요청 처리 전에 현재 로그인 사용자 식별자와 요청 경로를 추출한다.
- REST action 요청 처리 전에 동일한 요청 단위 정책을 호출한다.
- 관리자 템플릿 요청은 `checkUrlAccessible` 확장점을 통해 같은 정책을 사용한다.
- 권한이 없으면 기존 `SecurityAccessDeniedHandler` 또는 현재 웹 계층의 오류 응답 방식과 일관되게 403을 반환한다.
- Ajax/REST/HTML 요청별 응답 형식이 깨지지 않도록 기존 handler 패턴을 따른다.

### Stage 4: 테스트 및 검증

**작업 대상**

- Stage 1~3에서 수정한 Java 파일
- 관련 단위 테스트 또는 통합 테스트 파일

**세부 내용**

- 익명 사용자가 `/adm/**`, `/hi/**`, `/api/hi/**`에 접근할 때 인증 경계에서 차단되는지 검증한다.
- `ROLE_ADMIN`은 있으나 리소스 퍼미션이 없는 사용자가 보호 리소스에 접근할 때 403이 반환되는지 검증한다.
- 리소스에 연결된 퍼미션을 보유한 사용자는 정상 접근 가능한지 검증한다.
- `permHashOid == null` 리소스는 로그인한 관리자에게 허용되는지 검증한다.
- `resUrl` 누락 보호 경로가 기본 거부되는지 검증한다.

### Stage 5: 빌드 검증 및 산출물 정리

**작업 대상**

- `aiworks/working/task_m100_42_stage{N}.md`
- `aiworks/report/task_m100_42_report.md`
- `aiworks/todos/todo_20260619.md`
- `graphify-out/`

**세부 내용**

- 수정 파일 전체에 대해 LSP diagnostics를 실행한다.
- 관련 테스트를 실행한다.
- `./gradlew :now-am:build`와 관리자 서버 관련 빌드를 실행한다.
- 코드 수정 후 `graphify update .`를 실행해 지식 그래프를 갱신한다.
- 각 단계 완료 후 단계별 완료 보고서를 작성한다.
- 모든 구현과 검증 완료 후 최종 결과 보고서를 작성한다.
- `aiworks/todos/todo_20260619.md`의 `#42` 상태를 완료 상태로 갱신한다.

## 4. 예상 변경 파일

- `now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/spring/config/SecurityConfig.java`
- `now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/controller/DefaultHtmlActionController.java`
- `now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/controller/DefaultRestActionController.java`
- `now-inter/web-admin-impl/src/main/java/com/nowone/web/admin/http/action/DefaultAdminTemplateHtmlHttpAction.java`
- `now-am/now-am-inter/src/main/java/com/nowone/am/inter/AmModelInterService.java`
- `now-am/now-am-inter-default/src/main/java/com/nowone/am/inter/impl/DefaultAmModelInterService.java`
- `now-am/now-am-service/src/main/java/com/nowone/am/service/AmResourceService.java`
- `now-am/now-am-service-default/src/main/java/com/nowone/am/service/impl/DefaultAmResourceService.java`
- `now-am/now-am-persistence/src/main/java/com/nowone/am/persistence/AmResourceRepository.java`
- `now-am/now-am-persistence-jpa/src/main/java/com/nowone/am/persistence/jpa/AmResourceJPAdapterRepository.java`
- 관련 테스트 파일
- `aiworks/working/task_m100_42_stage{N}.md`
- `aiworks/report/task_m100_42_report.md`
- `aiworks/todos/todo_20260619.md`

## 5. 참고 구현 및 문서

- `docs/manual/architecture.md`
- `docs/architecture/webui.md`
- `docs/specs/now-am/permission-requirements.md`
- `docs/db/dbml/am.dbml`
- `now-inter/security-impl/src/main/java/com/nowone/web/mvc/spring/config/AbstractSecurityConfig.java`
- `now-am/now-am-inter-default/src/main/java/com/nowone/am/inter/impl/DefaultAmModelInterService.java`
- `now-am/now-am-service-default/src/main/java/com/nowone/am/service/impl/DefaultAmResourceService.java`

## 6. 검증 계획

1. 수정 파일 LSP diagnostics 확인
2. 요청 단위 인가 정책 단위 테스트 실행
3. 관리자 URL 접근 시나리오 검증
4. `./gradlew :now-am:build`
5. 관리자 서버 관련 Gradle 빌드
6. `graphify update .`

## 7. 롤백 계획

- `SecurityConfig`의 보호 URL 변경을 이전 상태로 되돌리면 외곽 보안 변경분을 제거할 수 있다.
- `AmModelInterService`와 관련 서비스/저장소의 요청 접근 정책 메서드를 제거하면 AM 정책 계약 변경분을 되돌릴 수 있다.
- HTML action, REST action, 템플릿 진입점의 정책 호출을 제거하면 요청 단위 차단 동작을 비활성화할 수 있다.
- 문서와 todo 상태 변경은 해당 파일의 이전 버전으로 되돌린다.

## 8. 승인 요청

본 구현 계획에 따라 Stage 1부터 순차적으로 구현을 진행하기 위한 승인을 요청한다.
