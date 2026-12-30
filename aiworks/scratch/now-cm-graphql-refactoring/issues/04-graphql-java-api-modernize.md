# graphql-java Deprecated API 제거 (H-4 + M-10)

Status: needs-triage

## Parent

`aiworks/scratch/now-cm-graphql-refactoring/PRD.md`

## What to build

1. **H-4** `CmGraphQLException`이 `graphql.GraphQLException`(deprecated since 14.0)을 상속. `RuntimeException implements GraphQLError`로 변경.
2. **M-10** `CmGraphQlMsgXssException#toSpecification()`가 graphql-java 21+에서 deprecated. 사���처가 없으면 클래스 자체를 제거.

## 변경 대상

- `com.nowone.cm.graphql.exception.CmGraphQLException`
  - `extends GraphQLException` → `extends RuntimeException implements GraphQLError`
  - `getMessage()` 시그니처 유지(원본 반환)
  - `getLocations()`, `getErrorType()`, `getExtensions()` 오버라이드 명시
- `com.nowone.cm.graphql.exception.CmGraphQlMsgXssException`
  - 사용처��� 없으면 **삭제**
  - 있을 경우 `toSpecification()` 호출 제거하고 graphql-java가 자동으로 생성하도록 위임
- 컨���머(10+ 도메인 서버)는 시그니처 변경 없음. 빌드만 확인.

## Acceptance criteria

- [ ] `CmGraphQLException`이 `RuntimeException implements GraphQLError`로 변경됨
- [ ] `CmGraphQLException` 소스에 `GraphQLException` import 없음
- [ ] `CmGraphQlMsgXssException`이 사용되지 않거나 deprecated 메소드 호출이 없음
- [ ] graphql-java 23.x 이상 버전(다음 마이너 업그레이드)에서 컴파일 경고 없음
- [ ] 모든 도메인 서버 빌드/단위 테스트 통과
- [ ] `extensions` 키(`success`, `error`, `msgArgs`, `dataMap`, `message`) 응답 형식 100% 호환

## 의존성

- 권장: 이슈 01, 02 완료 후 진행 (시그니처/책임 재조정과 동시 변경 가능)

## Blocked by

- 권장: 이슈 01, 02

## 참고

- 분석 보고서: `aiworks/tech/now-cm-graphql-refactoring-analysis_20261006.md` §2 H-4, §3 M-10
- graphql-java 14.0 release notes: `GraphQLException` deprecated
- graphql-java 21.0 release notes: `GraphQLError.toSpecification()` deprecated

## Comments
