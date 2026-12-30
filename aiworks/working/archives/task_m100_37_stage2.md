# 사용자, 부서 및 가상그룹 캐시 설정 Stage 2 완료 보고서

## 1. 단계 개요

- 이슈: #37
- 마일스톤: m100
- 작업 브랜치: `local/task37`
- 단계: Stage 2. 부서 및 가상그룹 목록 캐시 무효화 구현
- 수행계획서: `aiworks/plans/task_m100_37.md`
- 구현계획서: `aiworks/plans/task_m100_37_impl.md`

## 2. 작업 목표

부서 또는 가상그룹 데이터 변경 이벤트 후 `groupType`에 일치하는 목록 캐시만 삭제되도록 보강한다.

- `HR_DEPT_LIST_ALL`: 부서 전체 목록 캐시
- `HR_VUGROUP_LIST_ALL`: 가상그룹 전체 목록 캐시

## 3. 변경 파일

### 3.1 `HrGroupEventListener.java`

- 경로: `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/event/HrGroupEventListener.java`
- 변경 내용
  - `CmSolidCache<String> stringSolidCache`를 생성자 주입 필드로 추가했다.
  - `HR_DEPT_LIST_ALL`, `HR_VUGROUP_LIST_ALL` 캐시 키 상수를 추가했다.
  - `DEPT`, `VG` groupType 상수를 추가했다.
  - 기존 no-op 형태의 `removeCache(HrGroup.DTO dto)`를 실제 캐시 삭제 구현으로 변경했다.
  - `dto.getGroupType()`이 `DEPT`이면 `HR_DEPT_LIST_ALL`만 삭제하도록 했다.
  - `dto.getGroupType()`이 `VG`이면 `HR_VUGROUP_LIST_ALL`만 삭제하도록 했다.
  - null DTO 또는 알 수 없는 groupType은 캐시 삭제를 수행하지 않도록 했다.
  - 기존 `onAdded(...)`, `onEdited(...)`, `onRemoved(...)`, `onUseChanged(...)` 경로는 `removeCache(...)` 호출을 통해 목록 캐시를 삭제한다.
  - `onEdited(...)`는 수정 전후 `groupType` 변경 가능성을 고려해 `beforeDTO`와 현재 DTO를 모두 기준으로 캐시를 삭제한다.
  - 기존에 캐시 삭제가 없던 `onPathChanged(...)`에도 `removeCache(...)` 호출을 추가했다.
  - 기존 자식 path 갱신 로직 `changeChildrenPath(dto)`는 유지했다.

### 3.2 `EventListenerConfig.java`

- 경로: `now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/spring/config/EventListenerConfig.java`
- 변경 내용
  - `@Qualifier("stringSolidCache") CmSolidCache<String> stringSolidCache`를 `hrGroupEventListener(...)` Bean 생성 메서드에 추가했다.
  - `HrGroupEventListener` 생성자 호출에 `stringSolidCache`를 전달하도록 변경했다.

## 4. 구현 결과

다음 이벤트 경로에서 `groupType`에 일치하는 부서/가상그룹 목록 캐시가 삭제되도록 정리했다.

- 부서 등록: `onAdded(...)`
- 부서 수정: `onEdited(...)`
- 부서 삭제: `onRemoved(...)`
- 사용 여부 변경: `onUseChanged(...)`
- 상위 부서 또는 정렬 순서 변경: `onPathChanged(...)`

삭제 대상 캐시 키는 `groupType`에 따라 다음과 같이 결정된다.

- `DEPT` → `HR_DEPT_LIST_ALL`
- `VG` → `HR_VUGROUP_LIST_ALL`

## 5. 검증 결과

### 5.1 생성자 호출처 확인

- `new HrGroupEventListener(...)` 호출처는 다음 1곳으로 확인했다.
  - `now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/spring/config/EventListenerConfig.java`

### 5.2 캐시 삭제 경로 확인

- `HrGroupEventListener` 내부에서 `toCacheId(String groupType)` 매핑을 확인했다.
  - `DEPT` → `HR_DEPT_LIST_ALL`
  - `VG` → `HR_VUGROUP_LIST_ALL`
- `removeCache(HrGroup.DTO dto)`가 매핑된 단일 캐시 키만 삭제하는 것을 확인했다.
- `onPathChanged(...)`에도 수정 전후 DTO 기준 캐시 삭제가 추가되어 상위 부서 변경/정렬 변경 후 목록 캐시가 삭제된다.

### 5.3 LSP diagnostics

- LSP 서버 초기화 타임아웃으로 안정적인 진단 결과를 얻지 못했다.
- 이전 단계와 동일하게 Lombok 생성 접근자(`getDto()`, `getEventType()` 등)를 LSP가 인식하지 못하는 현상이 있어, 실제 검증은 Gradle 컴파일 결과를 기준으로 판단했다.

### 5.4 Gradle 빌드

성공:

```bash
./gradlew :now-hr:now-hr-service-default:build
```

결과:

- `BUILD SUCCESSFUL`
- `:now-hr:now-hr-service-default:compileJava` 성공
- `:now-hr:now-hr-service-default:test` 성공

추가 확인:

```bash
./gradlew :now-mvc-server:now-admin-mvc-server:build
```

위 명령은 Stage 1과 동일하게 선행 의존 모듈 `:now-corp:now-corp-inter-default:compileJava`에서 기존 Spring 의존성 오류로 중단되었다.

오류 위치:

- `now-corp/now-corp-inter-default/src/main/java/com/nowone/corp/inter/impl/DefaultCorpModelInterService.java`

대표 오류:

- `package org.springframework.beans.factory.annotation does not exist`
- `package org.springframework.stereotype does not exist`
- `cannot find symbol: class Service`

이는 Stage 2 변경 파일이 아닌 `now-corp-inter-default` 모듈의 기존 빌드 문제로 분리한다.

## 6. 남은 작업

다음 단계(Stage 3)에서 사용자 메타 및 부서 사용자 변경이 사용자 캐시에 미치는 영향을 확인한다.

- `DefaultHrUserService.get(...)` 조립 DTO 범위 확인
- `HrUserMetaService` 변경 경로 확인
- `HrGroupUserService` 변경 경로 확인
- 이슈 #37 내 즉시 반영 항목과 후속 분리 항목 구분

## 7. 승인 요청

Stage 2 구현을 완료했으며, Stage 3 진행 승인을 요청한다.
