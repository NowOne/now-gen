# task_m100_13 Stage 1 완료 보고서

## 1. 단계 목표

DEPT parent 변경 후 `PATH_CHANGE` 이벤트 처리에서 하위 `fullPath`를 즉시 동기 갱신하지 않도록 고정한다.

## 2. Red

추가한 실패 테스트:

- `HrGroupEventListenerTest.onPathChanged_shouldNotSynchronouslyUpdateChildrenPathForDeptParentChange`

실행 명령:

```bash
./gradlew :now-hr:now-hr-service-default:test --tests "com.nowone.hr.service.event.HrGroupEventListenerTest.onPathChanged_shouldNotSynchronouslyUpdateChildrenPathForDeptParentChange"
```

실패 결과:

```text
HrGroupEventListenerTest > onPathChanged_shouldNotSynchronouslyUpdateChildrenPathForDeptParentChange() FAILED
org.mockito.exceptions.verification.NeverWantedButInvoked at HrGroupEventListenerTest.java:170
```

확인 내용:

- 기존 `HrGroupEventListener.onPathChanged()`가 `hrGroupService.updateChildrenPath("new-parent")`를 직접 호출했다.
- 이는 parent 변경 후 하위 `fullPath` 동기 갱신 금지 요구사항과 충돌한다.

## 3. Green

변경 파일:

- `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/event/HrGroupEventListener.java`
- `now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/event/HrGroupEventListenerTest.java`

변경 내용:

- `PATH_CHANGE` 이벤트 처리에서 직접 `changeChildrenPath(dto)`를 호출하지 않도록 제거했다.
- 기존 관련 테스트를 새 요구사항에 맞춰 `onPathChanged_shouldRemoveBeforeAndAfterCachesWithoutUpdatingChildrenPathSynchronously`로 정렬했다.
- cache 제거와 이벤트 이력 기록은 유지했다.

## 4. 검증

Red 테스트 Green 확인:

```bash
./gradlew :now-hr:now-hr-service-default:test --tests "com.nowone.hr.service.event.HrGroupEventListenerTest.onPathChanged_shouldNotSynchronouslyUpdateChildrenPathForDeptParentChange"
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

- Stage 2: `PATH_CHANGE` 이후 DEPT fullPath 재계산 seam을 명확히 하고 반복 호출이 안전한지 검증한다.
- Stage 3: `VG`는 HR 계층 재계산 규칙에서 제외한다.
- Stage 4: 보정 배치 seam을 제공한다.

## 6. 승인 요청

Stage 1 완료를 승인받은 후 Stage 2 Red 단계로 진행한다.
