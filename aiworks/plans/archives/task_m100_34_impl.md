# now-hr 프로젝트 미기능 구현, 오류, 리팩토링 구현 계획서

## 1. 작업 개요

- 이슈: #34
- 제목: now-hr 프로젝트 미기능 구현, 오류, 리팩토링
- 마일스톤: m100
- 작업 브랜치: `local/task34`
- 수행계획서: `aiworks/plans/task_m100_34.md`
- 기준 todo: `aiworks/todos/todo_20260618.md`
- 대상 프로젝트: `now-hr`
- GitHub Issue: https://github.com/NowOne/now-msa/issues/34

## 2. 구현 목표

`now-hr`의 사용자 정보, 부서 사용자, 가상그룹, 가상그룹 사용, 이벤트 리스너 흐름을 작은 세로 단위로 점검하고 필요한 보완만 수행한다. #34는 기능 추가·개선·성능 개선·오류 수정이 섞인 넓은 이슈이므로, 각 Stage는 수정 대상과 검증 기준을 먼저 확정한 뒤 승인된 범위 안에서만 구현한다.

이번 구현은 기존 #36, #37, #38에서 정리한 부서 사용자 `jobName`, 사용자/그룹 캐시 무효화, 그룹 메타 결합 흐름을 훼손하지 않는 것을 기본 전제로 한다.

## 3. 구현 대상 파일

### 3.1 주요 수정 후보

- `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrUserService.java`
  - 사용자 정보 조회·메타·부서 정보 결합 흐름 확인 및 필요 시 보완
- `now-hr/now-hr-inter-default/src/main/java/com/nowone/hr/inter/impl/DefaultHrUserInfoInterService.java`
  - 외부 도메인 사용자 정보 캐시 조회와 메타 결합 흐름 확인
- `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupUserService.java`
  - 부서 사용자 조회·코드명 결합·변경 이벤트 영향 확인
  - `//@TODO Code 어떻게 가져올지 고민` 처리 방향 확정
- `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupService.java`
  - 부서·가상그룹 트리, 가상그룹 사용 흐름, 이벤트 발행 흐름 확인
- `now-hr/now-hr-inter-default/src/main/java/com/nowone/hr/inter/impl/DefaultHrGroupInterService.java`
  - 부서·가상그룹 목록 캐시, 메타 포함 조회 흐름 확인
- `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/event/HrUserEventListener.java`
  - 사용자 변경 이후 캐시·이력 처리 영향 확인
- `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/event/HrUserMetaEventListener.java`
  - 사용자 메타 변경 이후 사용자 정보 캐시 무효화 확인
- `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/event/HrGroupEventListener.java`
  - 부서·가상그룹 변경 이후 목록 캐시 무효화 및 하위 경로 보정 확인
- `now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/spring/config/EventListenerConfig.java`
  - 이벤트 리스너 Bean 등록 누락 여부 확인

### 3.2 확인 대상 파일

- `now-hr/now-hr-cmm/src/main/java/com/nowone/hr/cmm/dto/HrUser.java`
  - 사용자 DTO 필드와 builder/toBuilder 사용 방식 확인
- `now-hr/now-hr-cmm/src/main/java/com/nowone/hr/cmm/dto/HrGroup.java`
  - 부서·가상그룹 DTO 필드와 `metaList` 사용 방식 확인
- `now-hr/now-hr-cmm/src/main/java/com/nowone/hr/cmm/dto/HrGroupUser.java`
  - 부서 사용자 DTO의 `jobName` 등 표시명 필드 확인
- `now-hr/now-hr-inter/src/main/java/com/nowone/hr/inter/HrUserInfoInterService.java`
  - 사용자 정보 외부 계약 변경 필요 여부 확인
- `now-hr/now-hr-inter/src/main/java/com/nowone/hr/inter/HrGroupInterService.java`
  - 부서·가상그룹 외부 계약 변경 필요 여부 확인
- `now-hr/now-hr-graphql-service-default/src/main/java/com/nowone/hr/graphql/service/impl/DefaultHrUserGqlService.java`
  - 사용자 표시명 결합 패턴 확인
- `now-hr/now-hr-graphql-service-default/src/main/java/com/nowone/hr/graphql/service/impl/DefaultHrGroupUserGqlService.java`
  - #36 부서 사용자 `jobName` 결합 패턴 확인
- `now-hr/now-hr-graphql-service-default/src/main/java/com/nowone/hr/graphql/service/impl/DefaultHrGroupGqlService.java`
  - 부서·가상그룹 GraphQL 서비스 패턴 확인

### 3.3 테스트 및 빌드 후보

- `now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrUserServiceTest.java`
  - 사용자 정보·메타 결합 테스트 참고 및 보강 후보
- `now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrGroupServiceTest.java`
  - 그룹 트리·이벤트 테스트 참고 및 보강 후보
- `now-hr/now-hr-inter-default/src/test/java/com/nowone/hr/inter/impl/DefaultHrGroupInterServiceTest.java`
  - 부서·가상그룹 inter-service 캐시 테스트 참고 및 보강 후보

## 4. 단계별 구현 계획

### Stage 1. 현재 구조 확정 및 회귀 기준 작성

#### 목표

사용자 정보, 부서 사용자, 가상그룹, 가상그룹 사용, 이벤트 리스너의 현재 구현 상태를 코드 변경 없이 확정하고 이후 Stage의 수정 범위를 좁힌다.

#### 작업 내용

1. 수행계획서의 후보 파일을 기준으로 현재 메서드와 이벤트 흐름을 확인한다.
2. `DefaultHrGroupUserService`의 `//@TODO Code 어떻게 가져올지 고민`이 실제 기능 결함인지, 이미 GraphQL 계층에서 처리된 표시명 결합 잔여 주석인지 확인한다.
3. `가상그룹 사용`이 기존 `HrGroupService`, `HrGroupInterService`, GraphQL 서비스 중 어느 경로에서 표현되는지 확인한다.
4. 이벤트 리스너 Bean 등록 현황을 `EventListenerConfig`에서 확인한다.
5. Stage 2~4에서 실제로 수정할 파일과 수정하지 않을 파일을 단계 완료 보고서에 확정한다.

#### 완료 기준

- #34의 구현 범위가 코드 파일과 메서드 단위로 좁혀진다.
- 수정 없이 종료할 항목과 보완이 필요한 항목이 구분된다.
- Stage 1 완료 보고서가 작성된다.

#### 단계 완료 보고서

- `aiworks/working/task_m100_34_stage1.md`

### Stage 2. 사용자 정보 흐름 보완

#### 목표

사용자 정보 조회 결과가 메타, 부서 정보, 표시명 결합, 캐시 무효화 측면에서 일관되게 동작하는지 확인하고 필요한 최소 보완을 수행한다.

#### 작업 내용

1. `DefaultHrUserService`와 `DefaultHrUserInfoInterService`의 사용자 DTO 조립 범위를 비교한다.
2. 사용자 메타 변경 시 `HrUserMetaEventListener`가 사용자 정보 캐시를 적절히 삭제하는지 확인한다.
3. 사용자 ID 변경, 사용자 삭제, 사용자 메타 변경 후 stale cache 가능성이 있으면 이벤트 리스너 또는 캐시 삭제 범위를 보완한다.
4. `DefaultHrUserGqlService`의 표시명 결합 방식과 service/inter-service 반환 DTO의 책임을 분리한다.
5. 필요 시 사용자 정보 관련 테스트를 추가하거나 기존 테스트를 보강한다.

#### 완료 기준

- 사용자 정보 조회·캐시·메타 결합 흐름의 책임이 명확해진다.
- 사용자 변경 또는 사용자 메타 변경 후 stale cache 가능성이 제거되거나 후속 범위로 명확히 분리된다.
- 기존 사용자 GraphQL 표시명 결합 흐름은 깨지지 않는다.
- Stage 2 완료 보고서가 작성된다.

#### 단계 완료 보고서

- `aiworks/working/task_m100_34_stage2.md`

### Stage 3. 부서 사용자 흐름 보완

#### 목표

부서 사용자 목록과 상세 조회에서 사용자·부서·직무 코드 정보가 일관되게 제공되는지 확인하고, 미구현 또는 중복 구현을 정리한다.

#### 작업 내용

1. `DefaultHrGroupUserService`의 조회 메서드와 `DefaultHrGroupUserGqlService`의 후처리 메서드를 비교한다.
2. `jobName` 결합이 GraphQL 계층에만 필요한 표시용 책임인지, service 계층에서도 필요한 도메인 책임인지 확정한다.
3. `//@TODO Code 어떻게 가져올지 고민` 주석의 처리 방식을 결정한다.
   - 실제 미구현이면 기존 ShareCode 또는 코드 조회 패턴을 활용해 구현한다.
   - 이미 처리된 잔여 주석이면 오해를 줄이는 방향으로 정리한다.
4. 부서 사용자 변경이 사용자 정보 캐시의 `deptList`에 영향을 주는지 확인한다.
5. 필요 시 부서 사용자 변경 이후 사용자 정보 캐시 무효화 또는 테스트를 보강한다.

#### 완료 기준

- 부서 사용자 조회 결과의 코드명 결합 책임이 명확해진다.
- #36에서 구현한 `jobName` 동작이 유지된다.
- 부서 사용자 변경 후 관련 캐시 정합성 문제가 없거나 후속 분리 항목으로 기록된다.
- Stage 3 완료 보고서가 작성된다.

#### 단계 완료 보고서

- `aiworks/working/task_m100_34_stage3.md`

### Stage 4. 가상그룹 및 이벤트 리스너 흐름 보완

#### 목표

가상그룹 목록·사용 흐름과 그룹 관련 이벤트 리스너의 캐시 무효화, 하위 path 보정, 런타임 Bean 등록이 일관되게 동작하도록 보완한다.

#### 작업 내용

1. `DefaultHrGroupService`에서 부서와 가상그룹을 구분하는 조건 및 이벤트 발행 시점을 확인한다.
2. `DefaultHrGroupInterService.listDept()`와 `listVuGroup()`의 캐시 키, 메타 결합, 캐시 무효화 연계를 확인한다.
3. `HrGroupEventListener`가 등록·수정·삭제·사용 여부 변경·상위 변경 이벤트 이후 필요한 캐시를 모두 삭제하는지 확인한다.
4. `가상그룹 사용`이 기존 API로 충분한지, 별도 보완이 필요한지 Stage 1 결과를 기준으로 구현한다.
5. `EventListenerConfig`에서 필요한 이벤트 리스너가 누락 없이 등록되는지 확인하고, 누락이 있으면 보완한다.
6. 필요 시 그룹 또는 inter-default 관련 테스트를 추가하거나 보강한다.

#### 완료 기준

- 부서와 가상그룹 목록 캐시 정합성이 유지된다.
- 그룹 변경 이벤트 이후 stale cache 가능성이 제거된다.
- 이벤트 리스너 Bean 등록 누락이 없음을 확인한다.
- GraphQL 스키마, DB 스키마, WebUI 변경 없이 완료된다.
- Stage 4 완료 보고서가 작성된다.

#### 단계 완료 보고서

- `aiworks/working/task_m100_34_stage4.md`

### Stage 5. 통합 검증 및 최종 문서화

#### 목표

수정 파일의 정적 진단, 관련 테스트, 관련 Gradle 빌드, 지식 그래프 갱신, 최종 보고서와 todo 정리를 완료한다.

#### 작업 내용

1. 수정된 Java 파일 전체에 대해 `lsp_diagnostics`를 실행한다.
2. 관련 테스트를 실행한다.
   - 우선 대상: `./gradlew :now-hr:now-hr-service-default:test`
   - 필요 시 추가: `./gradlew :now-hr:now-hr-inter-default:test`
3. 관련 Gradle 빌드를 실행한다.
   - 우선 대상: `./gradlew :now-hr:now-hr-service-default:build`
   - 필요 시 추가: `./gradlew :now-hr:now-hr-inter-default:build`
   - 이벤트 리스너 Bean 설정 변경 시 추가: `./gradlew :now-mvc-server:now-admin-mvc-server:build`
4. 소스 수정 후 `graphify update .`를 실행해 지식 그래프를 갱신한다.
5. 최종 단계 완료 보고서를 작성한다.
6. 최종 결과 보고서를 `aiworks/report/task_m100_34_report.md`에 작성한다.
7. 최종 승인 단계에서 `aiworks/todos/todo_20260618.md`의 #34 상태를 갱신한다.

#### 완료 기준

- LSP diagnostics에 신규 오류가 없다.
- 관련 테스트와 빌드가 성공하거나, 기존 외부 모듈 오류와 #34 변경 오류가 명확히 분리 기록된다.
- `aiworks/report/task_m100_34_report.md`가 작성된다.
- todo 상태 갱신 여부가 최종 보고서에 명시된다.

#### 단계 완료 보고서

- `aiworks/working/task_m100_34_stage5.md`
- `aiworks/report/task_m100_34_report.md`

## 5. 구현 제외 범위

- 승인 전 소스 코드를 수정하지 않는다.
- 신규 DB 테이블, 컬럼, 인덱스를 추가하거나 변경하지 않는다.
- GraphQL 스키마를 변경하지 않는다.
- WebUI JavaScript, Thymeleaf 템플릿, 화면 레이아웃을 변경하지 않는다.
- 권한·인증 정책을 변경하지 않는다.
- `now-hr`와 직접 관련 없는 도메인 또는 공통 모듈을 편의상 리팩토링하지 않는다.
- #36, #37, #38에서 완료한 `jobName`, 캐시 무효화, 그룹 메타 결합 동작을 되돌리지 않는다.

## 6. 검증 계획

1. `lsp_diagnostics`로 수정 Java 파일 오류 확인
2. 관련 테스트 실행
   - `./gradlew :now-hr:now-hr-service-default:test`
   - 필요 시 `./gradlew :now-hr:now-hr-inter-default:test`
3. 관련 빌드 실행
   - `./gradlew :now-hr:now-hr-service-default:build`
   - 필요 시 `./gradlew :now-hr:now-hr-inter-default:build`
   - 이벤트 리스너 Bean 설정 변경 시 `./gradlew :now-mvc-server:now-admin-mvc-server:build`
4. 소스 수정 후 `graphify update .` 실행
5. `git status --short --branch`로 의도한 파일만 변경되었는지 확인

## 7. 롤백 계획

- Stage별 변경 범위를 작게 유지하고, 문제가 발생하면 해당 Stage에서 수정한 Java 파일과 테스트 파일만 되돌린다.
- DB, GraphQL 스키마, WebUI 변경은 계획에서 제외하므로 롤백 범위를 서비스·inter-service·이벤트 리스너 중심으로 제한한다.
- 캐시 키 또는 이벤트 리스너 정책을 변경한 경우, 기존 #37/#38 보고서에 기록된 키와 무효화 흐름으로 되돌린다.
- 테스트 추가가 원인인 경우 운영 코드 변경과 테스트 변경을 함께 분리해 되돌린다.

## 8. 승인 요청

위 5단계 구현 계획으로 진행해도 되는지 승인 요청한다. 승인 후 Stage 1부터 순서대로 진행하고, 각 단계 완료 후 `aiworks/working/task_m100_34_stage{N}.md` 보고서를 작성한 뒤 다음 단계 승인 요청에서 멈춘다.
