# 대표 부서 지정 최소 경로 구현

Status: ready-for-agent

## Parent

`.scratch/now-hr-domain-rules/PRD.md`

## What to build

EMPLOYEE, CONTRACTOR, SYSTEM별 대표 부서 지정 가능 여부와 활성 DEPT 검증을 구현한다. 대표 부서 지정의 최소 성공/실패 경로를 end-to-end로 검증 가능하게 만든다.

## Acceptance criteria

- [ ] 활성 EMPLOYEE는 활성 DEPT를 대표 부서로 지정 가능
- [ ] VG는 대표 부서로 지정 불가
- [ ] 비활성 DEPT는 대표 부서로 지정 불가
- [ ] SYSTEM은 대표 부서 지정 불가
- [ ] CONTRACTOR는 대표 부서 선택 가능

## Blocked by

- `.scratch/now-hr-domain-rules/issues/01-standard-code-policy.md`

## Comments
