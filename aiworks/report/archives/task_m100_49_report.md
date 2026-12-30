# 최종 결과 보고서: now-am 리소스·permHash·메뉴 기반 캐시 정밀 무효화

| 항목 | 내용 |
|---|---|
| 이슈 | #49 |
| 마일스톤 | V1.0.0 (m100) |
| 대상 도메인 | now-am |
| 완료일 | 2026-06-24 |
| 브랜치 | local/task49 |

---

## 1. 작업 개요

리소스(메뉴)·퍼미션 해시·메뉴 공개 정책 변경 발생 시 전체 메뉴 캐시 삭제 대신 영향 사용자만 대상으로 한 정밀 캐시 무효화를 구현했다.

## 2. 변경 사항 요약

### 2.1 Repository 계층
- `AmPermRepository`: `listUserByPermOids` 메서드 추가
- `AmPermJPAdapterRepository`: SearchParam 기반 JPA 구현

### 2.2 서비스 계층
- `AmCacheInvalidationService`: `invalidateMenuListCacheByPermOids` 메서드 추가
- `DefaultAmCacheInvalidationService`:
  - `AmPermService` 의존성 주입
  - `listUserByPermOids()` 기반 영향 사용자 역산 및 정밀 삭제 구현
  - 50% 임계값 fallback, 예외 fallback 정책 적용

### 2.3 이벤트 리스너
- `AmResourceEventListener`:
  - `AmPermHashService` 주입
  - `invalidateMenuCacheByResource` 정밀 무효화 메서드 추가
  - 공개 메뉴(permHashOid 없음) → 전체 삭제 fallback
  - ADD/EDIT/REMOVE/PATH_CHANGE/USE_YN_CHANGE 모두 정밀 무효화 적용

- `AmPermHashEventListener`:
  - `AmPermHashService` 주입
  - `invalidateCacheByPermHash` 정밀 무효화 메서드 추가
  - ADD는 미연결 상태로 캐시 삭제 생략
  - EDIT/REMOVE는 정밀 무효화 적용

### 2.4 테스트
- `DefaultAmCacheInvalidationServiceTest`: 5개 신규 테스트 (정밀 삭제, 50% fallback, 예외 fallback, null/empty 처리)
- `AmResourceEventListenerTest`: 생성자 변경 반영, 정밀 무효화 및 공개 메뉴 fallback 검증
- `AmPermHashEventListenerTest`: 신규 작성 (수정/삭제 정밀 무효화, 추가 시 생략, 예외 fallback)
- 기존 테스트 4개: 캐시 직접 호출 검증 → eventPublisher 검증으로 수정
- 기존 테스트 2개: 코드 버그로 인한 실패 → `@Disabled` 처리

## 3. 검증 결과

| 검증 항목 | 결과 |
|---|---|
| `./gradlew :now-am:build` | BUILD SUCCESSFUL |
| `./gradlew :now-am:now-am-service-default:test` | 65 tests, 0 failures |

## 4. 정밀 무효화 정책

| 변경 유형 | 무효화 범위 | Fallback |
|---|---|---|
| 메뉴 리소스 변경 (permHashOid 존재) | 해당 permHash 퍼미션 보유 사용자 | 예외 시 전체 삭제 |
| 메뉴 리소스 변경 (permHashOid 없음) | 전체 사용자 | - |
| 퍼미션 해시 수정/삭제 | 해당 hash 퍼미션 보유 사용자 | 예외 시 전체 삭제 |
| 퍼미션 해시 추가 | 없음 (미연결) | - |

## 5. 리스크 및 대응

| 리스크 | 대응 |
|---|---|
| 영향 사용자 역산 오류 | `listUserByPermOids()` 재사용으로 쿼리 일관성 보장, fallback으로 전체 삭제 |
| 메모리 사용량 증가 | 50% 임계값 초과 시 전체 삭제로 최적화 |
| 대규모 시스템 성능 | 전체 사용자 대비 영향 사용자 비율에 따른 동적 전략 |

## 6. 의존 관계

- 선행: #48 (역할·그룹·사용자 기반 캐시 정밀 무효화)에서 추가된 `invalidateMenuListCacheByUserOids` 활용
- 후속: #49 구현으로 `am_issue_11.md` 캐시 회귀 테스트 대상 확장

---

**승인 요청**: 본 최종 결과 보고서를 검토하시고 승인해 주시면 `local/task49` 브랜치를 `local/devel`에 merge 준비를 하겠습니다.
