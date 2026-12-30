# CONTRACTOR 및 재입사 정책 구현

Status: ready-for-agent

## Parent

`.scratch/now-hr-domain-rules/PRD.md`

## What to build

CONTRACTOR 활성화와 재입사 생성 정책을 구현한다. CONTRACTOR 추가 필수 조건과 동일 인물 연결은 TBD로 유지하고, 재입사는 기존 HrUser 재활성화가 아닌 새 HrUser 생성 경로로 제한한다.

## Acceptance criteria

- [ ] CONTRACTOR + INIT → ACTIVE는 대표 부서 없이 가능
- [ ] CONTRACTOR 추가 필수 조건은 TBD로 남기고 강제하지 않음
- [ ] OUT 사용자 재활성화 방식의 재입사 처리 거부
- [ ] 재입사는 새 HrUser 생성 경로로만 허용
- [ ] 동일 인물 연결은 구현하지 않고 TBD로 유지

## Blocked by

- `.scratch/now-hr-domain-rules/issues/09-user-transition-registry.md`

## Comments
