# 그룹 삭제/비활성화 정책 구현 최종 보고서

## 1. 작업 식별

- 이슈: `aiworks/scratch/now-hr-domain-rules/issues/14-group-lifecycle-policy.md`
- 브랜치: `local/task14`
- 계획서: `aiworks/plans/task_m100_14.md`
- 구현 계획서: `aiworks/plans/task_m100_14_impl.md`

## 2. 완료 범위

다음 인수 조건을 서비스/정책 계층 공개 동작 기준으로 구현했다.

- 하위 DEPT가 있으면 DEPT 삭제 거부
- 현재 대표 부서로 사용 중인 DEPT 삭제/비활성화 거부
- 부모 DEPT 비활성화 시 하위 트리 대표 부서 사용 여부 검사
- 조건 충족 시 부모와 하위 DEPT 함께 비활성화
- 사용자 관계가 있는 VG 삭제 거부
- 사용자 관계가 있는 VG 비활성화 허용

## 3. 주요 변경

- `DefaultHrGroupLifecyclePolicyTest` 추가
- 그룹 생명주기 유효성 검사를 `HrGroupValidator`로 이관
- `DefaultHrGroupService`는 `remove`, `changeUseYn`에서 validator를 호출하고 저장/이벤트 흐름만 담당
- `HrGroupValidator`는 기존 repository의 `count(SearchParam)`, `list(SearchParam)` 계약으로 다음 정책을 검증
  - 하위 DEPT 존재 여부
  - 현재 대표 부서 사용 여부
  - 하위 트리 대표 부서 사용 여부
  - VG 사용자 관계 존재 여부
- JPA/REST adapter 공개 계약 확장 없이 기존 repository 추상화 유지

## 4. 검증 결과

### 대상 테스트

```bash
./gradlew :now-hr:now-hr-service-default:test --tests "com.nowone.hr.service.impl.DefaultHrGroupLifecyclePolicyTest"
```

- 결과: 성공

### Adapter 컴파일

```bash
./gradlew :now-hr:now-hr-persistence-jpa:compileJava :now-hr:now-hr-persistence-rest:compileJava :now-hr:now-hr-persistence-rest-controller:compileJava
```

- 결과: 성공

### 모듈 전체 테스트

```bash
./gradlew :now-hr:now-hr-service-default:test
```

- 결과: 실패 13건
- 기존 실패로 분류:
  - `DefaultHrUserMetaServiceTest` 8건
  - `DefaultHrUserServiceTest` 5건

### Validator 이관 후 추가 확인

```bash
./gradlew :now-hr:now-hr-service-default:test --tests "com.nowone.hr.service.impl.DefaultHrGroupLifecyclePolicyTest" --tests "com.nowone.hr.service.impl.DefaultHrGroupServiceTest"
```

- 결과: 성공

## 5. 산출물

- `aiworks/working/task_m100_14_stage1.md`
- `aiworks/working/task_m100_14_stage2.md`
- `aiworks/working/task_m100_14_stage3.md`
- `aiworks/working/task_m100_14_stage4.md`
- `aiworks/working/task_m100_14_stage5.md`
- `aiworks/report/task_m100_14_report.md`

## 6. graphify

코드 변경 후 `graphify update .`를 실행했다.

## 7. 승인 요청

최종 결과 보고서 승인 후 커밋 및 후속 절차를 진행한다.
