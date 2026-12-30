# ISSUE-now-share-02: 이력 스냅샷 canonical JSON과 checksum 계산

Status: ready-for-agent

## Parent

`aiworks/scratch/now-share-change-history-rollback/issues/01-implement-change-history-rollback-policy.md`

## What to build

`histBefore`와 `histAfter`를 정규화된 JSON canonical form으로 다루고, 이력 의미를 바꾸는 불변 필드를 포함해 `histChecksum`을 계산한다. 같은 의미의 상태는 같은 checksum을 만들고, actor/targetVersion/rollbackHistoryOid/policy version 같은 의미 필드 변경은 checksum 변경으로 이어져야 한다.

## Acceptance criteria

- [ ] 같은 이력 스냅샷 상태는 항상 같은 canonical JSON 문자열로 직렬화된다.
- [ ] checksum 계산에 action type, target type, target OID, target version, before/after snapshot, event time, actor, rollback history OID, rollback policy version/code가 포함된다.
- [ ] 표시용 필드와 재계산 가능한 파생 필드는 checksum 계산 대상에서 제외된다.
- [ ] 같은 상태는 같은 checksum을 만든다.
- [ ] 이력 의미 필드가 바뀌면 checksum이 바뀐다.
- [ ] checksum/canonical snapshot 단위 테스트가 있다.

## Blocked by

- `aiworks/scratch/now-share-change-history-rollback/issues/02-history-canonical-contract.md`

## Comments

- User stories covered: 18, 20, 21
