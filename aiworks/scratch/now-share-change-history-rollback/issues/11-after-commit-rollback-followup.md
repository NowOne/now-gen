# ISSUE-now-share-10: after-commit 후속 처리 연결

Status: ready-for-agent

## Parent

`aiworks/scratch/now-share-change-history-rollback/issues/01-implement-change-history-rollback-policy.md`

## What to build

롤백 성공 후 캐시 무효화, 모델 갱신, 외부 이벤트 발행 같은 후속 처리를 트랜잭션 커밋 이후에만 실행한다. 롤백 트랜잭션이 실패하면 후속 이벤트는 발행하지 않고, 커밋 이후 후속 처리 실패는 재시도 또는 보정 대상으로 남긴다.

## Acceptance criteria

- [ ] 롤백 트랜잭션 실패 시 후속 이벤트가 발행되지 않는다.
- [ ] 롤백 트랜잭션 커밋 후 후속 이벤트가 발행된다.
- [ ] 후속 처리 실패는 이미 커밋된 롤백 트랜잭션을 되돌리지 않는다.
- [ ] 후속 처리 실패는 재시도 또는 보정 대상으로 식별 가능하다.
- [ ] after-commit event 테스트가 있다.

## Blocked by

- `aiworks/scratch/now-share-change-history-rollback/issues/07-share-config-latest-rollback.md`
- `aiworks/scratch/now-share-change-history-rollback/issues/08-share-code-latest-rollback.md`

## Comments

- User stories covered: 28
