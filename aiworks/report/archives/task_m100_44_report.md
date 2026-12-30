# task_m100_44_report.md

## 1. 개요

- 이슈: #44
- 제목: now-am 권한 변경 시 캐시 무효화 1차 안정화
- 마일스톤: m100
- 브랜치: `local/task44`
- 작업자: Sisyphus
- 수행 기간: 2026-06-20

## 2. 목표

사용자별 권한 모델 캐시(`ROLE_LIST_`, `PERM_LIST_`, `MENU_LIST_`)가 역할, 역할 대상, 역할 권한, 퍼미션 대상, 리소스, 퍼미션, 퍼미션 해시 변경 후에도 남아 있지 않도록 1차 무효화 체계를 구축한다.

## 3. 최종 구현 내용

### 3.1 캐시 무효화 계약

- `now-am/now-am-service/src/main/java/com/nowone/am/service/AmCacheInvalidationService.java`
  - `invalidateRoleListCache()`
  - `invalidatePermListCache()`
  - `invalidateMenuListCache()`
  - `invalidateAllAuthorityCaches()`

### 3.2 공통 캐시 접두사 제거 계약 확장

- `now-cm/now-cm-cache/src/main/java/com/nowone/cm/cache/CmCache.java`
  - `Set<String> keys()`
  - `void removeByPrefix(String prefix)`
- 구현체
  - `DefaultCmCache`: Caffeine `asMap().keySet()` 반환.
  - `LocalDistCmCache`: 로컬 캐시 키를 기준으로 양쪽에서 제거.
  - 기존 `EmptyCmCache`, `AbstractSolidCache` 등은 default 메서드로 호환 유지.

### 3.3 구현체

- `now-am/now-am-inter-default/src/main/java/com/nowone/am/inter/impl/DefaultAmCacheInvalidationService.java`
  - `stringSolidCache.removeByPrefix(...)`로 `ROLE_LIST_`, `PERM_LIST_`, `MENU_LIST_`를 선택적으로 제거.

### 3.4 생산 코드 무효화 호출

| 대상 | 이벤트/메서드 | 무효화 캐시 |
|---|---|---|
| `AmRoleEventListener` | ADD/EDIT/REMOVE | 역할, 퍼미션, 메뉴 목록 |
| `AmResourceEventListener` | ADD/EDIT/REMOVE/PATH_CHANGE/USE_YN_CHANGE | 메뉴 목록 |
| `AmPermSubjectCondEventListener` | ADD/EDIT/REMOVE | 퍼미션, 메뉴 목록 |
| `DefaultAmRoleSubjectService.add()` | | 역할, 퍼미션, 메뉴 목록 |
| `DefaultAmRolePermService.add()`, `edit()` | | 퍼미션, 메뉴 목록 |
| `DefaultAmPermSubjectService.add()` | | 퍼미션, 메뉴 목록 |
| `DefaultAmPermHashService.add()`, `save()` | | 메뉴 목록 |
| `DefaultAmPermService.add()`, `edit()` | | 퍼미션, 메뉴 목록 |
| `DefaultAmResourceService.add()` | | 역할, 퍼미션, 메뉴 목록 |

## 4. 테스트

### 4.1 신규 테스트

- `now-am/now-am-service-default/src/test/java/com/nowone/am/service/event/`
  - `AmRoleEventListenerTest`
  - `AmResourceEventListenerTest`
  - `AmPermSubjectCondEventListenerTest`
- `now-am/now-am-service-default/src/test/java/com/nowone/am/service/impl/`
  - `DefaultAmRoleSubjectServiceTest`
  - `DefaultAmRolePermServiceTest`
  - `DefaultAmPermSubjectServiceTest`
  - `DefaultAmPermHashServiceTest`
  - `DefaultAmPermServiceTest`
  - `DefaultAmResourceServiceTest`
- `now-am/now-am-inter-default/src/test/java/com/nowone/am/inter/impl/`
  - `DefaultAmCacheInvalidationServiceTest`

### 4.2 최종 테스트 결과

```bash
.\gradlew :now-am:now-am-service-default:test :now-am:now-am-inter-default:test
```

- `now-am:now-am-service-default`: 29건 통과
- `now-am:now-am-inter-default`: 4건 통과
- BUILD SUCCESSFUL

## 5. 변경 파일

### 5.1 신규 파일

- `now-am/now-am-service/src/main/java/com/nowone/am/service/AmCacheInvalidationService.java`
- `now-am/now-am-inter-default/src/main/java/com/nowone/am/inter/impl/DefaultAmCacheInvalidationService.java`
- `now-am/now-am-inter-default/src/test/java/com/nowone/am/inter/impl/DefaultAmCacheInvalidationServiceTest.java`
- 9개 `now-am-service-default` 테스트 클래스

### 5.2 수정 파일

- `now-cm/now-cm-cache/src/main/java/com/nowone/cm/cache/CmCache.java`
- `now-cm/now-cm-cache/src/main/java/com/nowone/cm/cache/impl/DefaultCmCache.java`
- `now-cm/now-cm-cache/src/main/java/com/nowone/cm/cache/impl/LocalDistCmCache.java`
- `now-am/now-am-service-default/src/main/java/com/nowone/am/service/event/AmRoleEventListener.java`
- `now-am/now-am-service-default/src/main/java/com/nowone/am/service/event/AmResourceEventListener.java`
- `now-am/now-am-service-default/src/main/java/com/nowone/am/service/event/AmPermSubjectCondEventListener.java`
- `now-am/now-am-service-default/src/main/java/com/nowone/am/service/impl/DefaultAmRoleSubjectService.java`
- `now-am/now-am-service-default/src/main/java/com/nowone/am/service/impl/DefaultAmRolePermService.java`
- `now-am/now-am-service-default/src/main/java/com/nowone/am/service/impl/DefaultAmPermSubjectService.java`
- `now-am/now-am-service-default/src/main/java/com/nowone/am/service/impl/DefaultAmPermHashService.java`
- `now-am/now-am-service-default/src/main/java/com/nowone/am/service/impl/DefaultAmPermService.java`
- `now-am/now-am-service-default/src/main/java/com/nowone/am/service/impl/DefaultAmResourceService.java`
- `aiworks/todos/todo_20260620.md`

### 5.3 문서

- `aiworks/plans/task_m100_44.md`
- `aiworks/plans/task_m100_44_impl.md`
- `aiworks/working/task_m100_44_stage1.md`
- `aiworks/working/task_m100_44_stage2.md`
- `aiworks/working/task_m100_44_stage3.md`
- `aiworks/working/task_m100_44_stage4.md`
- `aiworks/report/task_m100_44_report.md`

## 6. 커밋 상태

- Stage 2까지의 내용은 `local/task44` 브랜치에 `[m100/#44] Stage 2: AmCacheInvalidationService 인터페이스 및 무효화 실패 테스트 추가` 커밋으로 정리되어 있다.
- Stage 3/4 변경 사항은 작업지시자 지시에 따라 아직 커밋하지 않았다.

## 7. 잔여 위험 및 후속 검토사항

- `LocalDistCmCache.removeByPrefix`는 분산 캐시 키 열거가 불가능할 경우 로컬 캐시 기준으로만 제거한다. 클러스터 전체 무효화가 필요하다면 분산 캐시 그룹 제거나 이벤트 브로드캐스트 방식을 추가 검토해야 한다.
- `DefaultAmPermSubjectService.updateCondCount()`는 현재 무효화 처리를 하지 않는다. 퍼미션 대상 조건 변경 시 메뉴/퍼미션 캐시에 영향을 줄 수 있다면 별도 검토가 필요하다.
- 전체 `./gradlew compileJava`는 `now-corp-webmvc-server` 모듈의 사전 `caffeine` 의존성 문제로 실패한다. 본 작업과 무관하며, 해당 모듈 의존성은 별도로 점검해야 한다.

## 8. 결론

m100/#44의 1차 안정화 목표를 달성했다. 역할, 권한, 리소스, 퍼미션, 퍼미션 해시 변경 시 사용자별 권한 모델 캐시가 정상적으로 무효화되며, 단위 테스트로 검증되었다.
