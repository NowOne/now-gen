# 사용자, 부서 및 가상그룹 캐시 설정 Stage 1 완료 보고서

## 1. 단계 개요

- 이슈: #37
- 마일스톤: m100
- 작업 브랜치: `local/task37`
- 단계: Stage 1. 사용자 캐시 무효화 구현
- 수행계획서: `aiworks/plans/task_m100_37.md`
- 구현계획서: `aiworks/plans/task_m100_37_impl.md`

## 2. 작업 목표

사용자 변경 이벤트 발생 후 다음 두 종류의 사용자 캐시가 함께 삭제되도록 보강한다.

- 사용자 OID 기반 캐시
- 사용자 ID 기반 OID 매핑 캐시: `USER:{userId}`

## 3. 변경 파일

### 3.1 `HrUserEventListener.java`

- 경로: `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/event/HrUserEventListener.java`
- 변경 내용
  - `StringCmCache idToOidCache`를 생성자 주입 필드로 추가했다.
  - `removeCache(HrUser.DTO dto)`에서 `dto.getOid()`가 있으면 사용자 OID 캐시를 삭제하도록 유지했다.
  - `dto.getUserId()`가 있으면 `USER:{userId}` 키로 `idToOidCache`를 삭제하도록 추가했다.
  - 사용자 ID 변경 가능성을 고려해 `onEdited(...)`에서 `event.getBeforeDTO()`와 `event.getDto()` 양쪽 캐시를 모두 삭제하도록 했다.
  - `onRollback(...)`에서 repository 복구 변경 후 사용자 캐시를 삭제하도록 보강했다.

### 3.2 `EventListenerConfig.java`

- 경로: `now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/spring/config/EventListenerConfig.java`
- 변경 내용
  - `@Qualifier("idToOidCache") StringCmCache idToOidCache`를 `hrUserEventListener(...)` Bean 생성 메서드에 추가했다.
  - `HrUserEventListener` 생성자 호출에 `idToOidCache`를 전달하도록 변경했다.

## 4. 구현 결과

- 사용자 수정 이벤트 후 현재 DTO의 OID 캐시와 `USER:{userId}` 캐시가 삭제된다.
- 사용자 수정 전후 `userId`가 다른 경우를 대비해 이전 DTO의 `USER:{oldUserId}` 캐시도 삭제된다.
- 사용자 삭제 이벤트 후 삭제 대상 DTO의 OID 캐시와 `USER:{userId}` 캐시가 삭제된다.
- 롤백 이벤트가 repository를 직접 수정하는 기존 흐름 뒤에도 사용자 캐시를 삭제한다.
- 사용자 조회 캐시 저장 로직(`DefaultHrUserInfoInterService`)은 변경하지 않았다.

## 5. 검증 결과

### 5.1 생성자 호출처 확인

- `new HrUserEventListener(...)` 호출처는 다음 1곳으로 확인했다.
  - `now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/spring/config/EventListenerConfig.java`

### 5.2 LSP diagnostics

- `EventListenerConfig.java`는 변경 직후 LSP diagnostics에서 오류가 없음을 확인했다.
- 이후 LSP가 모듈 classpath를 잃어 전체 import를 미해결로 표시하는 현상이 있었으나, 동일 파일의 실제 변경은 Gradle 빌드 및 호출처 확인으로 교차 검증했다.
- `HrUserEventListener.java`는 Lombok 생성 메서드 인식 문제로 `getDto()`, `getBeforeDTO()`, `builder()` 등을 오류로 표시하는 경우가 있었으나, 실제 Gradle 컴파일은 성공했다.

### 5.3 Gradle 빌드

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
./gradlew :now-hr:now-hr-service-default:build :now-mvc-server:now-admin-mvc-server:build
```

위 명령은 `:now-hr:now-hr-service-default:build`까지 성공했으나, `:now-mvc-server:now-admin-mvc-server:build`로 진행하는 과정에서 선행 의존 모듈 `:now-corp:now-corp-inter-default:compileJava`의 기존 Spring 의존성 컴파일 오류로 중단되었다.

오류 위치:

- `now-corp/now-corp-inter-default/src/main/java/com/nowone/corp/inter/impl/DefaultCorpModelInterService.java`

대표 오류:

- `package org.springframework.beans.factory.annotation does not exist`
- `package org.springframework.stereotype does not exist`
- `cannot find symbol: class Service`

이는 Stage 1 변경 파일이 아닌 `now-corp-inter-default` 모듈의 기존 빌드 문제로 분리한다.

## 6. 남은 작업

다음 단계(Stage 2)에서 부서 및 가상그룹 목록 캐시 무효화를 구현한다.

- 대상 파일: `HrGroupEventListener.java`
- 삭제 대상 캐시 키
  - `HR_DEPT_LIST_ALL`
  - `HR_VUGROUP_LIST_ALL`

## 7. 승인 요청

Stage 1 구현을 완료했으며, Stage 2 진행 승인을 요청한다.
