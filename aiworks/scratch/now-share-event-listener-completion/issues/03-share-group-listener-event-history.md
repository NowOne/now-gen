# ISSUE-now-share-EV-02: ShareGroupEventListener 이벤트 이력 기록 도입

Status: needs-triage

## Parent

`aiworks/scratch/now-share-event-listener-completion/issues/01-complete-now-share-event-listeners.md`

## What to build

`now-share-service-default` 의 `ShareGroupEventListener` 가 `EventHistoryService` 를 주입받아 모든 콜백(`onAdded`, `onEdited`, `onRemoved`, `onUseChanged`, `onPathChanged`)에서 `addEventHistory(event)` 를 호출하도록 한다. 현재는 어느 콜백에서도 이력 기록이 일어나지 않아 `ShareGroup` 의 변경 이력이 `ShareHistory` 에 한 건도 남지 않는다.

현재 상태:

- `addEventHistory()` 메서드 자체가 없음.
- `EventHistoryService` 도 주입되지 않음.
- 다른 모듈(`now-hr`, `now-am`)의 동일 리스너는 모두 `addEventHistory(event)` 를 각 콜백에서 호출.

## Acceptance criteria

- [ ] `ShareGroupEventListener` 생성자가 `ShareGroupService`, `EventHistoryService` 두 의존성을 받는다.
- [ ] `protected void addEventHistory(ShareGroup.Event event)` 가 추가되고 본문은 `eventHistoryService.add(event)` 위임이다.
- [ ] `onAdded`, `onEdited`, `onRemoved`, `onUseChanged`, `onPathChanged` 5개 콜백 모두에서 `addEventHistory(event)` 가 호출된다.
- [ ] `ShareGroup` 변경 이벤트(ADD/EDIT/REMOVE/PATH_CHANGE/USE_YN_CHANGE) 발행 시 `ShareHistory` 가 정확히 한 건 기록된다.
- [ ] 단위 테스트가 5가지 이벤트 타입 각각에 대해 추가된다.

## Blocked by

- `aiworks/scratch/now-share-event-listener-completion/issues/02-share-config-listener-bean-registration.md` (같은 모듈의 동일 결함을 함께 다루므로 순차 진행 권장)

## Comments

- User story covered: 변경 감사 누락 해소.
- `DefaultShareEventHistoryService.add()` 가 `compOid`, `histChecksum`, null-safety 를 모두 처리하므로 리스너 본문에서 `ShareHistory.DTO` 를 직접 빌드하지 않는다.
- `removeCache()` 와 `updateChildrenPath()` 의 후속 후처리는 이슈 04 에서 다룬다. 이 이슈에서는 이력 기록만 보장해도 무방하나, 콜백별 호출 위치는 일관되게 유지한다.