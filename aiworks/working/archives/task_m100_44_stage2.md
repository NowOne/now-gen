# task_m100_44_stage2.md

## 1. 단계 목표

Stage 1에서 확정한 캐시 무효화 계약을 기반으로, `AmCacheInvalidationService` 인터페이스를 신규 작성하고 무효화가 아직 구현되지 않은 생산 코드에 대해 의도적으로 실패하는 테스트를 작성한다.

## 2. 작업 기준

- 브랜치: `local/task44`
- 수행 계획서: `aiworks/plans/task_m100_44.md`
- 구현 계획서: `aiworks/plans/task_m100_44_impl.md`
- Stage 1 완료 보고서: `aiworks/working/task_m100_44_stage1.md`
- 본 단계에서는 아직 생산 코드에 무효화 로직을 추가하지 않으며, 향후 구현을 검증할 테스트만 추가한다.

## 3. 설계 결정

### 3.1 캐시 무효화 인터페이스

- `now-am/now-am-service/src/main/java/com/nowone/am/service/AmCacheInvalidationService.java` (신규)
  - `void invalidateRoleListCache()`
  - `void invalidatePermListCache()`
  - `void invalidateMenuListCache()`
  - `void invalidateAllAuthorityCaches()`
- `now-am-service`에 위치시켜 `service-default`와 `inter-default`가 동일 인터페이스를 참조하도록 한다.
- 상위 메서드는 하위 메서드를 조합하는 기본 구현을 제공한다.

### 3.2 생산 코드 스캐폴딩

무효화 로직을 추가할 대상 클래스에 `@Autowired(required = false) protected AmCacheInvalidationService amCacheInvalidationService` 필드를 주입했다.
- 이벤트 리스너 3건
  - `AmRoleEventListener`
  - `AmResourceEventListener`
  - `AmPermSubjectCondEventListener`
- 서비스 구현체 6건
  - `DefaultAmRoleSubjectService`
  - `DefaultAmRolePermService`
  - `DefaultAmPermSubjectService`
  - `DefaultAmPermHashService`
  - `DefaultAmPermService`
  - `DefaultAmResourceService`

실제 무효화 호출은 Stage 3/4에서 추가하며, 현재는 필드만 존재한다.

## 4. 테스트 작성

### 4.1 테스트 대상

| 파일 | 검증 내용 |
|---|---|
| `AmRoleEventListenerTest` | ADD/EDIT/REMOVE 시 `invalidateAllAuthorityCaches()` 호출. 서비스 미 주입 시 미호출. |
| `AmResourceEventListenerTest` | ADD/EDIT/REMOVE/PATH_CHANGE/USE_YN_CHANGE 시 `invalidateMenuListCache()` 호출. |
| `AmPermSubjectCondEventListenerTest` | ADD/REMOVE 시 `invalidatePermListCache()`, `invalidateMenuListCache()` 호출. |
| `DefaultAmRoleSubjectServiceTest` | `add()` 시 역할/퍼미션/메뉴 목록 무효화 호출. |
| `DefaultAmRolePermServiceTest` | `add()`, `edit()` 시 퍼미션/메뉴 목록 무효화 호출. |
| `DefaultAmPermSubjectServiceTest` | `add()` 시 퍼미션/메뉴 목록 무효화 호출. |
| `DefaultAmPermHashServiceTest` | `save()`, `add()` 시 `invalidateMenuListCache()` 호출. |
| `DefaultAmPermServiceTest` | `add()`, `edit()` 시 퍼미션/메뉴 목록 무효화 호출. |
| `DefaultAmResourceServiceTest` | `add()` 시 역할/퍼미션/메뉴 목록 무효화 호출. |

### 4.2 테스트 어시스턴스 설정

- `AmCacheInvalidationService`는 Mockito로 모의 생성.
- 생산 코드의 `protected` 필드를 동일 패키지 테스트에서 직접 할당.
- `AmRoleEventListener`는 이벤트 이력 기록을 위해 `CmScopedHelper.CTX`에 `CmRequestContext`를 바인딩하여 실행.
- 그 외 서비스 테스트는 의존 Repository 및 하위 서비스를 모의 생성.

## 5. 빌드 및 테스트 결과

### 5.1 컴파일

`now-am:now-am-service-default` 테스트 클래스는 모두 컴파일된다. DTO 빌더는 Lombok이 생성하며, 일부 LSP가 메서드를 찾지 못하는 현상은 Lombok AST 처리 차원이지 실제 컴파일 오류는 아니다.

### 5.2 테스트 실행

```bash
.\gradlew :now-am:now-am-service-default:test --continue
```

결과:

- 전체 테스트: 29건
- 실패: 19건
- 통과: 10건 (서비스 미주입 시 무효화 미호출 테스트 등)

모든 실패는 `WantedButNotInvoked`로, 생산 코드에서 무효화 메서드를 호출하지 않기 때문이다. 이는 Stage 2의 의도한 결과다.

```
AmRoleEventListenerTest > onAdded_shouldInvalidateAllAuthorityCaches() FAILED
    WantedButNotInvoked at AmRoleEventListenerTest.java:49
...
DefaultAmResourceServiceTest > add_shouldInvalidateAllAuthorityCaches() FAILED
    WantedButNotInvoked at DefaultAmResourceServiceTest.java:64
```

## 6. 변경 파일

### 6.1 신규 파일

- `now-am/now-am-service/src/main/java/com/nowone/am/service/AmCacheInvalidationService.java`
- `now-am/now-am-service-default/src/test/java/com/nowone/am/service/event/AmRoleEventListenerTest.java`
- `now-am/now-am-service-default/src/test/java/com/nowone/am/service/event/AmResourceEventListenerTest.java`
- `now-am/now-am-service-default/src/test/java/com/nowone/am/service/event/AmPermSubjectCondEventListenerTest.java`
- `now-am/now-am-service-default/src/test/java/com/nowone/am/service/impl/DefaultAmRoleSubjectServiceTest.java`
- `now-am/now-am-service-default/src/test/java/com/nowone/am/service/impl/DefaultAmRolePermServiceTest.java`
- `now-am/now-am-service-default/src/test/java/com/nowone/am/service/impl/DefaultAmPermSubjectServiceTest.java`
- `now-am/now-am-service-default/src/test/java/com/nowone/am/service/impl/DefaultAmPermHashServiceTest.java`
- `now-am/now-am-service-default/src/test/java/com/nowone/am/service/impl/DefaultAmPermServiceTest.java`
- `now-am/now-am-service-default/src/test/java/com/nowone/am/service/impl/DefaultAmResourceServiceTest.java`

### 6.2 수정 파일

- 생산 코드 스캐폴딩 9건
  - `now-am/now-am-service-default/src/main/java/com/nowone/am/service/event/AmRoleEventListener.java`
  - `now-am/now-am-service-default/src/main/java/com/nowone/am/service/event/AmResourceEventListener.java`
  - `now-am/now-am-service-default/src/main/java/com/nowone/am/service/event/AmPermSubjectCondEventListener.java`
  - `now-am/now-am-service-default/src/main/java/com/nowone/am/service/impl/DefaultAmRoleSubjectService.java`
  - `now-am/now-am-service-default/src/main/java/com/nowone/am/service/impl/DefaultAmRolePermService.java`
  - `now-am/now-am-service-default/src/main/java/com/nowone/am/service/impl/DefaultAmPermSubjectService.java`
  - `now-am/now-am-service-default/src/main/java/com/nowone/am/service/impl/DefaultAmPermHashService.java`
  - `now-am/now-am-service-default/src/main/java/com/nowone/am/service/impl/DefaultAmPermService.java`
  - `now-am/now-am-service-default/src/main/java/com/nowone/am/service/impl/DefaultAmResourceService.java`
- 할 일 문서
  - `aiworks/todos/todo_20260620.md`

## 7. 진단 사항

- LSP에서 일부 DTO의 `builder()`, `toBuilder()`를 인식하지 못한다.
- 이는 Lombok 처리기가 IDE/JDTLS에서 즉시 인식되지 않는 프로젝트 전반 현상이며, `gradlew compileTestJava`는 빌드에 성공한다.
- Stage 3에서는 본 LSP 경고가 실제 컴파일 오류와 무관함을 확인하고 진행한다.

## 8. 위험 및 고려사항

- 현재 `AmRoleEventListener`의 이벤트 이력 기록 로직은 `CmScopedHelper.CTX`에 바인딩된 컨텍스트가 필요하다. 운영 환경에서는 요청 필터/데코레이터를 통해 바인딩되므로 문제없으나, 단위 테스트에서는 명시적으로 바인딩해야 한다.
- `DefaultAmResourceService.add()` 외에 `addPermList`, `removePerm`, `changeUseYn(Y)` 등에서도 무효화가 필요하지만, 본 단계 테스트는 `add()`에 집중했다. Stage 3/4에서 추가 메서드의 무효화 지점을 확장 검토한다.
- `AmRoleSubject`, `AmRolePerm`, `AmPermSubject` 등은 이벤트 발행이 없으므로 서비스 구현체에서 직접 무효화를 호출하는 방식을 사용한다.

## 9. 검증

- `AmCacheInvalidationService` 인터페이스가 `now-am-service`에 정상적으로 위치하고, `service-default`에서 컴파일 시 참조 가능하다.
- 생산 코드 9건에 `amCacheInvalidationService` 필드가 추가되었고, 기존 동작에는 영향을 주지 않는다.
- 테스트는 모두 의도한 실패로 끝났으며, 실패 원인은 무효화 메서드 미호출 뿐이다.

## 10. 다음 단계

Stage 3에서는 `AmCacheInvalidationService`의 구현체를 `now-am-inter-default`에 추가하고, 접두사 기반 캐시 제거 방식으로 `stringSolidCache`에서 `ROLE_LIST_`, `PERM_LIST_`, `MENU_LIST_` 키를 제거한다. Stage 4에서는 생산 코드에 무효화 호출을 추가하여 본 테스트들이 통과하도록 한다.
