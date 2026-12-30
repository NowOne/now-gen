# ShareCode 목록 조회 기능 추가 Stage 2 완료 보고서

## 1. 단계 개요

- 이슈: #35
- 단계: Stage 2. Inter 기본 구현 추가
- 작업 브랜치: `local/task35`
- 구현 계획서: `aiworks/plans/task_m100_35_impl.md`

## 2. 작업 내용

`DefaultShareModelInterService`에 oid 목록 기준 ShareCode DTO Map 조회 구현을 추가했다.

### 수정 파일

- `now-share/now-share-inter-default/src/main/java/com/nowone/share/inter/impl/DefaultShareModelInterService.java`
- `now-share/now-share-inter-default/build.gradle`

### 주요 변경

1. `DefaultShareModelInterService`에 `listShareCode(List<String> oidList)` override 구현을 추가했다.
2. `oidList`가 `null` 또는 빈 목록이면 빈 `Map`을 반환하도록 처리했다.
3. `SearchParam.toStr(oidList)`와 `OpType.IN`으로 `oid` IN 조건을 추가해 기존 `ShareCodeService.list(SearchParam)` 흐름을 재사용했다.
4. 조회 결과를 `oid -> ShareCode.DTO` 형태의 `Map<String, ShareCode.DTO>`로 변환했다.
5. 조회 결과에 `oid`가 없는 DTO는 맵 키로 사용할 수 없으므로 제외했다.
6. `now-share-inter-default` 단독 빌드에 필요한 `spring-context`, `gson` 의존성을 추가했다.

## 3. 구현 원칙 준수

- `now-share-inter` / `now-share-inter-default` 중심으로 구현했다.
- GraphQL Resolver/Service는 추가하지 않았다.
- 자체 UI 또는 WebUI 화면은 추가하지 않았다.
- 기존 `getCodeMap(String codeType)` 반환 타입, 캐시 키, 동작은 변경하지 않았다.

## 4. 검증 결과

### Gradle 빌드

```bash
./gradlew :now-share:now-share-inter:build :now-share:now-share-inter-default:build
```

- 결과: 성공
- 확인 내용:
  - `now-share-inter` 빌드 성공
  - `now-share-inter-default` 빌드 성공

### LSP diagnostics

- 실행 대상
  - `now-share/now-share-inter/src/main/java/com/nowone/share/inter/ShareModelInterService.java`
  - `now-share/now-share-inter-default/src/main/java/com/nowone/share/inter/impl/DefaultShareModelInterService.java`
- 결과: 실패
- 사유: 코드 오류가 아니라 로컬 `jdtls` 실행 스크립트가 Python으로 해석되는 환경 문제 발생

오류 요약:

```text
SyntaxError: invalid syntax
```

Gradle 빌드가 성공했으므로 Stage 2 코드 변경의 컴파일 오류는 확인되지 않았다.

## 5. 다음 단계

승인 후 Stage 3을 진행한다.

Stage 3에서는 신규 `listShareCode(List<String> oidList)`와 기존 `getCodeMap(String codeType)`의 책임 분리를 다시 확인하고, 하위 호환성 관점에서 불필요한 중복 또는 캐시 영향이 없는지 점검한다.
