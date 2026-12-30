# ShareCode 목록 조회 기능 추가 구현 계획서

## 1. 작업 개요

- 이슈: #35
- 제목: ShareCode의 목록를 가져오는 기능추가
- 마일스톤: m100
- 작업 브랜치: `local/task35`
- 수행계획서: `aiworks/plans/task_m100_35.md`

## 2. 구현 방향

`now-share-inter`는 다른 프로젝트의 서비스에서 Share 도메인 기능을 사용하기 위한 Java 인터페이스 계층이다. 따라서 이번 구현은 GraphQL 또는 자체 UI를 추가하지 않고, 다른 서비스가 ShareCode 목록을 직접 사용할 수 있도록 `ShareModelInterService` 계약과 `DefaultShareModelInterService` 구현을 보강한다.

기존 `getCodeMap(String codeType)`는 `oid -> codeName` 맵 반환 용도이므로 유지한다. 신규 기능은 oid 목록을 받아 `oid -> ShareCode.DTO` 맵을 반환하는 명시 메서드를 추가하여, 호출 서비스가 필요한 ShareCode 원본 DTO를 직접 사용할 수 있게 한다.

## 3. 현재 구조 요약

- 인터페이스
  - `now-share/now-share-inter/src/main/java/com/nowone/share/inter/ShareModelInterService.java`
  - 현재 메서드: `getConfig()`, `getCodeMap(String codeType)`, `listCommonIpFilter(String compOid)`, `listIpFilter(String entityType, String entityOid)`
- 구현체
  - `now-share/now-share-inter-default/src/main/java/com/nowone/share/inter/impl/DefaultShareModelInterService.java`
  - `ShareCodeService.list(SearchParam)`로 ShareCode를 조회한다.
  - 기존 `getCodeMapByCodeType(String codeType)`는 `useYn=Y` 필터와 `sortOrder` 정렬 후 맵으로 변환한다.
- DTO
  - `now-share/now-share-cmm/src/main/java/com/nowone/share/cmm/dto/ShareCode.java`
  - `ShareCode.DTO`는 `codeType`, `code`, `codeName`, `codeNote`, `sortOrder`, `useYn` 필드를 가진다.

## 4. 단계별 구현 계획

### Stage 1. Inter 계약 추가

- 대상 파일
  - `now-share/now-share-inter/src/main/java/com/nowone/share/inter/ShareModelInterService.java`
- 작업 내용
  1. `ShareCode.DTO` import를 추가한다.
  2. `Map<String, ShareCode.DTO> listShareCode(List<String> oidList)` 메서드를 추가한다.
  3. JavaDoc에 “다른 프로젝트 서비스에서 oid 목록 기준 ShareCode DTO 맵을 가져오는 메서드”임을 명시한다.
- 완료 기준
  - 인터페이스에 목록 조회 계약이 명확히 추가된다.
  - 기존 `getCodeMap(String codeType)` 계약은 변경하지 않는다.
- 완료 보고서
  - `aiworks/working/task_m100_35_stage1.md`

### Stage 2. Inter 기본 구현 추가

- 대상 파일
  - `now-share/now-share-inter-default/src/main/java/com/nowone/share/inter/impl/DefaultShareModelInterService.java`
- 작업 내용
  1. `listShareCode(List<String> oidList)`를 구현한다.
  2. `oidList`가 `null` 또는 빈 목록이면 빈 `Map`을 반환한다.
  3. `SearchParam.toStr(oidList)`와 `OpType.IN`으로 `oid` IN 조건을 추가하여 `shareCodeService.list(sp)`를 호출한다.
  4. 결과가 `null` 또는 빈 목록이면 빈 `Map`을 반환한다.
  5. 조회 결과를 `oid -> ShareCode.DTO` 맵으로 변환한다.
- 완료 기준
  - `ShareModelInterService` 구현 컴파일이 가능하다.
  - 기존 `getCodeMap(String codeType)` 동작은 유지된다.
  - 목록 반환은 요청한 oid 기준의 `Map<String, ShareCode.DTO>` 형태로 안정적이다.
- 완료 보고서
  - `aiworks/working/task_m100_35_stage2.md`

### Stage 3. 중복 로직 정리 및 하위 호환성 확인

- 대상 파일
  - `now-share/now-share-inter-default/src/main/java/com/nowone/share/inter/impl/DefaultShareModelInterService.java`
- 작업 내용
  1. `listShareCode(List<String> oidList)`와 기존 `getCodeMapByCodeType(String codeType)`의 역할이 겹치지 않도록 메서드 책임을 분리한다.
  2. 기존 `getCodeMapByCodeType(String codeType)`는 반환 타입과 캐시 키를 변경하지 않는다.
  3. 기존 캐시(`SHARE_CODE_{codeType}`)는 코드맵 전용으로 유지한다.
- 완료 기준
  - 신규 oid 목록 기반 DTO 맵 메서드와 기존 codeType 기반 코드명 맵 메서드의 책임이 명확히 구분된다.
  - 기존 호출부의 반환 타입, 캐시 키, 동작이 변경되지 않는다.
- 완료 보고서
  - `aiworks/working/task_m100_35_stage3.md`

### Stage 4. 검증 및 최종 문서화

- 대상
  - 수정된 Java 파일 전체
  - 관련 Gradle 모듈
- 작업 내용
  1. 수정 파일 LSP diagnostics를 확인한다.
  2. 관련 모듈 빌드를 실행한다.
     - 우선 대상: `./gradlew :now-share:now-share-inter:build :now-share:now-share-inter-default:build`
     - 필요 시 전체 관련 빌드: `./gradlew :now-share:build`
  3. 최종 결과 보고서를 작성한다.
  4. `aiworks/todos/todo_20260616.md`의 #35 상태를 최종 진행 상태에 맞게 갱신한다.
- 완료 기준
  - LSP diagnostics에 오류가 없다.
  - 관련 Gradle 빌드가 성공한다.
  - `aiworks/report/task_m100_35_report.md`가 작성된다.
- 완료 보고서
  - `aiworks/working/task_m100_35_stage4.md`
  - `aiworks/report/task_m100_35_report.md`

## 5. 구현 제외 범위

- `now-share-inter`에 GraphQL Resolver 또는 GraphQL Service를 추가하지 않는다.
- `now-share-inter` 자체 UI 또는 WebUI 화면을 만들지 않는다.
- `now-cm-webui`의 `fetchShareCode()` 또는 화면 JavaScript는 수정하지 않는다.
- ShareCode 신규 테이블, 신규 도메인, 신규 JPA Repository를 만들지 않는다.

## 6. 검증 계획

1. `lsp_diagnostics`로 수정 Java 파일 오류 확인
2. `./gradlew :now-share:now-share-inter:build :now-share:now-share-inter-default:build`
3. 필요 시 `./gradlew :now-share:build`
4. `git status --short --branch`로 의도한 파일만 변경되었는지 확인

## 7. 승인 요청

위 4단계 구현 계획으로 진행해도 되는지 승인 요청한다. 승인 후 Stage 1부터 순서대로 진행하고, 각 단계 완료 후 단계별 완료 보고서를 작성한 뒤 다음 단계 승인 요청에서 멈춘다.
