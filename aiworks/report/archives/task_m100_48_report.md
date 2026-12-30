# 최종 결과 보고서: now-am 역할·그룹·사용자 기반 캐시 정밀 무효화

| 항목 | 내용 |
|---|---|
| 이슈 | #48 |
| 마일스톤 | V1.0.0 (m100) |
| 대상 도메인 | now-am |
| 완료일 | 2026-06-23 |
| 작성자 | AI Assistant |
| 수행 계획서 | aiworks/plans/task_m100_48.md |
| 구현 계획서 | aiworks/plans/task_m100_48_impl.md |

## 1. 작업 개요

now-am 도메인에서 역할·그룹·사용자 축의 변경이 발생할 때, 전체 캐시 삭제 대신 영향을 받는 사용자만 대상으로 한 정밀 캐시 무효화를 구현하였다.

## 2. 구현 내용

### 2.1 캐시 무효화 서비스 확장

**변경 파일:**
- `now-am/now-am-service/src/main/java/com/nowone/am/service/AmCacheInvalidationService.java`
- `now-am/now-am-service-default/src/main/java/com/nowone/am/service/impl/DefaultAmCacheInvalidationService.java`

**내용:**
- `AmCacheInvalidationService` 인터페이스에 사용자 OID 목록 기반 캐시 삭제 메서드 추가
  - `invalidateRoleListCacheByUserOids(List<String>)`
  - `invalidatePermListCacheByUserOids(List<String>)`
  - `invalidateMenuListCacheByUserOids(List<String>)`
  - `invalidateAllAuthorityCachesByUserOids(List<String>)`
- `DefaultAmCacheInvalidationService`에서 `CmCache.remove(key)`를 이용하여 개별 캐시 키 삭제 구현
- null/empty 입력 시 아무것도 하지 않는 방어 로직 포함

### 2.2 영향 사용자 역산 Service 메서드 추가

**변경 파일:**
- `now-am/now-am-service/src/main/java/com/nowone/am/service/AmRoleSubjectService.java`
- `now-am/now-am-service-default/src/main/java/com/nowone/am/service/impl/DefaultAmRoleSubjectService.java`

**내용:**
- `AmRoleSubjectService`에 `listUserOidsByRoleOid(String)` 및 `listUserOidsByGroupOid(String)` 메서드 추가
- `DefaultAmRoleSubjectService`에서 `SearchParam`을 이용하여 구현:
  - `listUserOidsByRoleOid`: 
    - `SearchParam`으로 `subjectType=USER`, `roleOid`, `useYn=Y` 조건으로 직접 할당 사용자 조회
    - `SearchParam`으로 `subjectType=GROUP`, `roleOid`, `useYn=Y` 조건으로 그룹 할당 조회
    - 그룹에 대해 `HrGroupUserService.list(SearchParam)`로 소속 사용자 조회
  - `listUserOidsByGroupOid`:
    - `HrGroupUserService.list(SearchParam)`로 `groupOid`, `useYn=Y` 조건으로 소속 사용자 조회
- 중복 제거는 `Set`을 이용

### 2.3 이벤트 리스너 수정

**변경 파일:**
- `now-am/now-am-service-default/src/main/java/com/nowone/am/service/event/AmRoleSbujectEventListener.java`
- `now-am/now-am-service-default/src/main/java/com/nowone/am/service/event/AmRolePermEventListener.java`
- `now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/spring/config/EventListenerConfig.java`

**내용:**

#### `AmRoleSbujectEventListener`
- `AmRoleSubjectService` 의존성 주입 (Repository 대신 Service 사용)
- 사용자 역할 변경(subjectType=USER): 해당 사용자 캐시만 삭제
- 그룹 역할 변경(subjectType=GROUP): `amRoleSubjectService.listUserOidsByGroupOid(subjectOid)`로 그룹 소속 사용자 캐시 삭제
- 삭제 대상: ROLE_LIST_, PERM_LIST_, MENU_LIST_
- 역산 실패 시 전체 삭제 fallback

#### `AmRolePermEventListener`
- `AmRoleSubjectService` 의존성 주입 (Repository 대신 Service 사용)
- 역할 권한 변경: `amRoleSubjectService.listUserOidsByRoleOid(roleOid)`로 해당 역할 보유 사용자(직접+그룹 간접) 캐시 삭제
- 삭제 대상: PERM_LIST_, MENU_LIST_
- 역산 실패 시 전체 삭제 fallback

#### `EventListenerConfig`
- `AmRoleSubjectService` 빈을 이벤트 리스너에 주입하도록 설정 수정

### 2.4 단위 테스트

**신규 파일:**
- `now-am/now-am-service-default/src/test/java/com/nowone/am/service/impl/DefaultAmCacheInvalidationServiceTest.java`
- `now-am/now-am-service-default/src/test/java/com/nowone/am/service/event/AmRoleSbujectEventListenerTest.java`
- `now-am/now-am-service-default/src/test/java/com/nowone/am/service/event/AmRolePermEventListenerTest.java`

**내용:**
- `DefaultAmCacheInvalidationServiceTest`: 사용자 OID 기반 개별 캐시 삭제 검증
- `AmRoleSbujectEventListenerTest`:
  - USER 타입 이벤트: 특정 사용자 캐시만 삭제
  - GROUP 타입 이벤트: 그룹 소속 사용자 캐시 삭제
  - 예외 발생 시 fallback 동작 검증
  - null DTO 시 fallback 동작 검증
- `AmRolePermEventListenerTest`:
  - 역할 권한 변경: 해당 역할 보유 사용자 캐시 삭제
  - 예외 발생 시 fallback 동작 검증
  - null DTO / empty 결과 시 fallback 동작 검증

## 3. 빌드 결과

```
./gradlew :now-am:now-am-service-default:build -x test
BUILD SUCCESSFUL
```

신규 테스트 18개 모두 통과:
```
./gradlew :now-am:now-am-service-default:test --tests "...DefaultAmCacheInvalidationServiceTest" --tests "...AmRoleSbujectEventListenerTest" --tests "...AmRolePermEventListenerTest"
BUILD SUCCESSFUL
```

## 4. 검증 시나리오

| 시나리오 | 결과 |
|---|---|
| 특정 사용자 역할 변경 | 해당 사용자 캐시만 삭제 (PASS) |
| 특정 그룹 역할 변경 | 그룹 소속 사용자 캐시만 삭제 (PASS) |
| 특정 역할 권한 변경 | 해당 역할 보유 사용자 캐시만 삭제 (PASS) |
| 역산 실패 | 전체 삭제 fallback으로 정확성 보장 (PASS) |
| null/empty 입력 | 안전하게 처리, fallback 또는 no-op (PASS) |

## 5. 변경 파일 목록

| 파일 | 변경 유형 |
|---|---|
| `AmCacheInvalidationService.java` | 수정 (메서드 추가) |
| `DefaultAmCacheInvalidationService.java` | 수정 (구현 추가) |
| `AmRoleSubjectService.java` | 수정 (메서드 추가) |
| `DefaultAmRoleSubjectService.java` | 수정 (SearchParam 기반 역산 구현) |
| `AmRoleSbujectEventListener.java` | 수정 (정밀 무효화 로직, Service 사용) |
| `AmRolePermEventListener.java` | 수정 (정밀 무효화 로직, Service 사용) |
| `EventListenerConfig.java` | 수정 (Service 빈 주입) |
| `AmRoleSubjectJPAdapterRepository.java` | 수정 (불필요한 의존성 제거) |
| `DefaultAmCacheInvalidationServiceTest.java` | 신규 |
| `AmRoleSbujectEventListenerTest.java` | 신규 |
| `AmRolePermEventListenerTest.java` | 신규 |

## 6. 리스크 및 대응

| 리스크 | 대응 상태 |
|---|---|
| 영향 사용자 역산 누락 | Fallback으로 전체 삭제 보장. 테스트로 검증 완료. |
| Service 계층 추가 호출 오버헤드 | SearchParam은 인덱스 활용. 실제 운영에서 모니터링 권장. |
| 이벤트 DTO null | null 체크 및 fallback 처리 완료. |

## 7. 후속 작업

- `am_issue_11.md`에서 캐시 회귀 테스트 포함 예정
- 운영 환경에서 정밀 삭제 범위 모니터링 권장

---

**승인 요청**: 본 최종 결과 보고서를 검토하시고 승인해 주시면 `local/task48` 브랜치를 `local/devel`에 merge하겠습니다.
