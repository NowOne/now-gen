# ShareCode 목록 조회 기능 추가 Stage 3 완료 보고서

## 1. 단계 개요

- 이슈: #35
- 단계: Stage 3. 중복 로직 정리 및 하위 호환성 확인
- 작업 브랜치: `local/task35`
- 구현 계획서: `aiworks/plans/task_m100_35_impl.md`

## 2. 점검 내용

신규 `listShareCode(List<String> oidList)`와 기존 `getCodeMap(String codeType)`의 책임을 비교하고, 기존 호출부가 영향을 받지 않는지 확인했다.

## 3. 확인 결과

### 3.1 기존 `getCodeMap(String codeType)`

- 역할: `codeType` 기준으로 사용 가능한 ShareCode를 조회해 `oid -> codeName` 맵을 반환한다.
- 캐시: `SHARE_CODE_{codeType}` 키를 사용하는 코드명 맵 캐시를 유지한다.
- 기존 호출부:
  - `now-hr/now-hr-graphql-service-default/src/main/java/com/nowone/hr/graphql/service/impl/DefaultHrUserGqlService.java`
- 결과: 반환 타입, 캐시 키, 조회 조건을 변경하지 않았다.

### 3.2 신규 `listShareCode(List<String> oidList)`

- 역할: 다른 프로젝트 서비스가 oid 목록 기준으로 ShareCode 원본 DTO를 조회할 수 있도록 `oid -> ShareCode.DTO` 맵을 반환한다.
- 조회 방식: `SearchParam.toStr(oidList)`와 `OpType.IN`을 사용해 기존 `ShareCodeService.list(SearchParam)` 흐름을 재사용한다.
- 캐시: 코드명 맵 캐시와 책임이 다르므로 별도 캐시를 추가하지 않았다.
- 결과: 기존 `getCodeMap`과 역할이 겹치지 않는다.

## 4. Stage 3 정리 변경

Stage 2 완료 후 `DefaultShareModelInterService`에 실제 구현이 추가되었으므로, `ShareModelInterService`의 `listShareCode(List<String> oidList)`를 `default` 메서드에서 명시 인터페이스 메서드로 정리했다.

이 변경으로 향후 다른 구현체가 추가될 때 `listShareCode` 구현 누락이 컴파일 단계에서 드러난다.

### 수정 파일

- `now-share/now-share-inter/src/main/java/com/nowone/share/inter/ShareModelInterService.java`

## 5. 검증 결과

### 기존 호출부 검색

- `getCodeMap(String codeType)` 기존 호출부가 유지됨을 확인했다.
- 신규 `listShareCode(List<String> oidList)`는 inter 인터페이스와 기본 구현체에만 추가되어 기존 호출 흐름과 충돌하지 않는다.

### Gradle 빌드

```bash
./gradlew :now-share:now-share-inter:build :now-share:now-share-inter-default:build
```

- 결과: 성공
- 확인 내용:
  - `now-share-inter` 빌드 성공
  - `now-share-inter-default` 빌드 성공
  - 명시 인터페이스 전환 후 구현체 누락 없음

## 6. 다음 단계

승인 후 Stage 4를 진행한다.

Stage 4에서는 최종 검증, 최종 보고서 작성, 오늘 할일 문서 상태 갱신을 진행한다.
