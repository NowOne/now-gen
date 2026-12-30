# ISSUE-now-share-03: 무결성 의심 이력 조회 허용·롤백 금지

Status: ready-for-agent

## Parent

`aiworks/scratch/now-share-change-history-rollback/issues/01-implement-change-history-rollback-policy.md`

## What to build

checksum 검증에 실패한 변경 이력을 무결성 의심 이력으로 처리한다. 관리자는 해당 이력을 조회할 수 있지만, 롤백 실행은 명확한 도메인 오류로 거부되어야 하며 오류 응답에는 원본 snapshot payload가 포함되면 안 된다.

## Acceptance criteria

- [ ] checksum 실패 이력은 조회 가능하다.
- [ ] checksum 실패 이력은 무결성 의심 상태로 식별 가능하다.
- [ ] checksum 실패 이력 롤백 시도는 `HISTORY_CHECKSUM_INVALID` 계열 오류로 거부된다.
- [ ] 롤백 실패 응답에는 `histBefore`/`histAfter` 원문 payload가 포함되지 않는다.
- [ ] checksum 실패 조회/롤백 거부 테스트가 있다.

## Blocked by

- `aiworks/scratch/now-share-change-history-rollback/issues/03-history-canonical-snapshot-checksum.md`

## Comments

- User stories covered: 18, 19, 25, 26
