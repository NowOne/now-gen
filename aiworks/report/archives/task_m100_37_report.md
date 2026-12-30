# 사용자, 부서 및 가상그룹 캐시 설정 최종 결과 보고서

## 1. 작업 개요

- 이슈: #37
- 제목: 사용자, 부서및 가상그룹 캐시 설정
- 마일스톤: m100
- 작업 브랜치: `local/task37`
- 수행계획서: `aiworks/plans/task_m100_37.md`
- 구현계획서: `aiworks/plans/task_m100_37_impl.md`

## 2. 작업 범위

사용자 정보와 부서/가상그룹 목록 조회 캐시는 기존 저장 구조를 유지하고, 데이터 변경 이벤트 후 관련 캐시만 명시적으로 삭제하도록 이벤트 리스너를 보강했다.

## 3. 주요 변경 사항

### 3.1 사용자 캐시 무효화

- `HrUserEventListener`에서 사용자 OID 캐시를 삭제한다.
- `DefaultHrUserInfoInterService.getByUserId(...)`에서 사용하는 `USER:{userId}` OID 매핑 캐시도 함께 삭제한다.
- 사용자 수정 시 수정 전후 사용자 ID가 달라질 수 있으므로 `beforeDTO`와 현재 DTO 모두에 대해 캐시 삭제를 수행한다.
- rollback 이벤트 후에도 사용자 캐시를 삭제하도록 정리했다.

### 3.2 부서 및 가상그룹 목록 캐시 무효화

- `HrGroupEventListener`에 `stringSolidCache`를 주입했다.
- `groupType`이 `DEPT`인 경우 `HR_DEPT_LIST_ALL`만 삭제한다.
- `groupType`이 `VG`인 경우 `HR_VUGROUP_LIST_ALL`만 삭제한다.
- 부서 수정 또는 path 변경으로 `groupType`이 바뀔 수 있으므로 수정 전후 DTO 기준 캐시를 모두 삭제한다.
- null DTO 또는 알 수 없는 groupType은 캐시 삭제를 수행하지 않는다.
- 등록, 수정, 삭제, 사용 여부 변경, path 변경 이벤트 경로에 캐시 삭제를 적용했다.

### 3.3 사용자 메타 변경 캐시 무효화

- `DefaultHrUserMetaService`에서 등록/수정/삭제 이벤트를 발행하도록 보강했다.
- `HrUserMetaEventListener`를 신규 추가했다.
- 사용자 메타 변경 후 해당 `userOid`의 `hrUserCache`를 삭제한다.
- 수정 이벤트는 수정 전후 DTO를 모두 확인해 `userOid` 변경 가능성에도 대응한다.

### 3.4 설정 변경

- `EventListenerConfig`에 다음 주입 및 Bean 설정을 반영했다.
  - `idToOidCache`
  - `stringSolidCache`
  - `hrUserSolidCache`
  - `HrUserMetaEventListener`

## 4. 단계별 산출물

- Stage 1 완료 보고서: `aiworks/working/task_m100_37_stage1.md`
- Stage 2 완료 보고서: `aiworks/working/task_m100_37_stage2.md`
- Stage 3 완료 보고서: `aiworks/working/task_m100_37_stage3.md`
- Stage 4 완료 보고서: `aiworks/working/task_m100_37_stage4.md`

## 5. 검증 결과

### 5.1 성공한 검증

- `./gradlew :now-hr:now-hr-service-default:build` 성공 이력을 확인했다.
- `./gradlew :now-hr:now-hr-service-default:compileJava` 성공을 확인했다.
- Oracle 검토에서 지적된 `DEPT`↔`VG` 전환 시 기존 목록 캐시 잔존 가능성을 수정했다.
- `DefaultHrUserMetaService.java` LSP diagnostics 오류 없음.
- `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service` 하위 `System.out.println` 없음.

### 5.2 제한 사항

- 일부 LSP diagnostics는 Lombok 생성 getter를 인식하지 못해 false positive를 표시했다.
- `:now-mvc-server:now-admin-mvc-server:build`는 `:now-corp:now-corp-inter-default:compileJava`의 기존 Spring 의존성 컴파일 문제로 중단되었다.

오류 파일:

- `now-corp/now-corp-inter-default/src/main/java/com/nowone/corp/inter/impl/DefaultCorpModelInterService.java`

대표 오류:

- `package org.springframework.beans.factory.annotation does not exist`
- `package org.springframework.stereotype does not exist`
- `cannot find symbol: class Service`

이 문제는 이번 캐시 무효화 변경과 직접 관련이 없으므로 별도 선행 빌드 정리 대상으로 분리한다.

## 6. 후속 검토 사항

- `HrGroupUser` 변경은 현재 `DefaultHrUserService.get(...)`가 `deptList`를 조립하지 않아 사용자 캐시에 직접 포함되지 않는다.
- 향후 사용자 DTO에 `deptList`를 조립하거나 별도 캐시를 추가하면 `HrGroupUser` 변경 이벤트 기반 캐시 무효화가 필요하다.
- `now-corp-inter-default`의 Spring 의존성 컴파일 차단은 별도 이슈로 정리하는 것이 필요하다.

## 7. 결론

이슈 #37의 사용자, 부서 및 가상그룹 캐시 무효화 구현을 완료했다. 조회 캐시 저장 구조는 변경하지 않고, 기존 `AFTER_COMMIT` 이벤트 리스너 패턴을 유지하면서 변경 이벤트 이후 관련 캐시만 삭제하도록 최소 범위로 보강했다.
