# 사용자 상태 전환 정책 레지스트리 구현

Status: ready-for-agent

## Parent

`.scratch/now-hr-domain-rules/PRD.md`

## What to build

공통 `UserStatusType`을 source of truth로 하는 사용자 상태 전환 정책을 중앙화한다.

## Acceptance criteria

- [ ] INIT은 EMPLOYEE/CONTRACTOR에만 허용
- [ ] SYSTEM + INIT 거부
- [ ] LEAVE는 대표 부서와 그룹 관계 유지
- [ ] OUT은 관계 정리 정책 호출

## Blocked by

- `.scratch/now-hr-domain-rules/issues/01-standard-code-policy.md`
- `.scratch/now-hr-domain-rules/issues/08-groupuser-terminate-resigned-cleanup.md`

## Comments
