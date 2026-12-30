# ISSUE-now-share-09: 롤백 실패 오류 코드와 payload 비노출

Status: ready-for-agent

## Parent

`aiworks/scratch/now-share-change-history-rollback/issues/01-implement-change-history-rollback-policy.md`

## What to build

롤백 실패 사유를 관리자에게 명확한 도메인 오류 코드로 제공하고, 오류 응답에는 원본 `histBefore`/`histAfter` payload를 포함하지 않는다. GraphQL 오류 응답도 같은 정책을 따른다.

## Acceptance criteria

- [ ] checksum 실패는 `HISTORY_CHECKSUM_INVALID` 계열 오류로 반환된다.
- [ ] 정책 거부는 `ROLLBACK_POLICY_DENIED` 계열 오류로 반환된다.
- [ ] 최신 버전 아님은 `ROLLBACK_NOT_LATEST_VERSION` 계열 오류로 반환된다.
- [ ] 현재 상태 불일치는 `ROLLBACK_STATE_MISMATCH` 계열 오류로 반환된다.
- [ ] key/code 충돌은 `ROLLBACK_KEY_CONFLICT` 계열 오류로 반환된다.
- [ ] 대상 없음은 `ROLLBACK_TARGET_NOT_FOUND` 계열 오류로 반환된다.
- [ ] ROLLBACK 이력 재롤백 시도는 `ROLLBACK_ALREADY_ROLLBACK_ACTION` 계열 오류로 반환된다.
- [ ] 모든 실패 응답에는 원본 snapshot payload가 포함되지 않는다.
- [ ] 오류 코드와 payload 비노출 테스트가 있다.

## Blocked by

- `aiworks/scratch/now-share-change-history-rollback/issues/04-integrity-suspect-history.md`
- `aiworks/scratch/now-share-change-history-rollback/issues/05-rollback-policy-registry.md`

## Comments

- User stories covered: 25, 26
