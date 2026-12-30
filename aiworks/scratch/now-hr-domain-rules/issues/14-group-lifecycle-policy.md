# 그룹 삭제/비활성화 정책 구현

Status: ready-for-agent

## Parent

`.scratch/now-hr-domain-rules/PRD.md`

## What to build

DEPT/VG 삭제와 비활성화의 도메인 제약을 구현한다. DEPT는 계층 및 대표 부서 사용 여부를 검사하고, VG는 관계 존재 시 삭제를 막되 비활성화는 허용한다.

## Acceptance criteria

- [ ] 하위 DEPT가 있으면 DEPT 삭제 거부
- [ ] 현재 대표 부서로 사용 중인 DEPT 삭제/비활성화 거부
- [ ] 부모 DEPT 비활성화 시 하위 트리 대표 부서 사용 여부 검사
- [ ] 조건 충족 시 부모와 하위 DEPT 함께 비활성화
- [ ] 사용자 관계가 있는 VG 삭제 거부
- [ ] 사용자 관계가 있는 VG 비활성화 허용

## Blocked by

- `.scratch/now-hr-domain-rules/issues/04-representative-dept-change-unique.md`
- `.scratch/now-hr-domain-rules/issues/13-dept-fullpath-eventual-consistency.md`

## Comments
