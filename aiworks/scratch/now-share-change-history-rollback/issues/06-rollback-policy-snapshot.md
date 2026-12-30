# ISSUE-now-share-05: 정책 스냅샷 보존

Status: ready-for-agent

## Parent

`aiworks/scratch/now-share-change-history-rollback/issues/01-implement-change-history-rollback-policy.md`

## What to build

변경 이력 생성 시점의 롤백 정책 판단 또는 정책 버전을 보존한다. 이후 정책이 바뀌더라도 과거 이력의 생성 시점 판단은 조회 가능해야 하며, 롤백 실행 시 생성 시점 정책과 현재 실행 정책이 모두 허용되어야 한다.

## Acceptance criteria

- [ ] 새 변경 이력 생성 시 롤백 정책 판단 또는 정책 버전/code가 저장된다.
- [ ] 저장된 정책 스냅샷은 이력 조회에서 확인 가능하다.
- [ ] 롤백 실행 시 생성 시점 정책 스냅샷과 현재 정책을 모두 확인한다.
- [ ] 정책 스냅샷 값은 checksum 의미 필드에 포함된다.
- [ ] 정책 스냅샷 저장/조회 테스트가 있다.

## Blocked by

- `aiworks/scratch/now-share-change-history-rollback/issues/05-rollback-policy-registry.md`

## Comments

- User stories covered: 12, 13, 14
