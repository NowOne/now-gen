# 부서 사용자 목록 jobName 추가 구현 계획서

## 1. 작업 개요

- 이슈: #36
- 제목: [FEATURE]부서 사용자 목록에서 사용자의 job 이름 추가
- 마일스톤: m100
- 작업 브랜치: `local/task36`
- 수행계획서: `aiworks/plans/task_m100_36.md`

## 2. 구현 방향

`HrGroupUser.DTO`와 GraphQL Schema에는 이미 `jobName` 필드가 존재한다. 또한 `DefaultHrGroupUserGqlService.processDTO()`는 단건 경로에서 `shareModelService.getCodeMap("JOB")`를 사용해 `jobOid`를 `jobName`으로 변환하고 있다.

이번 구현은 신규 필드나 신규 계약을 추가하지 않고, `DefaultHrGroupUserGqlService`에서 `list(SearchParam)`과 `listWithPage(SearchParam)`를 override하여 목록 결과에도 동일한 직무명 변환을 적용하는 방식으로 진행한다. 목록 처리에서는 `JOB` 코드 맵을 한 번만 조회한 뒤 각 DTO에 적용해 불필요한 반복 조회를 피한다.

## 3. 현재 구조 요약

- GraphQL Query 진입점
  - `now-hr/now-hr-graphql-service-default-controller/src/main/java/com/nowone/hr/graphql/controller/HrGroupUserQueryGqlController.java`
  - 공통 Query Controller를 통해 GraphQL 요청을 서비스로 위임한다.
- GraphQL Service 구현
  - `now-hr/now-hr-graphql-service-default/src/main/java/com/nowone/hr/graphql/service/impl/DefaultHrGroupUserGqlService.java`
  - 현재 단건 응답용 `processDTO()`에서 `jobName`을 설정한다.
- 공통 GraphQL Service
  - `now-cm/now-cm-graphql-service/src/main/java/com/nowone/cm/graphql/service/abst/AbstractGqlService.java`
  - 기본 `list`, `listWithPage`는 도메인 서비스 결과를 그대로 반환한다.
- DTO
  - `now-hr/now-hr-cmm/src/main/java/com/nowone/hr/cmm/dto/HrGroupUser.java`
  - `HrGroupUser.DTO`에 `jobName` 필드가 이미 존재한다.
- Share 코드 맵
  - `now-share/now-share-inter/src/main/java/com/nowone/share/inter/ShareModelInterService.java`
  - `getCodeMap("JOB")` 결과는 `jobOid`로 조회 가능한 `Map<String, String>`이다.

## 4. 단계별 구현 계획

### Stage 1. 반환 타입과 기존 후처리 구조 확인

- 대상 파일
  - `now-hr/now-hr-graphql-service-default/src/main/java/com/nowone/hr/graphql/service/impl/DefaultHrGroupUserGqlService.java`
  - `now-cm/now-cm-graphql-service/src/main/java/com/nowone/cm/graphql/service/abst/AbstractGqlService.java`
  - 필요 시 `now-cm` 공통 페이징 응답 DTO
- 작업 내용
  1. `list(SearchParam)` 반환 타입과 `listWithPage(SearchParam)` 반환 타입을 확인한다.
  2. `processDTO()`의 builder 사용 방식과 null 처리 방식을 확인한다.
  3. 목록 결과에 적용할 공통 보조 메서드가 필요한지 결정한다.
- 완료 기준
  - 목록/페이징 목록의 후처리 위치와 반환 타입이 명확해진다.
  - 구현 전 소스 변경 범위가 `DefaultHrGroupUserGqlService` 중심으로 확정된다.
- 완료 보고서
  - `aiworks/working/task_m100_36_stage1.md`

### Stage 2. 일반 목록 list 결과 jobName 적용

- 대상 파일
  - `now-hr/now-hr-graphql-service-default/src/main/java/com/nowone/hr/graphql/service/impl/DefaultHrGroupUserGqlService.java`
- 작업 내용
  1. `list(SearchParam searchParam)`를 override한다.
  2. 상위 또는 내부 서비스의 기존 목록 조회 흐름을 유지한다.
  3. `Map<String, String> jobMap = shareModelService.getCodeMap("JOB")`를 목록 처리당 한 번만 조회한다.
  4. 각 `HrGroupUser.DTO`의 `jobOid`가 있으면 `jobMap.get(jobOid)` 결과를 `jobName`에 설정한다.
  5. 단건 `processDTO()`와 동일한 DTO builder 패턴을 사용한다.
- 완료 기준
  - `list(SearchParam)` 결과의 모든 DTO에 가능한 경우 `jobName`이 설정된다.
  - 기존 목록 조회 조건, 정렬, 필터링 흐름은 변경하지 않는다.
- 완료 보고서
  - `aiworks/working/task_m100_36_stage2.md`

### Stage 3. 페이징 목록 listWithPage 결과 jobName 적용

- 대상 파일
  - `now-hr/now-hr-graphql-service-default/src/main/java/com/nowone/hr/graphql/service/impl/DefaultHrGroupUserGqlService.java`
  - 필요 시 공통 페이징 응답 DTO 사용부
- 작업 내용
  1. `listWithPage(SearchParam searchParam)`를 override한다.
  2. 기존 페이징 응답의 페이지 정보와 총 건수 정보는 그대로 유지한다.
  3. 페이징 응답 내부의 `HrGroupUser.DTO` 목록에 Stage 2와 동일한 `jobName` 변환을 적용한다.
  4. 페이징 응답 객체 재생성 또는 내부 목록 변환 방식은 기존 공통 타입의 불변성/가변성에 맞춘다.
- 완료 기준
  - `listWithPage(SearchParam)` 결과의 DTO 목록에 가능한 경우 `jobName`이 설정된다.
  - 페이징 메타데이터가 손실되거나 변경되지 않는다.
- 완료 보고서
  - `aiworks/working/task_m100_36_stage3.md`

### Stage 4. 검증 및 최종 문서화

- 대상
  - 수정된 Java 파일 전체
  - 관련 Gradle 모듈
  - 작업 문서
- 작업 내용
  1. 수정 Java 파일의 LSP diagnostics를 확인한다.
  2. 관련 모듈 빌드를 실행한다.
     - 우선 대상: `./gradlew :now-hr:now-hr-graphql-service-default:build`
     - 필요 시 관련 모듈: `./gradlew :now-hr:build`
  3. 단계별 완료 보고서를 작성한다.
  4. 최종 결과 보고서를 작성한다.
  5. `aiworks/todos/todo_20260616.md`의 #36 상태를 최종 진행 상태에 맞게 갱신한다.
- 완료 기준
  - LSP diagnostics에 오류가 없다.
  - 관련 Gradle 빌드가 성공한다.
  - `aiworks/report/task_m100_36_report.md`가 작성된다.
  - 오늘 할일 문서의 #36 상태가 갱신된다.
- 완료 보고서
  - `aiworks/working/task_m100_36_stage4.md`
  - `aiworks/report/task_m100_36_report.md`

## 5. 구현 제외 범위

- `HrGroupUser.DTO` 또는 GraphQL Schema에 신규 필드를 추가하지 않는다.
- `ShareModelInterService` 신규 계약을 추가하지 않는다.
- `now_share_code`, `now_hr_group_user` 등 DB 스키마를 변경하지 않는다.
- WebUI JavaScript, Thymeleaf 템플릿, 화면 레이아웃을 변경하지 않는다.
- 이슈 #36 범위를 벗어난 HR 사용자/부서 기능을 리팩터링하지 않는다.

## 6. 검증 계획

1. `lsp_diagnostics`로 수정 Java 파일 오류 확인
2. `./gradlew :now-hr:now-hr-graphql-service-default:build`
3. 필요 시 `./gradlew :now-hr:build`
4. `git status --short --branch`로 의도한 파일만 변경되었는지 확인

## 7. 승인 요청

위 4단계 구현 계획으로 진행해도 되는지 승인 요청한다. 승인 후 Stage 1부터 순서대로 진행하고, 각 단계 완료 후 단계별 완료 보고서를 작성한 뒤 다음 단계 승인 요청에서 멈춘다.
