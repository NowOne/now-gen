# task_m100_44_stage1.md

## 1. 단계 목표

`am_issue_03.md`의 변경 도메인별 무효화 대상을 기준으로 `ROLE_LIST_`, `PERM_LIST_`, `MENU_LIST_` 캐시의 1차 무효화 계약을 확정하고, 구현에 필요한 파일 목록과 캐시 추상화 계약 변경 필요 여부를 기록한다.

## 2. 작업 기준

- 브랜치: `local/task44`
- 수행 계획서: `aiworks/plans/task_m100_44.md`
- 구현 계획서: `aiworks/plans/task_m100_44_impl.md`
- 본 단계에서는 소스 코드를 수정하지 않는다.

## 3. 캐시 생성 지점 확인

### 3.1 사용자별 권한 모델 캐시

- 파일: `now-am/now-am-inter-default/src/main/java/com/nowone/am/inter/impl/DefaultAmModelInterService.java`
- 캐시 주입: `@Qualifier("stringSolidCache") CmSolidCache<String> stringSolidCache`
- 캐시 키:
  - 역할 목록: `ROLE_LIST_{userOid}`
  - 퍼미션 목록: `PERM_LIST_{userOid}`
  - 메뉴 목록: `MENU_LIST_{userOid}`
- TTL:
  - `now.soild.cache.am.role.list.seconds` (기본 300)
  - `now.soild.cache.am.perm.list.seconds` (기본 300)
  - `now.soild.cache.am.menu.list.seconds` (기본 300)

### 3.2 파생 관계

- `MENU_LIST_`는 `DefaultAmModelInterService.listMenus` 내부에서 `listPerms`를 호출하고, 그 결과로 `MENU_LIST_`를 생성한다.
- 따라서 `PERM_LIST_`가 무효화되면 다음 `listMenus` 호출 시 `MENU_LIST_`도 재생성되지만, 이미 캐시된 `MENU_LIST_`가 남아 있으면 이전 메뉴 상태가 유지될 수 있다.
- 1차 안정화에서는 상위 권한 변경 시 `PERM_LIST_`뿐 아니라 `MENU_LIST_`까지 함께 무효화하여 불일치를 방지한다.

## 4. 공유 캐시 제약

- `stringSolidCache`는 `now-am`, `now-corp`, `now-ct`, `now-hr`, `now-share` 등 여러 도메인에서 공유하여 사용한다.
- 실제 사용 예시:
  - `now-hr`: `HR_DEPT_LIST_ALL`, `HR_VUGROUP_LIST_ALL`
  - `now-share`: `CONFIG_MAP`, `CODE_MAP`, `COMMON_IP_LIST`
  - `now-am`: `ROLE_LIST_`, `PERM_LIST_`, `MENU_LIST_`
- `CmCache.clear()`는 해당 캐시 인스턴스 전체를 비우므로 다른 도메인의 캐시까지 제거할 수 있다.
- **결론**: 1차 무효화에서 `clear()`를 사용하는 것은 정확성에는 문제없으나 영향 범위가 넓어지므로, 현재 `CmCache` 인터페이스의 `remove(String key)`만으로는 접두사 기반 일괄 삭제가 불가능하다.
- 필요한 계약: 접두사로 키를 조회하거나 제거할 수 있는 기능, 또는 도메인별로 제거 대상 키 집합을 추적할 수 있는 기능.

## 5. 변경 도메인별 1차 무효화 대상

| 변경 도메인 | 무효화 대상 캐시 | 근거 |
|---|---|---|
| 역할 변경 | `ROLE_LIST_`, `PERM_LIST_`, `MENU_LIST_` | 역할 정보 자체가 변경되면 사용자별 역할 산정과 이를 통해 파생된 퍼미션, 메뉴가 모두 영향을 받는다. |
| 역할 대상 변경 | `ROLE_LIST_`, `PERM_LIST_`, `MENU_LIST_` | 사용자나 그룹에 역할이 부여/변경/제거되면 해당 대상의 역할, 퍼미션, 메뉴가 모두 달라진다. |
| 역할 권한 변경 | `PERM_LIST_`, `MENU_LIST_` | 역할에 연결된 퍼미션이 달라지면 해당 역할을 가진 사용자들의 퍼미션과 메뉴가 영향을 받는다. |
| 퍼미션 대상 변경 | `PERM_LIST_`, `MENU_LIST_` | 사용자나 그룹에 퍼미션이 부여/변경/제거되면 퍼미션과 메뉴 산정이 달라진다. |
| 리소스 변경 | `MENU_LIST_` | 메뉴 리소스의 속성, 경로, 사용 여부, 상하위 관계 등이 변경되면 메뉴 목록이 달라진다. |
| 퍼미션 해시 변경 | `MENU_LIST_` | 리소스의 `permHashOid`가 변경되거나 퍼미션 해시에 포함된 퍼미션이 달라지면 메뉴 노출 대상이 달라진다. |

## 6. 이벤트 발행 현황

다음은 현재 보유한 이벤트 클래스와 서비스에서의 발행 여부다.

| 도메인 | Event 클래스 존재 | 이벤트 발행 지점 | 비고 |
|---|---|---|---|
| AmRole | 있음 | `DefaultAmRoleService` add/edit/remove | `AmRoleEventListener`가 수신하나 캐시 무효화는 미구현 |
| AmResource | 있음 | `DefaultAmResourceService` add/edit/remove, changeParentOrder, changeUseYn(N) | `AmResourceEventListener`가 수신하나 `removeCache`는 비어 있음 |
| AmPermSubjectCond | 있음 | `DefaultAmPermSubjectCondService` add/remove | `AmPermSubjectCondEventListener`가 수신하나 기존 로직은 주석 처리됨 |
| AmRoleSubject | 있음 | **발행 지점 없음** | 무효화를 위해 서비스에서 직접 호출 또는 이벤트 발행 필요 |
| AmRolePerm | 있음 | **발행 지점 없음** | 무효화를 위해 서비스에서 직접 호출 또는 이벤트 발행 필요 |
| AmPermSubject | 있음 | **발행 지점 없음** | 무효화를 위해 서비스에서 직접 호출 또는 이벤트 발행 필요 |
| AmPermHash | 있음 | **발행 지점 없음** | `DefaultAmPermHashService.save`는 퍼미션 목록 기반 해시 생성/재사용 |
| AmPerm | 있음 | **발행 지점 없음** | `DefaultAmPermService` add/edit/remove에서 이벤트 발행 없음 |

## 7. 구현 대상 파일 목록

### 7.1 공통 캐시 계약(필요 시)

- `now-cm/now-cm-cache/src/main/java/com/nowone/cm/cache/CmCache.java`
  - 접두사 기반 제거 메서드 추가 후보.
- `now-cm/now-cm-cache/src/main/java/com/nowone/cm/cache/impl/DefaultCmCache.java`
  - Caffeine 기반 구현.
- `now-cm/now-cm-cache/src/main/java/com/nowone/cm/cache/impl/EmptyCmCache.java`
  - no-op 구현.
- `now-cm/now-cm-cache/src/main/java/com/nowone/cm/cache/impl/LocalDistCmCache.java`
  - 로컬/분산 캐시 양쪽에 위임.

### 7.2 now-am 서비스 인터페이스

- `now-am/now-am-service/src/main/java/com/nowone/am/service/AmCacheInvalidationService.java` (신규)
  - 캐시 무효화용 인터페이스. `now-am-service`에 위치하여 `service-default`와 `inter-default`가 모두 참조 가능하다.

### 7.3 now-am 서비스 구현

- `now-am/now-am-inter-default/src/main/java/com/nowone/am/inter/impl/DefaultAmCacheInvalidationService.java` (신규)
  - `AmCacheInvalidationService` 구현체. `stringSolidCache`에 접근하여 접두사 기반 제거 수행.
- `now-am/now-am-service-default/build.gradle`
  - `implementation project(":now-cm:now-cm-cache")` 추가 필요 후보. `now-hr-service-default`와 동일 패턴.

### 7.4 이벤트 리스너

- `now-am/now-am-service-default/src/main/java/com/nowone/am/service/event/AmRoleEventListener.java`
  - 역할 변경 시 `ROLE_LIST_`, `PERM_LIST_`, `MENU_LIST_` 무효화.
- `now-am/now-am-service-default/src/main/java/com/nowone/am/service/event/AmResourceEventListener.java`
  - 리소스/메뉴 변경 시 `MENU_LIST_` 무효화.
- `now-am/now-am-service-default/src/main/java/com/nowone/am/service/event/AmPermSubjectCondEventListener.java`
  - 조건 변경 시 `PERM_LIST_`, `MENU_LIST_` 무효화 여부 검토.

### 7.5 서비스 변경 지점

- `now-am/now-am-service-default/src/main/java/com/nowone/am/service/impl/DefaultAmRoleSubjectService.java`
  - 역할 대상 변경 후 `ROLE_LIST_`, `PERM_LIST_`, `MENU_LIST_` 무효화.
- `now-am/now-am-service-default/src/main/java/com/nowone/am/service/impl/DefaultAmRolePermService.java`
  - 역할 권한 변경 후 `PERM_LIST_`, `MENU_LIST_` 무효화.
- `now-am/now-am-service-default/src/main/java/com/nowone/am/service/impl/DefaultAmPermSubjectService.java`
  - 퍼미션 대상 변경 후 `PERM_LIST_`, `MENU_LIST_` 무효화. `updateCondCount`도 포함 검토.
- `now-am/now-am-service-default/src/main/java/com/nowone/am/service/impl/DefaultAmPermHashService.java`
  - 퍼미션 해시 저장/변경 후 `MENU_LIST_` 무효화.
- `now-am/now-am-service-default/src/main/java/com/nowone/am/service/impl/DefaultAmPermService.java`
  - 퍼미션 변경 시 `PERM_LIST_`, `MENU_LIST_` 무효화.
- `now-am/now-am-service-default/src/main/java/com/nowone/am/service/impl/DefaultAmResourceService.java`
  - `addPermList`, `removePerm`, `changeUseYn(Y)` 시 `MENU_LIST_` 무효화. 현재 마지막 세 메서드는 `edit()`을 통해 `AmResource.Event.EDIT`를 간접 발행하지만, `changeUseYn(Y)`은 이벤트를 발행하지 않는다.

## 8. 캐시 무효화 방식 결정

### 8.1 후보 1: `CmCache`에 접두사 제거 메서드 추가

- 장점: `stringSolidCache`를 공유하면서도 AM 캐시만 선택적으로 제거할 수 있다. 다른 도메인에도 재사용 가능하다.
- 단점: `now-cm-cache` 공통 모듈을 변경해야 하며, 분산 캐시 구현체도 접두사 제거를 지원해야 한다.
- 1차 안정화 적합도: 높음.

### 8.2 후보 2: AM 전용 키 추적기 도입

- 장점: `now-cm-cache`를 변경하지 않아도 된다.
- 단점: 캐시 put 시마다 키 집합을 관리해야 하며, 분산 환경에서의 일관성과 메모리 사용량을 고려해야 한다.
- 1차 안정화 적합도: 중간. 복잡도가 증가하지만 공통 모듈 변경 없이 목표 달성 가능.

### 8.3 Stage 1 결정

1단계 안정화의 우선순위는 **정확성 확보**다. 접두사 제거가 가능한 공통 계약 확장을 우선 검토하고, 분산 캐시 지원이나 영향 범위가 커질 경우 AM 전용 키 추적 방식으로 대체할 수 있다. 구체적인 구현 선택은 Stage 2에서 테스트 설계 시 최종 확정한다.

## 9. 위험 및 고려사항

- `stringSolidCache`는 여러 도메인에서 공유하므로 `clear()` 사용 시 `now-hr`, `now-share` 등 다른 도메인 캐시도 함께 제거될 수 있다.
- `AmRoleSubject`, `AmRolePerm`, `AmPermSubject`, `AmPermHash`, `AmPerm` 서비스는 현재 관련 이벤트를 발행하지 않아, 이벤트 리스너만으로는 캐시 무효화가 불완전하다.
- `DefaultAmResourceService.changeUseYn(..., "Y")`는 현재 이벤트를 발행하지 않는다.
- `DefaultAmPermSubjectCondService`는 `add`, `remove`만 이벤트를 발행하고 `edit`은 발행하지 않는다.

## 10. 검증

- `aiworks/plans/task_m100_44.md`의 포함 범위와 제외 범위를 모두 반영했는지 확인함.
- 소스 코드는 수정하지 않았음.
- `git status` 기준 변경 사항은 `aiworks/todos/todo_20260620.md`, `aiworks/plans/task_m100_44.md`, `aiworks/plans/task_m100_44_impl.md`뿐임.

## 11. 다음 단계

Stage 2에서는 본 계약을 기준으로 캐시 무효화 실패 테스트를 작성한다. 테스트는 `DefaultAmAccessCheckerTest`와 `now-hr` 이벤트 리스너 테스트 패턴을 참고하며, 접두사 제거 메서드가 추가되기 전이라면 `clear()` 또는 `remove(key)`를 통해 실패 조건을 시뮬레이션한다.
