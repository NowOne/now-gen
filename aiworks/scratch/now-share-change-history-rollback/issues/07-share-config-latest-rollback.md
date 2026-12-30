# ISSUE-now-share-06: ShareConfig 최신 이력 롤백

Status: ready-for-agent

## Parent

`aiworks/scratch/now-share-change-history-rollback/issues/01-implement-change-history-rollback-policy.md`

## What to build

`ShareConfig`의 최신 변경 이력에 대해 checksum, 롤백 정책, 최신 targetVersion, 현재 상태 일치 검증을 통과하면 `histBefore` 상태로 복원하고 새 `ROLLBACK` 변경 이력을 생성한다. 대상 복원과 이력 생성은 하나의 트랜잭션으로 커밋되어야 한다.

## Acceptance criteria

- [ ] 최신 `ShareConfig` 변경 이력은 검증 통과 시 롤백된다.
- [ ] 롤백 후 대상은 원본 이력의 `histBefore` 상태가 된다.
- [ ] 롤백은 새 `targetVersion`을 발급한다.
- [ ] 새 `ROLLBACK` 이력은 원본 이력을 `rollbackHistoryOid`로 참조한다.
- [ ] 대상 복원과 `ROLLBACK` 이력 생성은 원자적으로 처리된다.
- [ ] 최신 버전 아님 또는 현재 상태 불일치 시 롤백이 거부된다.
- [ ] ShareConfig rollback service 테스트가 있다.

## Blocked by

- `aiworks/scratch/now-share-change-history-rollback/issues/04-integrity-suspect-history.md`
- `aiworks/scratch/now-share-change-history-rollback/issues/05-rollback-policy-registry.md`

## Comments

- User stories covered: 3, 12, 13, 14, 16, 17, 27
