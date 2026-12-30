---
mode: BATCH
batch:
  approved_stages: 1-4
  scope: 'aiworks/plans/2026_12/task_m2_206_v2.md §5 허용 파일 목록'
  budget:
    max_minutes: 120
    max_files: 30
    max_commits: 6
  forbidden: '운영 DDL · Issue 조작 · push/merge'
---

# 수행계획서 v2 — #206 Stage 1 테스트 런타임 범위 보완

[수행계획서 v1](task_m2_206.md)에 대한 변경분이다. v1의 목적, 기본안, Stage 1~4의 순서와 검증 조건, 금지 작업을 유지한다. 새 구현 범위는 아래 한 파일의 테스트 런타임 선언뿐이다. 승인 전 실행하지 않는다.

## 변경 사유

Stage 1의 컴파일은 통과했으나 SLF4J API가 테스트 런타임에 없어 7건 모두 초기화 단계에서 실패했다. [중단 보고서](../../report/2026_12/task_m2_206_report.md)에 증거와 미실행 범위를 기록했다. 작업지시자는 계획 범위 변경 요청을 승인했다. 이 개정 문서의 Batch 실행 승인은 별도로 받는다.

## 5. 허용 파일 목록

- [v1 §5](task_m2_206.md#5-예상-영향-범위--허용-파일-목록)의 목록을 그대로 적용한다.
- Stage 1에 `now-cm/now-cm-web/build.gradle`을 추가한다. 기존 `slf4jVersion`의 `org.slf4j:slf4j-api`를 `testRuntimeOnly`로 선언하는 변경만 허용한다. 운영 의존성, 버전 및 로깅 구현체는 변경하지 않는다.
- 관리 문서: 이 수행계획서, `aiworks/plans/2026_12/task_m2_206_impl_v2.md`, `aiworks/report/2026_12/task_m2_206_report_v2.md`를 추가 허용한다. 기존 중단 보고서는 보존한다.

## 승인 및 재개 조건

명시적 재승인 후 기존 미커밋 Stage 1을 같은 집중 명령으로 다시 검증한다. 7건의 테스트 본문과 포맷 검사 통과, 범위 준수, Stage 로컬 커밋이 모두 확인된 경우에만 Stage 2로 진입한다. Stage 1~4 Batch 예산은 갱신으로 초기화하지 않는다. 최종 결과, 통합, push 및 Issue 종료는 여전히 별도 승인 대상이다.
