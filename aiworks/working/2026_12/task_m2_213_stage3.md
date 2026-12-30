# #213 Stage 3 — 관리자 REST 오류 어드바이스 적용

- `m2`(V1.0.0) · `local/task213` · Interactive · [구현계획서 v1](../../plans/2026_12/task_m2_213_impl.md).
- Stage 2 결과와 Stage 3의 관리자 조립·검증·로컬 커밋 범위에 대해 작업지시자 승인을 받았다.

## 변경 및 검증 범위

- 관리자 서버의 `GlobalErrorRestExceptionHandler`에 `Ui25dApiController`를 타입으로 명시했다. 기존 패키지 선택, REST 우선순위와 전역 HTML 어드바이스는 유지했다.
- 기존 컨트롤러의 경로·업무 처리·인가 정책을 수정하지 않았다. 새 격리 계약 테스트에서는 JSON 실패 봉투의 HTTP·본문 상태, 정상 응답, 대상 밖 HTML 오류 뷰를 자체 서버·DB·외부 호출 없이 확인한다.
- 관리자 고유 `/error`와 운영 수집 로그 설정은 수정·검증하지 않았다. 공통 핸들러의 일반 로그 계약이 성공해도 컨트롤러 등 다른 경계의 로그까지 검증했다는 뜻은 아니다. 예를 들어 `Ui25dApiController.invalidSample` 자체의 진단 로깅은 이 조립 변경과 별개로 남아 있다.

## 검증 명령

공통 모듈과 관리자 서버의 선택 테스트만 실행했다. 같은 테스트 범위와 태스크 제외 인자로 실행한 `--dry-run`은 종료 0이었고 UI 생성·소스 생성 태스크가 없었다(`task213-stage3-dry.log`).

관리자 서버 `spotlessJava`에 `-PspotlessIdeHook=<Stage 3 Java 2개 절대 경로>`를 지정한 파일 한정 포맷은 종료 0이다(`task213-stage3-format.log`).

```powershell
.\gradlew.bat --offline --console=plain --continue `
  :now-cm:now-cm-webmvc-boot:test `
  --tests 'com.nowone.web.mvc.spring.config.WebMessageBundleContractTest' `
  --tests 'com.nowone.web.mvc.spring.exception.WebMvcErrorContractTest' `
  :now-mvc-server:now-admin-mvc-server:test `
  --tests 'com.nowone.web.mvc.spring.exception.GlobalErrorAdviceContractTest' `
  --tests 'com.nowone.web.mvc.controller.Ui25dApiControllerTest' `
  --tests 'com.nowone.web.mvc.spring.config.SecurityConfigAuthorizationTest' `
  :now-mvc-server:now-admin-mvc-server:spotlessJavaCheck `
  :now-cm:now-cm-webmvc-boot:spotlessJavaCheck `
  -x ':now-cm:now-cm-webui:minifyJS'
```

## 기준선과 다음 게이트

- 위 Gradle 실행 종료 **1**. 공통 계약 30건과 관리자 오류 조립 4건·기존 UI25D 17건은 모두 통과했다. 두 모듈 Spotless도 성공했다(`task213-stage3-test.log`, 양쪽 모듈 `build/test-results/test/TEST-*.xml`).
- 실패는 기존 인가 기준선과 이름이 같은 2건뿐이다: `SecurityConfigAuthorizationTest.addRolesUrls_shouldIncludeHiPatterns`, `SecurityConfigAuthorizationTest.getRolesUrls_shouldIncludeAllProtectedUrls`. 관리자 인가 테스트 11건 중 9건 성공. 총 62건 중 60건 성공, 오류·건너뜀 0. 다섯 XML의 테스트 수와 실패 집합 기준선 대조는 종료 0으로 신규 실패 0을 확인했다. 전체 테스트 통과가 아니다.
- `git diff --cached --check`와 커밋 파일 목록을 별도 확인했다. `GRAPHIFY_VIZ_NODE_LIMIT=0`으로 `graphify update .`를 실행했다. 종료 결과는 로컬 Workflow State와 `task213-stage3-graphify.log`에 기록하며 그래프 산출물은 커밋하지 않는다.
- Stage 3 결과 승인 후 최종 결과보고서와 통합 판단을 분리한다. 이 단계의 승인은 merge·push·Issue 종료 승인이 아니다.
