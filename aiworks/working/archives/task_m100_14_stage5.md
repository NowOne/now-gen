# 그룹 삭제/비활성화 정책 구현 Stage 5 완료 보고서

## 1. 단계 정보

- 이슈: `aiworks/scratch/now-hr-domain-rules/issues/14-group-lifecycle-policy.md`
- 브랜치: `local/task14`
- Stage: 5
- 목표: 사용자 관계가 있는 VG 삭제 거부 및 비활성화 허용

## 2. Red 1: 사용자 관계가 있는 VG 삭제 거부

- 테스트: `remove_shouldRejectVgDeletionWhenGroupUserExists`
- 실패 확인: validator 이관 전에는 VG 삭제 시 사용자 관계 존재 여부를 검증하지 않아 예외가 발생하지 않음

## 3. Green 1

- `HrGroupValidator`에서 `groupType=VG`이고 사용자 관계가 있으면 `CmException("vgGroupUser", ...)`로 삭제 거부
- 검증은 `HrGroupUserRepository.count(SearchParam)` 기반으로 수행
- `DefaultHrGroupService.remove`는 validator 호출 후 저장/이벤트 흐름만 담당

## 4. 확인 2: 사용자 관계가 있는 VG 비활성화 허용

- 테스트: `changeUseYn_shouldAllowVgDisableWhenGroupUserExists`
- 검증 내용:
  - VG 비활성화는 사용자 관계 카운트를 검사하지 않는다.
  - `repository.changeSelfAndChildrenUseYn("vg-1", "N")`를 호출한다.
  - `HrGroup.Event.USE_YN_CHANGE` 이벤트를 발행한다.
- 결과: 성공

## 5. 검증

```bash
./gradlew :now-hr:now-hr-service-default:test --tests "com.nowone.hr.service.impl.DefaultHrGroupLifecyclePolicyTest"
```

- 결과: 성공

```bash
./gradlew :now-hr:now-hr-persistence-jpa:compileJava :now-hr:now-hr-persistence-rest:compileJava :now-hr:now-hr-persistence-rest-controller:compileJava
```

- 결과: 성공

```bash
./gradlew :now-hr:now-hr-service-default:test
```

- 결과: 실패 13건
- 분류: 기존 실패 재확인

```bash
./gradlew :now-hr:now-hr-service-default:test --tests "com.nowone.hr.service.impl.DefaultHrGroupLifecyclePolicyTest" --tests "com.nowone.hr.service.impl.DefaultHrGroupServiceTest"
```

- 결과: 성공

## 6. graphify 갱신

```bash
graphify update .
```

- 결과: 성공

## 7. 다음 단계

모든 Stage가 완료되었으므로 최종 보고서 작성 및 승인 요청 단계로 진행한다.
