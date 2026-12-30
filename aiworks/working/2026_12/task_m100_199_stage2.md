# #199 Stage 2 — 로그인 성공 후처리와 Javadoc 복구

- GitHub `NowOne/now-msa#199` / `m100` / `local/task199`. 수행계획 v1의 사전 일괄 승인 및 구현계획 v1의 Stage 2 범위에서 처리했다.
- `AbstractHttpLoginSuccessService`는 사용자 정보가 없으면 전처리 전에, 본처리 결과가 없으면 후처리 전에 중단한다. 정상 경로에서는 훅 순서와 반환 객체 동일성을 유지하고, 훅에서 발생한 원본 예외는 그대로 전파한다. 요청·응답에 새 제약을 걸지 않았다.
- 성공·실패 포트의 인자·반환·예외 태그를 바로잡았다. 대역 기반 테스트는 응답 유무, 정상 훅 순서·반환 객체, null 입력/결과, 각 훅의 예외 전파와 이후 훅 미실행을 확인한다.
- 허용된 Java 네 파일만 이 단계에서 변경했다. 인증 공급자·후처리 소비자·운영 설정은 수정하지 않았다.

| 실행 명령 (`.\gradlew.bat --offline --console=plain` 공통, 대상 접두사 `:now-cm:now-cm-http-service:`) | 종료·증거 |
| --- | --- |
| `spotlessJava -PspotlessIdeHook=<Stage 2의 네 Java 파일 절대경로>` | 0, `task199-stage2-format.log` |
| `test --tests 'com.nowone.cm.http.service.abst.AbstractHttpLoginSuccessServiceTest'` | 0, JUnit XML **7건**, 실패·오류·건너뜀 0. `task199-stage2-test.log` |
| `javadoc` | 0, 기존 오류 3건 해소, 경고 43건. `task199-stage2-javadoc.log` |
| `spotlessJavaCheck` | 0, `task199-stage2-spotless.log` |

명령별 dry-run은 종료 0이었으며 로그는 `.scratch/workflow/task199-stage2-*-dry-run.log`에 있다. `build/docs/javadoc/com/nowone/cm/http/service/`에서 `HttpLoginSuccessService.html`, `HttpLoginFailService.html`이 생성된 것을 확인했다. 남은 경고는 Javadoc 미기술 항목 등을 포함한다. 실제 인증·HTTP 응답·감사 저장, 대표 소비자 컴파일 및 Graphify는 이 단계에서 실행하지 않았다.
