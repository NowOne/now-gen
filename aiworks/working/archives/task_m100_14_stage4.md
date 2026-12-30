# 그룹 삭제/비활성화 정책 구현 Stage 4 완료 보고서

## 1. 단계 정보

- 이슈: `aiworks/scratch/now-hr-domain-rules/issues/14-group-lifecycle-policy.md`
- 계획서: `aiworks/plans/task_m100_14.md`
- 구현 계획서: `aiworks/plans/task_m100_14_impl.md`
- 브랜치: `local/task14`
- Stage: 4
- 목표: 조건 충족 시 부모와 하위 DEPT 함께 비활성화

## 2. 테스트 작성

### 작성 테스트

- 파일: `now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrGroupLifecyclePolicyTest.java`
- 테스트: `changeUseYn_shouldDisableDeptTreeWhenNoRepresentativeDeptExists`

### 검증 내용

- 대상 부모 DEPT가 활성 상태이다.
- 부모 DEPT 자체와 하위 트리에 현재 대표 부서 사용이 없다.
- `HrGroupService.changeUseYn("dept-parent", "N")` 호출 시 `repository.changeSelfAndChildrenUseYn("dept-parent", "N")`가 호출된다.
- 반환 DTO의 `useYn`은 `N`이다.
- `HrGroup.Event.USE_YN_CHANGE` 이벤트가 발행된다.

## 3. 실행 결과

### 확인 명령

```bash
./gradlew :now-hr:now-hr-service-default:test --tests "com.nowone.hr.service.impl.DefaultHrGroupLifecyclePolicyTest"
```

### 결과

- 결과: 성공
- 신규 Stage 4 테스트는 추가 즉시 통과했다.
- 사유: 기존 `changeUseYn(..., "N")`의 `changeSelfAndChildrenUseYn` 흐름과 Stage 2/3에서 추가한 대표 부서 사용 검증이 결합되어 이미 인수 조건을 만족했다.

## 4. Green / Refactor

- Stage 4에서는 프로덕션 코드 변경이 필요하지 않았다.
- 이미 존재하던 비활성화 명령 경계를 새 테스트로 고정했다.
- 테스트는 구현 세부가 아니라 공개 서비스 호출 결과, repository에 전달된 비활성화 명령, 이벤트 발행을 검증한다.

## 5. graphify 갱신

테스트 코드 변경 후 다음 명령으로 graphify AST 그래프를 갱신했다.

```bash
graphify update .
```

## 6. 변경 파일

- `now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrGroupLifecyclePolicyTest.java`
- `aiworks/working/task_m100_14_stage4.md`
- `graphify-out/graph.json`
- `graphify-out/GRAPH_REPORT.md`

## 7. 다음 단계

Stage 5에서 VG 사용자 관계 정책을 Red-Green-Refactor로 진행한다.

- 사용자 관계가 있는 VG 삭제 거부
- 사용자 관계가 있는 VG 비활성화 허용

## 8. 승인 요청

Stage 4 완료 내용을 승인받은 후 Stage 5를 진행한다.
