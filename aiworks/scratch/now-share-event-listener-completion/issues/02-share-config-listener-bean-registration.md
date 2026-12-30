# ISSUE-now-share-EV-01: ShareConfigEventListener 빈 등록 및 사소한 보강

Status: needs-triage

## Parent

`aiworks/scratch/now-share-event-listener-completion/issues/01-complete-now-share-event-listeners.md`

## What to build

`now-share-service-default` 의 `ShareConfigEventListener` 를 `now-admin-mvc-server` 의 `ShareBeanConfig` 에 `@Bean` 으로 명시 등록하여 실제로 인스턴스화되고 이벤트를 수신하도록 한다. 동시에 클래스 javadoc 을 구체화한다.

현재 상태:

- `ShareConfigEventListener` 는 `EventHistoryService` 주입 + `addEventHistory` 위임으로 이미 리팩터링 완료.
- 그러나 `@Component` / `@Service` / `@Bean` 어느 곳에도 등록되어 있지 않아 Spring 빈으로 생성되지 않음.
- 클래스 javadoc 이 `"서비스의 이벤트를 처리 한다."` 로 모호.

## Acceptance criteria

- [ ] `now-admin-mvc-server/.../bean/ShareBeanConfig.java` 에 `shareConfigEventListener(EventHistoryService eventHistoryService)` `@Bean` 메서드가 추가된다.
- [ ] 생성된 빈은 `EventHistoryService` 를 주입받는다.
- [ ] 클래스 javadoc 이 도메인 의미(ShareConfig 변경 이벤트를 수신하여 이력을 기록한다)를 반영한다.
- [ ] 등록된 빈은 다른 리스너 빈과 동일한 패키지/네이밍 컨벤션을 따른다.

## Blocked by

None - can start immediately

## Comments

- User story covered: 빈 부재로 인한 이벤트 미수신 해소.
- `ShareGroupEventListener` 빈(`shareGroupEventListener`)과 동일한 위치/스타일로 등록.