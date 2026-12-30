# Issue 01: now-share 도메인 이벤트 리스너 완성

Status: ready-for-agent

## Summary

`now-share-service-default` 모듈의 도메인 이벤트 리스너 두 종(`ShareConfigEventListener`, `ShareGroupEventListener`)을 다른 도메인(`now-am`, `now-hr`)과 동일한 완성도 수준으로 끌어올린다.

대상:

1. `ShareConfigEventListener`는 `EventHistoryService`로의 전환은 완료했으나 **Spring 빈으로 등록되지 않아 이벤트가 실제로 수신되지 않는 상태**이다. `ShareBeanConfig`에 빈을 추가하고 사소한 보강을 함께 수행한다.
2. `ShareGroupEventListener`는 `addEventHistory(event)` 호출이 **모든 콜백에서 누락**되어 이벤트 이력이 기록되지 않으며, PATH_CHANGE / ADD 후처리가 사실상 no-op 이고, `removeCache()` 내부에 **현재 코드베이스에 존재하지 않는 레거시 클래스(`ShareModelCache`)** 를 참조한다.

## Context

- 도메인 용어: `now-share/GLOSSARY.md`
- 관련 분석: 이번 세션의 "ShareConfigEventListener / ShareGroupEventListener 검토 결과"
- 비교 대상 완성 구현:
  - `now-hr/now-hr-service-default/.../HrGroupEventListener.java` — 5가지 이벤트 + 이력 + 캐시 무효화 + path 갱신
  - `now-am/now-am-service-default/.../AmResourceEventListener.java` — `EventHistoryService` 신규 패턴
- 공유 이력 인프라:
  - `now-share/now-share-inter-default/.../DefaultShareEventHistoryService.java` (이미 구현됨)
  - `now-share/now-share-inter-default/.../AbstractShareEventHistoryInterService.java` (체크섬)
  - `now-cm/now-cm-event/.../EventHistoryService.java` (공통 인터페이스)

## Requirements

### 공통

1. 두 리스너 모두 `com.nowone.cm.event.EventHistoryService` 를 통해 변경 이력을 기록한다 (이미 `DefaultShareEventHistoryService.add()` 가 위임 구현을 제공).
2. 콜백 메서드(`onAdded`, `onEdited`, `onRemoved`, `onPathChanged`, `onUseChanged`)는 이벤트 타입에 맞는 후처리를 모두 호출한다.
3. 두 리스너 모두 `now-admin-mvc-server` 의 `ShareBeanConfig` 에 `@Bean` 으로 명시 등록되어 실제로 인스턴스화된다.

### ShareConfigEventListener

4. `ShareBeanConfig.shareConfigEventListener(EventHistoryService)` 빈을 추가한다.
5. 클래스 javadoc 을 "ShareConfig 입력/수정/삭제 이벤트를 수신하여 이력(EventHistory)을 기록한다." 수준으로 구체화한다.

### ShareGroupEventListener

6. `EventHistoryService` 를 생성자로 주입받고 `addEventHistory(ShareGroup.Event event)` 메서드를 추가한다. 본문은 `eventHistoryService.add(event)` 위임.
7. `onAdded` — 신규 노드 등록 후 `shareGroupService.updateChildrenPath(dto.getOid(), 0)` 와 `addEventHistory(event)` 호출.
8. `onEdited` — `removeCache(dto)` 와 `addEventHistory(event)` 호출.
9. `onRemoved` — `removeCache(dto)` 와 `addEventHistory(event)` 호출.
10. `onUseChanged` — `removeCache(dto)` 와 `addEventHistory(event)` 호출.
11. `onPathChanged` — `removeCache(dto)`, `shareGroupService.updateChildrenPath(dto.getOid(), 0)`, `addEventHistory(event)` 호출.
12. `removeCache()` 내부의 `ShareModelCache` / `shareModelCacheService` 주석 블록은 제거하고, `ShareSolidCache` 기반으로 동작하도록 재구현한다 (자세한 결정은 이슈 04).

## Testing Seams

1. 최상위 seam: 두 리스너의 `on()` 외부 동작 — 도메인 이벤트 발행 시 콜백이 모두 호출되고 이력이 한 건 기록되는지.
2. 보조 seam: `ShareGroupEventListener.removeCache()` — 어떤 캐시 키를 만들 때 어떤 키로 무효화하는지.
3. 보조 seam: `updateChildrenPath` 호출 — 부모 OID 와 depth offset 이 정확히 전달되는지.

## Acceptance Criteria

- `ShareConfigEventListener` 와 `ShareGroupEventListener` 가 `now-admin-mvc-server` 의 `ShareBeanConfig` 에 `@Bean` 으로 명시 등록된다.
- `ShareConfig` 입력/수정/삭제 시 `ShareHistory` 한 건이 기록된다.
- `ShareGroup` 입력/수정/삭제/PATH_CHANGE/USE_YN_CHANGE 시 `ShareHistory` 한 건이 기록된다.
- `ShareGroup` PATH_CHANGE 와 ADD 시 `updateChildrenPath` 가 호출된다.
- `ShareGroup` EDIT/REMOVE/PATH_CHANGE/USE_YN_CHANGE 시 `ShareSolidCache` 기반 캐시 무효화가 호출된다.
- `ShareModelCache` / `shareModelCacheService` 라는 식별자는 코드에서 제거된다 (별도 보존 결정 없음).
- 관련 리스너 단위 테스트가 추가된다.

## Out of Scope

- ShareHistory 자체의 롤백 정책/체크섬/스냅샷 정리 (`aiworks/scratch/now-share-change-history-rollback/` 이슈 묶음과 분리하여 추적).
- `now-cms`, `now-sync`, `now-flm`, `now-am` 등 다른 모듈의 동일 결함 일괄 정리 (필요 시 별도 이슈).
- `ShareGroup` 의 `ROLLBACK` 이벤트 처리 (현재 `ShareGroup.Event` 상수에 정의되어 있지 않음).

## Related Issues

- `aiworks/scratch/now-share-event-listener-completion/issues/02-share-config-listener-bean-registration.md`
- `aiworks/scratch/now-share-event-listener-completion/issues/03-share-group-listener-event-history.md`
- `aiworks/scratch/now-share-event-listener-completion/issues/04-share-group-listener-cache-and-path.md`

## Comments

- `EventHistoryService` 위임 패턴 적용 시 `DefaultShareEventHistoryService.add()` 가 `compOid`, `histChecksum`, `targetOid` null-safety 를 모두 처리하므로 리스너 본문에서 `ShareHistory.DTO` 를 직접 빌드하지 않는다.
- `now-cm-event` 인터페이스는 이미 다수 도메인에서 채택 중이므로 신규 패턴이 표준.