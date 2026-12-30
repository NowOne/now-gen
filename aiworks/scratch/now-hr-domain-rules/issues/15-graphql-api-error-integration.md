# GraphQL/API 통합 및 오류 코드 정규화

Status: ready-for-agent

## Parent

`.scratch/now-hr-domain-rules/PRD.md`

## What to build

주요 정책 동작을 기존 GraphQL/API 경로에서 호출하고 안정적인 도메인 오류를 노출한다. Controller에는 도메인 분기 로직을 직접 두지 않는다.

## Acceptance criteria

- [ ] 대표 부서 검증 오류가 안정적 reason code로 반환
- [ ] 기간 중복 오류가 충돌 정보를 포함
- [ ] 입사 확정 오류가 원인별로 구분
- [ ] 그룹 비활성화 거부 사유가 구분
- [ ] Controller에 도메인 분기 로직을 직접 두지 않음

## Blocked by

- `.scratch/now-hr-domain-rules/issues/03-representative-dept-assign.md`
- `.scratch/now-hr-domain-rules/issues/04-representative-dept-change-unique.md`
- `.scratch/now-hr-domain-rules/issues/05-representative-dept-history.md`
- `.scratch/now-hr-domain-rules/issues/06-groupuser-period-model.md`
- `.scratch/now-hr-domain-rules/issues/07-groupuser-period-overlap.md`
- `.scratch/now-hr-domain-rules/issues/08-groupuser-terminate-resigned-cleanup.md`
- `.scratch/now-hr-domain-rules/issues/09-user-transition-registry.md`
- `.scratch/now-hr-domain-rules/issues/10-employee-admission-confirm.md`
- `.scratch/now-hr-domain-rules/issues/11-contractor-and-rehire-policy.md`
- `.scratch/now-hr-domain-rules/issues/12-system-account-department.md`
- `.scratch/now-hr-domain-rules/issues/13-dept-fullpath-eventual-consistency.md`
- `.scratch/now-hr-domain-rules/issues/14-group-lifecycle-policy.md`

## Comments
