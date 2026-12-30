# task_m100_10 구현 계획서

## 구현 원칙

- TDD Red → Green → Refactor 순서를 지킨다.
- 각 사이클은 하나의 인수 조건 또는 하나의 관찰 가능한 동작만 다룬다.
- 프로덕션 코드는 현재 실패 테스트를 통과시키는 최소 범위로 작성한다.

## Stage 1: 입사 확정 없는 ACTIVE 전환 차단

- Red: `edit` 경로로 `EMPLOYEE + INIT → ACTIVE` 전환 시 `CmException`이 발생하는 테스트를 추가한다.
- Green: 일반 수정 경로에서 해당 전환을 거부하는 최소 검사를 추가한다.
- Refactor: 전환 판정 로직을 읽기 쉬운 내부 메서드로 정리한다.

## Stage 2: 입사 확정 공개 인터페이스 추가와 후보 부서 검증

- Red: `confirmAdmission`에서 대표 부서 후보가 없으면 거부하는 테스트를 추가한다.
- Green: `HrUserService`/`DefaultHrUserService`에 입사 확정 인터페이스를 추가하고 후보 부서 탐색의 최소 구조를 만든다.
- Red/Green 반복: payload와 `PLANNED_DEPT`가 모두 있을 때 불일치하면 거부한다.

## Stage 3: 활성 DEPT 검증

- Red: 후보 부서가 없거나 비활성 또는 `VG`이면 거부하는 테스트를 하나씩 추가한다.
- Green: `HrGroupService`를 통해 후보 그룹을 조회하고 활성 `DEPT` 조건을 검증한다.

## Stage 4: 성공 경로 구현

- Red: 입사 확정 성공 시 사용자 상태가 `ACTIVE`가 되고 대표 부서 관계가 생성되는 테스트를 추가한다.
- Green: `HrGroupUserService`를 통해 `orgYn = Y` 대표 부서 관계를 생성한다.

## Stage 5: PLANNED_DEPT 정리 및 최종 검증

- Red: 성공 후 `PLANNED_DEPT`가 제거 또는 비활성화되는 테스트를 추가한다.
- Green: `HrUserMetaService`를 통해 기존 `PLANNED_DEPT`를 비활성화한다.
- Refactor: 중복 fixture와 전환 보조 메서드를 정리한다.
- 검증: 관련 모듈 테스트를 실행한다.

## 승인 요청

본 구현 계획서 승인 후 Stage 1 Red 테스트 작성과 실패 확인부터 진행한다.
