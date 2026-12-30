# ShareCode 목록 조회 기능 추가 Stage 1 완료 보고서

## 1. 단계 개요

- 이슈: #35
- 단계: Stage 1. Inter 계약 추가
- 작업 브랜치: `local/task35`
- 구현 계획서: `aiworks/plans/task_m100_35_impl.md`

## 2. 작업 내용

`ShareModelInterService`에 다른 프로젝트 서비스에서 oid 목록 기준 ShareCode DTO 맵을 조회할 수 있는 inter 계약을 추가했다.

### 수정 파일

- `now-share/now-share-inter/src/main/java/com/nowone/share/inter/ShareModelInterService.java`

### 주요 변경

1. `ShareCode.DTO` 사용을 위해 `com.nowone.share.cmm.dto.ShareCode` import를 추가했다.
2. `Map<String, ShareCode.DTO> listShareCode(List<String> oidList)` 메서드를 추가했다.
3. Stage 1 완료 시점에 기존 구현체 컴파일이 깨지지 않도록 `default` 메서드로 추가했다.
4. 실제 조회 구현은 Stage 2에서 `DefaultShareModelInterService`에 override 형태로 추가한다.

## 3. 구현 원칙 준수

- `now-share-inter`는 다른 프로젝트 서비스에서 사용하는 Java 인터페이스로만 다뤘다.
- GraphQL Resolver/Service는 추가하지 않았다.
- 자체 UI 또는 WebUI 화면은 추가하지 않았다.
- 기존 `getCodeMap(String codeType)` 계약은 변경하지 않았다.

## 4. 검증 결과

### Gradle 빌드

```bash
./gradlew :now-share:now-share-inter:build
```

- 결과: 성공
- 확인 내용: `now-share-inter` 모듈 컴파일 및 빌드 성공

### LSP diagnostics

- 실행 대상: `now-share/now-share-inter/src/main/java/com/nowone/share/inter/ShareModelInterService.java`
- 결과: 실패
- 사유: 코드 오류가 아니라 로컬 `jdtls` 실행 스크립트가 Python으로 해석되는 환경 문제 발생

오류 요약:

```text
SyntaxError: invalid syntax
```

Gradle 빌드는 성공했으므로 Stage 1 코드 변경 자체의 컴파일 오류는 확인되지 않았다.

## 5. 다음 단계

승인 후 Stage 2를 진행한다.

Stage 2에서는 `DefaultShareModelInterService`에 `listShareCode(List<String> oidList)` 실제 구현을 추가하고, 기존 `ShareCodeService.list(SearchParam)` 흐름을 재사용한다.
