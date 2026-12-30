# #211 Stage 3 — 모듈 누적 회귀 검증

- `m2`(V1.0.0) · `local/task211` · 검증 소스 `ab1ece296` · [구현계획 v2](../../plans/2026_12/task_m2_211_impl_v2.md).
- 이 단계에서 소스나 Gradle 의존성을 변경하지 않았다. `now-cm-webmvc`의 단일 `test` 태스크에서 기존 5개와 신규 3개 테스트 클래스를 실제 실행했다.

| 검증 | 종료 | 증거 |
|---|---:|---|
| `.\gradlew.bat :now-cm:now-cm-webmvc:build :now-cm:now-cm-webmvc:spotlessCheck --offline --console=plain --dry-run` | 0 | `task211-stage3-dry.log`: GenTest·서버 기동·게시·소스 생성 없음 |
| `.\gradlew.bat :now-cm:now-cm-webmvc:build :now-cm:now-cm-webmvc:spotlessCheck --offline --console=plain` | 0 | `task211-stage3-build.log`: `test` 실행, 일반 JAR·소스 JAR 생성. `build/test-results/test/TEST-*.xml`(모듈 기준) 8클래스 67건, 실패·오류·건너뜀 0, SLF4J NOP 경고 없음 |
| `git diff --check c09d2ff0e..HEAD`, `git ls-files --eol` 및 허용 범위 대조 | 0 | 대상 모듈 변경 5파일, 혼합 EOL 없음 |
| `graphify update .` (`GRAPHIFY_VIZ_NODE_LIMIT=0`, 같은 소스 트리의 Stage 2 실행 재사용) | 0 | `task211-stage2-graphify.log`: 그래프 존재, HTML 없음. Stage 3에서 소스 변경 및 그래프 재실행 없음 |

| 구분 | 통과 |
|---|---:|
| 기존 모듈 회귀(본문 경계·요청/쿠키·암호·파라미터) | 34 |
| 새 격리 MVC 오류 응답 | 26 |
| 새 요청 컨텍스트 필터·데코레이터 | 7 |
| 합계 | 67 |

공유 DB·외부 서비스·실제 서버 조립·브라우저 렌더링·컨테이너 오류 재디스패치는 미검증이다. 최종 결과 승인, 통합·push·Issue 종료는 이 단계에 포함되지 않는다.
