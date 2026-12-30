# 메타 검증 레지스트리 구현

Status: ready-for-agent

## Parent

`.scratch/now-hr-domain-rules/PRD.md`

## What to build

`plannedDeptOid`, `managementDeptOid`, `vgPurpose` 핵심 metaKey를 검증하는 registry를 구현한다. 핵심 metaKey는 강하게 검증하고, 비핵심 metaKey의 확장성은 유지한다.

## Acceptance criteria

- [ ] `plannedDeptOid`는 존재하는 활성 DEPT만 허용
- [ ] `managementDeptOid`는 존재하는 활성 DEPT만 허용
- [ ] `vgPurpose`는 허용된 목적 코드만 허용
- [ ] 비핵심 metaKey는 확장 가능 정책 유지

## Blocked by

- `.scratch/now-hr-domain-rules/issues/01-standard-code-policy.md`

## Comments
