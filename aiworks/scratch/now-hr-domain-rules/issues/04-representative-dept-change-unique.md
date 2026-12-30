# 대표 부서 변경 및 현재 대표 부서 유일성 구현

Status: ready-for-agent

## Parent

`.scratch/now-hr-domain-rules/PRD.md`

## What to build

대표 부서 변경 시 기존 대표 관계를 무효화하고 새 대표 관계만 현재 대표 부서가 되도록 한다. 사용자당 현재 대표 부서가 최대 1개라는 제약을 서비스/정책과 DB 방어 전략으로 보장한다.

## Acceptance criteria

- [ ] 대표 부서 변경 시 기존 대표 관계는 `orgYn=N`, `useYn=N`
- [ ] 새 대표 관계만 `orgYn=Y`, `useYn=Y`
- [ ] 동일 사용자 현재 대표 부서 중복 생성 거부
- [ ] 동시성 방어 전략이 코드/테스트 또는 명시적 seam으로 반영

## Blocked by

- `.scratch/now-hr-domain-rules/issues/03-representative-dept-assign.md`

## Comments
