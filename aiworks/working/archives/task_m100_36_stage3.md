# 부서 사용자 목록 jobName 추가 Stage 3 완료 보고서

## 1. 작업 개요

- 이슈: #36
- 단계: Stage 3. 페이징 목록 listWithPage 결과 jobName 적용
- 작업 브랜치: `local/task36`
- 수행 계획서: `aiworks/plans/task_m100_36.md`
- 구현 계획서: `aiworks/plans/task_m100_36_impl.md`

## 2. 수정 대상

- `now-hr/now-hr-graphql-service-default/src/main/java/com/nowone/hr/graphql/service/impl/DefaultHrGroupUserGqlService.java`

## 3. 작업 내용

### 3.1 페이징 목록 후처리 추가

- `listWithPage(SearchParam searchParam)`를 override했다.
- 기존 조회 흐름은 `super.listWithPage(searchParam)`를 그대로 사용한다.
- 조회 결과가 `null`이거나 내부 목록이 없으면 원본을 그대로 반환한다.
- 내부 목록이 있으면 `processList(savedPage.getList())`로 후처리한다.

### 3.2 PageResult 메타데이터 보존

- `PageResult<T>`는 setter가 없는 불변 구조다.
- `new PageResult<>(processedList, savedPage.getPage(), savedPage.getSize(), savedPage.getTotalCount())`로 새 인스턴스를 생성했다.
- `page`, `size`, `totalCount`값이 손실되지 않는다.

### 3.3 JOB 코드 맵 반복 조회 방지 유지

- `PageResult` 후처리에서도 `processList()`를 재사용한다.
- `processList()`는 목록당 `shareModelService.getCodeMap("JOB")`를 1회만 호출한다.

## 4. 구현 결과

- `listWithPage(SearchParam)` 결과의 각 `HrGroupUser.DTO`에 `jobOid`가 있으면 `jobMap.get(jobOid)` 결과가 `jobName`으로 설정된다.
- 페이지 번호, 페이지 크기, 총 건수는 변경되지 않는다.
- 기존 페이징 조회 조건은 변경하지 않았다.

## 5. 검증 결과

### 5.1 Gradle 빌드

- 실행 명령:
  - `./gradlew :now-hr:now-hr-graphql-service-default:build`
- 결과: `BUILD SUCCESSFUL`

## 6. 변경 파일

- 소스
  - `now-hr/now-hr-graphql-service-default/src/main/java/com/nowone/hr/graphql/service/impl/DefaultHrGroupUserGqlService.java`
- 문서
  - `aiworks/working/task_m100_36_stage3.md`

## 7. 다음 단계

승인 후 Stage 4를 진행한다. Stage 4에서는 최종 LSP diagnostics 확인, 관련 모듈 빌드, 최종 결과 보고서 작성, 그리고 오늘 할일 문서 갱신을 수행한다.
