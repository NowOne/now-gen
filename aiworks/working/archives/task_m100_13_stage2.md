# task_m100_13 Stage 2 완료 보고서

## 1. 단계 목표

`PATH_CHANGE` 이벤트 처리에서 하위 `fullPath` 갱신을 직접 수행하지 않고, DEPT fullPath 재계산 요청을 표현하는 seam을 제공한다.

## 2. Red

추가한 실패 테스트:

- `HrGroupEventListenerTest.onPathChanged_shouldRequestDeptFullPathRecalculationAfterCommit`

실행 명령:

```bash
./gradlew :now-hr:now-hr-service-default:test --tests "com.nowone.hr.service.event.HrGroupEventListenerTest.onPathChanged_shouldRequestDeptFullPathRecalculationAfterCommit"
```

실패 결과:

```text
:now-hr:now-hr-service-default:compileTestJava FAILED
HrGroupEventListenerTest.java:54: error: method does not override or implement a method from a supertype
        @Override
        ^
```

확인 내용:

- 테스트가 기대하는 `requestDeptFullPathRecalculation(String groupOid)` seam이 아직 `HrGroupEventListener`에 없었다.
- `PATH_CHANGE` 이후 재계산 요청을 동기 갱신 호출과 구분해서 표현할 경계가 필요했다.

## 3. Green

변경 파일:

- `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/event/HrGroupEventListener.java`
- `now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/event/HrGroupEventListenerTest.java`

변경 내용:

- `HrGroupEventListener`에 `requestDeptFullPathRecalculation(String groupOid)` protected seam을 추가했다.
- `onPathChanged()`는 변경 후 DTO 기준으로 root이면 자기 oid, 아니면 parent oid를 계산해 재계산 seam을 호출한다.
- 테스트 전용 listener는 seam을 override하여 요청 대상만 관찰하고, `hrGroupService.updateChildrenPath(...)` 직접 호출이 없음을 함께 검증한다.

## 4. 검증

Red 테스트 Green 확인:

```bash
./gradlew :now-hr:now-hr-service-default:test --tests "com.nowone.hr.service.event.HrGroupEventListenerTest.onPathChanged_shouldRequestDeptFullPathRecalculationAfterCommit"
```

결과:

```text
BUILD SUCCESSFUL
```

관련 테스트 클래스 재검증:

```bash
./gradlew :now-hr:now-hr-service-default:test --tests "com.nowone.hr.service.event.HrGroupEventListenerTest"
```

결과:

```text
BUILD SUCCESSFUL
```

## 5. 남은 작업

- Stage 3: `VG`는 HR 계층 fullPath 재계산 규칙에서 제외한다.
- Stage 4: 보정 배치 seam을 제공한다.

## 6. 승인 요청

Stage 2 완료를 승인받은 후 Stage 3 Red 단계로 진행한다.
