# ISSUE-08 최종 결과 보고서

## 1. 요약

`orgYn=N` 사용자-그룹 관계 종료와 `OUT` 전환 시 관계 정리 규칙을 `HrGroupUserService` 공개 인터페이스 기준으로 구현했다.

## 2. 인수 조건 대응

### 종료와 삭제/무효화 의미 구분

| 상황 | 처리 | 의미 |
|---|---|---|
| 정상 소속을 끝냄 | `endTime` 변경, `useYn=Y` | 정상 이력 |
| 오입력/취소/미래 예약 취소 | `useYn=N`, `updateUser`, `updateTime`만 변경 | 무효 관계 |
| OUT 시 이미 시작된 관계 | `endTime=퇴사시각`, `useYn=Y` | 퇴사 전까지는 정상 이력 |
| OUT 시 미래 예약 관계 | `useYn=N`, `updateUser`, `updateTime`만 변경 | 실제 발생하지 않은 예약 취소 |

`remove(...)`는 일반 관계와 대표 부서 관계를 모두 허용하며, 대표 부서 관계는 무효화 후 대표 부서 변경/해제 이벤트를 발행한다.

- [x] 일반 종료는 `end_time`만 설정하고 `useYn=Y` 유지
- [x] `OUT` 시 이미 시작된 관계는 탈퇴/퇴사 시각으로 종료
- [x] `OUT` 시 이미 종료된 과거 관계는 변경하지 않음
- [x] `OUT` 시 미래 예약 관계는 `useYn=N`
- [x] 미래 예약 무효화 이력/이벤트 기록

## 3. 변경 파일

- `now-hr/now-hr-service/src/main/java/com/nowone/hr/service/HrGroupUserService.java`
- `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupUserService.java`
- `now-hr/now-hr-cmm/src/main/java/com/nowone/hr/cmm/dto/HrGroupUser.java`
- `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/event/HrGroupUserEventListener.java`
- `now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrGroupUserServiceTest.java`
- `now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/event/HrGroupUserEventListenerTest.java`

## 4. 검증

```bash
./gradlew :now-hr:now-hr-service-default:test --tests "DefaultHrGroupUserServiceTest" --tests "HrGroupUserEventListenerTest"
```

- 결과: 성공

```bash
./gradlew :now-hr:now-hr-service-default:test
```

- 결과: 실패
- 비고: 이번 변경 범위 밖 기존 테스트 실패 16건 확인

## 5. 리뷰

- @oracle 코드 리뷰 수행
- 필수 수정 사항 반영 완료
