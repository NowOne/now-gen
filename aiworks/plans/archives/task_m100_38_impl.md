# 캐시에서 부서 정보 목록 조회 시 meta 데이터 포함 구현 계획서

## 1. 작업 개요

- 이슈: #38
- 제목: 캐시에서 부서 정보 목록 가져올시 meta 데이터 함께 가져오기
- 마일스톤: m100
- 작업 브랜치: `local/task38`
- 수행계획서: `aiworks/plans/task_m100_38.md`
- 기준 todo: `aiworks/todos/todo_20260617.md`
- 대상 프로젝트: `now-hr`

## 2. 구현 목표

부서 정보 목록을 inter-service 캐시 경로에서 조회할 때 `HrGroup.DTO.metaList`가 함께 포함되도록 보강한다. 구현은 #37에서 정리된 부서/가상그룹 목록 캐시 키와 무효화 흐름을 유지하고, 기존 사용자 정보 캐시의 메타 결합 패턴을 참고해 최소 변경으로 진행한다.

## 3. 구현 대상 파일

### 3.1 주요 수정 후보

- `now-hr/now-hr-inter-default/src/main/java/com/nowone/hr/inter/impl/DefaultHrGroupInterService.java`
  - 부서 목록 `listDept()` 캐시 miss 시 메타 데이터를 포함한 DTO 목록을 생성한다.
  - 필요 시 내부 보조 메서드로 메타 결합 로직을 분리한다.
  - 가상그룹 `listVuGroup()` 적용 여부는 Stage 1에서 확정한다.

### 3.2 확인 대상 파일

- `now-hr/now-hr-inter/src/main/java/com/nowone/hr/inter/HrGroupInterService.java`
  - 외부 계약 변경이 필요 없는지 확인한다.
- `now-hr/now-hr-cmm/src/main/java/com/nowone/hr/cmm/dto/HrGroup.java`
  - `metaList` 필드와 builder 사용 방식을 확인한다.
- `now-hr/now-hr-service/src/main/java/com/nowone/hr/service/HrGroupMetaService.java`
  - 부서별 메타 조회 메서드와 인자 타입을 확인한다.
- `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupMetaService.java`
  - 메타 조회 구현 및 일괄 조회 가능 여부를 확인한다.
- `now-hr/now-hr-inter-default/src/main/java/com/nowone/hr/inter/impl/DefaultHrUserInfoInterService.java`
  - 캐시 저장 전 메타 결합 패턴을 참고한다.
- `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/event/HrGroupEventListener.java`
  - #37 캐시 무효화 흐름이 메타 포함 캐시에도 유효한지 확인한다.

### 3.3 테스트 및 빌드 후보

- `now-hr/now-hr-inter-default/build.gradle`
  - inter-default 모듈 테스트 환경과 의존성을 확인한다.
- `now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrUserServiceTest.java`
  - 메타 결합 테스트 패턴 참고용이다.
- `now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrGroupServiceTest.java`
  - 그룹 서비스 테스트 작성 스타일 참고용이다.

## 4. 단계별 구현 계획

### Stage 1. 현재 구조 및 적용 범위 확정

#### 목표

부서 목록 캐시 조회 흐름, DTO builder 패턴, 메타 조회 API를 확인해 실제 수정 범위를 확정한다.

#### 작업 내용

1. `DefaultHrGroupInterService.listDept()`의 캐시 hit/miss 흐름과 캐시 키를 확인한다.
2. `HrGroup.DTO`의 `metaList` 필드 생성자, getter, builder 사용 방식을 확인한다.
3. `HrGroupMetaService`에서 부서 OID 기준 메타 조회가 가능한 메서드를 확인한다.
4. `DefaultHrUserInfoInterService`의 메타 포함 캐시 저장 패턴을 비교한다.
5. #38 범위를 부서 목록에 한정할지, 동일한 그룹 구조인 `listVuGroup()`에도 적용할지 결정 근거를 문서화한다.

#### 완료 기준

- 수정 대상 파일과 메서드가 확정된다.
- 외부 인터페이스 및 DTO 계약 변경 필요 여부가 확인된다.
- Stage 1 완료 보고서가 작성된다.

#### 단계 완료 보고서

- `aiworks/working/task_m100_38_stage1.md`

### Stage 2. 부서 목록 캐시 응답에 metaList 결합

#### 목표

캐시에 저장되거나 캐시에서 반환되는 부서 목록 DTO에 부서별 메타 데이터가 포함되도록 구현한다.

#### 작업 내용

1. `DefaultHrGroupInterService`에 `HrGroupMetaService` 의존성 주입이 필요한지 확인하고 적용한다.
2. 캐시 miss 후 원본 부서 목록을 조회한 뒤 각 `HrGroup.DTO`에 `metaList`를 결합한다.
3. DTO 불변성 또는 builder 패턴에 맞춰 기존 필드 손실 없이 메타 포함 DTO를 생성한다.
4. 메타 포함 DTO 목록을 기존 캐시 키(`HR_DEPT_LIST_ALL`)에 저장한다.
5. Stage 1에서 `listVuGroup()` 적용이 필요하다고 확정되면 동일 패턴을 `HR_VUGROUP_LIST_ALL` 경로에도 적용한다.
6. 캐시 hit 경로는 기존 캐시 반환 방식을 유지하되, 저장된 값이 메타 포함 DTO임을 보장한다.

#### 완료 기준

- `listDept()` 결과의 각 부서 DTO에 가능한 경우 `metaList`가 포함된다.
- 기존 캐시 키와 캐시 저장/조회 방식은 유지된다.
- GraphQL 스키마, DB 스키마, 외부 인터페이스 계약은 변경하지 않는다.
- Stage 2 완료 보고서가 작성된다.

#### 단계 완료 보고서

- `aiworks/working/task_m100_38_stage2.md`

### Stage 3. 테스트 보강 및 회귀 확인

#### 목표

부서 목록 캐시 경로에서 메타 데이터가 포함되는지 검증하고, 기존 조회 동작이 깨지지 않았는지 확인한다.

#### 작업 내용

1. inter-default 모듈에 테스트 작성 가능 여부와 기존 테스트 설정을 확인한다.
2. `listDept()` 캐시 miss 시 부서 목록과 메타 목록이 결합되는 테스트를 추가하거나 보강한다.
3. 캐시 hit 시 저장된 메타 포함 DTO가 반환되는지 검증한다.
4. `listVuGroup()`을 Stage 2에서 적용한 경우 동일한 테스트를 추가한다.
5. 테스트 추가가 모듈 구조상 어려운 경우, 서비스 단위 테스트 또는 문서화된 수동 검증으로 대체 가능한지 근거를 남긴다.

#### 완료 기준

- 메타 포함 부서 목록 조회 동작을 검증하는 테스트 또는 검증 근거가 확보된다.
- 기존 테스트가 실패하지 않는다.
- Stage 3 완료 보고서가 작성된다.

#### 단계 완료 보고서

- `aiworks/working/task_m100_38_stage3.md`

### Stage 4. 검증 및 최종 문서화

#### 목표

수정 파일의 정적 진단, 관련 모듈 빌드, todo 및 결과 문서 정리를 완료한다.

#### 작업 내용

1. 수정된 Java 파일에 대해 `lsp_diagnostics`를 실행한다.
2. 관련 Gradle 빌드를 실행한다.
   - 우선 대상: `./gradlew :now-hr:now-hr-inter-default:build`
   - 필요 시 추가: `./gradlew :now-hr:now-hr-service-default:build`
3. 소스 수정 후 `graphify update .`를 실행해 지식 그래프를 갱신한다.
4. 단계별 완료 보고서를 작성한다.
5. 최종 결과 보고서를 `aiworks/report/task_m100_38_report.md`에 작성한다.
6. 최종 승인 단계에서 `aiworks/todos/todo_20260617.md`의 #38 상태를 갱신한다.

#### 완료 기준

- LSP diagnostics에 신규 오류가 없다.
- 관련 Gradle 빌드가 성공한다.
- `aiworks/report/task_m100_38_report.md`가 작성된다.
- todo 상태 갱신 여부가 최종 보고서에 명시된다.

#### 단계 완료 보고서

- `aiworks/working/task_m100_38_stage4.md`
- `aiworks/report/task_m100_38_report.md`

## 5. 구현 제외 범위

- GraphQL 스키마를 변경하지 않는다.
- DB 테이블, 컬럼, 인덱스를 추가하거나 변경하지 않는다.
- `HrGroup.DTO`의 공개 필드 구조를 변경하지 않는다.
- #37에서 구현한 캐시 무효화 키와 이벤트 리스너 정책을 전면 재설계하지 않는다.
- WebUI JavaScript, Thymeleaf 템플릿, 화면 레이아웃을 변경하지 않는다.
- 부서 메타 데이터의 등록/수정/삭제 기능을 새로 구현하지 않는다.

## 6. 검증 계획

1. `lsp_diagnostics`로 수정 Java 파일 오류 확인
2. 관련 테스트 실행
   - `./gradlew :now-hr:now-hr-inter-default:test`
   - 필요 시 `./gradlew :now-hr:now-hr-service-default:test`
3. 관련 빌드 실행
   - `./gradlew :now-hr:now-hr-inter-default:build`
   - 필요 시 `./gradlew :now-hr:now-hr-service-default:build`
4. `graphify update .` 실행
5. `git status --short --branch`로 의도한 파일만 변경되었는지 확인

## 7. 롤백 계획

- 문제가 발생하면 `DefaultHrGroupInterService`의 메타 결합 및 의존성 주입 변경을 되돌린다.
- 캐시 키, 이벤트 리스너, DB/GraphQL 계약은 변경하지 않는 계획이므로 롤백 범위를 inter-default 모듈 중심으로 제한한다.
- 테스트 파일을 추가한 경우 관련 테스트 변경도 함께 되돌린다.

## 8. 승인 요청

위 4단계 구현 계획으로 진행해도 되는지 승인 요청한다. 승인 후 Stage 1부터 순서대로 진행하고, 각 단계 완료 후 `aiworks/working/task_m100_38_stage{N}.md` 보고서를 작성한 뒤 다음 단계 승인 요청에서 멈춘다.
