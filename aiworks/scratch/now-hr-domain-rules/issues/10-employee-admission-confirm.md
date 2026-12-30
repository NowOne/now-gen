# EMPLOYEE 입사 확정 전환 구현

Status: ready-for-agent

## Parent

`.scratch/now-hr-domain-rules/PRD.md`

## What to build

EMPLOYEE + INIT → ACTIVE 입사 확정 이벤트 경로를 구현한다. 대표 부서 후보는 이벤트 payload 또는 `HrUserMeta.PLANNED_DEPT`에서 가져오며, 둘 다 있으면 반드시 일치해야 한다.

## Acceptance criteria

- [ ] 입사 확정 이벤트 없이는 ACTIVE 전환 불가
- [ ] 대표 부서 후보 없으면 전환 거부
- [ ] payload와 `PLANNED_DEPT`가 둘 다 있으면 일치해야 함
- [ ] 후보 부서는 활성 DEPT여야 함
- [ ] 성공 시 대표 부서 관계 생성
- [ ] 성공 후 `PLANNED_DEPT` 제거/비활성화

## Blocked by

- `.scratch/now-hr-domain-rules/issues/02-meta-validation-registry.md`
- `.scratch/now-hr-domain-rules/issues/04-representative-dept-change-unique.md`
- `.scratch/now-hr-domain-rules/issues/09-user-transition-registry.md`

## Comments
