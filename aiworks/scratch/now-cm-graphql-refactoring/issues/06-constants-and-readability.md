# 매직 스트링 상수화 · 가독성 정리 (M-1 + M-5 + L-1 + L-3 + L-4 + L-5)

Status: needs-triage

## Parent

`aiworks/scratch/now-cm-graphql-refactoring/PRD.md`

## What to build

`now-cm-graphql` 전반에 흩어진 매직 스트링과 스타일을 정돈한다.

1. **M-1** `CmDocumentGraphqlInterceptor`의 `"Document"`, `"Variables"` 문자열을 `public static final` 상수로 추출. `// TODO Auto-generated method stub` 제거.
2. **M-5** 다음 응답 키/prefix를 별도 상수 클래스로 추출:
   - `"GQL:"` → `GqlConstants.PATH_PREFIX`
   - `"useYn"`, `"itemStatus"` → `GqlConstants`
   - `"success"`, `"error"`, `"message"`, `"msgArgs"`, `"dataMap"`, `"errorId"` → `CmGraphQLErrorKeys`
   - 로그 prefix `"errorCode:"`, `"Exception:"`, `"errorMessage:"` → `AbstractDataFetcherExceptionResolver` 내부 상수
3. **L-1** `CmDocumentGraphqlInterceptor`의 `// TODO Auto-generated method stub` 제거
4. **L-3** `loggedInfoInterService` → `loginInfoService` (의미 명확화)
5. **L-4** `AbstractDataFetcherExceptionResolver#getGraphQLError()`의 불필요한 null 체크 순서 정리
6. **L-5** `getLogMsg()`의 `String +=` 누적 → 한 줄 포맷팅

## 변경 대상

- `com.nowone.cm.graphql.filter.CmDocumentGraphqlInterceptor`
  - `public static final String CTX_DOCUMENT = "gql.document";`
  - `public static final String CTX_VARIABLES = "gql.variables";`
  - TODO 주석 제거
- `com.nowone.cm.graphql.GqlConstants` (신규)
- `com.nowone.cm.graphql.exception.CmGraphQLErrorKeys` (신규)
- `com.nowone.cm.graphql.exception.AbstractDataFetcherExceptionResolver`
  - 로그 prefix 상수화
  - `getLogMsg` 리팩터
  - `getGraphQLError`의 null 체크 정리
- `com.nowone.cm.graphql.controller.AbstractBaseMutationGqlController`
- `com.nowone.cm.graphql.controller.AbstractBaseQueryGqlController`
- `com.nowone.cm.graphql.controller.GqlSchemaMappingAspect`
  - 위 셋의 `loggedInfoInterService` → `loginInfoService` 통��
  - `"GQL:"` prefix → `GqlConstants.PATH_PREFIX`

## Acceptance criteria

- [ ] `"GQL:"`, `"Document"`, `"Variables"`, `"useYn"`, `"itemStatus"`, `"success"`, `"error"`, `"message"`, `"msgArgs"`, `"dataMap"`, `"errorId"`, `"errorCode:"`, `"Exception:"`, `"errorMessage:"` 리터럴이 상수 참조로 변경됨
- [ ] `// TODO Auto-generated method stub` 0��� (grep)
- [ ] `loggedInfoInterService` 필드 0건 (grep, `loginInfoService`로 통일)
- [ ] 신규 상수 클래스 2개(`GqlConstants`, `CmGraphQLErrorKeys`) 추가
- [ ] 모든 도메인 서버 빌드 성공 (상수 public → 영향 없음)
- [ ] 응답 JSON 키/로그 포맷 100% 호환

## 의존성

- 이슈 01, 02 이후 진행 권장 (Resolver 구조 정리 후 상수 적용이 깔끔)

## Blocked by

- 권장: 이슈 01, 02

## 참고

- 분석 보고서: `aiworks/tech/now-cm-graphql-refactoring-analysis_20261006.md` §3 M-1, M-5, §4 L-1, L-3, L-4, L-5
- `com.nowone.cm.constant.CmConst` 등 기존 상수 컨벤션 참조

## Comments
