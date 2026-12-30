# ISSUE-04 대표 부서 변경 및 현재 대표 부서 유일성 최종 보고서

## 1. 작업 개요

- 프로젝트: `now-hr`
- 이슈: `aiworks/scratch/now-hr-domain-rules/issues/04-representative-dept-change-unique.md`
- 브랜치: `local/task04`
- 목표: 대표 부서 변경 시 기존 대표 관계를 무효화하고 새 대표 관계만 현재 대표 부서가 되도록 처리한다.

## 2. 승인된 정책 변경

이슈 원문의 “동일 사용자 현재 대표 부서 중복 생성 거부”는 작업지시자 승인에 따라 다음 정책으로 조정했다.

- 동일 사용자에게 현재 대표 부서가 이미 있는 상태에서 새 대표 부서를 추가하면 거부하지 않는다.
- 기존 현재 대표 관계를 `orgYn=N`, `useYn=N`으로 무효화한다.
- 새 관계를 `orgYn=Y`, `useYn=Y`인 현재 대표 부서로 저장한다.

## 3. 구현 내용

- `HrGroupUserService.changeRepresentativeDept(userOid, groupOid)` 추가
- `DefaultHrGroupUserService.add`에서 현재 대표 관계가 이미 있으면 대표 부서 변경 흐름으로 처리
- `HrGroupUserRepository.invalidateCurrentRepresentativeDept(userOid)` 추가
- JPA 저장소에서 현재 대표 관계만 무효화하는 벌크 업데이트 쿼리 추가
- Rest 저장소와 Rest 컨트롤러에 무효화 seam 추가
- 서비스 테스트를 수정된 정책에 맞춰 보정

## 4. 주요 변경 파일

- `now-hr/now-hr-service/src/main/java/com/nowone/hr/service/HrGroupUserService.java`
- `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupUserService.java`
- `now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrGroupUserServiceTest.java`
- `now-hr/now-hr-persistence/src/main/java/com/nowone/hr/persistence/HrGroupUserRepository.java`
- `now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/HrGroupUserJPAdapterRepository.java`
- `now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/repository/HrGroupUserJPARepository.java`
- `now-hr/now-hr-persistence-rest/src/main/java/com/nowone/hr/persistence/rest/HrGroupUserRestRepository.java`
- `now-hr/now-hr-persistence-rest-controller/src/main/java/com/nowone/hr/persistence/rest/controller/HrGroupUserRestRepositoryController.java`

## 5. 검증 결과

통과:

```bash
./gradlew :now-hr:now-hr-service-default:test --tests com.nowone.hr.service.impl.DefaultHrGroupUserServiceTest
./gradlew :now-hr:now-hr-persistence-rest:compileJava :now-hr:now-hr-persistence-rest-controller:compileJava :now-hr:now-hr-persistence-jpa:compileJava
graphify update .
```

참고:

```bash
./gradlew :now-hr:now-hr-service-default:test
```

- 전체 테스트는 기존 다른 테스트 fixture 문제로 실패한다.
- 이번 변경 대상 `DefaultHrGroupUserServiceTest`는 단독 통과했다.

## 6. 완료 판단

- 대표 부서 변경 시 기존 현재 대표 관계 무효화 반영
- 새 대표 관계만 현재 대표 부서가 되도록 서비스 흐름 반영
- 중복 현재 대표 부서 추가는 승인된 정책에 따라 대표 부서 변경으로 처리
- `userOid` 기준 저장소 무효화 seam으로 동시성 방어 경계 반영

## 7. 승인 요청

최종 보고서 승인 후 작업 브랜치 커밋 준비를 진행한다.
