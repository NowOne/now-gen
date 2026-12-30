# ISSUE-now-share-EV-03: ShareGroupEventListener 캐시 무효화 및 하위 path 갱신 구현

Status: needs-triage

## Parent

`aiworks/scratch/now-share-event-listener-completion/issues/01-complete-now-share-event-listeners.md`

## What to build

`ShareGroupEventListener` 의 두 가지 후처리(`removeCache`, `updateChildrenPath`)가 현재 사실상 동작하지 않는 문제를 해결한다.

### 문제 1: `removeCache()` 가 레거시 참조

현재 `removeCache(ShareGroup.DTO dto)` 는 `cacheOid`/`cacheType` 을 추출한 뒤 주석 처리된 블록에서 다음을 호출한다:

```java
ShareModelCache.DTO cacheDTO = shareModelCacheService.get(cacheOid, cacheType);
shareModelCacheService.remove(cacheDTO.getOid());
```

- `ShareModelCache` DTO 클래스는 **현재 코드베이스에 존재하지 않음** (`glob **/ShareModelCache*.java` 결과 없음).
- `shareModelCacheService` 빈도 어디에도 정의되어 있지 않음.
- 결과적으로 `EDIT`, `REMOVE`, `USE_YN_CHANGE`, `PATH_CHANGE` 이벤트에서 **캐시 무효화가 전혀 일어나지 않음**.

### 문제 2: `changeChildrenPath()` 미구현

`onAdded`, `onPathChanged` 내부에 `// changeChildrenPath(dto);` 주석만 남아 있고 실제 호출이 없다. 트리 구조의 부모 path 가 바뀌거나 새 노드가 추가될 때 하위 노드들의 `fullPath` 가 갱신되지 않는다.

`CmTreeService.updateChildrenPath(ID parentOid, int depthOffset)` 가 이미 상속되어 있으므로 `shareGroupService.updateChildrenPath(dto.getOid(), 0)` 로 한 줄 호출 가능하다.

### 결정 필요: 캐시 무효화 대상

작업지시자 판단 필요. 권장 옵션:

| 옵션 | 설명 | 의존성 |
|------|------|--------|
| **A. `ShareSolidCache` 사용 (권장)** | `CmSolidCache<String>` 주입 후 캐시 키(`ShareGroup:list:{compOid}` 등)로 무효화 | 기존 인프라 활용, `now-hr/HrGroupEventListener` 패턴과 동일 |
| B. `ShareDbCache` 사용 | DB 기반 캐시 키로 무효화 | 동일 모듈 내 일관성 |
| C. 후속 작업으로 분리 | `removeCache()` 호출만 제거하고 TODO 만 남김 | 후속 이슈로 분리 |

옵션 A 권장 이유: `ShareGroup` 은 트리 구조의 그룹 목록 캐시가 핵심이며, `ShareSolidCache` 가 이를 위한 표준 캐시임.

## Acceptance criteria

- [ ] `removeCache()` 내부의 `ShareModelCache` / `shareModelCacheService` 식별자는 코드에서 제거된다.
- [ ] 결정된 캐시(권장: `ShareSolidCache`) 기반으로 `removeCache(dto)` 가 실제 무효화를 수행한다.
- [ ] `onAdded` 에서 `dto != null` 일 때 `shareGroupService.updateChildrenPath(dto.getOid(), 0)` 가 호출된다.
- [ ] `onPathChanged` 에서 `dto != null` 일 때 `shareGroupService.updateChildrenPath(dto.getOid(), 0)` 가 호출된다.
- [ ] `dto` 가 null 인 경우 `updateChildrenPath` / `removeCache` 호출을 안전하게 건너뛴다.
- [ ] 캐시 키 정책이 클래스 javadoc 또는 상수에 명시된다.
- [ ] 단위 테스트가 `removeCache` / `updateChildrenPath` 호출 여부를 검증한다.

## Blocked by

- `aiworks/scratch/now-share-event-listener-completion/issues/03-share-group-listener-event-history.md` (같은 리스너이므로 순차 진행 권장)

## Comments

- User stories covered: 캐시 신선도 보장, 트리 path 정합성.
- `AmResourceEventListener` 와 `HrGroupEventListener` 가 가장 직접적인 비교 대상.
- 결정된 캐시 옵션은 본 이슈 코멘트에 기록하여 후속 이슈에서 참조하도록 한다.