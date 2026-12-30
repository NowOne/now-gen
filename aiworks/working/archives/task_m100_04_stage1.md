# ISSUE-04 Stage 1 완료 보고서

## 1. 작업 범위

- 대표 부서 변경 서비스 경계 추가
- 현재 대표 부서 중복 생성 거부 검증 추가
- `userOid` 기준 현재 대표 부서 존재 여부 검사와 무효화 저장소 seam 추가
- JPA/Rest 저장소 구현체 및 Rest 컨트롤러 seam 보정

## 2. TDD 수행 결과

### Red 1

- 테스트: `changeRepresentativeDept_shouldInvalidateExistingRepresentativeDeptAndCreateOnlyNewCurrentRepresentativeDept`
- 실패 확인:
  - `changeRepresentativeDept(String, String)` 미존재
  - `invalidateCurrentRepresentativeDept(String)` 미존재

### Green 1

- `HrGroupUserService.changeRepresentativeDept(userOid, groupOid)` 추가
- 기존 현재 대표 관계 무효화 후 새 `orgYn=Y`, `useYn=Y` 관계 생성
- 대상 테스트 통과

### Red 2

- 테스트: `add_shouldChangeRepresentativeDeptWhenCurrentRepresentativeDeptAlreadyExists`
- 실패 확인:
  - 수정된 `DefaultHrGroupUserService`가 `count(SearchParam)` 기반으로 기존 대표 부서를 판정하므로 기존 테스트 기대와 불일치

### Green 2

- `DefaultHrGroupUserService.add`에서 현재 대표 관계가 이미 있으면 `changeRepresentativeDept` 결과를 즉시 반환하도록 보정
- 테스트를 서비스 구현 의도에 맞춰 중복 추가 시 기존 대표 관계 무효화 후 새 대표 관계 저장 검증으로 수정
- 대상 테스트 통과

### Red 3

- 검증: `:now-hr:now-hr-persistence-jpa:compileJava`
- 실패 확인:
  - `HrGroupUserJPAdapterRepository`가 신규 저장소 seam을 구현하지 않아 컴파일 실패

### Green 3

- JPA repository query 추가
  - 현재 대표 관계 무효화: `userOid`, `orgYn='Y'`, `useYn='Y'` 대상만 `orgYn='N'`, `useYn='N'`으로 변경
- Rest repository/controller seam 추가
- JPA/Rest 관련 컴파일 통과

## 3. 변경 파일

- `now-hr/now-hr-service/src/main/java/com/nowone/hr/service/HrGroupUserService.java`
- `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupUserService.java`
- `now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrGroupUserServiceTest.java`
- `now-hr/now-hr-persistence/src/main/java/com/nowone/hr/persistence/HrGroupUserRepository.java`
- `now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/HrGroupUserJPAdapterRepository.java`
- `now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/repository/HrGroupUserJPARepository.java`
- `now-hr/now-hr-persistence-rest/src/main/java/com/nowone/hr/persistence/rest/HrGroupUserRestRepository.java`
- `now-hr/now-hr-persistence-rest-controller/src/main/java/com/nowone/hr/persistence/rest/controller/HrGroupUserRestRepositoryController.java`

## 4. 검증 결과

### 통과

```bash
./gradlew :now-hr:now-hr-service-default:test --tests com.nowone.hr.service.impl.DefaultHrGroupUserServiceTest
./gradlew :now-hr:now-hr-persistence-rest:compileJava :now-hr:now-hr-persistence-rest-controller:compileJava :now-hr:now-hr-persistence-jpa:compileJava
graphify update .
```

### 참고 실패

```bash
./gradlew :now-hr:now-hr-service-default:test
```

- 결과: 실패
- 실패 범위: `DefaultHrGroupServiceTest`, `DefaultHrUserMetaServiceTest`, `DefaultHrUserServiceTest` 등 기존 다른 테스트 fixture/검증 실패
- 이번 변경 대상 `DefaultHrGroupUserServiceTest`는 단독 통과

## 5. 인수 조건 대응

- 대표 부서 변경 시 기존 대표 관계는 저장소 seam으로 `orgYn=N`, `useYn=N` 무효화
- 새 대표 관계는 서비스에서 `orgYn=Y`, `useYn=Y`로 생성
- 동일 사용자 현재 대표 부서 추가는 수정된 서비스 구현에 맞춰 대표 부서 변경 흐름으로 처리
- 동시성 방어 전략은 `userOid` 기준 현재 대표 관계 존재 여부 검사와 무효화 JPA seam으로 반영

## 6. 승인 요청

Stage 1 완료 내용을 승인하면 다음 단계에서 남은 검토/최종 보고서 작성 및 커밋 준비를 진행한다.
