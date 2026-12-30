# ISSUE-now-share-04: 롤백 정책 레지스트리 기본 뼈대

Status: ready-for-agent

## Parent

`aiworks/scratch/now-share-change-history-rollback/issues/01-implement-change-history-rollback-policy.md`

## What to build

`targetType + actionType` 기반 롤백 정책 레지스트리를 추가한다. 초기 정책은 `ShareConfig`, `ShareCode`만 롤백 가능 대상으로 허용하고, 보안/인증/트리/접근 제어/캐시/History 대상과 `ROLLBACK` 이력 자체는 롤백 불가로 둔다.

## Acceptance criteria

- [ ] `ShareConfig` 변경 이력은 정책상 롤백 가능 대상으로 판단된다.
- [ ] `ShareCode` 변경 이력은 정책상 롤백 가능 대상으로 판단된다.
- [ ] `ShareServerKey`, `ShareAuthCode`, `ShareGroup`, `ShareIpFilter`, `ShareSolidCache`, `ShareDbCache`, `ShareHistory`는 정책상 롤백 불가로 판단된다.
- [ ] `actionType = ROLLBACK`인 이력은 항상 롤백 불가로 판단된다.
- [ ] unsupported target 롤백 시도는 `ROLLBACK_TARGET_UNSUPPORTED` 또는 `ROLLBACK_POLICY_DENIED` 계열 오류로 거부된다.
- [ ] 정책 레지스트리와 rollback validation 테스트가 있다.

## Blocked by

- `aiworks/scratch/now-share-change-history-rollback/issues/02-history-canonical-contract.md`

## Comments

- User stories covered: 1, 2, 5, 6, 7, 8, 15
