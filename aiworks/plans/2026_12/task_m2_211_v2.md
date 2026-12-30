---
mode: BATCH
batch:
  approved_stages: 1-3
  scope: 'aiworks/plans/2026_12/task_m2_211_v2.md §5 허용 파일 목록'
  budget:
    max_minutes: 120
    max_files: 30
    max_commits: 6
  forbidden: '운영 DDL · Issue 조작 · push/merge'
---

# #211 수행계획서 v2 — Stage 2 실제 MDC 검증 재개안

## 1. 기준과 승인 경계

- [GitHub #211](https://github.com/NowOne/now-msa/issues/211) · `m2`(V1.0.0) · `HIGH / Full` · `local/task211`.
- [수행계획 v1](task_m2_211.md)의 수락 조건과 오류 응답 계약을 유지한다. Stage 1은 `abe0235ed`에서 완료되었고 반복하거나 수정하지 않는다.
- 2026-12-06 작업지시자는 테스트 런타임 전용 Logback을 추가하는 **계획 개정 방향**을 승인했다. 이 개정판의 실행·소스 변경·커밋 승인은 아직 대기 중이다.

## 2. 중단 근거

[중단 보고서](../../report/2026_12/task_m2_211_report.md)와 Stage 1 JUnit XML 31–33행에 테스트 런타임의 SLF4J NOP 전환이 기록되어 있다. Stage 1 검증은 성공했지만 이 구성은 MDC 저장·복원 테스트의 요구를 충족하지 못한다.

## 3. 결정안

`now-cm-webmvc`에 `testRuntimeOnly 'ch.qos.logback:logback-classic'` 한 항목만 추가한다. 루트 Gradle이 이미 가져오는 Spring Boot 4.1.2 BOM의 버전을 사용한다. 로컬 BOM POM이 관리하는 `1.5.38`의 `logback-classic`과 `logback-core` JAR/POM이 현재 Gradle 캐시에 있음을 읽기 전용으로 확인했다. 실제 Gradle 해석은 재개 후 오프라인으로 확인한다.

버전을 별도로 고정하거나 로깅 설정·운영 의존성·세션 동작을 바꾸지 않는다. MDC를 모킹하거나 별도 전역 provider를 주입하지 않는다.

## 4. 단계

| 단계 | 범위 |
|---|---|
| 1 | `abe0235ed` 완료·자동 승인 보존. 신규 실행 범위가 아니다. |
| 2 | 테스트 런타임 provider를 추가한다. 실제 MDC를 사용하는 요청 필터/작업 데코레이터 테스트 2개를 작성하고, 제공자 해석·선택 테스트·Spotless·Graphify를 오프라인으로 검증한다. |
| 3 | 기존 기준선 34건·Stage 1의 26건·Stage 2 신규 회귀를 동일 모듈에서 누적 실행한다. 단계 보고 뒤 최종 결과 승인을 별도 요청한다. |

front matter의 `1-3`은 전체 단계 정의다. 이번 재개 승인 요청은 남은 **Stage 2~3**에 한정한다. 새 예산을 추가하지 않으며, 원래 계약 한도와 중단 조건을 유지한다.

## 5. 예상 영향 범위 — 허용 파일 목록

완료된 Stage 1 변경은 보존한다. 재개 이후 쓰기를 허용할 파일은 아래뿐이다.

- `now-cm/now-cm-webmvc/build.gradle`: `testRuntimeOnly` 한 줄만 추가. Stage 1의 테스트 컴파일 의존성 변경은 유지한다.
- `now-cm/now-cm-webmvc/src/test/java/com/nowone/web/mvc/cm/filter/impl/CmRequestContextFilterTest.java`
- `now-cm/now-cm-webmvc/src/test/java/com/nowone/web/mvc/cm/ctx/CmRequestContextTaskDecoratorTest.java`
- `aiworks/todos/2026_12/todo_20261206.md`, `aiworks/plans/2026_12/task_m2_211_v2.md`, `aiworks/plans/2026_12/task_m2_211_impl_v2.md`, `aiworks/working/2026_12/task_m2_211_stage2.md`, `aiworks/working/2026_12/task_m2_211_stage3.md`, `aiworks/report/2026_12/task_m2_211_report.md`, `.scratch/workflow/state/task_github_211.md`(미추적).

로컬 빌드 및 Graphify 산출물은 커밋하지 않는다. 운영 Gradle 구성, 루트 버전, 컨텍스트 운영 소스는 변경 금지다.

## 6. 중단·재개

오프라인 의존성 해석에 실패하거나, 기대한 provider가 선택되지 않거나, 승인 외 작업이 필요하면 즉시 `BLOCKED`로 중단한다. 온라인 다운로드나 버전 조정을 대안으로 자동 적용하지 않는다. 기존 Stage 1 커밋과 중단 증거를 보존한다. 최종 승인·통합·push·Issue 종료는 각각 별도다.
