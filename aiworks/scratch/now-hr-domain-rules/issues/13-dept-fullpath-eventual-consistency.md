# DEPT 계층 fullPath 최종 일관성 구현

Status: ready-for-agent

## Parent

`.scratch/now-hr-domain-rules/PRD.md`

## What to build

DEPT parent 변경 시 fullPath 비동기 갱신과 보정 경계를 구현한다. fullPath는 최종 일관성을 허용하고, VG의 parent/fullPath 값은 HR 계층 규칙에서 무시한다.

## Acceptance criteria

- [ ] DEPT parent 변경 시 하위 fullPath 동기 갱신하지 않음
- [ ] fullPath 재계산 이벤트 또는 작업 생성
- [ ] 재계산은 멱등
- [ ] 보정 배치 seam 제공
- [ ] VG parent/fullPath는 HR 계층 규칙에서 무시

## Blocked by

- `.scratch/now-hr-domain-rules/issues/01-standard-code-policy.md`

## Comments
