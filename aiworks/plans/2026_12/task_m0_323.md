---
mode: BATCH
batch:
  scope: 'aiworks/plans/2026_12/task_m0_323.md §1'
  budget: {max_minutes: 120, max_files: 35, max_commits: 6}
  forbidden: '운영 및 공유 환경 접근, 업무 데이터 변경·재전송, 제품·스키마 수정, 원격 작업과 병합'
---

# [#323](https://github.com/NowOne/now-msa/issues/323) M0-03 · 이전 JAR 복원 · Standard MEDIUM

## 1. 허용 범위

[상위 #320](https://github.com/NowOne/now-msa/issues/320)과 #323의 원문과 댓글 각 0건을 상태에 보관했다. #322 통합 후 833c7e2805e8b76c3fc76e5e5938b2f682d25927에서 시작한다. 기존 부서 사용자 조회를 같은 주소에서 두 빌드로 번갈아 실행한다. [M0-03](../../../docs/manual/webui/now-js-migration.md#m0-03)과 [M10-02](../../../docs/manual/webui/now-js-migration.md#m10-02)의 읽기 복원 조건만 검증한다.

- 관리 문서는 이 계획, `aiworks/todos/2026_12/todo_20261218.md`, `aiworks/.scratch/workflow/state/task_github_323.md`, `aiworks/working/2026_12/task_m0_323_stage1.md`와 같은 위치의 stage2·verify 보고서, `aiworks/report/2026_12/task_m0_323_report.md`다.
- 재현 도구는 `aiworks/working/2026_12/task_m0_323/`, 시험 중 생성하는 빌드·자산과 비식별 결과는 build/323 및 격리 시험 출력에 둔다. 개발 문서는 `docs/reference/now-js-rollback.md` 및 docs/manual/webui/now-js-migration.md의 연결 한 곳이다.
- 제품과 기존 검사는 수정하지 않는다. 시험 서버는 루프백과 임시 H2만 사용한다. 기동 실패, 버전 혼합, 문서 비호환, 조회 차이 또는 복귀 실패 시 실행을 멈추고 기본 JAR 복귀를 확인한다. 후속 전환은 보류한다.

## 2. 통과 조건

1. #318 통합 직전 5c15d47e22efedb2e1d1ffbacbc8d03bdae017e3과 현재 기본 구성의 JAR을 분리한다. 서버·설정·정적 자산·저장 문서 처리 범위와 해시를 확인하고 재현 명령을 남긴다. 이전 소스의 Git 보관본은 시험 빌드 디렉터리만 사용한다.
2. 동일한 #322 데이터·계정·한국어로 기본 → 이전 → 기본을 실행한다. 기존 탭과 새 탭, 캐시 및 자산 응답, 두 URL의 소속 ID 6→1, 제한 계정 거부와 마지막 복귀를 검사한다. JSON과 가린 캡처를 대조한다. 독립 검증자는 두 빌드와 원문, 모든 변경을 확인하고 이 절차 전체를 새 H2에서 반복한다.

기준선은 #322 통합 HR 1/1, 두 JAR 1/1, 격리 A2UI 61화면 통과다. 제품은 동일하다. 기존 전체 A2UI의 매핑 40/61 문제는 #322에 기록되어 있으며 이 격리 복원 시험은 해당 화면 목록을 바꾸지 않는다. 필수 검사는 두 빌드의 실제 내용 검사, 새 복원 시험과 결과 대조, 문서 검사, Java 포맷과 Git 차이 검사다. `python -B scripts/quality/waterfall.py baseline|stage|final|report --offline --base 833c7e2805e8b76c3fc76e5e5938b2f682d25927`도 시점별로 실행한다. MEDIUM 독립 FINAL은 한 파일에 기록하고 PASS 후 최종 승인을 요청한다.
