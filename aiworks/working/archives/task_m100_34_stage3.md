# now-hr 프로젝트 미기능 구현, 오류, 리팩토링 Stage 3 완료 보고서

## 1. 작업 개요

- 이슈: #34
- 마일스톤: m100
- 작업 브랜치: `local/task34`
- 수행계획서: `aiworks/plans/task_m100_34.md`
- 구현계획서: `aiworks/plans/task_m100_34_impl.md`
- Stage: 3 - 부서 사용자 흐름 보완

## 2. 작업 방향

부서 사용자 `jobName` 보강 책임은 #36 구현 결과와 동일하게 GraphQL 서비스 계층에 둔다.

1. `DefaultHrGroupUserService`는 repository 기반 부서 사용자 조회와 기본 CRUD만 담당한다.
2. `DefaultHrGroupUserGqlService`는 GraphQL 응답 projection 계층으로서 `jobOid`를 `jobName`으로 변환한다.
3. 코드명 조회는 기존 패턴대로 `ShareModelInterService.getCodeMap("JOB")`를 사용한다.
4. Production 코드는 변경하지 않고, 책임 분리와 #36 회귀 방지를 테스트로 고정한다.

## 3. 변경 내용

### 3.1 service 계층 책임 테스트 추가

- 파일: `now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrGroupUserServiceTest.java`
- 추가 검증:
  - `groupList(groupType, userOid)`가 `SearchParam`에 `userOid`, `groupType` 조건을 구성한다.
  - `repository.list(sp)` 결과를 그대로 반환한다.
  - service 계층은 `jobName`을 조립하지 않는다.
  - `getUserCount(groupType)`는 repository로 위임한다.

### 3.2 GraphQL 계층 jobName 보강 테스트 추가

- 파일: `now-hr/now-hr-graphql-service-default/src/test/java/com/nowone/hr/graphql/service/impl/DefaultHrGroupUserGqlServiceTest.java`
- 추가 검증:
  - `list(SearchParam)`에서 2건 이상의 DTO에 대해 `JOB` 코드맵을 1회만 조회해 `jobName`을 설정한다.
  - 원본 DTO는 변경하지 않고 결과 DTO에만 `jobName`을 설정한다.
  - `listWithPage(SearchParam)`에서 2건 이상의 DTO에 대해 `jobName`을 설정하고 `page`, `size`, `totalCount`를 보존한다.
  - `listWithPage(SearchParam)` 빈 페이지는 코드맵을 조회하지 않고 원본 메타데이터를 보존한다.
  - `get(String oid)` 단건 결과에도 `jobName`을 설정한다.
  - 빈 목록은 코드맵을 조회하지 않는다.

## 4. 사전 조사 및 판단

### 4.1 #36 완료 범위 확인

- `aiworks/report/task_m100_36_report.md`에 따르면 #36은 `DefaultHrGroupUserGqlService`에서 `list`, `listWithPage`의 `jobName` 보강을 완료했다.
- `PageResult`의 `page`, `size`, `totalCount` 보존이 #36 완료 기준에 포함되어 있다.

### 4.2 코드명 조회 패턴

- 현재 now-hr GraphQL 이름 보강은 `listShareCode()`가 아니라 `ShareModelInterService.getCodeMap(...)` 기반이다.
- `DefaultHrUserGqlService`도 직위/직급/직책 표시명을 `getCodeMap("POSITION")`, `getCodeMap("GRADE")`, `getCodeMap("DUTY")`로 보강한다.
- `DefaultHrGroupUserGqlService`는 동일 패턴으로 `getCodeMap("JOB")`를 사용한다.

### 4.3 위험 요소

- `DefaultShareModelInterService`의 코드맵 캐시 TTL 동안 ShareCode 이름 변경이 즉시 반영되지 않을 수 있다.
- 이번 Stage 3에서는 기존 #36의 책임 분리를 유지하는 것이 목적이므로 ShareCode 캐시 무효화 정책은 변경하지 않는다.

## 5. 검증 결과

### 5.1 TODO 검색

- 도구: `grep`
- 대상: `now-hr/**/*.java`
- 검색어: `TODO Code 어떻게 가져올지 고민`, `@TODO`, `TODO`
- 결과: 매칭 없음

### 5.2 LSP diagnostics

- `DefaultHrGroupUserGqlServiceTest.java`: 오류 없음
- `DefaultHrGroupUserServiceTest.java`: LSP 초기화 타임아웃으로 진단을 수집하지 못했다.
- 판단: 관련 Gradle 컴파일, 테스트, 빌드가 성공했으므로 실제 Java 컴파일 오류는 없는 것으로 확인했다.

### 5.3 테스트 및 빌드

```bash
./gradlew :now-hr:now-hr-service-default:test :now-hr:now-hr-graphql-service-default:test :now-hr:now-hr-service-default:build :now-hr:now-hr-graphql-service-default:build
```

- 결과: 성공

### 5.4 graphify 갱신

```bash
graphify update .
```

- 결과: 성공
- 비고: `graph.html`은 노드 수 제한으로 생성 생략되었고, `graph.json` 및 `GRAPH_REPORT.md`는 갱신되었다.

### 5.5 Oracle 리뷰 반영

- Oracle 리뷰 결과: Stage 3 구조는 맞지만 #36의 “목록당 `getCodeMap("JOB")` 1회 조회” 회귀를 1건짜리 테스트만으로는 충분히 고정하지 못한다는 지적을 받았다.
- 반영 내용:
  - `list_shouldAttachJobNameWithSingleCodeMapLookup`을 2건 이상의 DTO로 보강
  - `listWithPage_shouldAttachJobNameAndPreservePageMetadata`를 2건 이상의 DTO로 보강
  - 두 테스트 모두 `getCodeMap("JOB")` 1회 호출과 각 DTO의 `jobName` 보강을 함께 검증
  - 동일 Gradle 검증 명령과 `graphify update .` 재실행

## 6. 영향 범위

- Production 코드 변경 없음
- 부서 사용자 service 계층 책임 테스트 추가
- 부서 사용자 GraphQL 계층 `jobName` 보강 회귀 테스트 추가
- DB/GraphQL 스키마 변경 없음
- WebUI 변경 없음
- ShareCode/ShareModel 캐시 정책 변경 없음

## 7. 다음 단계

작업지시자 승인 후 Stage 4에서 가상그룹 및 이벤트 리스너 흐름 보완을 진행한다. Stage 4에서는 부서/가상그룹 캐시 무효화, path 보정, 이벤트 리스너 Bean 등록 흐름을 중심으로 확인한다.

## 8. 승인 요청

Stage 3 부서 사용자 흐름 보완 및 회귀 테스트 추가를 완료했다. Stage 4 진행 승인을 요청한다.
