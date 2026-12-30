# 구현 계획서: now-am 역할·그룹·사용자 기반 캐시 정밀 무효화

| 항목 | 내용 |
|---|---|
| 이슈 | #48 |
| 마일스톤 | V1.0.0 (m100) |
| 대상 도메인 | now-am |
| 작성일 | 2026-06-23 |
| 작성자 | AI Assistant |
| 수행 계획서 | task_m100_48.md |

## 1. 목표

`AmRoleSbujectEventListener`와 `AmRolePermEventListener`에서 전체 캐시 삭제 대신, 변경이 영향을 미치는 사용자만 대상으로 한 정밀 캐시 무효화를 구현한다.

## 2. 설계 개요

### 2.1 캐시 키 구조

- `AM_ROLE_LIST:{userOid}`
- `AM_PERM_LIST:{userOid}`
- `AM_MENU_LIST:{userOid}`

`CmCache` 인터페이스는 `remove(String key)` 및 `removeByPrefix(String prefix)`를 지원하여 개별 키 삭제가 가능하다.

### 2.2 정밀 무효화 대상 매핑

| 이벤트 리스너 | 변경 유형 | 영향 사용자 역산 방법 | 삭제 대상 캐시 |
|---|---|---|---|
| `AmRoleSbujectEventListener` | 사용자 역할 변경 | `subjectType=USER` → `subjectOid`가 사용자 OID | ROLE_LIST_, PERM_LIST_, MENU_LIST_ |
| `AmRoleSbujectEventListener` | 그룹 역할 변경 | `subjectType=GROUP` → `subjectOid`로 그룹 소속 사용자 조회 | ROLE_LIST_, PERM_LIST_, MENU_LIST_ |
| `AmRolePermEventListener` | 역할 권한 변경 | `roleOid`로 해당 역할 보유 사용자(직접+그룹 간접) 조회 | PERM_LIST_, MENU_LIST_ |

### 2.3 Fallback 전략

역산 중 예외 발생 시 기존 전체 삭제 메서드로 fallback하여 정확성을 보장한다.

## 3. 단계별 구현

### 단계 1: 캐시 무효화 서비스 확장

**대상 파일:**
- `now-am/now-am-service/src/main/java/com/nowone/am/service/AmCacheInvalidationService.java`
- `now-am/now-am-service-default/src/main/java/com/nowone/am/service/impl/DefaultAmCacheInvalidationService.java`

**작업 내용:**
1. `AmCacheInvalidationService`에 다음 메서드 추가:
   - `void invalidateRoleListCacheByUserOids(List<String> userOids)`
   - `void invalidatePermListCacheByUserOids(List<String> userOids)`
   - `void invalidateMenuListCacheByUserOids(List<String> userOids)`
   - `void invalidateAllAuthorityCachesByUserOids(List<String> userOids)` (편의 메서드)
2. `DefaultAmCacheInvalidationService`에서 각 메서드를 구현:
   - `amRoleSolidCache.remove(cacheKey)` 형태로 개별 키 삭제
   - `removeByPrefix`는 사용하지 않음(특정 사용자만 대상)

### 단계 2: 영향 사용자 역산 Service 메서드 추가

**대상 파일:**
- `now-am/now-am-service/src/main/java/com/nowone/am/service/AmRoleSubjectService.java`
- `now-am/now-am-service-default/src/main/java/com/nowone/am/service/impl/DefaultAmRoleSubjectService.java`

**작업 내용:**
1. `AmRoleSubjectService`에 추가:
   ```java
   List<String> listUserOidsByRoleOid(String roleOid);
   List<String> listUserOidsByGroupOid(String groupOid);
   ```
2. `DefaultAmRoleSubjectService`에서 `SearchParam`을 이용하여 구현:
   - `listUserOidsByRoleOid`: 
     - `SearchParam`으로 `subjectType=USER`, `roleOid`, `useYn=Y` 조건으로 직접 할당 사용자 조회
     - `SearchParam`으로 `subjectType=GROUP`, `roleOid`, `useYn=Y` 조건으로 그룹 할당 조회
     - 그룹에 대해 `HrGroupUserService.list(SearchParam)`로 소속 사용자 조회
   - `listUserOidsByGroupOid`:
     - `HrGroupUserService.list(SearchParam)`로 `groupOid`, `useYn=Y` 조건으로 소속 사용자 조회
3. 중복 제거는 `Set`을 이용

### 단계 3: 이벤트 리스너 수정

**대상 파일:**
- `now-am/now-am-service-default/src/main/java/com/nowone/am/service/event/AmRoleSbujectEventListener.java`
- `now-am/now-am-service-default/src/main/java/com/nowone/am/service/event/AmRolePermEventListener.java`
- `now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/spring/config/EventListenerConfig.java`

**작업 내용:**

#### `AmRoleSbujectEventListener` 수정
1. `AmRoleSubjectService` 의존성 주입 (Repository 대신 Service 사용)
2. `invalidateCache()` 메서드 대체 또는 오버로드:
   - `onAdded`, `onEdited`, `onRemoved`에서 `event.getDto()`로부터 `subjectType`, `subjectOid` 추출
   - `subjectType == "USER"`: `affectedUserOids = [subjectOid]`
   - `subjectType == "GROUP"`: `amRoleSubjectService.listUserOidsByGroupOid(subjectOid)`로 사용자 OID 목록 조회
   - `amCacheInvalidationService.invalidateAllAuthorityCachesByUserOids(affectedUserOids)` 호출
   - 예외 발생 시 기존 `invalidateRoleListCache()` + `invalidatePermListCache()` + `invalidateMenuListCache()` fallback

#### `AmRolePermEventListener` 수정
1. `AmRoleSubjectService` 의존성 주입 (Repository 대신 Service 사용)
2. `invalidateCache()` 메서드 대체:
   - `event.getDto().getRoleOid()` 추출
   - `amRoleSubjectService.listUserOidsByRoleOid(roleOid)`로 영향 사용자 목록 조회 (직접+그룹 간접 할당 모두 포함)
   - `amCacheInvalidationService.invalidatePermListCacheByUserOids()` 및 `invalidateMenuListCacheByUserOids()` 호출
   - 예외 발생 시 기존 `invalidatePermListCache()` + `invalidateMenuListCache()` fallback

#### `EventListenerConfig` 수정
- `AmRoleSubjectService` 빈을 이벤트 리스너에 주입하도록 설정 수정

### 단계 4: 단위/통합 테스트

**대상:**
- `now-am/now-am-service-default/src/test/java/...`

**작업 내용:**
1. `DefaultAmCacheInvalidationService` 테스트: 사용자 OID 목록 기반 캐시 삭제 검증
2. `AmRoleSbujectEventListener` 테스트:
   - USER 타입 이벤트: 특정 사용자 캐시만 삭제
   - GROUP 타입 이벤트: 그룹 소속 사용자 캐시만 삭제
   - 예외 시 fallback 동작
3. `AmRolePermEventListener` 테스트:
   - 역할 권한 변경: 해당 역할 보유 사용자 캐시만 삭제
   - 예외 시 fallback 동작

## 4. 예상 변경 파일 목록

| 파일 | 변경 유형 | 설명 |
|---|---|---|
| `AmCacheInvalidationService.java` | 수정 | 인터페이스 메서드 추가 |
| `DefaultAmCacheInvalidationService.java` | 수정 | 사용자 기반 캐시 삭제 구현 |
| `AmRoleSubjectService.java` | 수정 | 사용자 역산 메서드 추가 |
| `DefaultAmRoleSubjectService.java` | 수정 | SearchParam 기반 사용자 역산 구현 |
| `AmRoleSbujectEventListener.java` | 수정 | 정밀 무효화 로직 추가 (Service 사용) |
| `AmRolePermEventListener.java` | 수정 | 정밀 무효화 로직 추가 (Service 사용) |
| `EventListenerConfig.java` | 수정 | Service 빈 주입 설정 |
| `AmCacheInvalidationServiceTest.java` | 신규 | 캐시 무효화 서비스 테스트 |
| `AmRoleSbujectEventListenerTest.java` | 신규 | 이벤트 리스너 테스트 |
| `AmRolePermEventListenerTest.java` | 신규 | 이벤트 리스너 테스트 |

## 5. 리스크 및 대응

| 리스크 | 대응 |
|---|---|
| 역산 쿼리 누락으로 이전 권한 잔존 | Fallback으로 전체 삭제 보장. 테스트에서 역산 범위 검증. |
| Service 계층 추가 호출로 인한 오버헤드 | SearchParam은 인덱스를 타도록 설계. 필요시 캐싱 고려. |
| 이벤트 DTO가 null인 경우 | null 체크 후 fallback으로 전체 삭제. |

## 6. 수용 기준

- [ ] 사용자 역할 변경 시 해당 사용자 캐시만 삭제
- [ ] 그룹 역할 변경 시 그룹 소속 사용자 캐시만 삭제
- [ ] 역할 권한 변경 시 해당 역할 보유 사용자 캐시만 삭제
- [ ] 역산 실패 시 전체 삭제 fallback 동작
- [ ] 단위 테스트 통과

---

**승인 요청**: 본 구현 계획서를 검토하시고 승인 또는 수정 의견을 부탁드립니다. 승인 후 단계별 구현을 시작하겠습니다.
