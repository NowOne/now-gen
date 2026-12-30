# ISSUE-05 대표 부서 변경 이력 기록 구현 계획서

## 1. 구현 원칙

- TDD Red → Green → Refactor 순서를 지킨다.
- 테스트는 `DefaultHrGroupUserService`의 공개 메서드 동작과 대표 부서 변경 이벤트 발행을 검증하고, 이력 저장은 `HrGroupUserEventListener` 테스트로 검증한다.
- `HrGroupUser` 현재 row는 현재 상태 표현에만 사용하고, 과거 대표 부서 추적은 `ShareHistory` 기반 이력 포트를 사용한다.
- `ISSUE-04`에서 승인된 “중복 대표 부서 추가는 변경 처리” 정책을 유지한다.

## 2. 이력 저장 방식 결정

신규 테이블을 만들지 않고 기존 공유 이력 포트 `ShareEventHistoryInterService`와 `ShareHistory.DTO`를 사용한다. 단, 저장은 서비스가 직접 하지 않고 `HrGroupUserEventListener`가 이벤트를 받아 처리한다.

### 이유

- `HrGroupEventListener`가 이미 `ShareHistory`에 `histBefore`, `histAfter`, `histReason`, `actionType`, `targetType`, `targetOid`, `targetKey1`, `targetKey2`를 기록하는 선례가 있다.
- ISSUE-05의 요구는 “별도 이력 또는 이벤트”이므로 공유 이벤트 이력으로 충족 가능하다.
- 현재 단계에서 DB 스키마를 추가하지 않아 영향 범위를 줄일 수 있다.

## 3. 공개 인터페이스 방향

대표 부서 변경은 별도 `changeRepresentativeDept` 메서드가 아니라 기존 `edit(HrGroupUser.DTO)` 경로에서 처리한다.

- `actorUserOid`: `dto.updateUser`를 변경 주체로 사용
- `sourceType`: 현재 서비스 경로 기본값 `SERVICE`
- `changeReason`: 현재 `edit` 경로에서는 선택값으로 null 처리

## 4. 이력 기록 매핑

`ShareHistory.DTO` 필드 사용 방안:

| 요구 항목 | ShareHistory 필드 |
| --- | --- |
| 변경 시각 | `eventTime` |
| 변경 주체 | `actorUserOid` |
| sourceType | `actionType` 또는 `targetKey2` 중 `targetKey2`에 저장, `actionType`은 대표 부서 변경 이벤트명 |
| 사용자 oid | `targetOid` |
| 이전 부서 oid | `histBefore` JSON 또는 `targetKey1` |
| 신규 부서 oid | `histAfter` JSON 또는 `targetKey2` 보조 JSON |
| changeReason | `histReason` |

권장 구체 매핑:

- `actionType = HrGroupUser.Event.REPRESENTATIVE_DEPT_CHANGE`
- `targetType = HrGroupUser.Event.TYPE`
- `targetOid = userOid`
- `targetKey1 = previousGroupOid`
- `targetKey2 = newGroupOid`
- `histBefore = {"groupOid":"previousGroupOid"}`
- `histAfter = {"groupOid":"newGroupOid","sourceType":"sourceType"}`
- `histReason = changeReason`
- `actorUserOid = actorUserOid`

## 5. 단계별 TDD 계획

### Stage 1. Red: 대표 부서 변경 이벤트 발행 실패 테스트

- 파일: `now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrGroupUserServiceTest.java`
- 테스트명 후보: `edit_shouldInvalidateExistingRepresentativeDeptAndPublishRepresentativeDeptChangeEventWhenGroupOidChanged`
- 검증:
  - 기존 대표 부서 조회 결과가 `dept-1`일 때 `dept-2`로 변경
  - `EventPublisher.publish(...)`에 전달된 `HrGroupUser.Event`가 다음을 포함
    - `eventType=REPRESENTATIVE_DEPT_CHANGE`
    - `beforeDTO.groupOid=dept-1`
    - `dto.groupOid=dept-2`
    - params: `actorUserOid`, `sourceType`, `changeReason`
- 예상 실패:
  - `DefaultHrGroupUserService`에 이벤트 발행 의존성과 overload 메서드가 없음

### Stage 2. Green: 이벤트 발행 및 리스너 이력 기록 최소 구현

- `HrGroupUser.Event.REPRESENTATIVE_DEPT_CHANGE` 상수 추가
- `DefaultHrGroupUserService` 생성자에 `EventPublisher` 의존성 추가
- 변경 전 대표 부서는 `currentRepresentativeDept` 전용 repository 메서드 없이 `SearchParam` 기반 `getFirst`로 조회
- `edit` 호출 시 변경 전 대표 부서 조회 → 부서 변경 여부 검사 → 기존 대표 관계 무효화 → `super.edit` → `HrGroupUser.Event.REPRESENTATIVE_DEPT_CHANGE` 발행 순서로 구현
- `HrGroupUserEventListener`가 이벤트를 받아 `ShareHistory`를 기록

### Stage 3. Red: `changeReason` 선택값 테스트

- 테스트명 후보: `edit_shouldInvalidateExistingRepresentativeDeptAndPublishRepresentativeDeptChangeEventWhenGroupOidChanged`
- 검증:
  - `edit` 경로에서 `changeReason=null`이어도 변경 이벤트 발행 성공
  - 리스너는 `histReason=null`로 저장 가능

### Stage 4. Green: 선택값 최소 처리

- `changeReason` null 허용
- 서비스에서 `sourceType` null이면 기본값 `SERVICE` 적용 후 이벤트 params에 포함

### Stage 5. Red: 과거 대표 부서 조회 seam 테스트

- 공개 메서드 후보:

```java
List<ShareHistory.DTO> representativeDeptHistoryList(String userOid);
```

- 검증:
  - 과거 대표 부서 조회는 `ShareEventHistoryInterService` 또는 별도 이력 조회 포트를 사용한다.
  - `HrGroupUserRepository.list/count/getFirst` 등 현재 row 조회를 사용하지 않는다.

주의: 현재 `ShareEventHistoryInterService`는 조회 메서드가 없다. 조회까지 구현하려면 별도 인터페이스 확장이 필요하므로 Stage 5는 구현 중 실제 share 계층 사용 가능성을 확인해 범위를 조정한다.

### Stage 6. Refactor 및 검증

- 테스트 fixture 중복 제거
- 이력 생성 로직은 `HrGroupUserEventListener` 내부 helper로 정리
- null/default 처리 정리
- 테스트 및 관련 컴파일 재실행

## 6. 예상 변경 파일

- `now-hr/now-hr-cmm/src/main/java/com/nowone/hr/cmm/dto/HrGroupUser.java`
- `now-hr/now-hr-service/src/main/java/com/nowone/hr/service/HrGroupUserService.java`
- `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupUserService.java`
- `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/event/HrGroupUserEventListener.java`
- `now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrGroupUserServiceTest.java`
- `now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/event/HrGroupUserEventListenerTest.java`
- `now-share/now-share-inter/src/main/java/com/nowone/share/inter/ShareEventHistoryInterService.java`
- `now-share/now-share-inter-default/src/main/java/com/nowone/share/inter/impl/DefaultShareEventHistoryInterService.java`

## 7. 검증 명령

```bash
./gradlew :now-hr:now-hr-service-default:test --tests com.nowone.hr.service.impl.DefaultHrGroupUserServiceTest --tests com.nowone.hr.service.event.HrGroupUserEventListenerTest
./gradlew :now-hr:now-hr-persistence-rest:compileJava :now-hr:now-hr-persistence-rest-controller:compileJava :now-hr:now-hr-persistence-jpa:compileJava
```

변경 후:

```bash
graphify update .
```

## 8. 승인 요청

본 구현 계획서 승인 후 Stage 1 Red 테스트 작성과 실패 확인을 시작한다.
