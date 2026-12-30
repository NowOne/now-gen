# #199 Stage 1 — 요청 바인딩 계약과 회귀 기반

- GitHub `NowOne/now-msa#199` / `m100` / `local/task199`. 수행계획 v1 Stage 1~3 사전 일괄 승인과 구현계획 v1 실행 승인 범위에서 진행했다.
- 바인딩 오류는 의미 검증 전에 처리하며, 입력 누락이 DTO 기본값을 바꾸지는 않는다. 입력 전용 DTO 계약과 별도로 정확히 지정된 쓰기 가능한 프로퍼티만 바인딩하는 경로를 제공한다. 기존 구현체의 제한 바인딩 미지원은 명시적 실패이며 호환 경로로 폴백하지 않는다.
- 변경 소스: `HttpParam`, `AbstractHttpParam`, 모듈 테스트 전용 Servlet 의존성, `AbstractHttpParamTest`, `AbstractHttpActionRegistryTest`. 레지스트리 생산 코드와 소비자 소스는 변경하지 않았다.
- 중립 DTO와 Servlet 대역에서 검증 네 조합, 업무 검증, 허용 필드, 요청 속성 및 세션 생성·제거, 첫 값 스냅샷 불변성, 레지스트리 별칭·기본 조회를 검증했다.

| 실행 명령 (`.\gradlew.bat --offline --console=plain` 공통, 대상 접두사 `:now-cm:now-cm-http-service:`) | 종료·증거 |
| --- | --- |
| `--dry-run`으로 대상 build/Javadoc/포맷 및 대표 소비 3개 컴파일 그래프 조회 | 0, 생성·배포 없음. `.scratch/workflow/task199-baseline-dry-run.log` |
| `build --rerun-tasks` (변경 전) | 0, `test NO-SOURCE`(0건). `task199-baseline-build.log` |
| `javadoc` (변경 전) | 1, 기존 태그 오류 3건·경고 39건. `task199-baseline-javadoc.log`. Stage 2에서 복구 대상 |
| `spotlessJava -PspotlessIdeHook=<Stage 1의 네 Java 파일 절대경로>` | 0, 파일 한정 포맷. `task199-stage1-reconcile-format.log` |
| `test --tests 'com.nowone.web.cm.http.action.abst.AbstractHttpParamTest' --tests 'com.nowone.web.cm.http.action.abst.AbstractHttpActionRegistryTest'` | 0, JUnit XML **13+2=15건**, 실패·오류·건너뜀 0. `task199-stage1-reconcile-test.log` |
| `spotlessJavaCheck` | 0, `task199-stage1-reconcile-spotless.log` |

테스트·포맷 명령의 `--dry-run`은 모두 종료 0이었다(`task199-stage1-*-dry-run.log`). 세션·불변성 보완 후 동일 그래프를 재사용하고 검증을 다시 실행했다. 실제 HTTP, 운영 로그인, DB, 소비자 런타임, Stage 2 문서 생성 및 최종 Graphify 검증은 이 단계에서 실행하지 않았다.
