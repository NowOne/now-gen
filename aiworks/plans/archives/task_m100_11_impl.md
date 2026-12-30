# task_m100_11 구현 계획서

## 1. 구현 전략

엄격한 TDD로 진행한다. 각 Stage는 하나의 관찰 가능한 동작을 대상으로 하며, `Red → Green → Refactor → 재검증 → 단계 보고서 작성 → 승인 요청` 순서를 따른다.

## 2. 예상 변경 영역

- `now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrUserStatusServiceTest.java`
- `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrUserStatusService.java`
- 필요 시 `now-hr/now-hr-service/src/main/java/com/nowone/hr/service/HrUserStatusService.java`
- 필요 시 `now-hr/now-hr-cmm/src/main/java/com/nowone/hr/cmm/constant/HrConst.java`

변경은 상태 전환 public interface를 깊은 모듈 seam으로 유지하고, 호출자가 재입사 세부 규칙을 여러 곳에 중복 구현하지 않도록 한다.

## 3. Stage 계획

### Stage 1. CONTRACTOR INIT 활성화 허용

- Red: `CONTRACTOR + INIT → ACTIVE`가 대표 부서 없이 성공해야 한다는 테스트를 하나 작성한다.
- Green: 대표 부서 필수 검증이 `CONTRACTOR`에는 적용되지 않도록 최소 구현한다.
- Refactor: `EMPLOYEE` 전용 대표 부서 검증과 `CONTRACTOR` 전환 규칙의 의도를 읽기 쉽게 정리한다.
- 산출물: `aiworks/working/task_m100_11_stage1.md`

### Stage 2. CONTRACTOR 추가 필수 조건 TBD 유지

- Red: `CONTRACTOR` 활성화 시 별도 추가 필드/메타가 없어도 성공해야 한다는 테스트를 하나 작성한다.
- Green: 추가 필수 조건을 도입하지 않는 최소 구현을 유지한다.
- Refactor: 테스트명과 주석에서 TBD 범위를 명확히 한다.
- 산출물: `aiworks/working/task_m100_11_stage2.md`

### Stage 3. OUT 사용자 재활성화 거부

- Red: 기존 `OUT` 사용자를 `ACTIVE`로 직접 전환하려는 호출이 거부되는 테스트를 하나 작성한다.
- Green: `OUT → ACTIVE` 직접 전환을 안정적인 도메인 오류로 거부한다.
- Refactor: 상태 전환 허용/거부 규칙을 읽기 쉬운 형태로 정리한다.
- 산출물: `aiworks/working/task_m100_11_stage3.md`

### Stage 4. 재입사는 새 HrUser 생성 경로로만 허용

- Red: 재입사 의도가 기존 `HrUser` 재활성화로 표현되면 거부되고, 새 `HrUser` 생성 경로를 사용해야 함을 검증하는 테스트를 하나 작성한다.
- Green: 기존 사용자 상태 전환 경로에서 재입사 재활성화를 허용하지 않도록 최소 구현한다.
- Refactor: 동일 인물 연결은 구현하지 않고 TBD로 남기는 범위를 문서화한다.
- 산출물: `aiworks/working/task_m100_11_stage4.md`

### Stage 5. 최종 검증 및 보고

- 관련 테스트와 가능하면 `:now-hr:now-hr-service-default:test`를 실행한다.
- `graphify update .`를 실행해 지식 그래프를 갱신한다.
- 오늘 할일과 최종 보고서를 갱신한다.
- 산출물: `aiworks/report/task_m100_11_report.md`

## 4. 단계별 승인 게이트

- 각 Stage 완료 후 단계별 완료 보고서를 작성하고 승인 요청한다.
- 승인 없이 다음 Stage로 진행하지 않는다.
- 최종 보고서 작성 후 승인 전 이슈 클로즈나 devel merge는 수행하지 않는다.

## 5. 리스크와 대응

- 기존 `ISSUE-10` 구현과 상태 전환 경계가 연결되어 있을 수 있다. 테스트는 기존 public service seam을 재사용한다.
- repository fake/mock이 구현 세부에 결합될 수 있으므로, 기존 테스트 fixture 패턴을 우선 따른다.
- 모듈 전체 테스트에 기존 실패가 있으면 신규 테스트 결과와 분리해 기록한다.
