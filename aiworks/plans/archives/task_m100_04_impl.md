# ISSUE-04 대표 부서 변경 및 현재 대표 부서 유일성 구현 계획서

## 1. 구현 원칙

- TDD 순서를 엄격히 따른다.
- 한 번에 하나의 실패 테스트를 작성하고, 실패를 확인한 뒤 최소 프로덕션 코드만 작성한다.
- 테스트는 공개 서비스 인터페이스(`HrGroupUserService`)와 저장소 SPI(`HrGroupUserRepository`)의 관찰 가능한 동작을 검증한다.
- 대표 부서 용어는 `now-hr/GLOSSARY.md`의 `Representative Department`, `HrGroupUser`, `orgYn`, `useYn` 의미를 따른다.

## 2. 공개 인터페이스 방향

### 서비스 계층

`HrGroupUserService`에 대표 부서 변경 의도를 드러내는 메서드를 추가한다.

```java
HrGroupUser.DTO changeRepresentativeDept(String userOid, String groupOid);
```

- `userOid`: 대표 부서를 변경할 HrUser oid
- `groupOid`: 새 대표 부서가 될 HrGroup oid
- 반환값: 새 현재 대표 부서 관계 DTO

### 저장소 SPI

`HrGroupUserRepository`에 현재 대표 관계를 다루는 최소 seam을 추가한다.

```java
List<HrGroupUser.DTO> currentRepresentativeDeptList(String userOid);
void invalidateCurrentRepresentativeDept(String userOid);
```

- `currentRepresentativeDeptList`: `userOid`, `orgYn=Y`, `useYn=Y` 현재 대표 관계 조회
- `invalidateCurrentRepresentativeDept`: 해당 사용자의 현재 대표 관계를 `orgYn=N`, `useYn=N`으로 변경

동시성 방어 seam은 서비스 트랜잭션 경계에서 `userOid` 기준으로 현재 대표 관계를 조회·무효화·생성하는 순서를 고정하고, JPA 쪽에서는 추후 DB 제약/락을 붙일 수 있는 저장소 경계를 명시한다.

## 3. 단계별 구현 계획

### Stage 1. Red: 대표 부서 변경 실패 테스트

- 파일: `now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrGroupUserServiceTest.java`
- 테스트명 후보: `changeRepresentativeDept_shouldInvalidateExistingRepresentativeDeptAndCreateOnlyNewCurrentRepresentativeDept`
- 검증 내용:
  - `repository.invalidateCurrentRepresentativeDept("user-1")`가 호출된다.
  - 새 관계는 `userOid=user-1`, `groupOid=dept-2`, `orgYn=Y`, `useYn=Y`로 저장된다.
  - 반환값은 저장된 새 대표 관계다.
- 예상 실패:
  - `HrGroupUserService.changeRepresentativeDept`가 존재하지 않아 컴파일 실패

### Stage 2. Green: 대표 부서 변경 최소 구현

- `HrGroupUserService`에 메서드 추가
- `DefaultHrGroupUserService`에 `@Transactional` 메서드 구현
- `HrGroupUserRepository`에 seam 메서드 선언
- 서비스 구현은 다음 최소 흐름만 수행:
  1. 기존 현재 대표 관계 무효화 요청
  2. 새 DTO를 `orgYn=Y`, `useYn=Y`로 구성
  3. 기존 `add` 경로로 저장

### Stage 3. Red: 동일 사용자 현재 대표 부서 중복 생성 거부 실패 테스트

- 테스트명 후보: `add_shouldRejectDuplicateCurrentRepresentativeDeptForSameUser`
- 검증 내용:
  - `orgYn=Y`, `useYn=Y`인 DTO를 직접 추가할 때 기존 현재 대표 관계가 있으면 예외 발생
  - `repository.add`는 호출되지 않는다.
- 예상 실패:
  - 현재 `add`는 중복 현재 대표 관계를 검사하지 않는다.

### Stage 4. Green: 현재 대표 부서 중복 검증 최소 구현

- `DefaultHrGroupUserService.add`에서 현재 대표 관계 DTO(`orgYn=Y`, `useYn=Y`)인 경우 `repository.currentRepresentativeDeptList(userOid)`를 조회한다.
- 기존 현재 대표 관계가 있고 자기 자신 수정이 아닌 신규 추가이면 예외를 던진다.
- 예외 타입은 현재 프로젝트 공통 예외 사용 현황을 확인해 최소 변경으로 적용한다.

### Stage 5. Red: 동시성 방어 seam 테스트

- 테스트명 후보: `changeRepresentativeDept_shouldUseRepositoryRepresentativeDeptSeamBeforeCreatingNewRelation`
- 검증 내용:
  - 대표 부서 변경 흐름에서 현재 대표 관계 조회 또는 무효화 seam이 새 관계 저장보다 먼저 호출된다.
  - 저장소 seam이 대표 부서 쓰기 경계로 명시되어 있음을 테스트로 고정한다.

### Stage 6. Green: JPA 저장소 seam 구현

- `HrGroupUserJPARepository`에 현재 대표 관계 조회 쿼리와 벌크 무효화 쿼리를 추가한다.
- `HrGroupUserJPAdapterRepository`가 `HrGroupUserRepository` seam을 구현한다.
- 현재 대표 관계 조건은 반드시 `userOid`, `orgYn='Y'`, `useYn='Y'`만 대상으로 한다.

### Stage 7. Refactor 및 검증

- 반복 문자열 `"Y"`, `"N"` 사용 위치를 기존 프로젝트 상수 사용 가능 여부에 맞춰 정리한다.
- 테스트명과 메서드명을 도메인 언어에 맞게 정리한다.
- 단계별 테스트와 모듈 테스트를 재실행한다.

## 4. 테스트 실행 계획

### Red 단계

```bash
./gradlew :now-hr:now-hr-service-default:test --tests com.nowone.hr.service.impl.DefaultHrGroupUserServiceTest
```

실패 로그를 확인하고 공유한다.

### Green 단계

```bash
./gradlew :now-hr:now-hr-service-default:test --tests com.nowone.hr.service.impl.DefaultHrGroupUserServiceTest
```

### Refactor 후

```bash
./gradlew :now-hr:now-hr-service-default:test
```

필요 시 JPA 모듈 컴파일 검증:

```bash
./gradlew :now-hr:now-hr-persistence-jpa:compileJava
```

## 5. 완료 산출물

- Red/Green/Refactor 로그 요약
- 단계 완료 보고서 `aiworks/working/task_m100_04_stage1.md`
- 모든 단계 완료 후 최종 보고서 `aiworks/report/task_m100_04_report.md`

## 6. 승인 요청

본 구현 계획서 승인 후 Stage 1 Red 테스트 작성과 실패 확인을 시작한다.
