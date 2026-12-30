# 구현 계획서: now-am 리소스·permHash·메뉴 기반 캐시 정밀 무효화

| 항목 | 내용 |
|---|---|
| 이슈 | #49 |
| 마일스톤 | V1.0.0 (m100) |
| 대상 도메인 | now-am |
| 작성일 | 2026-06-24 |
| 작성자 | AI Assistant |

---

## 단계 1: 영향 사용자 역산 쿼리 및 Repository 메서드 추가

**목표**: 리소스·퍼미션 해시 변경 시 영향을 받는 사용자 목록을 역산할 수 있는 쿼리 계층을 구축한다.

**작업 내용**:
- `AmPermRepository` 인터페이스에 `List<String> listUserByPermOids(List<String> permOids)` 메서드 추가
- `AmPermJPAdapterRepository`에 상응하는 JPA 쿼리 구현 (역할-주체 → 사용자 역산)

**검증 기준**:
- 새로 추가된 Repository 메서드가 정상적으로 컴파일되고, 관련 JPA 엔티티와 매핑된다.

---

## 단계 2: 정밀 무효화 헬퍼 서비스 구현

**목표**: 이벤트 리스너에서 재사용할 수 있는 영향 사용자 역산 및 정밀 캐시 삭제 로직을 서비스 레이어에 구현한다.

**작업 내용**:
- `AmCacheInvalidationService` 인터페이스는 기존 `invalidateMenuListCacheByUserOids`를 활용하므로 변경 없음
- `DefaultAmCacheInvalidationService`에 `invalidateMenuListCacheByPermOids(List<String> permOids)` 헬퍼 메서드 추가: 퍼미션 목록 → 영향 사용자 역산 → 해당 사용자 메뉴 캐시 삭제
- `DefaultAmCacheInvalidationService`에 `invalidateMenuListCacheByPermHashOid(String permHashOid)` 헬퍼 메서드 추가: permHashOid → 연결 리소스 목록 → 각 리소스별 퍼미션 → 영향 사용자 합집Union → 메뉴 캐시 삭제
- 역산 과정에서 예외 발생 시 `invalidateMenuListCache()` (전체 삭제)로 fallback

**검증 기준**:
- 정밀 삭제 메서드가 정상 동작하고, 예외 발생 시 전체 삭제 fallback이 작동한다.

---

## 단계 3: AmResourceEventListener 정밀 무효화 구현

**목표**: 리소스(메뉴) 변경 발생 시 전체 삭제 대신 영향 사용자 대상 정밀 무효화를 수행한다.

**작업 내용**:
- `AmResourceEventListener.onEdited()` 수정: 리소스 타입이 메뉴(`resType`)인 경우, 해당 리소스의 `permHashOid`로 영향 사용자를 역산하여 `invalidateMenuListCacheByUserOids` 호출
- `AmResourceEventListener.onAdded()` 수정: 메뉴 리소스 추가 시, 해당 리소스의 `permHashOid`로 영향 사용자 역산 후 정밀 삭제
- `AmResourceEventListener.onRemoved()` 수정: 메뉴 리소스 삭제 시, 삭제 전 DTO의 `permHashOid`로 영향 사용자 역산 후 정밀 삭제
- `AmResourceEventListener.onPathChanged()`, `onUseChanged()` 수정: 부모 변경·사용여부 변경은 트리 전체에 영향을 줄 수 있으므로, 기존 전체 삭제를 유지하되 메뉴 타입인 경우에만 정밀 무효화 시도 (fallback 포함)
- 공개 메뉴(`permHashOid`가 비어있거나 특정 공개 조건) 변경 시 전체 캐시 삭제 fallback

**검증 기준**:
- 메뉴 리소스 수정/추가/삭제 이벤트 발생 시 정밀 무효화가 호출된다.
- 경로/사용여부 변경 시 전체 삭제 fallback이 유지된다.

---

## 단계 4: AmPermHashEventListener 정밀 무효화 구현

**목표**: 퍼미션 해시 변경 발생 시 연결 리소스 기반 정밀 무효화를 수행한다.

**작업 내용**:
- `AmPermHashEventListener.onEdited()` 수정: 퍼미션 해시 수정 시, 해당 `hashOid`를 사용하는 모든 리소스(메뉴)를 조회하고, 각 리소스별 영향 사용자를 합집합으로 계산하여 `invalidateMenuListCacheByUserOids` 호출
- `AmPermHashEventListener.onAdded()` 수정: 퍼미션 해시 추가는 기존 리소스와 연결되지 않으므로, 영향 사용자가 없음. 이벤트 기록만 수행하고 캐시 삭제는 하지 않음 (또는 최소 영향 범위 삭제)
- `AmPermHashEventListener.onRemoved()` 수정: 퍼미션 해시 삭제 시, 삭제 전 해당 `hashOid`를 사용하는 리소스 목록을 조회하여 영향 사용자 역산 후 정밀 삭제
- 역산 실패 시 `invalidateMenuListCache()` (전체 삭제)로 fallback

**검증 기준**:
- 퍼미션 해시 수정/삭제 이벤트 발생 시 연결 리소스 기반 정밀 무효화가 호출된다.
- 역산 실패 시 전체 삭제 fallback이 작동한다.

---

## 단계 5: 단위/통합 테스트 작성

**목표**: 정밀 무효화 로직의 정확성을 검증하는 테스트를 작성한다.

**작업 내용**:
- `DefaultAmCacheInvalidationServiceTest` 확장:
  - `invalidateMenuListCacheByPermOids` 성공 케이스
  - `invalidateMenuListCacheByPermHashOid` 성공 케이스
  - fallback 동작 케이스 (Mock 예외 발생)
- `AmResourceEventListenerTest` 확장:
  - 메뉴 리소스 수정 시 정밀 무효화 호출 검증
  - 공개 메뉴 변경 시 전체 삭제 fallback 검증
- `AmPermHashEventListenerTest` 확장:
  - 퍼미션 해시 수정 시 연결 리소스 기반 정밀 무효화 호출 검증
  - 역산 실패 시 전체 삭제 fallback 검증

**검증 기준**:
- 모든 신규 테스트가 통과한다.
- 기존 테스트가 깨지지 않는다.

---

## 단계 6: 빌드 검증 및 완료 보고서

**목표**: 전체 변경 사항이 컴파일되고 테스트를 통과하는지 최종 검증한다.

**작업 내용**:
- `./gradlew :now-am:build` 실행
- 관련 모듈 테스트 실행 및 결과 확인
- 단계별 완료 보고서(`task_m100_49_stage6.md`) 작성
- 최종 결과 보고서(`task_m100_49_report.md`) 작성

**검증 기준**:
- `./gradlew :now-am:build`가 성공적으로 완료된다 (Exit 0).
- 모든 테스트가 통과한다.

---

**승인 요청**: 본 구현 계획서를 검토하시고 승인 또는 수정 의견을 부탁드립니다. 승인 후 단계별 구현을 시작하겠습니다.
