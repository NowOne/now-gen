# ISSUE-09 단계 1 완료 보고서

## 1. 단계 범위

- `UserStatusType.valid` 기반 `HrUser.useYn` 파생 구현
- `INIT` 허용 조건 구현
- `LEAVE` 전환 시 관계 유지 검증
- `OUT` 전환 시 관계 정리 정책 호출 구현
- TDD Red → Green → Refactor 절차 적용

## 2. 구현 내용

- `HrUserValidator` 수정
  - `division` 검증을 `UserDivisionType` 기준으로 수행
  - `userStatus` 검증을 `UserStatusType` 기준으로 수행
  - `SYSTEM + INIT` 조합 거부
- `DefaultHrUserService` 상태 정책 추가
  - `UserStatusType.valid`에서 `useYn` 파생
  - `ACTIVE`, `CHANGE_PW`는 `useYn=Y`
  - `INIT`, `REJECT`, `SLEEPER`, `LEAVE`, `OUT`은 `useYn=N`
  - `OUT` 전환 시 `HrGroupUserService.cleanupForOut(...)` 호출
  - `LEAVE` 전환은 대표 부서/그룹 관계를 유지하므로 정리 호출 없음
- `DefaultHrUserServiceTest`에 상태 정책 테스트 추가
  - `ACTIVE` 등록 시 `useYn=Y`
  - `LEAVE` 등록 시 `useYn=N`
  - `SYSTEM + INIT` 거부
  - `CONTRACTOR + INIT` 허용
  - `ACTIVE → LEAVE` 전환 시 관계 정리 미호출
  - `ACTIVE → OUT` 전환 시 관계 정리 호출
  - `OUT → OUT` 전환 시 관계 정리 재호출 방지

## 3. 테스트 결과

### Red 확인

- `useYn` 파생 미구현으로 테스트 실패 확인
- `SYSTEM + INIT` 검증 미구현으로 테스트 실패 확인
- `HrGroupUserService` 의존 생성자 부재로 OUT 전환 테스트 컴파일 실패 확인

### Green/Refactor 후 통과

```bash
./gradlew :now-hr:now-hr-service-default:test --tests "DefaultHrUserServiceTest"
./gradlew :now-hr:now-hr-service-default:test --tests "DefaultHrGroupUserServiceTest" --tests "HrGroupUserEventListenerTest"
```

- 결과: 성공

### 전체 모듈 테스트

```bash
./gradlew :now-hr:now-hr-service-default:test
```

- 결과: 실패
- 사유: `DefaultHrGroupServiceTest`, `DefaultHrUserMetaServiceTest` 등 이번 변경 범위 밖 기존 실패 10건 존재

## 4. 리뷰 반영

- @oracle 리뷰 반영
  - `UserStatusType.valueOf(...)` 방어 변환 추가
  - `CONTRACTOR + INIT` 허용 테스트 추가
  - `OUT → OUT` idempotency 테스트 추가

## 5. 후속 권고

- 전체 모듈 실패 10건은 group/meta 정책 검증 영역으로 별도 이슈 분리 권장
