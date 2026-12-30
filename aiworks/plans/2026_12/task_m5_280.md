---
mode: BATCH
batch:
  scope: 'aiworks/plans/2026_12/task_m5_280.md §2'
  budget:
    max_minutes: 120
    max_files: 35
    max_commits: 6
  forbidden: '운영 DDL · Issue 조작 · push/merge · 동적 그룹 규칙'
---

# #280 기준일별 그룹 소속과 이전 이력 검증

## 1. 승인과 기대값

2026-12-28 [V1.1.0 #280](https://github.com/NowOne/now-msa/issues/280) 원문과 채팅의 ‘#280 Batch 최초 승인’을 기준으로 한다. Standard MEDIUM, 기준 커밋 `9d867baaef2d2bd5998967f00c022e6fc7dab3ed`. 기존 부서 기간 시험과 유형 분리 시험을 확장한다.

- REQ-013.1 한 사용자의 부서와 가상 그룹 트리에 서로 다른 기간을 준다. JPA findUserCount에서 시작을 포함하고 종료를 제외하며 유형별로 해당 그룹만 한 명이어야 한다.
- REQ-013.2 서비스로 기존 소속을 종료하고 같은 경계에 새 소속을 추가한다. groupList에서 이전 행과 새 행의 기간이 모두 남고 다른 회사의 같은 키는 독립적이어야 한다. 회사별 목록 캐시의 만료와 무효화는 기존 시험으로 대조한다.

## 2. 허용 파일

- `now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/HrGroupUserQueryIntegrationTest.java`
- 위 검증에서 동작 차이를 재현한 경우에만 DefaultHrGroupUserService.java, HrGroupUserJPAdapterRepository.java, HrGroupUserJPARepository.java의 기존 소속 처리와 해당 시험
- docs/prd/now-msa/STATUS.md, 이 계획과 `aiworks/report/2026_12/task_m5_280_report.md`

## 3. 한 단계 구현과 복구

now-hr 기준선 통과(21-13-47_now-hr). 기존 H2 트랜잭션과 그룹 자료로 두 유형의 시점별 집계와 이력, 독립 저장소를 비교한다. 실제 동작 결함은 실패를 재현한 뒤 최소 수정하고 동일 시험을 다시 실행한다. 공개 계약과 스키마 변경이 필요하면 보류한다. 승인 전에는 검증 중으로 기록한다. 회귀가 발생하면 단계 커밋 단위로 복구한다.

`python -B scripts/quality/waterfall.py`에 baseline, stage, final, report 순으로 `--base 9d867baaef2d2bd5998967f00c022e6fc7dab3ed --domain now-hr --risk MEDIUM --offline`을 적용한다. report에는 --verify와 위 결과보고서 경로를 지정한다. scripts/worktree.py gradle로 HR 서비스 테스트와 Spotless, inter 캐시·이벤트와 소비자 회귀를 확인한다. python -B scripts/check-docs.py와 git diff --check 후 단계 후보를 대조한다. 구현 커밋을 고정하고 별도 verify 담당자가 두 조건과 회귀 원본을 대조하고 핵심 시험을 재실행한다. 통합 후 소속 조회·캐시를 재검사한다.
