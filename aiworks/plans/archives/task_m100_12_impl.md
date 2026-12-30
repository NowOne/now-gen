# task_m100_12 구현 계획서

## 1. 구현 전략

엄격한 TDD로 진행한다. 각 Stage는 하나의 관찰 가능한 동작을 대상으로 하며, `Red → Green → Refactor → 재검증 → 단계 보고서 작성 → 승인 요청` 순서를 따른다.

테스트는 `HrGroupUserService`의 public interface를 우선 사용하고, 내부 validator/private method/repository 구현 세부에 결합하지 않는다. `SYSTEM` 계정의 대표 부서 금지와 일반 부서 관계 허용은 기존 `orgYn=N` 기간 모델을 재사용한다.

## 2. 예상 변경 영역

- `now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrGroupUserServiceTest.java`
- `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupUserService.java`
- `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/validator/HrGroupUserValidator.java`
- 필요 시 `now-hr/now-hr-cmm/src/main/java/com/nowone/hr/cmm/constant/HrConst.java`
- 필요 시 `now-hr/now-hr-service/src/main/java/com/nowone/hr/service/HrGroupUserService.java`

변경은 대표 부서 검증과 일반 부서 기간 검증을 각각 읽기 쉬운 규칙으로 유지하되, 호출자가 `SYSTEM` 전용 예외를 여러 곳에서 중복 처리하지 않도록 한다.

## 3. Stage 계획

### Stage 1. SYSTEM 대표 부서 관계 생성 거부

- Red: `SYSTEM` 사용자가 `orgYn=Y` 대표 부서 관계를 생성하려 하면 `HrGroupUserService.add(dto)` 호출이 거부되는 테스트를 하나 작성한다.
- Green: `SYSTEM + orgYn=Y` 조합을 안정적인 도메인 오류로 거부하는 최소 구현을 적용한다.
- Refactor: 기존 대표 부서 검증에서 `SYSTEM` 금지 의도가 드러나도록 이름과 분기를 정리한다.
- 산출물: `aiworks/working/task_m100_12_stage1.md`

### Stage 2. SYSTEM 일반 DEPT 관계 생성 허용 및 기간 모델 적용

- Red: `SYSTEM` 사용자가 활성 `DEPT`에 `orgYn=N` 일반 관계로 가입하면 저장 요청이 생성되고, `startTime` 필수 및 `endTime` 기본값 정규화가 적용되는 테스트를 하나 작성한다.
- Green: 기존 `orgYn=N` 기간 정규화와 검증 경로에서 `SYSTEM` 일반 `DEPT` 관계가 차단되지 않도록 최소 구현한다.
- Refactor: `orgYn=N` 기간 모델 로직이 `SYSTEM` 전용 분기 없이 재사용되도록 정리한다.
- 산출물: `aiworks/working/task_m100_12_stage2.md`

### Stage 3. 기본 시스템 부서 관계 생성

- Red: `SYSTEM` 계정 생성 또는 부서 관계 생성 경로에서 부서가 명시되지 않은 경우 기본 시스템 부서에 `orgYn=N` 관계가 생성되어야 한다는 테스트를 하나 작성한다.
- Green: 현재 코드 구조에서 가장 작은 seam으로 기본 시스템 부서 값을 결정하고, 해당 부서에 일반 관계를 생성하는 최소 구현을 적용한다.
- Refactor: 기본 시스템 부서 결정 책임과 관계 생성 책임을 분리해 호출 interface를 단순하게 유지한다.
- 산출물: `aiworks/working/task_m100_12_stage3.md`

### Stage 4. 예외 활성 DEPT 지정 허용

- Red: 기본 시스템 부서가 아닌 다른 활성 `DEPT`를 명시한 경우에도 `SYSTEM + orgYn=N` 관계 생성이 성공하는 테스트를 하나 작성한다.
- Green: 활성 `DEPT` 지정은 허용하고, 대표 부서 또는 비부서 그룹으로 오해되지 않도록 최소 검증을 적용한다.
- Refactor: 기본 부서와 예외 지정 부서의 공통 생성 흐름을 정리한다.
- 산출물: `aiworks/working/task_m100_12_stage4.md`

### Stage 5. 최종 검증 및 보고

- 관련 단위 테스트와 가능하면 `:now-hr:now-hr-service-default:test`를 실행한다.
- 코드 변경이 있으면 `graphify update .`를 실행해 지식 그래프를 갱신한다.
- 오늘 할일과 최종 보고서를 갱신한다.
- 산출물: `aiworks/report/task_m100_12_report.md`

## 4. 단계별 승인 게이트

- 각 Stage 완료 후 단계별 완료 보고서를 작성하고 승인 요청한다.
- 승인 없이 다음 Stage로 진행하지 않는다.
- 최종 보고서 작성 후 승인 전 이슈 클로즈나 devel merge는 수행하지 않는다.

## 5. 리스크와 대응

- 기본 시스템 부서의 source of truth가 아직 명확하지 않을 수 있다. 기존 상수/설정/도메인 문서를 우선 확인하고, 불명확하면 최소 seam과 문서화 필요 항목으로 분리한다.
- `ISSUE-06` 기간 모델과 `ISSUE-09` 상태 전환 정책의 구현 결과에 의존한다. 기존 public interface 테스트를 재사용해 중복 구현을 피한다.
- 모듈 전체 테스트에 기존 실패가 있을 수 있다. 신규 테스트 결과와 기존 실패를 분리해 단계 보고서와 최종 보고서에 기록한다.
