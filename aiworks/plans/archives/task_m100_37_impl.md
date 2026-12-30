# 사용자, 부서 및 가상그룹 캐시 설정 구현 계획서

## 1. 작업 개요

- 이슈: #37
- 제목: [FEATURE]사용자, 부서및 가상그룹  캐시 설정
- 마일스톤: m100
- 작업 브랜치: `local/task37`
- 수행계획서: `aiworks/plans/task_m100_37.md`
- 기준 todo: `aiworks/todos/todo_20260617.md`
- GitHub Issue: https://github.com/NowOne/now-msa/issues/37

## 2. 구현 목표

사용자 정보와 부서/가상그룹 목록 조회 캐시는 기존 구조를 유지하고, 변경 이벤트 발생 후 관련 캐시가 자동 삭제되도록 이벤트 리스너 중심으로 보강한다. 구현은 기존 `AFTER_COMMIT` 이벤트 처리 패턴을 따르며, 캐시 삭제 범위는 명시적인 키 단위로 제한한다.

## 3. 구현 대상 파일

### 3.1 주요 수정 후보

- `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/event/HrUserEventListener.java`
  - 사용자 OID 캐시 삭제 보강
  - `USER:{userId}` 캐시 삭제 보강
  - 수정 전후 사용자 ID 변경 가능성 확인
- `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/event/HrGroupEventListener.java`
  - `HR_DEPT_LIST_ALL` 캐시 삭제 구현
  - `HR_VUGROUP_LIST_ALL` 캐시 삭제 구현

### 3.2 확인 대상 파일

- `now-hr/now-hr-inter-default/src/main/java/com/nowone/hr/inter/impl/DefaultHrUserInfoInterService.java`
  - `get(String oid)`, `getByUserId(String userId)` 캐시 키 확인
- `now-hr/now-hr-inter-default/src/main/java/com/nowone/hr/inter/impl/DefaultHrGroupInterService.java`
  - `HR_DEPT_LIST_ALL`, `HR_VUGROUP_LIST_ALL` 캐시 키 확인
- `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrUserService.java`
  - 사용자 이벤트 발행 시점 확인
- `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupService.java`
  - 부서 CRUD, `changeParentOrder(...)`, `changeUseYn(...)` 이벤트 발행 시점 확인
- `now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/spring/config/EventListenerConfig.java`
  - 이벤트 리스너 생성자 주입 변경 필요 여부 확인
- `now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/spring/config/CacheConfig.java`
  - 캐시 Bean 이름과 타입 확인

## 4. 단계별 구현 계획

### Stage 1. 사용자 캐시 무효화 구현

#### 목표

사용자 변경 이벤트 후 OID 기반 사용자 캐시와 사용자 ID 기반 OID 매핑 캐시를 함께 삭제한다.

#### 작업 내용

1. `HrUserEventListener` 생성자에 `idToOidCache` 주입이 필요한지 확인한다.
2. `DefaultHrUserInfoInterService.getByUserId(String userId)`에서 사용하는 키 규칙 `USER:{userId}`와 동일한 캐시 키 생성 방식을 적용한다.
3. `removeCache(HrUser.DTO dto)`에서 다음 캐시를 삭제한다.
   - `hrUserCache.remove(dto.getOid())`
   - `idToOidCache.remove("USER:" + dto.getUserId())`
4. 사용자 수정 전후 `userId`가 달라질 수 있는 경우 `event.getBeforeDTO()` 또는 기존 이벤트 필드로 이전 `USER:{oldUserId}` 키 삭제가 가능한지 확인하고 반영한다.
5. `onEdited(...)`, `onRemoved(...)`, `onRollback(...)` 경로에서 캐시 정합성이 깨지지 않도록 삭제 호출 위치를 점검한다.

#### 완료 기준

- 사용자 수정/삭제 후 OID 캐시와 `USER:{userId}` 캐시가 모두 삭제된다.
- 기존 이벤트 히스토리 저장 흐름은 유지된다.
- 사용자 조회 캐시 저장 로직은 변경하지 않는다.

#### 단계 완료 보고서

- `aiworks/working/task_m100_37_stage1.md`

### Stage 2. 부서 및 가상그룹 목록 캐시 무효화 구현

#### 목표

부서 또는 가상그룹 데이터 변경 후 전체 부서 목록 캐시와 전체 가상그룹 목록 캐시를 삭제한다.

#### 작업 내용

1. `HrGroupEventListener`에서 `stringSolidCache` 주입이 필요한지 확인한다.
2. `DefaultHrGroupInterService`에서 사용하는 캐시 키와 동일하게 다음 키를 삭제한다.
   - `HR_DEPT_LIST_ALL`
   - `HR_VUGROUP_LIST_ALL`
3. `removeCache(HrGroup.DTO dto)` no-op 흐름을 실제 삭제 흐름으로 변경한다.
4. 다음 이벤트 처리 경로에서 목록 캐시 삭제가 실행되는지 확인한다.
   - `onAdded(...)`
   - `onEdited(...)`
   - `onRemoved(...)`
   - `onUseChanged(...)`
   - `onPathChanged(...)`
5. `onPathChanged(...)`는 현재 `changeChildrenPath(dto)`만 수행하므로, 상위 부서 변경/정렬 변경 후 캐시 삭제가 필요하면 삭제 호출을 추가한다.

#### 완료 기준

- 부서 등록, 수정, 삭제, `useYn` 변경, 상위 부서 변경, 정렬 순서 변경 이벤트 후 목록 캐시가 삭제된다.
- 기존 자식 path 갱신 로직은 유지된다.
- 부서/가상그룹 목록 조회 캐시 저장 로직은 변경하지 않는다.

#### 단계 완료 보고서

- `aiworks/working/task_m100_37_stage2.md`

### Stage 3. 사용자 메타 및 부서 사용자 변경 영향 확인

#### 목표

사용자 캐시가 조립 DTO를 저장하는 구조에서 사용자 메타 또는 부서 사용자 변경이 stale cache를 만들 수 있는지 확인하고, 필요한 경우 후속 보강 범위를 확정한다.

#### 작업 내용

1. `DefaultHrUserService.get(...)`가 사용자 DTO에 조립하는 정보 범위를 확인한다.
2. `HrUserMetaService` 변경 이벤트 또는 변경 메서드가 사용자 캐시에 영향을 주는지 확인한다.
3. `HrGroupUserService` 변경 이벤트 또는 변경 메서드가 사용자 `deptList` 캐시에 영향을 주는지 확인한다.
4. 기존 이슈 #37 범위 안에서 즉시 반영할 보강과 후속 이슈로 분리할 항목을 구분한다.
5. 확인 결과를 단계 완료 보고서에 명시한다.

#### 완료 기준

- 사용자 메타/부서 사용자 변경으로 인한 캐시 영향이 문서화된다.
- 이슈 #37에서 처리할 항목과 후속 처리 항목이 명확히 구분된다.

#### 단계 완료 보고서

- `aiworks/working/task_m100_37_stage3.md`

### Stage 4. 검증 및 최종 정리

#### 목표

수정 파일의 정적 진단, 관련 모듈 빌드, 문서 정리를 완료한다.

#### 작업 내용

1. 수정된 Java 파일에 대해 LSP diagnostics를 확인한다.
2. 관련 Gradle 모듈 빌드를 실행한다.
   - 우선 대상: `:now-hr:now-hr-service-default:build`
   - 필요 시 추가: `:now-hr:now-hr-inter-default:build`, `:now-mvc-server:now-admin-mvc-server:build`
3. 단계별 완료 보고서를 작성한다.
4. 최종 결과 보고서를 `aiworks/report/task_m100_37_report.md`에 작성한다.
5. `aiworks/todos/todo_20260617.md`의 #37 상태 갱신은 최종 승인 단계에서 진행한다.

#### 완료 기준

- LSP diagnostics에 신규 오류가 없다.
- 관련 Gradle 빌드가 성공한다.
- 단계 보고서와 최종 보고서가 문서 규칙에 맞게 작성된다.

#### 단계 완료 보고서

- `aiworks/working/task_m100_37_stage4.md`

## 5. 검증 계획

### 5.1 정적 검증

- `lsp_diagnostics` 대상
  - `HrUserEventListener.java`
  - `HrGroupEventListener.java`
  - 생성자 주입 변경 시 관련 설정 파일

### 5.2 빌드 검증

```bash
./gradlew :now-hr:now-hr-service-default:build
./gradlew :now-hr:now-hr-inter-default:build
```

필요 시 이벤트 리스너 Bean 설정 변경 범위에 따라 다음 빌드를 추가한다.

```bash
./gradlew :now-mvc-server:now-admin-mvc-server:build
```

### 5.3 동작 관점 확인

- 사용자 `get(oid)` 캐시 삭제 경로 확인
- 사용자 `getByUserId(userId)`의 `USER:{userId}` 캐시 삭제 경로 확인
- 부서 목록 `HR_DEPT_LIST_ALL` 캐시 삭제 경로 확인
- 가상그룹 목록 `HR_VUGROUP_LIST_ALL` 캐시 삭제 경로 확인
- `changeUseYn(...)`, `changeParentOrder(...)` 이벤트 후 목록 캐시 삭제 여부 확인

## 6. 롤백 계획

- 캐시 무효화 변경은 이벤트 리스너 중심의 제한적 변경으로 유지한다.
- 문제가 발생하면 `HrUserEventListener`, `HrGroupEventListener`, 관련 Bean 설정 변경만 되돌린다.
- 조회 캐시 저장 로직과 서비스 CRUD 로직은 직접 변경하지 않아 롤백 범위를 최소화한다.

## 7. 승인 요청

위 4단계 구현 계획으로 진행해도 되는지 승인 요청한다. 승인 후 Stage 1부터 순서대로 구현하고, 각 단계 완료 시 `aiworks/working/task_m100_37_stage{N}.md` 보고서를 작성한 뒤 다음 단계 승인 요청을 진행한다.
