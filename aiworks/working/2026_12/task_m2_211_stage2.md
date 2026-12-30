# #211 Stage 2 — 요청 컨텍스트 종료와 MDC 복원

- `m2`(V1.0.0) · `local/task211` · Stage 1 기준 `abe0235ed` · [수행계획 v2](../../plans/2026_12/task_m2_211_v2.md) · [구현계획 v2](../../plans/2026_12/task_m2_211_impl_v2.md).
- Stage 1 JUnit 로그에서 테스트 런타임의 SLF4J NOP 전환을 확인해 Stage 2를 일시 중단했다. 별도 재승인 후 기존 BOM이 관리하는 `logback-classic`을 테스트 런타임에만 추가했다. 운영 Java·세션 계약은 변경하지 않았다.
- 모의 Servlet 필터 체인에서 정상·예외 요청 종료 후 `ScopedValue`와 MDC가 남지 않고 같은 스레드의 다음 요청에는 새 컨텍스트가 바인딩되는지 확인했다. 필터가 넣은 `sessionId`는 실제 세션 ID와 비교했다.
- 작업 데코레이터는 제출 시점의 스코프·MDC를 적용하고, 정상·예외 종료 후 원래 실행측 값 또는 빈 상태를 복원하는지 확인했다. 모킹한 MDC가 아니라 테스트 런타임의 공개 SLF4J MDC API를 사용했다.

| 검증 명령 | 종료 | 근거 |
|---|---:|---|
| `.\gradlew.bat :now-cm:now-cm-webmvc:dependencyInsight --configuration testRuntimeClasspath --dependency ch.qos.logback:logback-classic --offline --console=plain` | 0 | `task211-stage2-testRuntimeClasspath.log`: BOM 관리 `1.5.38` 선택 |
| 위 명령의 `--configuration runtimeClasspath` | 0 | `task211-stage2-runtimeClasspath.log`: 해당 의존성 없음 |
| `.\gradlew.bat :now-cm:now-cm-webmvc:spotlessJavaApply -PspotlessIdeHook=<신규 Java 2개 절대경로 목록> --offline --console=plain` | 0 | `task211-stage2-format.log`, 혼합 EOL 없음 |
| `.\gradlew.bat :now-cm:now-cm-webmvc:test --tests com.nowone.web.mvc.cm.filter.impl.CmRequestContextFilterTest --tests com.nowone.web.mvc.cm.ctx.CmRequestContextTaskDecoratorTest :now-cm:now-cm-webmvc:spotlessCheck --offline --console=plain` (동일 태스크 `--dry-run` 포함) | 0 | `task211-stage2-dry.log`, `task211-stage2-test.log`. 모듈 `build/test-results/test/` XML에서 필터 2건, 데코레이터 5건, 실패·오류·건너뜀 0, SLF4J NOP 경고 없음 |
| `graphify update .` (`GRAPHIFY_VIZ_NODE_LIMIT=0`) · `git diff --check` | 0 | `task211-stage2-graphify.log`; 그래프 갱신, HTML 없음. SQL 파서·Gradle 추출 경고는 로그에 보존. |

실제 배포 서버의 필터 체인·비동기 실행 풀은 검증하지 않았다. 변경 범위는 테스트 두 파일·Gradle 테스트 런타임 한 줄·개정 계획 및 단계 보고로 제한했다.
