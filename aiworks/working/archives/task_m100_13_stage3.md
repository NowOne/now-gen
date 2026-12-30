# task_m100_13 Stage 3 완료 보고서

## 1. 단계 목표

`VG`의 `parent/fullPath` 값은 HR 조직 계층 규칙에서 무시하고, `PATH_CHANGE` 이벤트 처리 중 DEPT fullPath 재계산 seam을 호출하지 않도록 한다.

## 2. Red

추가한 실패 테스트:

- `HrGroupEventListenerTest.onPathChanged_shouldIgnoreVirtualGroupForDeptFullPathRecalculation`

실행 명령:

```bash
./gradlew :now-hr:now-hr-service-default:test --tests "com.nowone.hr.service.event.HrGroupEventListenerTest.onPathChanged_shouldIgnoreVirtualGroupForDeptFullPathRecalculation"
```

실패 결과:

```text
HrGroupEventListenerTest > onPathChanged_shouldIgnoreVirtualGroupForDeptFullPathRecalculation() FAILED
org.opentest4j.AssertionFailedError at HrGroupEventListenerTest.java:197
```

확인 내용:

- 기존 Stage 2 구현은 `groupType=VG` 이벤트도 `requestDeptFullPathRecalculation("new-parent")`로 전달했다.
- 이는 `VG` parent/fullPath를 HR 계층 규칙에서 무시해야 한다는 요구사항과 충돌했다.

## 3. Green

변경 파일:

- `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/event/HrGroupEventListener.java`
- `now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/event/HrGroupEventListenerTest.java`

변경 내용:

- `onPathChanged()`에서 after DTO의 `groupType`이 `DEPT`인 경우에만 fullPath 재계산 seam을 호출하도록 제한했다.
- `VG`는 cache 제거와 이벤트 이력 기록은 유지하지만, HR 계층 fullPath 재계산 대상에서는 제외했다.

## 4. 검증

Red 테스트 Green 확인:

```bash
./gradlew :now-hr:now-hr-service-default:test --tests "com.nowone.hr.service.event.HrGroupEventListenerTest.onPathChanged_shouldIgnoreVirtualGroupForDeptFullPathRecalculation"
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

- Stage 4: 보정 배치 seam을 제공한다.
- 최종 검증: `:now-hr:now-hr-service-default:test` 실행 및 기존 실패 여부 확인.

## 6. 승인 요청

Stage 3 완료를 승인받은 후 Stage 4 Red 단계로 진행한다.
