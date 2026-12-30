# ISSUE-08 단계 1 완료 보고서

## 1. 단계 범위

- 일반 `orgYn=N` 관계 종료 구현
- `OUT` 전환 시 일반 관계 정리 구현
- 미래 예약 관계 무효화 이벤트 및 이력 기록 구현
- TDD Red → Green → Refactor 절차 적용

### 종료와 삭제/무효화 의미 구분

| 상황 | 처리 | 의미 |
|---|---|---|
| 정상 소속을 끝냄 | `endTime` 변경, `useYn=Y` | 정상 이력 |
| 오입력/취소/미래 예약 취소 | `useYn=N`, `updateUser`, `updateTime`만 변경 | 무효 관계 |
| OUT 시 이미 시작된 관계 | `endTime=퇴사시각`, `useYn=Y` | 퇴사 전까지는 정상 이력 |
| OUT 시 미래 예약 관계 | `useYn=N`, `updateUser`, `updateTime`만 변경 | 실제 발생하지 않은 예약 취소 |

`remove(...)`는 일반 관계와 대표 부서 관계를 모두 허용한다. 대표 부서 관계인 경우 데이터 변경 범위는 삭제/무효화 규칙과 동일하게 유지하되, 대표 부서 변경/해제 이벤트를 발행한다.

## 2. 구현 내용

- `HrGroupUserService` 공개 인터페이스 추가
  - `terminateAdditionalGroupRelation(String groupUserOid, Long endTime, String actorUserOid)`
  - `remove(String oid, String updateUser)`
  - `cleanupForOut(String userOid, Long outTime, String updateUser)`
- `DefaultHrGroupUserService` 구현 추가
  - 일반 관계 종료 시 `endTime` 설정 및 `useYn=Y` 유지
  - 관계 삭제/무효화 시 기존 데이터는 유지하고 `useYn=N`, `updateUser`, `updateTime`만 변경
  - 대표 부서 관계 삭제/무효화 시 대표 부서 변경/해제 이벤트 발행
  - `OUT` 시 이미 시작된 관계를 `outTime`으로 종료
  - 이미 종료된 관계는 변경하지 않음
  - 미래 예약 관계는 `useYn=N`으로 무효화
  - 대표 부서 관계 또는 미존재 관계의 일반 종료 요청은 `CmException`으로 거부
- `HrGroupUser.Event.FUTURE_RESERVED_RELATION_INVALIDATED` 이벤트 타입 추가
- `HrGroupUserEventListener`에 미래 예약 무효화 이력 기록 추가
- 기존 대표 부서 추가 정규화 테스트 실패를 복구하기 위해 `orgYn=Y` 추가 시 `startTime=START_TIME` 정규화 적용

## 3. 테스트 결과

### Red 확인

- 일반 종료 메서드 부재 컴파일 실패 확인
- OUT 정리 메서드 부재 컴파일 실패 확인
- 미래 예약 무효화 미구현 테스트 실패 확인
- 미래 예약 무효화 이벤트 이력 미기록 테스트 실패 확인
- 대표 부서 관계 종료/미존재 관계 종료 가드 부재 테스트 실패 확인

### Green/Refactor 후 통과

```bash
./gradlew :now-hr:now-hr-service-default:test --tests "DefaultHrGroupUserServiceTest" --tests "HrGroupUserEventListenerTest"
```

- 결과: 성공

### 전체 모듈 테스트

```bash
./gradlew :now-hr:now-hr-service-default:test
```

- 결과: 실패
- 사유: `DefaultHrGroupServiceTest`, `DefaultHrUserMetaServiceTest`, `DefaultHrUserServiceTest` 등 이번 변경 범위 밖 기존 실패 16건 존재
- 이번 변경 대상 테스트는 통과 확인

## 4. 리뷰 반영

- @oracle 리뷰에서 지적된 필수 항목 반영
  - `terminateAdditionalGroupRelation`의 `orgYn=N` 가드 추가
  - `repository.get()` null 결과에 대한 `CmException` 처리 추가
- 빈 활성 일반 관계 목록 케이스 테스트 추가

## 5. 후속 권고

- `DefaultHrGroupServiceTest`, `DefaultHrUserMetaServiceTest`, `DefaultHrUserServiceTest` 기존 실패는 별도 이슈로 분리 권장
- 이벤트 이력의 `histBefore`/`histAfter` 상세 JSON은 감사 화면 요구사항 확정 시 보강 가능
