# now-hr 프로젝트 미기능 구현, 오류, 리팩토링 Stage 2 완료 보고서

## 1. 작업 개요

- 이슈: #34
- 마일스톤: m100
- 작업 브랜치: `local/task34`
- 수행계획서: `aiworks/plans/task_m100_34.md`
- 구현계획서: `aiworks/plans/task_m100_34_impl.md`
- Stage: 2 - 사용자 정보 흐름 보완

## 2. 작업 방향 변경

Stage 1 검증 중 `DefaultHrUserServiceTest`의 `metaList` 기대값 불일치가 확인되었으나, 작업지시자 지시에 따라 사용자 메타 조립 책임을 `DefaultHrUserService`가 아니라 `DefaultHrUserInfoInterService`에 두는 구조로 확정했다.

따라서 이번 Stage 2에서는 다음 원칙으로 정리했다.

1. `DefaultHrUserService`는 사용자 기본 CRUD/조회와 이벤트 발행만 담당한다.
2. `HrUser.DTO.metaList` 조립은 `DefaultHrUserInfoInterService`의 사용자 정보 조회 경로에서 담당한다.
3. 사용자 메타 변경 후 stale cache 방지는 기존 `HrUserMetaEventListener`가 `hrUserCache`를 삭제하는 방식으로 유지한다.

## 3. 변경 내용

### 3.1 `DefaultHrUserService` metaList 조회 제거

- 파일: `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrUserService.java`
- 변경:
  - `HrUserMetaService` 의존성 제거
  - `get(String, boolean)`의 metaList 조회/결합 제거
  - `edit(HrUser.DTO)`의 저장 후 metaList 재조회/결합 제거
- 결과:
  - service 계층은 repository 결과를 그대로 반환한다.
  - inter-service 계층이 사용자 메타 결합 책임을 가진다.

### 3.2 `DefaultHrUserServiceTest` 계약 수정

- 파일: `now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrUserServiceTest.java`
- 변경:
  - service 계층 테스트에서 `HrUserMetaService` mock 제거
  - `get(...)`, `getByUserId(...)`, `edit(...)` 결과가 `metaList`를 조립하지 않는 것으로 기대값 변경
  - 이벤트 발행 시 `beforeDTO`도 metaList가 조립되지 않은 원본 사용자 DTO로 유지되는지 확인

### 3.3 `DefaultHrUserInfoInterServiceTest` 추가

- 파일: `now-hr/now-hr-inter-default/src/test/java/com/nowone/hr/inter/impl/DefaultHrUserInfoInterServiceTest.java`
- 추가 검증:
  - cache miss 시 `hrUserService.get(oid)`로 기본 사용자 정보를 가져온다.
  - `hrUserMetaService.listUser(oid)`로 metaList를 조회해 DTO에 결합한다.
  - metaList가 포함된 DTO를 `hrUserCache`에 저장한다.
  - cache hit 시 service/meta service를 다시 호출하지 않는다.
  - `getByUserId(userId)`는 `idToOidCache`/`getOid(userId)`를 통해 oid를 해석한 뒤 metaList 결합 조회로 위임한다.
  - `idToOidCache` hit 시 `hrUserService.getOid(userId)`를 다시 호출하지 않고 캐시된 oid로 metaList 결합 조회를 수행한다.

### 3.4 이벤트 리스너 캐시 무효화 테스트 추가

- 파일: `now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/event/HrUserMetaEventListenerTest.java`
- 추가 검증:
  - 사용자 메타 추가 시 `userOid` 기준으로 `hrUserCache`를 삭제한다.
  - 사용자 메타 수정 시 변경 전/후 `userOid`의 `hrUserCache`를 모두 삭제한다.
  - `userOid`가 없으면 캐시 삭제를 수행하지 않는다.
- 파일: `now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/event/HrUserEventListenerTest.java`
- 추가 검증:
  - 사용자 캐시 삭제 시 `hrUserCache`와 `USER:{userId}` id-to-oid 캐시를 함께 삭제한다.
  - oid/userId가 없으면 캐시 삭제를 수행하지 않는다.

## 4. 검증 결과

### 4.1 service 계층 metaList 조회 제거 확인

- 도구: `grep`
- 대상: `DefaultHrUserService.java`
- 검색어: `hrUserMetaService`, `metaList(`, `listUser(`
- 결과: 매칭 없음

### 4.2 LSP diagnostics

- `DefaultHrUserInfoInterServiceTest.java`: LSP 초기화 타임아웃으로 진단을 수집하지 못했다.
- `HrUserMetaEventListenerTest.java`: 오류 없음
- `HrUserEventListenerTest.java`: 오류 없음
- `DefaultHrUserService.java`: LSP가 제거된 `HrUserMetaService` import와 모듈 의존성을 계속 참조하는 stale 진단을 반환했다.
- 판단: 동일 파일은 Gradle `compileJava`와 모듈 빌드가 성공했으므로 실제 Java 컴파일 오류가 아니라 LSP 워크스페이스 인덱스/의존성 해석 문제로 분리한다.

### 4.3 테스트 및 빌드

```bash
./gradlew :now-hr:now-hr-service-default:test :now-hr:now-hr-inter-default:test :now-hr:now-hr-service-default:build :now-hr:now-hr-inter-default:build
```

- 결과: 성공

### 4.4 graphify 갱신

```bash
graphify update .
```

- 결과: 성공
- 비고: `graph.html`은 노드 수 제한으로 생성 생략되었고, `graph.json` 및 `GRAPH_REPORT.md`는 갱신되었다.

### 4.5 Oracle 리뷰 반영

- Oracle 리뷰 결과: 초기 Stage 2 변경은 구조 방향은 맞지만 `idToOidCache` hit 경로, 캐시 무효화 테스트, graphify 증거 확인이 부족하다는 지적을 받았다.
- 반영 내용:
  - `DefaultHrUserInfoInterServiceTest`에 `idToOidCache` hit 경로 테스트 추가
  - `HrUserMetaEventListenerTest` 추가
  - `HrUserEventListenerTest` 추가
  - `graphify-out/graph.json`, `graphify-out/GRAPH_REPORT.md` 존재 확인 후 `graphify update .` 재실행

## 5. 영향 범위

- 사용자 기본 service 계층의 metaList 조회 제거
- 사용자 정보 inter-service 계층의 metaList 조립 책임 테스트 보강
- 사용자 정보 inter-service의 oid 캐시 hit/miss 경로 테스트 보강
- 사용자/사용자메타 이벤트 리스너의 사용자 정보 캐시 무효화 테스트 보강
- DB/GraphQL 스키마 변경 없음
- WebUI 변경 없음
- 캐시 키 변경 없음
- 기존 `HrUserMetaEventListener`의 `hrUserCache` 무효화 흐름 유지

## 6. 다음 단계

작업지시자 승인 후 Stage 3에서 부서 사용자 흐름 보완을 진행한다. Stage 3에서는 #36에서 보강한 `jobName` 동작과 service/GraphQL 계층 책임 분리를 다시 확인한다.

## 7. 승인 요청

Stage 2 사용자 정보/metaList 책임 분리 및 검증을 완료했다. Stage 3 진행 승인을 요청한다.
