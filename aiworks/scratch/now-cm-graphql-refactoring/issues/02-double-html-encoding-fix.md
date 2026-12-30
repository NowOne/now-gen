# 이중 HTML 인코딩 버그 수정 (H-2)

Status: needs-triage

## Parent

`aiworks/scratch/now-cm-graphql-refactoring/PRD.md`

## What to build

현재 `CmGraphQLException#getMessage()`는 HTML 인코딩된 문자열을 반환하고, `AbstractDataFetcherExceptionResolver.getMessage()`도 인코딩된 값을 그대로 반환하며, `getGraphQLError()`는 다시 `Encode.forHtml()`로 감싼 문자열. 결과적으로 사용자에게 `&amp;lt;b&amp;gt;`처럼 두 번 인코딩된 문자열이 노출된다.

인코딩 책임을 **출력 직전 1회**로 단일화한다.

## 변경 대상

- `com.nowone.cm.graphql.exception.CmGraphQLException#getMessage()`
  - `Encode.forHtml()` 제거. 원본 메시지 그대로 반환
  - `unwrappedMessage()` private 헬퍼 도입
- `com.nowone.cm.graphql.exception.AbstractDataFetcherExceptionResolver#getMessage()`
  - 다국어 해석 + `Encode.forHtml()` 1회만 적용
- `com.nowone.cm.graphql.exception.AbstractDataFetcherExceptionResolver#getGraphQLError()`
  - `Encode.forHtml(getMessage(...))` 중첩 호출 제거. `getMessage()`가 이미 인코딩된 값을 반환하므로 그대로 사용

## Acceptance criteria

- [ ] `<b>`, `<i>` 의도된 HTML 마크업이 클라이언트에 정상 렌더링됨
- [ ] XSS 페이로드(`<script>alert(1)</script>`)가 인코딩되어 안전하게 ��시됨
- [ ] 다국어 메시지(`msgId` 기반)가 정상 동작
- [ ] 단위 테스트에 다음 케이스가
  - CmException이 아닌 cause → 인코딩 1회
  - CmException + msgId 있음 → 다국어 + 인코딩 1회
  - 다국어 번역 누락 시 fallback + 인코딩 1회
- [ ] 기존 응답의 `extensions.message` 키 값이 인코딩된 형태로 유지됨(하위 호환)

## 의존성

- 이슈 01과 같이 수행할 것을 권장(공통 Resolver 구조 변경에 동반)

## Blocked by

- 권장: 이슈 01 (동일 클래스 동일 메소드 시그니처 변경)

## Blocked (후속 작업)

- 이슈 04 (deprecated `GraphQLException` 상속 제거 시 getMessage 오버라이드 로직 재검토)

## 참고

- 분석 보고서: `aiworks/tech/now-cm-graphql-refactoring-analysis_20261006.md` §2 H-2
- OWASP Encoder 1.4.0 (`Encode.forHtml`)

## Comments
