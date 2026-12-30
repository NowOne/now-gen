---
mode: INTERACTIVE
---

# 일반 GraphQL 조회 결과 형식 완화 · Full HIGH

[후속 요청](../../plans/2026_12/task_local_now-js-query-values.md)에 따라 [gql.js](../../../now-ui/now-js/src/lib/web/gql.js)에서 `isQuery()`를 제거했다. 일반 호출은 연산 종류와 무관하게 스칼라·배열·null을 전달한다. 공통 CRUD는 기존처럼 `requireItem`으로 비어 있지 않은 `item` 객체를 요구한다. 빈 객체와 필드 누락 검사는 유지한다.

4회차 FINAL 후보 `2e8037180a34201444afab57f688ba5c6770586e`는 PASS다. 독립 검증자가 계약·CRUD 21건과 응답 조합 54건을 직접 확인했다. 단위 228건, 템플릿 8건, Chrome 개발 모드 6건, 타입 검사와 관리자 빌드가 통과했다. 실행 원본은 `build/nowjs-simple-*.log`에 있다. 결과 보고 후 사용자가 이 대화에서 “모두 커밋”을 지시해 현재 브랜치의 로컬 커밋을 승인했다.

## 단순화 전 검증 이력

- AC-01. [회귀 검사](../../../now-ui/now-js/test/gql.test.mjs)에서 변경 전 `true` 대신 `undefined`가 관찰됐다. 수정 후 문자열·숫자·불리언·배열을 모두 확인했다.
- AC-02. 변경 요청만 제외하는 첫 구현은 구독에도 적용되어 경계 검사에 실패했다. 조회에만 적용한 뒤 구독과 변경 요청, 빈 객체, 명시적 null, 필드 누락 및 공통 저장의 item 검사를 통과했다.

## 검사 근거

`now-ui/now-js`에서 다음 검사를 실행했다. 실행 원본은 `build/nowjs-query-values-*.log`에 있다. 저장소의 도메인 검사는 범위 밖으로 판정되어 별도 패키지 검사를 사용했다.

- `node --test test/gql.test.mjs test/ui-crud.test.mjs` 20건, `node --test` 225건, `node --disallow-code-generation-from-strings --test test/ui-template.test.mjs ../../scripts/test/nowjs-templates.test.mjs` 8건 통과.
- `tsc --noEmit`, `vite build --mode nowjs --outDir ../../build/nowjs-query-values-admin` 통과. 기존 500 kB 초과 청크 경고는 유지된다.
- `node browser/run.mjs all accordion info`에서 관련 Chrome 검사만 개발·미리보기 각각 6건 통과. 로컬 대역을 사용했으며 실제 서버에 저장하지 않았다.

기준은 `local/now-js-refac`의 `0999ea663e90faa47606a718599ec2bdd4edba2f`, 별도 인덱스의 검증 후보는 `a79816640a2f28adec4cdde692ee1824912092a8`이다. 사용자 지시에 따라 커밋하지 않았고 기본 인덱스는 유지했다.

## 독립 검증

- 1회차 후보 `b44a221f5a713e5353d7538b125effb356c8ffd5`는 FAIL이다. 조회와 변경을 함께 작성한 문서에서 첫 연산만 기준으로 판정했다. 주석과 연산 순서를 바꿔 실패를 재현한 뒤 지정한 `operationName`을 기준으로 검사하도록 보완했다.
- 2회차 후보 `88cdc4234c55ff932c85fb792bd3116a5b77df72`는 FAIL이다. 문자열에 포함된 연산 이름과 주석 기호를 구분하지 못했다. 조회 결과가 스칼라나 배열일 때만 문자열과 주석을 제외하고 최상위 조회 이름을 대조하도록 보완했다.
- 3회차 FINAL 판정은 PASS다. 구현에 참여하지 않은 `/root/verify_query_values`가 계약·CRUD 20건과 경계 사례 8건을 직접 실행하고 이전 실패의 해소 및 후보 일치를 확인했다. 전체 단위·템플릿·브라우저 검사와 관리자 빌드는 실행 원본, 타입 검사는 주관자가 확인한 종료 코드 0을 근거로 했다. 이후 사용자 요청에 따라 연산문 분석을 제거하고 4회차에 다시 검증했다.
