# ISSUE-09 최종 결과 보고서

## 1. 요약

공통 `UserStatusType`을 기준으로 `HrUser` 상태 전환 정책을 중앙화했다. `useYn` 파생, `INIT` 허용 조건, `LEAVE`/`OUT` 전환 효과를 서비스 계층에서 검증 가능하게 구현했다.

## 2. 인수 조건 대응

- [x] `UserStatusType.valid → useYn` 파생 매핑 구현
- [x] `INIT`은 `EMPLOYEE/CONTRACTOR`에만 허용
- [x] `SYSTEM + INIT` 거부
- [x] `LEAVE`는 대표 부서와 그룹 관계 유지
- [x] `OUT`은 관계 정리 정책 호출

## 3. 변경 파일

- `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrUserService.java`
- `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/validator/HrUserValidator.java`
- `now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrUserServiceTest.java`
- `aiworks/todos/todo_20260701.md`
- `aiworks/plans/task_m100_9.md`
- `aiworks/plans/task_m100_9_impl.md`
- `aiworks/working/task_m100_9_stage1.md`

## 4. 검증

```bash
./gradlew :now-hr:now-hr-service-default:test --tests "DefaultHrUserServiceTest"
```

- 결과: 성공

```bash
./gradlew :now-hr:now-hr-service-default:test --tests "DefaultHrGroupUserServiceTest" --tests "HrGroupUserEventListenerTest"
```

- 결과: 성공

```bash
./gradlew :now-hr:now-hr-service-default:test
```

- 결과: 실패
- 비고: 이번 변경 범위 밖 기존 테스트 실패 10건 확인

## 5. 리뷰

- @oracle 코드 리뷰 수행
- 권고 사항 반영 완료
