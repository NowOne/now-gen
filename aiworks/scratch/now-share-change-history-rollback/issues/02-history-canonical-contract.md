# ISSUE-now-share-01: 변경 이력 canonical 용어 계약 정리

Status: ready-for-agent

## Parent

`aiworks/scratch/now-share-change-history-rollback/issues/01-implement-change-history-rollback-policy.md`

## What to build

`ShareHistory` 계약에서 대상 버전은 `targetVersion`, 롤백 대상 이력 참조는 `rollbackHistoryOid`로 통일한다. 기존 `versionNo`, `rollbackOid`, `rollbackHistOid`는 제거하거나 호환 alias로만 남기고, 관리자 조회/저장 경로에서 canonical 필드가 우선 동작하게 한다.

## Acceptance criteria

- [ ] 신규 계약과 문서에서 대상 버전은 `targetVersion`으로 표현된다.
- [ ] 신규 계약과 문서에서 롤백 대상 이력 참조는 `rollbackHistoryOid`로 표현된다.
- [ ] legacy `versionNo`, `rollbackOid`, `rollbackHistOid`는 제거되거나 canonical 필드의 alias로만 동작한다.
- [ ] DBML, GraphQL 관리자 계약, ShareHistory 계약 모델이 같은 용어를 사용한다.
- [ ] canonical 필드 조회/저장 계약 테스트가 있다.

## Blocked by

None - can start immediately

## Comments

- User stories covered: 9, 10, 11, 29
