# 표준 코드 정책 검증 경계 구현

Status: ready-for-agent

## Parent

`.scratch/now-hr-domain-rules/PRD.md`

## What to build

`groupType`, `userDivision`, `userStatus`, 핵심 `metaKey`의 표준 값 검증 기반을 만든다. 알 수 없는 도메인 값이 정책 로직에 진입하기 전에 거부되도록 한다.

## Acceptance criteria

- [ ] `DEPT`, `VG` 외 `groupType` 저장/처리 거부
- [ ] `EMPLOYEE`, `CONTRACTOR`, `SYSTEM` 외 `userDivision` 거부
- [ ] `INIT`, `CHANGE_PW`, `ACTIVE`, `REJECT`, `SLEEPER`, `LEAVE`, `OUT` 외 `userStatus` 거부
- [ ] `UserStatusType`에 없는 임의 상태 거부 테스트 통과

## Blocked by

None - can start immediately

## Comments
