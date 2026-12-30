# 구현 계획서 - 공통 트리 서비스 순환 방지 처리

## 1. 기본 정보

| 항목 | 내용 |
|---|---|
| 이슈 번호 | #52 |
| 이슈 제목 | 공통 트리 서비스 순환 방지 처리 |
| 대상 도메인 | now-cm, now-am, now-corp, now-hr, now-share |
| 작업 브랜치 | local/task52 |
| 우선순위 | P1 |
| 마일스톤 | V1.0.0 (m100) |

## 2. 목표

`AbstractTreeService`의 부모/순서 변경 공통 흐름에 순환 방지 검증을 추가하여 자기 자신 또는 자신의 하위 노드를 부모로 지정하는 변경을 차단한다. 추가로 `preOid`가 이동 대상 자신이거나 지정 parent의 형제가 아닌 경우도 차단하여 정렬 기준 오염을 방지한다.

## 3. 참조 문서

| 문서 | 경로 | 내용 |
|---|---|---|
| 수행 계획서 | `aiworks/plans/task_m100_52.md` | 전체 작업 계획 |
| 아키텍처 가이드 | `docs/manual/architecture.md` | 계층화 및 Interface-First 원칙 |
| 모듈 구조 | `docs/architecture/module-structure.md` | 멀티 모듈 역할 |
| JPA 영속성 가이드 | `docs/manual/persistence-jpa-guide.md` | Repository 추상화 사용 원칙 |

## 4. 단계별 계획

### 단계 1: 공통 검증 로직 추가

**목표**: `AbstractTreeService` 안에 순환 방지와 이동 요청 정합성 검증을 추가한다.

**작업 내용**:
1. `AbstractTreeService`에 parentOid 정규화 헬퍼 추가
   - `protected String normalizeParentOid(String parentOid)`
   - `StringCheck.isEmpty(parentOid)`이면 `null`로 취급
2. 트리 이동 검증 메서드 추가
   - `protected void validateTreeMove(String oid, String parentOid, String preOid, D beforeDTO)`
3. 검증 항목 구현
   - 이동 대상 `beforeDTO`가 없으면 `CmException(CmErrorCode.DATA_NOT_FOUND, ...)` 발생
   - `oid`와 정규화된 `parentOid`가 같으면 `CmException(CmErrorCode.INVALID_STATUS, ...)` 발생
   - `oid`와 `preOid`가 같으면 `CmException(CmErrorCode.INVALID_STATUS, ...)` 발생
   - parent가 존재하고 parent의 `fullPath`가 이동 대상의 하위 경로이면 예외 발생
   - `preOid`가 존재하면 `preDTO`를 조회하여 정규화된 parent가 일치하는지 확인
4. `processChangeParentOrder()`에서 `beforeDTO = get(oid)` 직후, `plusChildSortOrder()` 호출 전에 검증 수행

**예외 정책**:
- 신규 오류 코드는 추가하지 않는다.
- 기존 공통 코드 중 `DATA_NOT_FOUND`, `INVALID_STATUS`를 사용한다.
- 메시지 인자는 문제 필드명(`oid`, `parentOid`, `preOid`)을 전달한다.

**산출물**:
- `AbstractTreeService.java` 수정

**수용 기준**:
- 순환 가능 요청이 정렬 변경 및 저장 전에 차단된다.
- Repository 계층 인터페이스는 변경하지 않는다.
- JPA 구현체에 직접 의존하지 않는다.

---

### 단계 2: 회귀 테스트 추가

**목표**: 공통 트리 이동 검증이 실제 도메인 구현체에서 동작함을 검증한다.

**작업 내용**:
1. `DefaultHrGroupServiceTest`에 순환 방지 테스트 추가
   - 자기 자신을 parent로 지정하면 `CmException`
   - 자기 하위 노드를 parent로 지정하면 `CmException`
   - 자기 자신을 `preOid`로 지정하면 `CmException`
   - 다른 parent의 노드를 `preOid`로 지정하면 `CmException`
2. 정상 이동 테스트 보강
   - 기존 `changeParentOrder_shouldPublishPathChangeWhenParentChanges()`가 유지되는지 확인
   - 필요 시 `fullPath`, `nodeDepth` fixture 값을 보강
3. 검증 실패 시 `repository.plusChildSortOrder(...)`와 `repository.edit(...)`가 호출되지 않는지 확인

**산출물**:
- `now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrGroupServiceTest.java` 수정

**수용 기준**:
- 순환 방지 실패 케이스가 모두 `CmException`으로 차단된다.
- 정상 이동 기존 테스트가 통과한다.

---

### 단계 3: 검증 실행 및 단계 보고서 작성

**목표**: 변경 대상 모듈 테스트를 실행하고 단계 완료 보고서를 작성한다.

**작업 내용**:
1. 대상 테스트 실행
   - `./gradlew :now-hr:now-hr-service-default:test --tests "com.nowone.hr.service.impl.DefaultHrGroupServiceTest"`
2. 필요 시 공통 서비스 컴파일 확인
   - `./gradlew :now-cm:now-cm-service:compileJava`
3. graphify 갱신
   - `graphify update .`
4. 단계 완료 보고서 작성
   - `aiworks/working/task_m100_52_stage1.md`

**산출물**:
- 테스트 실행 결과
- `aiworks/working/task_m100_52_stage1.md`

**수용 기준**:
- 대상 테스트가 통과한다.
- 실패 시 기존 실패/신규 실패를 구분하여 보고서에 기록한다.

---

## 5. 확인 대상 소스

| 구분 | 경로 | 확인 내용 |
|---|---|---|
| 공통 트리 서비스 | `now-cm/now-cm-service/src/main/java/com/nowone/cm/service/abst/AbstractTreeService.java` | 검증 메서드 및 호출 위치 |
| 공통 DTO | `now-cm/now-cm-cmm/src/main/java/com/nowone/cm/dto/CmmTree.java` | `parentOid`, `fullPath`, `nodeDepth` 의미 |
| 오류 코드 | `now-cm/now-cm-cmm/src/main/java/com/nowone/cm/exception/CmErrorCode.java` | 사용할 공통 오류 코드 |
| HR 서비스 테스트 | `now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrGroupServiceTest.java` | 회귀 테스트 추가 |

## 6. 제외 범위

- 신규 Repository 메서드 추가는 제외한다.
- DB recursive 쿼리 기반 순환 검증은 제외한다.
- 트리 전체 sortOrder 재정렬 로직 개선은 제외한다.
- parentOid 저장 정책을 전역적으로 `null`로 통일하는 변경은 제외한다.

## 7. 리스크

| 리스크 | 영향 | 대응 |
|---|---|---|
| fullPath가 null인 기존 데이터 | 하위 노드 판별이 불완전할 수 있음 | null-safe 처리 후 parent 존재 검증은 유지 |
| parentOid 빈 문자열 처리 | root 이동 검증 오판 가능 | 검증 메서드 내부에서 정규화 |
| 예외 코드가 세분화되지 않음 | API 오류 메시지가 일반적일 수 있음 | 기존 공통 코드로 우선 처리, 필요 시 후속 이슈로 오류 코드 추가 |
| 공통 서비스 변경 영향 | 4개 도메인에 영향 | HR 대표 테스트로 우선 검증 후 필요 시 도메인별 테스트 확장 |

## 8. 다음 단계

구현 계획서 승인 후 단계 1부터 진행한다. 단계 1~3 완료 후 `aiworks/working/task_m100_52_stage1.md`를 작성하고 승인 요청한다.
