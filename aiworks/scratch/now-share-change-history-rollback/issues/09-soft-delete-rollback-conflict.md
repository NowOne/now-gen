# ISSUE-now-share-08: soft delete 롤백 충돌 검증

Status: ready-for-agent

## Parent

`aiworks/scratch/now-share-change-history-rollback/issues/01-implement-change-history-rollback-policy.md`

## What to build

`ShareConfig`와 `ShareCode`의 soft delete 롤백은 허용하되, 복원 결과가 현재 활성 데이터의 도메인 key/code와 충돌하면 롤백을 거부한다. 대상 row가 실제로 사라진 hard delete는 일반 롤백으로 복원하지 않는다.

## Acceptance criteria

- [ ] `ShareConfig` soft delete 이력은 충돌이 없으면 복원 가능하다.
- [ ] `ShareCode` soft delete 이력은 충돌이 없으면 복원 가능하다.
- [ ] soft delete 롤백 결과가 현재 활성 key/code와 충돌하면 `ROLLBACK_KEY_CONFLICT` 계열 오류로 거부된다.
- [ ] hard delete로 대상 row가 없으면 `ROLLBACK_TARGET_NOT_FOUND` 또는 hard delete 불가 오류로 거부된다.
- [ ] 롤백은 충돌 해결을 위해 현재 활성 데이터를 자동 수정/비활성화하지 않는다.
- [ ] soft delete 성공/충돌/hard delete 거부 테스트가 있다.

## Blocked by

- `aiworks/scratch/now-share-change-history-rollback/issues/07-share-config-latest-rollback.md`
- `aiworks/scratch/now-share-change-history-rollback/issues/08-share-code-latest-rollback.md`

## Comments

- User stories covered: 22, 23, 24
