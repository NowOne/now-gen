# task_m100_44_stage4.md

## 1. 단계 목표

Stage 3에서 구현한 `AmCacheInvalidationService`를 실제로 호출하도록 이벤트 리스너와 서비스 구현체에 무효화 로직을 추가하고, Stage 2에서 작성한 실패 테스트를 모두 통과시킨다.

## 2. 작업 기준

- 브랜치: `local/task44`
- 이전 단계 보고서: `aiworks/working/task_m100_44_stage1.md` ~ `task_m100_44_stage3.md`
- 최종 승인 전까지 별도 커밋은 하지 않는다(변경만 유지).

## 3. 이벤트 리스너 무효화 호출 추가

### 3.1 AmRoleEventListener

- `onAdded`, `onEdited`, `onRemoved` 처리 후 `amCacheInvalidationService.invalidateAllAuthorityCaches()` 호출.
- 서비스가 주입되지 않은 경우 호출하지 않음.

### 3.2 AmResourceEventListener

- `onAdded`, `onEdited`, `onRemoved`, `onPathChanged`, `onUseChanged` 처리 후 `amCacheInvalidationService.invalidateMenuListCache()` 호출.

### 3.3 AmPermSubjectCondEventListener

- `onAdded`, `onEdited`, `onRemoved` 처리 후 `amCacheInvalidationService.invalidatePermListCache()` 및 `invalidateMenuListCache()` 호출.
- `onEdited`는 기존에 이벤트가 발행되지 않았으나, 이벤트가 추가될 경우를 대비해 함께 무효화 처리.

## 4. 서비스 구현체 무효화 호출 추가

| 서비스 | 메서드 | 무효화 대상 |
|---|---|---|
| `DefaultAmRoleSubjectService` | `add()` | 역할, 퍼미션, 메뉴 목록 |
| `DefaultAmRolePermService` | `add()`, `edit()` | 퍼미션, 메뉴 목록 |
| `DefaultAmPermSubjectService` | `add()` | 퍼미션, 메뉴 목록 |
| `DefaultAmPermHashService` | `add()`, `save()` | 메뉴 목록 |
| `DefaultAmPermService` | `add()`, `edit()` | 퍼미션, 메뉴 목록 |
| `DefaultAmResourceService` | `add()` | 역할, 퍼미션, 메뉴 목록 |

- 각 서비스는 `amCacheInvalidationService`가 `null`이 아닐 때만 호출한다.
- `DefaultAmResourceService.add()`는 이벤트 발행 후 개별 메서드(`invalidateRoleListCache`, `invalidatePermListCache`, `invalidateMenuListCache`)를 직접 호출하여, Mockito로 모의된 환경에서도 검증 가능하도록 했다.

## 5. 검증

### 5.1 단위 테스트

```bash
.\gradlew :now-am:now-am-service-default:test :now-am:now-am-inter-default:test
```

결과: BUILD SUCCESSFUL

- `now-am:now-am-service-default`: 29건 테스트 통과 (이전 19건 실패 → 0건 실패)
- `now-am:now-am-inter-default`: 4건 테스트 통과 (`DefaultAmCacheInvalidationServiceTest`)

### 5.2 전체 컴파일

```bash
.\gradlew compileJava
```

결과: `:now-corp:now-corp-webmvc-server:compileJava`에서 사전에 존재하던 `caffeine` 패키지 미존재 오류로 실패.

- 본 작업이 수정한 `now-cm-cache`, `now-am-inter-default`, `now-am-service-default` 등은 정상 컴파일된다.
- 위 오류는 본 작업과 무관한 사전 의존성 문제다.

## 6. 변경 파일

### 6.1 수정 파일 (생산 코드)

- `now-am/now-am-service-default/src/main/java/com/nowone/am/service/event/AmRoleEventListener.java`
- `now-am/now-am-service-default/src/main/java/com/nowone/am/service/event/AmResourceEventListener.java`
- `now-am/now-am-service-default/src/main/java/com/nowone/am/service/event/AmPermSubjectCondEventListener.java`
- `now-am/now-am-service-default/src/main/java/com/nowone/am/service/impl/DefaultAmRoleSubjectService.java`
- `now-am/now-am-service-default/src/main/java/com/nowone/am/service/impl/DefaultAmRolePermService.java`
- `now-am/now-am-service-default/src/main/java/com/nowone/am/service/impl/DefaultAmPermSubjectService.java`
- `now-am/now-am-service-default/src/main/java/com/nowone/am/service/impl/DefaultAmPermHashService.java`
- `now-am/now-am-service-default/src/main/java/com/nowone/am/service/impl/DefaultAmPermService.java`
- `now-am/now-am-service-default/src/main/java/com/nowone/am/service/impl/DefaultAmResourceService.java`

### 6.2 수정 파일 (테스트 보정)

- `now-am/now-am-service-default/src/test/java/com/nowone/am/service/impl/DefaultAmRolePermServiceTest.java`
  - `edit()` 테스트에서 더 이상 사용하지 않는 `repository.get(...)` stub 제거.

### 6.3 신규/수정된 이전 단계 파일

- `now-am/now-am-service/src/main/java/com/nowone/am/service/AmCacheInvalidationService.java` (Stage 2)
- `now-am/now-am-inter-default/src/main/java/com/nowone/am/inter/impl/DefaultAmCacheInvalidationService.java` (Stage 3)
- `now-cm/now-cm-cache/src/main/java/com/nowone/cm/cache/CmCache.java` (Stage 3)
- `now-cm/now-cm-cache/src/main/java/com/nowone/cm/cache/impl/DefaultCmCache.java` (Stage 3)
- `now-cm/now-cm-cache/src/main/java/com/nowone/cm/cache/impl/LocalDistCmCache.java` (Stage 3)

## 7. 고려사항

- `DefaultAmResourceService`의 `addPermList`, `removePerm`, `changeUseYn` 등은 내부적으로 `edit()` 또는 `savePermList()`를 호출하고, `edit()`에서 `AmResource.Event.EDIT`를 발행하므로 `AmResourceEventListener`를 통해 `MENU_LIST_`가 무효화된다.
- `changeUseYn(..., "Y")` 역시 `this.edit(dto)`를 호출하여 동일한 이벤트 발행 경로를 이용한다.
- `AmPermSubjectCond.Event.EDIT`는 현재 발행 지점이 없지만, 향후 추가될 경우를 대비해 리스너에서 무효화 처리한다.

## 8. 다음 단계

- 작업지시자 최종 승인 시 `local/task44` 브랜치에 단일 커밋으로 묶어 정리한다.
- `aiworks/working/task_m100_44_report.md` 최종 보고서를 작성한다.
- `aiworks/todos/todo_20260620.md`의 해당 타스크 상태를 완료로 갱신한다.
