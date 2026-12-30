# #211 Stage 1 — 기본 오류 응답 계약

- `m2`(V1.0.0) · `local/task211` · 기준 `c09d2ff0e` · [구현계획 v1](../../plans/2026_12/task_m2_211_impl.md).
- 기본 빈에서 `/error`와 `/error/state`의 오류 상태를 Servlet 속성 → 기존 응답 → `500` 순으로 정한다. `403`·`404`·`500`은 해당 뷰, 나머지는 일반 뷰와 고정 안내를 반환한다. `/error/denied`와 `/error/userlock`은 `403`과 각각의 기존 뷰를 반환한다.
- 커밋된 응답과 이미 같은 상태의 응답을 다시 쓰지 않는다. 내부 예외·메시지·스택·요청 URI를 응답 모델에 실어 보내지 않는다. 기존 URL·GET/POST·소비자의 리다이렉트와 인가 정책을 유지했다.
- 변경: `DefaultErrorHttpService.java`, `AbstractCmErrorControllerTest.java`, 대상 `build.gradle`의 테스트 전용 Spring 의존성. Hyper-Waterfall·Skill Router·Java 코딩 표준·verification-planning 적용.

## 검증

| 명령 | 종료 | 증거 |
|---|---:|---|
| `.\gradlew.bat :now-cm:now-cm-webmvc:test :now-cm:now-cm-webmvc:spotlessCheck --offline --console=plain` (변경 전 동일 태스크 `--dry-run` 포함) | 0 | `task211-baseline-dry.log`, `task211-baseline.log`, 34건 통과 |
| `.\gradlew.bat :now-cm:now-cm-webmvc:spotlessJavaApply -PspotlessIdeHook=<변경 Java 2개 절대경로 목록> --offline --console=plain` | 0 | `task211-stage1-format.log`, 대상 EOL 혼합 없음 |
| `.\gradlew.bat :now-cm:now-cm-webmvc:test --tests com.nowone.web.cm.controller.abst.AbstractCmErrorControllerTest :now-cm:now-cm-webmvc:spotlessCheck --offline --console=plain` (동일 `--dry-run` 포함) | 0 | `task211-stage1-dry.log`, `task211-stage1-test.log`, `build/test-results/test/TEST-com.nowone.web.cm.controller.abst.AbstractCmErrorControllerTest.xml`(모듈 기준): 26건, 실패·오류·건너뜀 0 |
| `graphify update .` (`GRAPHIFY_VIZ_NODE_LIMIT=0`) | 0 | `task211-stage1-graphify.log`; 그래프 갱신, HTML 없음. SQL 파서 누락·Gradle 구문 추출 경고는 로그에 보존 |
| `git diff --check` 및 허용 파일 대조 | 0 | 승인 범위 내 소스와 문서만 변경 |

격리 MVC의 상태·뷰명·공개 모델을 검증했다. 운영 서버, 보안 체인 전체, 브라우저·Thymeleaf 실렌더링은 미실행이다. Stage 1의 자동 승인은 이 보고서와 함께 커밋을 생성하고 Batch 전이 조건을 충족한 뒤 WSM에 기록한다.
