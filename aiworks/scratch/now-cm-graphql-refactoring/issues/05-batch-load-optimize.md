# GqlBatchLoadHelper 최적화/청킹/동시성 (H-5 + M-8 + M-11)

Status: needs-triage

## Parent

`aiworks/scratch/now-cm-graphql-refactoring/PRD.md`

## What to build

`GqlBatchLoadHelper#loadChildList()`의 다음 세 가지 결함을 동시 해결한다.

1. **H-5** IN절을 매 호출 `JsonUtil.objectToString` / `JsonUtil.toStringList`로 직렬화/���직렬화 → `List<String>`을 그대로 전달하도록 변경
2. **M-8** `isAll(true)`로 부모 카디널리티 폭증 시 메모리 OOM 위험 → 부모 OID 리스트를 청크(CHUNK=500)��� 분할
3. **M-11** `context.delete()`의 동시성 race condition → consumed 플래그 또는 별도 키로 변경

## ���경 대상

- `com.nowone.cm.graphql.controller.GqlBatchLoadHelper`
  - `OpType.IN`에 `List<String>` 직접 전달
  - 청크 분할 유틸(`chunked(list, size)`) 도입
  - `context.delete()` → `context.put("_consumed", Boolean.TRUE)` 또는 별도 키 패턴
  - `statusContextKey` 상수화
- `com.nowone.cm.data.search.SearchParam.Builder#addColumn`이 `List<?>` keyword를 허용하는지 확인. 불가하다면 `SearchColumn`에 `OpType.IN + List` 조합 명시.
- `com.nowone.cm.data.search.OpType` enum, `SearchColumn` 데이터 구조 점검 (필요 시)

## Acceptance criteria

- [ ] `JsonUtil.objectToString(oidList)` 호출이 제거됨 (grep으로 0건 확인)
- [ ] IN절에 `List<String>`이 그대로 전달됨
- [ ] 부모 OID가 1만 건일 때 청크 500건씩 분할되어 처리됨
- [ ] 동일 키에 동시 2회 이상 호출 시 race condition 발생하지 않음
- [ ] `GqlBatchLoadHelperTest` 보강
  - IN절 keyword가 JSON 문자열이 아닌 List 형태로 전달되는지 검���
  - 청크 분할 단위 테스트
  - consumed 플래그 동작 테스트
- [ ] 기존 테스트(`shouldUseInOp_whenMultipleParents` 등) 갱신
  - JSON 역직렬화 가정 제거

## 의존성

- `SearchParam` / `SearchColumn` / `OpType` 구조 확인 후 진행

## Blocked by

- None

## Blocked (후속 작업)

- 없음

## 참고

- 분석 보고서: `aiworks/tech/now-cm-graphql-refactoring-analysis_20261006.md` §2 H-5, §3 M-8, M-11
- `OpType.IN` 처리 어댑터(`DefaultMapDataAdapter`, `*JPAAdapter`) 동작 점검 필요

## Comments
