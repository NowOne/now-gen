# ISSUE-05 Stage 1 완료 보고서

## 1. 작업 범위

- 대표 부서 변경 이벤트 발행 및 `HrGroupUserEventListener` 기반 이력 기록 구현
- `changeReason` 선택값 처리
- 과거 대표 부서 조회가 현재 `HrGroupUser` row가 아니라 공유 이력 포트를 사용하도록 seam 추가
- 변경 전 대표 부서는 전용 저장소 메서드 없이 `SearchParam` 기반 `getFirst`로 조회
- 공유 이력 포트에 이벤트 목록 조회 메서드 추가

## 2. TDD 수행 결과

### Red 1

- 테스트: `edit_shouldInvalidateExistingRepresentativeDeptAndPublishRepresentativeDeptChangeEventWhenGroupOidChanged`
- 실패 확인:
  - `DefaultHrGroupUserService`에 이벤트 발행 의존성 생성자 없음
  - `edit()` 경로에 대표 부서 변경 이벤트 발행 로직 없음
  - 대표 부서 변경 메타데이터를 담는 이벤트 발행 경로 없음

### Green 1

- `HrGroupUser.Event.REPRESENTATIVE_DEPT_CHANGE` 추가
- 별도 `changeRepresentativeDept` 대신 `edit()` 경로에서 대표 부서 변경 여부 검사
- 변경 전 대표 부서를 `SearchParam`으로 조회 후 부서 변경 시 `HrGroupUser.Event.REPRESENTATIVE_DEPT_CHANGE` 발행
- `HrGroupUserEventListener`가 이벤트를 받아 `ShareHistory.DTO` 기록
- 리스너 기록 항목: 이전 부서, 신규 부서, 변경 시각, 변경 주체, `sourceType`, 선택 변경 사유

### Red 2

- 테스트: `representativeDeptHistoryList_shouldUseHistoryPortWithoutReadingCurrentGroupUserRows`
- 실패 확인:
  - `ShareEventHistoryInterService.listEvent(...)` 없음
  - `DefaultHrGroupUserService.representativeDeptHistoryList(userOid)` 없음

### Green 2

- `ShareEventHistoryInterService.listEvent(targetType, targetOid, actionType)` 추가
- `DefaultShareEventHistoryInterService`에서 `ShareHistoryService.list(SearchParam)` 기반 구현
- `DefaultHrGroupUserService.representativeDeptHistoryList(userOid)`가 공유 이력 포트만 사용하도록 구현

## 3. 변경 파일

- `now-hr/now-hr-cmm/src/main/java/com/nowone/hr/cmm/dto/HrGroupUser.java`
- `now-hr/now-hr-service/src/main/java/com/nowone/hr/service/HrGroupUserService.java`
- `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupUserService.java`
- `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/event/HrGroupUserEventListener.java`
- `now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrGroupUserServiceTest.java`
- `now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/event/HrGroupUserEventListenerTest.java`
- `now-share/now-share-inter/src/main/java/com/nowone/share/inter/ShareEventHistoryInterService.java`
- `now-share/now-share-inter-default/src/main/java/com/nowone/share/inter/impl/DefaultShareEventHistoryInterService.java`

## 4. 검증 결과

통과:

```bash
./gradlew :now-hr:now-hr-service-default:test --tests com.nowone.hr.service.impl.DefaultHrGroupUserServiceTest --tests com.nowone.hr.service.event.HrGroupUserEventListenerTest
./gradlew :now-share:now-share-inter-default:compileJava :now-hr:now-hr-persistence-rest:compileJava :now-hr:now-hr-persistence-rest-controller:compileJava :now-hr:now-hr-persistence-jpa:compileJava
graphify update .
```

### 추가 분기 검증

- `edit()`에서 현재 대표 부서가 없으면 대표 부서 변경 검사를 건너뛰고 일반 수정 처리
- `edit()`에서 `orgYn=N` 일반 관계 수정은 대표 부서 조회/무효화/이벤트 발행을 수행하지 않음
- 위 케이스는 `DefaultHrGroupUserServiceTest`에 추가 후 통과 확인

## 5. 인수 조건 대응

- 대표 부서 변경 시 이벤트를 발행하고 리스너가 이전 부서, 신규 부서, 변경 시각, 변경 주체, `sourceType` 기록
- `changeReason`은 null 허용
- 과거 대표 부서 조회는 `ShareEventHistoryInterService.listEvent(...)` 기반으로 수행하여 현재 `HrGroupUser` row 상태에 의존하지 않음

## 6. 승인 요청

Stage 1 완료 내용을 승인하면 최종 보고서 작성과 커밋 준비를 진행한다.
