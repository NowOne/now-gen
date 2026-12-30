# 사용자, 부서 및 가상그룹 캐시 설정 Stage 4 완료 보고서

## 1. 단계 개요

- 이슈: #37
- 마일스톤: m100
- 작업 브랜치: `local/task37`
- 단계: Stage 4. 검증 및 최종 정리
- 수행계획서: `aiworks/plans/task_m100_37.md`
- 구현계획서: `aiworks/plans/task_m100_37_impl.md`

## 2. 작업 목표

Stage 1~3에서 확인한 캐시 무효화 범위를 기준으로 사용자 메타 변경 시 사용자 캐시가 삭제되도록 보강하고, 전체 변경 사항에 대한 정적 진단·빌드·문서 정리를 수행한다.

## 3. 변경 파일

### 3.1 `DefaultHrUserMetaService.java`

- 경로: `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrUserMetaService.java`
- 변경 내용
  - `EventPublisher` 생성자 주입을 추가했다.
  - 사용자 메타 등록 후 `HrUserMeta.Event.ADD` 이벤트를 발행하도록 했다.
  - 사용자 메타 수정 전 기존 DTO를 조회하고, 수정 후 `HrUserMeta.Event.EDIT` 이벤트를 발행하도록 했다.
  - 사용자 메타 삭제 후 삭제된 DTO를 `event.getDto()`로 전달하는 `HrUserMeta.Event.REMOVE` 이벤트를 발행하도록 했다.

### 3.2 `HrUserMetaEventListener.java`

- 경로: `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/event/HrUserMetaEventListener.java`
- 변경 내용
  - 신규 이벤트 리스너를 추가했다.
  - `HrUserMeta.Event`를 `AFTER_COMMIT` 시점에 비동기로 처리한다.
  - 메타 등록 시 `event.getDto().getUserOid()` 기준으로 `hrUserCache`를 삭제한다.
  - 메타 수정 시 수정 전후 DTO의 `userOid` 기준으로 `hrUserCache`를 삭제한다.
  - 메타 삭제 시 삭제된 DTO의 `userOid` 기준으로 `hrUserCache`를 삭제한다.

### 3.3 `EventListenerConfig.java`

- 경로: `now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/spring/config/EventListenerConfig.java`
- 변경 내용
  - `HrUserMetaEventListener` Bean을 추가했다.
  - 사용자 캐시 주입 대상에 `@Qualifier("hrUserSolidCache")`를 명시했다.

## 4. 구현 결과

`DefaultHrUserService.get(...)`가 `HrUserMetaService.listUser(oid)` 결과를 `metaList`로 조립하고, `DefaultHrUserInfoInterService.get(...)`가 조립된 사용자 DTO 전체를 캐시하는 구조이므로 사용자 메타 변경 시 기존 사용자 캐시는 stale cache가 될 수 있다.

이번 단계에서는 기존 이벤트 리스너 패턴과 동일하게 서비스 계층에서 `HrUserMeta.Event`를 발행하고, 별도 리스너가 `hrUserCache`를 삭제하도록 구성했다. 삭제 이벤트는 `AbstractEvent` 생성자 규칙상 두 번째 인자(`dto`)가 `event.getDto()`로 전달되므로, 삭제된 `savedDTO`의 `userOid`를 기준으로 캐시를 삭제한다.

## 5. 검증 결과

### 5.1 LSP diagnostics

- `HrUserMetaEventListener.java`: LSP가 Lombok 생성 getter를 인식하지 못하는 진단을 표시했다.
  - 예: `getEventType()`, `getDto()`, `getBeforeDTO()`, `getUserOid()` undefined
- `DefaultHrUserMetaService.java`: 별도 diagnostics 실행에서 오류 없음으로 확인했다.
- `EventListenerConfig.java`: LSP 초기화 타임아웃으로 진단 결과를 얻지 못했다.
- Oracle 검토 후 `HrGroup`의 `DEPT`↔`VG` 전환 시 기존 목록 캐시가 남을 수 있는 문제를 확인했고, `DefaultHrGroupService.edit(...)`가 persisted pre-edit DTO를 이벤트의 `beforeDTO`로 전달하도록 보강했다. `HrGroupEventListener.onEdited(...)`와 `onPathChanged(...)`는 수정 전후 DTO 모두를 기준으로 캐시를 삭제한다.
- Lombok 관련 LSP 진단은 기존 Stage 1~2에서도 반복된 false positive로, 실제 컴파일 결과와 분리해서 판단한다.

### 5.2 소스 검색

```bash
System.out.println 검색
```

- `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service` 하위에서 `System.out.println` 없음.

### 5.3 Gradle 빌드

#### 성공

Oracle 검토 반영 후 다음 명령은 성공했다.

```bash
./gradlew :now-hr:now-hr-service-default:build
```

결과:

- `BUILD SUCCESSFUL`
- `:now-hr:now-hr-service-default:compileJava` 성공
- `:now-hr:now-hr-service-default:test` 성공

#### 재검증 시 확인된 외부 빌드 차단

`EventListenerConfig` 변경 범위를 확인하기 위해 다음 명령도 실행했다.

```bash
./gradlew :now-mvc-server:now-admin-mvc-server:build
```

해당 명령은 선행 의존 모듈 `:now-corp:now-corp-inter-default:compileJava`에서 중단되었다.

오류 위치:

- `now-corp/now-corp-inter-default/src/main/java/com/nowone/corp/inter/impl/DefaultCorpModelInterService.java`

대표 오류:

- `package org.springframework.beans.factory.annotation does not exist`
- `package org.springframework.stereotype does not exist`
- `cannot find symbol: class Service`

해당 오류는 이번 단계에서 수정한 HR 이벤트 리스너·캐시 설정 파일과 무관한 `now-corp-inter-default` 컴파일 의존성 문제로 분리한다.

## 6. 남은 작업

- 작업지시자 승인 후 Stage 4 보고서와 최종 결과 보고서를 커밋한다.
- `now-corp-inter-default`의 Spring 의존성 컴파일 차단 문제는 별도 이슈 또는 선행 빌드 정리 작업으로 분리하는 것이 필요하다.

## 7. 승인 요청

Stage 4 구현 및 검증 정리를 완료했으며, 최종 보고서 확인 및 커밋 진행 승인을 요청한다.
