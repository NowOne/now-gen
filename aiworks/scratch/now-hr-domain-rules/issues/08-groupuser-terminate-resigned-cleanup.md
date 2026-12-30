# orgYn=N 관계 종료와 OUT 전환 시 관계 정리 구현

Status: ready-for-agent

## Parent

`.scratch/now-hr-domain-rules/PRD.md`

## What to build

일반 `orgYn=N` 관계 종료와 OUT 전환 시 관계 정리 규칙을 구현한다. 이미 시작된 관계, 이미 종료된 관계, 미래 예약 관계를 서로 다르게 처리한다.

## Acceptance criteria

- [ ] 일반 종료는 `end_time`만 설정하고 `useYn=Y` 유지
- [ ] OUT 시 이미 시작된 관계는 탈퇴/퇴사 시각으로 종료
- [ ] OUT 시 이미 종료된 과거 관계는 변경하지 않음
- [ ] OUT 시 미래 예약 관계는 `useYn=N`
- [ ] 미래 예약 무효화 이력/이벤트 기록

## Blocked by

- `.scratch/now-hr-domain-rules/issues/07-groupuser-period-overlap.md`

## Comments
