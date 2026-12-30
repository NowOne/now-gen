# PRD: now-share 변경 이력/롤백 정책 정리

## Problem Statement

now-share의 `ShareHistory`는 공통 설정, 공통 코드, 서버 키, 인증 코드, 그룹, IP 필터, 캐시성 데이터의 변경을 기록하는 중심 모델이다. 그러나 현재 코드/DBML/GraphQL/UI 계약에는 `versionNo`, `targetVersion`, `rollbackOid`, `rollbackHistOid`처럼 같은 의미를 다른 이름으로 표현하는 필드가 섞여 있고, `ShareHistory`가 단순 감사 로그인지 롤백 가능한 변경 이력인지도 명확하지 않다.

이 상태에서는 관리자가 이력을 조회하거나 롤백을 실행할 때 어떤 이벤트가 안전하게 되돌릴 수 있는지, 체크섬 실패 이력을 어떻게 처리해야 하는지, soft delete와 hard delete를 어떻게 구분해야 하는지 일관된 판단을 하기 어렵다. 특히 보안/인증성 데이터까지 무분별하게 롤백되면 운영 장애나 보안 사고로 이어질 수 있다.

## Solution

`ShareHistory`를 **변경 이력(Change History)** 으로 정의한다. 모든 변경 이력은 감사 추적 대상이지만, 모든 이력이 롤백 가능한 것은 아니다. 롤백 가능 여부는 `targetType + actionType` 기반의 **롤백 정책 레지스트리**에서 판단하고, 생성 시점 정책 판단 또는 정책 버전을 이력에 보존한다.

용어는 다음 canonical term으로 통일한다.

- `targetVersion`: 대상 버전. `versionNo`는 폐기하거나 호환 alias로만 둔다.
- `rollbackHistoryOid`: 롤백 대상 이력 OID. `rollbackOid`, `rollbackHistOid`는 폐기하거나 호환 alias로만 둔다.
- `histBefore`, `histAfter`: 정규화된 JSON canonical form의 이력 스냅샷.
- `histChecksum`: 운영용 무결성 체크섬. 보안 서명이나 법적 감사 증거로 해석하지 않는다.

초기 롤백 가능 대상은 `ShareConfig`, `ShareCode`로 제한한다. `ShareServerKey`, `ShareAuthCode`, `ShareGroup`, `ShareIpFilter`, `ShareSolidCache`, `ShareDbCache`, `ShareHistory`는 초기 롤백 불가 대상으로 둔다.

## 에픽/목표 개요

### 에픽

now-share 변경 이력 canonical 용어 정리 및 제한적 롤백 정책 구현

### 목표

- `ShareHistory`를 감사 추적과 제한적 롤백을 모두 지원하는 변경 이력으로 정리한다.
- `versionNo`, `rollbackOid`, `rollbackHistOid`를 canonical term인 `targetVersion`, `rollbackHistoryOid`로 정리한다.
- 롤백 가능 여부를 정책 레지스트리와 생성 시점 정책 스냅샷으로 통제한다.
- 체크섬 검증, 최신 대상 버전 검증, 현재 상태 일치 검증을 통과한 경우에만 롤백한다.
- 초기 롤백 대상은 `ShareConfig`, `ShareCode`로 제한한다.
- 롤백 실패 사유를 명확한 도메인 오류 코드로 제공하되 민감 payload는 오류 응답에 노출하지 않는다.
- 대상 복원과 `ROLLBACK` 이력 생성을 하나의 트랜잭션으로 원자 처리하고, 캐시/후속 이벤트는 커밋 이후 처리한다.

## User Stories

1. As a share administrator, I want ShareHistory to be defined as change history, so that audit tracking and rollback rules are not confused.
2. As a share administrator, I want only supported target types to be rollbackable, so that security-sensitive data is not restored accidentally.
3. As a share administrator, I want ShareConfig changes to be rollbackable, so that incorrect shared settings can be restored safely.
4. As a share administrator, I want ShareCode changes to be rollbackable, so that incorrect common code changes can be restored safely.
5. As a security administrator, I want ShareServerKey history to be non-rollbackable, so that expired or rotated keys are not reactivated by mistake.
6. As a security administrator, I want ShareAuthCode history to be non-rollbackable, so that authentication artifacts cannot be restored after expiry.
7. As a share administrator, I want ShareGroup rollback excluded initially, so that tree/fullPath side effects are not handled implicitly.
8. As a share administrator, I want ShareIpFilter rollback excluded initially, so that access-control changes require explicit security review.
9. As a developer, I want target version terminology to be `targetVersion`, so that it is clear the version belongs to the changed target.
10. As a developer, I want rollback history references to be called `rollbackHistoryOid`, so that the referenced object is unambiguous.
11. As an API maintainer, I want legacy `versionNo`, `rollbackOid`, and `rollbackHistOid` to be removed or treated as compatibility aliases, so that new contracts use canonical vocabulary.
12. As an auditor, I want every rollback to create a new change history row, so that the original history is never modified or deleted.
13. As an auditor, I want rollback history to reference the original change history, so that the rollback chain is traceable.
14. As an auditor, I want target versions to increase monotonically even for rollback, so that history order is never ambiguous.
15. As an auditor, I want `ROLLBACK` histories to be non-rollbackable, so that rollback chains do not become recursive.
16. As an administrator, I want only the latest target version to be rollbackable, so that rollback does not skip later changes.
17. As an administrator, I want rollback to verify that the current target state equals the original `histAfter`, so that stale or manually changed data is not overwritten.
18. As an administrator, I want checksum failures to mark a history as integrity suspect, so that damaged or altered records are visible.
19. As an administrator, I want integrity suspect histories to be viewable but not rollbackable, so that investigation is possible without unsafe restoration.
20. As a developer, I want `histBefore` and `histAfter` to use canonical JSON snapshots, so that checksum and state comparison are stable.
21. As a developer, I want checksum calculation to include fields that change history meaning, so that target version, actor, rollback reference, and policy version are protected by the checksum.
22. As an administrator, I want soft delete rollback for ShareConfig and ShareCode, so that accidental deactivation can be restored.
23. As an administrator, I want hard delete rollback to be unsupported, so that missing rows are not silently reconstructed by generic history code.
24. As an administrator, I want soft delete rollback to fail on key/code conflicts, so that current active data is not overwritten silently.
25. As an administrator, I want rollback failure responses to include clear domain error codes, so that corrective action is possible.
26. As a security administrator, I want rollback failure responses to exclude raw `histBefore`/`histAfter`, so that sensitive payloads are not leaked.
27. As an operator, I want target restore and rollback history creation to commit atomically, so that current state is always explainable by history.
28. As an operator, I want cache invalidation and follow-up events after commit, so that failed transactions do not publish false changes.
29. As a developer, I want DBML, GraphQL, DTO, UI grid metadata, and SQL docs to use the same history vocabulary, so that generated clients and administrators see one model.
30. As a tester, I want the highest test seam to be ShareHistory rollback behavior, so that tests verify business outcomes rather than individual mapping details.

## 기능적 요구사항

### FR-1. 변경 이력 용어 통일

1. `ShareHistory`는 변경 이력으로 정의해야 한다.
2. 신규 계약과 문서는 `targetVersion`을 사용해야 한다.
3. `versionNo`는 신규 도메인 용어로 사용하지 않아야 한다.
4. 신규 계약과 문서는 `rollbackHistoryOid`를 사용해야 한다.
5. `rollbackOid`, `rollbackHistOid`는 신규 도메인 용어로 사용하지 않아야 한다.
6. 기존 API 호환이 필요한 경우 legacy 필드는 canonical 필드의 alias로만 동작해야 한다.

### FR-2. 이력 스냅샷과 체크섬

1. `histBefore`와 `histAfter`는 정규화된 JSON canonical form으로 저장해야 한다.
2. 같은 의미의 대상 상태는 항상 같은 JSON 문자열로 직렬화되어야 한다.
3. 체크섬에는 이력 의미를 바꾸는 불변 필드를 포함해야 한다.
4. 체크섬 포함 대상은 최소한 action type, target type, target OID, target version, before/after snapshot, event time, actor, rollback history OID, rollback policy version/code를 포함해야 한다.
5. 표시용 필드, 조회용 파생 값, 보정 가능한 메타 필드는 체크섬 계산 대상에서 제외해야 한다.
6. 체크섬 검증 실패 이력은 무결성 의심 이력으로 표시해야 한다.
7. 무결성 의심 이력은 조회 가능하지만 롤백할 수 없어야 한다.

### FR-3. 롤백 정책 레지스트리

1. 롤백 가능 여부는 `targetType + actionType` 기반 정책 레지스트리에서 판단해야 한다.
2. 이력 생성 시점의 정책 판단 또는 정책 버전을 이력에 보존해야 한다.
3. 롤백 실행 시 생성 시점 정책 스냅샷과 현재 실행 정책이 모두 허용해야 한다.
4. `actionType = ROLLBACK`인 이력은 롤백할 수 없어야 한다.
5. 초기 롤백 가능 대상은 `ShareConfig`, `ShareCode`로 제한해야 한다.
6. 초기 롤백 불가 대상은 `ShareServerKey`, `ShareAuthCode`, `ShareGroup`, `ShareIpFilter`, `ShareSolidCache`, `ShareDbCache`, `ShareHistory`다.

### FR-4. 롤백 실행 조건

1. 롤백 대상 이력은 체크섬 검증을 통과해야 한다.
2. 롤백 대상 이력은 같은 target의 최신 `targetVersion`이어야 한다.
3. 현재 대상 상태는 원본 이력의 `histAfter`와 일치해야 한다.
4. 원본 이력이 `ROLLBACK` 이력이면 롤백을 거부해야 한다.
5. soft delete 롤백 결과가 현재 활성 데이터의 도메인 키와 충돌하면 롤백을 거부해야 한다.
6. 대상 row가 hard delete로 사라진 경우 일반 롤백을 거부해야 한다.
7. 롤백 실패 시 명확한 도메인 오류 코드를 반환해야 한다.
8. 롤백 실패 응답에는 원본 `histBefore` 또는 `histAfter` payload를 포함하지 않아야 한다.

### FR-5. 롤백 실행 결과

1. 롤백은 기존 이력을 수정하거나 삭제하지 않아야 한다.
2. 롤백은 새 `ROLLBACK` 변경 이력을 생성해야 한다.
3. 롤백 이력은 새로운 `targetVersion`을 발급받아야 한다.
4. 롤백 이력의 `rollbackHistoryOid`는 원본 변경 이력을 참조해야 한다.
5. 대상 엔티티 복원과 새 `ROLLBACK` 이력 생성은 하나의 트랜잭션으로 원자적으로 커밋해야 한다.
6. 롤백 성공 후 캐시 무효화, 모델 갱신, 외부 이벤트는 after commit으로 처리해야 한다.
7. after commit 후속 처리 실패는 롤백 트랜잭션 자체를 되돌리지 않고 재시도 또는 보정 대상으로 남겨야 한다.

### FR-6. 오류 코드

1. 시스템은 체크섬 실패에 대해 `HISTORY_CHECKSUM_INVALID` 계열 오류를 제공해야 한다.
2. 시스템은 정책 거부에 대해 `ROLLBACK_POLICY_DENIED` 계열 오류를 제공해야 한다.
3. 시스템은 최신 버전 아님에 대해 `ROLLBACK_NOT_LATEST_VERSION` 계열 오류를 제공해야 한다.
4. 시스템은 현재 상태 불일치에 대해 `ROLLBACK_STATE_MISMATCH` 계열 오류를 제공해야 한다.
5. 시스템은 key/code 충돌에 대해 `ROLLBACK_KEY_CONFLICT` 계열 오류를 제공해야 한다.
6. 시스템은 대상 없음에 대해 `ROLLBACK_TARGET_NOT_FOUND` 계열 오류를 제공해야 한다.
7. 시스템은 지원하지 않는 대상에 대해 `ROLLBACK_TARGET_UNSUPPORTED` 계열 오류를 제공해야 한다.
8. 시스템은 ROLLBACK 이력 재롤백 시도에 대해 `ROLLBACK_ALREADY_ROLLBACK_ACTION` 계열 오류를 제공해야 한다.

## 비기능적 요구사항

### 데이터 정합성

- 대상 복원과 롤백 이력 생성은 항상 같은 트랜잭션에서 처리해야 한다.
- `targetVersion`은 같은 target 안에서 단조 증가해야 한다.
- canonical JSON serializer는 체크섬 계산과 현재 상태 비교에서 동일하게 사용해야 한다.
- legacy 필드와 canonical 필드가 공존하는 동안 값 불일치가 발생하지 않아야 한다.

### 보안

- 보안/인증성 대상은 초기 롤백 대상에서 제외한다.
- 체크섬은 운영용 무결성 값이며 법적/보안 서명으로 과대해석하지 않는다.
- 롤백 오류 응답은 민감 스냅샷 payload를 노출하지 않는다.
- `ROLLBACK` 이력 자체는 재롤백하지 않는다.

### 성능

- 최신 target version 조회와 checksum 검증은 단일 롤백 대상 기준으로 수행한다.
- 이력 조회 목록에서 모든 row의 전체 payload를 매번 재해시하지 않도록, 상세 조회/롤백 실행 시점 중심 검증을 우선한다.
- after commit 후속 처리는 롤백 트랜잭션 지연을 최소화해야 한다.

### 운영성

- 무결성 의심 이력은 조회 가능해야 한다.
- 롤백 실패 사유는 관리자에게 조치 가능한 오류 코드로 제공해야 한다.
- 후속 이벤트 실패는 재시도/보정 대상으로 추적 가능해야 한다.

## Implementation Decisions

- 대상 도메인은 now-share다.
- 주요 수정 대상은 ShareHistory DTO/entity/persistence/service/GraphQL/UI 계약, DBML, 관련 SQL 문서, history inter-service checksum 계산, 롤백 서비스다.
- `ShareHistory`는 변경 이력으로 정의한다.
- `targetVersion`을 canonical version term으로 사용한다.
- `rollbackHistoryOid`를 canonical rollback reference term으로 사용한다.
- `versionNo`, `rollbackOid`, `rollbackHistOid`는 신규 계약에서 피하고, 필요 시 호환 alias로만 유지한다.
- 롤백 가능 여부는 `targetType + actionType` 기반 정책 레지스트리에서 판단한다.
- 생성 시점 정책 판단 또는 정책 버전을 이력에 보존한다.
- checksum은 운영용 변조 탐지 값으로 정의한다.
- checksum 실패 이력은 조회 가능하지만 롤백 불가다.
- `ROLLBACK` 이력은 재롤백하지 않는다.
- 롤백은 최신 target version에 대해서만 허용한다.
- 롤백 전 현재 대상 상태와 원본 이력의 `histAfter`가 일치해야 한다.
- 롤백은 새 target version을 발급하고 새 `ROLLBACK` 이력을 생성한다.
- 초기 롤백 가능 대상은 `ShareConfig`, `ShareCode`다.
- hard delete는 일반 롤백 대상이 아니다.
- soft delete 롤백에서 key/code 충돌이 있으면 거부한다.
- 롤백 트랜잭션 후 캐시/후속 이벤트는 after commit으로 처리한다.

## Testing Decisions

- 최고 테스트 seam은 ShareHistory 서비스의 rollback 외부 동작이다.
- 좋은 테스트는 내부 mapper 구현이 아니라 “관리자가 특정 이력을 롤백하려 할 때 최종 대상 상태와 새 이력, 오류 코드가 어떻게 되는가”를 검증한다.
- service 테스트는 ShareConfig/ShareCode 롤백 성공, unsupported target 거부, ROLLBACK 재롤백 거부, 최신 버전 아님 거부, 현재 상태 불일치 거부, checksum 실패 거부, key/code 충돌 거부를 검증한다.
- checksum 테스트는 canonical JSON과 의미 필드 변경 시 checksum이 바뀌는지 검증한다.
- GraphQL 계약 테스트는 canonical 필드명이 노출되고 legacy 필드가 필요한 경우 alias로만 동작하는지 확인한다.
- persistence/DBML 검증은 `targetVersion`, `rollbackHistoryOid`, 정책 스냅샷 필드가 저장/조회되는지 확인한다.
- prior art는 now-share의 기존 service/default, GraphQL controller/service, persistence adapter 테스트 패턴을 따른다.

## 마일스톤 및 제약사항

### Milestone 1. 용어/계약 동기화

- DBML, DTO, Entity, GraphQL, UI grid metadata, SQL 문서의 `versionNo`, `rollbackOid`, `rollbackHistOid`를 canonical term으로 정리한다.
- legacy 호환이 필요하면 alias 범위를 명시한다.

### Milestone 2. 체크섬과 스냅샷 정규화

- canonical JSON 스냅샷 정책을 도입한다.
- checksum 계산 대상을 확장한다.
- checksum 실패 시 무결성 의심 상태와 롤백 금지를 구현한다.

### Milestone 3. 롤백 정책 레지스트리

- `targetType + actionType` 기반 정책 레지스트리를 구현한다.
- 생성 시점 정책 판단/버전 보존을 구현한다.
- 초기 허용/불가 대상을 정책으로 고정한다.

### Milestone 4. ShareConfig/ShareCode 롤백 실행

- 최신 버전 검증, 현재 상태 일치 검증, soft delete 충돌 검증을 구현한다.
- 대상 복원과 `ROLLBACK` 이력 생성을 단일 트랜잭션으로 처리한다.
- after commit 후속 처리를 연결한다.

### Milestone 5. API/오류/테스트 정리

- 관리자 API 오류 코드를 정리한다.
- GraphQL 계약 테스트와 service rollback 테스트를 추가한다.
- 문서와 `now-share/GLOSSARY.md`를 최종 동기화한다.

## Out of Scope

- ShareServerKey 롤백.
- ShareAuthCode 롤백.
- ShareGroup 트리/fullPath 롤백.
- ShareIpFilter 접근 제어 정책 롤백.
- ShareSolidCache/ShareDbCache 롤백.
- ShareHistory 자체 롤백.
- ROLLBACK의 재롤백 또는 REAPPLY 기능.
- 법적 감사 수준의 전자서명/HMAC/checksum chain/외부 감사 로그 sink.
- hard delete 자동 복구.

## Further Notes

- `now-share/GLOSSARY.md`에 변경 이력/롤백 도메인 용어가 이미 생성되어 있다.
- 현재 코드/GraphQL/UI 일부에는 `versionNo`, `rollbackOid`, `rollbackHistOid` 용어가 남아 있으므로 구현 전 계약 정리가 필요하다.
- 프로젝트 규칙상 실제 소스 구현은 이슈, 브랜치, 수행 계획서, 구현 계획서, 단계별 승인 절차를 따른다.
