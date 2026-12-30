# 대표 부서 변경 이력 기록 구현

Status: ready-for-agent

## Parent

`.scratch/now-hr-domain-rules/PRD.md`

## What to build

대표 부서 변경 시 별도 이력 또는 이벤트를 기록한다. 과거 대표 부서 조회가 변경된 `HrGroupUser` row 상태에 의존하지 않도록 한다.

## Acceptance criteria

- [ ] 대표 부서 변경 시 이전 부서, 신규 부서, 변경 시각, 변경 주체, sourceType 기록
- [ ] `changeReason`은 선택값
- [ ] 과거 대표 부서 조회는 `HrGroupUser` row 상태에 의존하지 않음

## Blocked by

- `.scratch/now-hr-domain-rules/issues/04-representative-dept-change-unique.md`

## Comments
