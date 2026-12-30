# Issue 01: now-share 변경 이력/롤백 정책 구현

Status: ready-for-agent

## Summary

now-share의 `ShareHistory`를 변경 이력으로 정리하고, canonical field vocabulary(`targetVersion`, `rollbackHistoryOid`)와 제한적 롤백 정책을 구현한다. 초기 롤백 대상은 `ShareConfig`, `ShareCode`로 제한한다.

## Context

- PRD: `aiworks/scratch/now-share-change-history-rollback/PRD.md`
- 도메인 용어: `now-share/GLOSSARY.md`
- 현재 코드/GraphQL/UI에는 `versionNo`, `rollbackOid`, `rollbackHistOid` 용어가 남아 있어 동기화가 필요하다.

## Requirements

1. `ShareHistory`를 변경 이력으로 정의하고 `targetVersion`, `rollbackHistoryOid`를 canonical term으로 사용한다.
2. `histBefore`/`histAfter`는 canonical JSON 스냅샷으로 관리한다.
3. `histChecksum`은 이력 의미를 바꾸는 불변 필드를 포함해 계산한다.
4. checksum 실패 이력은 조회 가능하지만 롤백 불가로 처리한다.
5. 롤백 가능 여부는 `targetType + actionType` 정책 레지스트리와 생성 시점 정책 스냅샷으로 판단한다.
6. `ROLLBACK` 이력은 재롤백할 수 없다.
7. 최신 target version만 롤백할 수 있다.
8. 롤백 전 현재 대상 상태가 원본 이력의 `histAfter`와 일치해야 한다.
9. 초기 롤백 가능 대상은 `ShareConfig`, `ShareCode`다.
10. soft delete 롤백은 허용하되 key/code 충돌 시 거부하고, hard delete는 일반 롤백 불가로 둔다.
11. 대상 복원과 `ROLLBACK` 이력 생성은 하나의 트랜잭션으로 처리한다.
12. 캐시/후속 이벤트는 after commit으로 처리한다.

## Testing Seams

1. 최상위 seam: ShareHistory service rollback 외부 동작.
2. 보조 seam: checksum/canonical snapshot 계산.
3. 보조 seam: GraphQL 관리자 계약.
4. 보조 seam: persistence/DBML 저장·조회 계약.

## Acceptance Criteria

- `targetVersion`, `rollbackHistoryOid` canonical term이 계약에 반영된다.
- legacy `versionNo`, `rollbackOid`, `rollbackHistOid`는 제거되거나 alias로만 남는다.
- ShareConfig/ShareCode 최신 이력 롤백이 새 target version과 새 ROLLBACK 이력을 생성한다.
- unsupported target, checksum 실패, 최신 버전 아님, 현재 상태 불일치, key/code 충돌, ROLLBACK 재롤백 시도는 명확한 오류 코드로 거부된다.
- 롤백 실패 응답에는 원본 snapshot payload가 포함되지 않는다.
- 관련 service/GraphQL/checksum 테스트가 통과한다.

## Comments

- `/grilling` + `/domain-modeling` 세션에서 확정한 ShareHistory 변경 이력/롤백 규칙을 기반으로 작성했다.
