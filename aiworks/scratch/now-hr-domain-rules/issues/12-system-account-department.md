# SYSTEM 계정 시스템 부서 가입 구현

Status: ready-for-agent

## Parent

`.scratch/now-hr-domain-rules/PRD.md`

## What to build

SYSTEM 계정은 대표 부서 없이 `orgYn=N` DEPT 관계로 시스템 부서에 가입하게 한다. 기본 시스템 부서를 사용하되 예외적으로 다른 활성 DEPT를 지정할 수 있게 한다.

## Acceptance criteria

- [ ] SYSTEM은 `orgYn=Y` 관계 생성 불가
- [ ] SYSTEM은 기본 시스템 부서에 `orgYn=N` 관계 생성
- [ ] 예외적으로 다른 활성 DEPT 지정 가능
- [ ] SYSTEM 부서 관계도 기간 모델 적용

## Blocked by

- `.scratch/now-hr-domain-rules/issues/06-groupuser-period-model.md`
- `.scratch/now-hr-domain-rules/issues/09-user-transition-registry.md`

## Comments
