# 구현 계획서 - GqlBatchLoadHelper 최적화/청킹/동시성 (H-5 + M-8 + M-11) — #64

## 1. 기본 정보

| 항목 | 내용 |
|---|---|
| 이슈 번호 | #64 |
| 수행 계획서 | `aiworks/plans/task_m100_64.md` |
| 작업 브랜치 | `local/task64` |
| 단계 수 | 2 |

## 2. 단계별 산출물

### Stage 1: 소스 변경 + 단위 테스트 + 영향 컨슈머 모듈 ���드

**범위**

1. `SearchColumn.java` — `keyword: String` → `keyword: Object`
   - `getKeyword()` 반환 타입을 `Object`로 변경
   - `equals/hashCode/toString` 동작 유지

2. `SearchParam.java` — `addColumn(String, List<?>, OpType)` 오버로드 추가
   - 내부적으로 `SearchColumn(column, list, opType)` 생성
   - `SearchColumn(column, Object keyword, OpType)` 생성자 필요

3. `SearchUtil.java` — `isWhere()` IN/NOT_IN 분기 보강
   - `keyword instanceof List` → 직접 사용
   - 기존 JSON fallback 유지 (하위 호환)

4. `JpaCriteriaSupport.java` — `parseListValues(Path<?>, List<?>)` 오버로드 추가
   - IN/NOT_IN 분기에서 Object keyword 처리

5. `getKeyword()` 호출처 6건 캐스팅
   - `AmRoleSubjectJPAdapterRepository.java:189`
   - `HrUserJPAdapterRepository.java:538`
   - `JpaCriteriaSupport.java:506`
   - `SearchInput.java:154`
   - `SearchParam.java:426` (getColumnMap)
   - `AbstractLocalDataAdapter.java:199`
   - 각 호출처에서 `(String)` 캐스팅 또는 `String.valueOf()` 사용

6. `GqlBatchLoadHelper.java` — 3가지 결함 동시 수정
   - `JsonUtil.objectToString(oidList)` ���거
   - `addColumn(fkColumnName, oidList, OpType.IN)` (List 직접 전달)
   - `chunked(List<T>, int): List<List<T>>` private 유틸
   - `context.delete(statusContextKey)` → `context.put(CONTEXT_CONSUMED_KEY, Boolean.TRUE)`
   - 상수 `CHUNK_SIZE = 500`, `CONTEXT_CONSUMED_KEY = "_consumed"`
   - `Mono.fromCallable` → `Flux.fromIterable(chunked).flatMap(...)` 패턴

7. `GqlBatchLoadHelperTest.java` — JSON 가정 제거 + 신규 3-4건
   - 기존 `shouldUseInOp_whenMultipleParents`에서 `JsonUtil.toStringList` 호출 제거
   - 신규 TC: List keyword 직접 검증, 청크 분할 검증, consumed 플래그 검증

8. 영향 ���슈머 7+ 모듈 `build -x test` 검증

**Before/After 코드 스케치**

```java
// SearchColumn.java Before
public class SearchColumn implements Serializable {
    private final String column;
    private final String keyword;
    private final OpType opType;
    public String getKeyword() { return keyword; }
    public SearchColumn(String column, String keyword, OpType opType) {
        this.column = column; this.keyword = keyword; this.opType = opType;
    }
}

// SearchColumn.java After
public class SearchColumn implements Serializable {
    private final String column;
    private final Object keyword;  // ← String | List<?> | 기타
    private final OpType opType;
    public Object getKeyword() { return keyword; }  // ← 변경
    public SearchColumn(String column, String keyword, OpType opType) { ... }
    public SearchColumn(String column, Object keyword, OpType opType) {
        this.column = column; this.keyword = keyword; this.opType = opType;
    }
}
```

```java
// GqlBatchLoadHelper.java Before
if (dtoList.size() == 1) {
    spBuilder.addColumn(fkColumnName, parentOidGetter.apply(dtoList.get(0)), OpType.EQUAL);
} else {
    List<String> oidList = dtoList.stream().map(parentOidGetter).collect(Collectors.toList());
    spBuilder.addColumn(fkColumnName, JsonUtil.objectToString(oidList), OpType.IN);  // ← JSON 변환
}
if (itemStatus != null) {
    spBuilder.addColumn("itemStatus", itemStatus, OpType.EQUAL);
    context.delete(statusContextKey);  // ← race
}
return Mono.fromCallable(() -> { childService.list(spBuilder.build()); ... });

// GqlBatchLoadHelper.java After
List<P> dtoList = List.copyOf(parents);
String itemStatus = context.get(statusContextKey);
List<List<P>> chunks = chunked(dtoList, CHUNK_SIZE);

return Flux.fromIterable(chunks)
        .flatMap(chunk -> {
            SearchParam.Builder spBuilder = new SearchParam.Builder().isAll(true);
            if (chunk.size() == 1) {
                spBuilder.addColumn(fkColumnName, parentOidGetter.apply(chunk.get(0)), OpType.EQUAL);
            } else {
                List<String> oidList = chunk.stream().map(parentOidGetter).collect(Collectors.toList());
                spBuilder.addColumn(fkColumnName, oidList, OpType.IN);  // ← List 직접
            }
            if (itemStatus != null) {
                spBuilder.addColumn("itemStatus", itemStatus, OpType.EQUAL);
            }
            return Mono.fromCallable(() -> {
                List<C> childList = childService.list(spBuilder.build());
                Map<String, List<C>> grouped = childList.stream().collect(Collectors.groupingBy(childFkGetter));
                return chunk.stream()
                        .collect(Collectors.toMap(
                                parent -> parent,
                                parent -> grouped.computeIfAbsent(
                                        parentOidGetter.apply(parent), key -> new ArrayList<>())));
            }).subscribeOn(Schedulers.boundedElastic());
        })
        .collectList()
        .map(maps -> {
            // (a) itemStatus 소비: 동시 호출 안전
            if (itemStatus != null) {
                context.put(CONTEXT_CONSUMED_KEY, Boolean.TRUE);
            }
            // (b) 청크 결과를 부모-자식 단일 맵으로 병합
            Map<P, List<C>> result = new HashMap<>();
            for (Map<P, List<C>> map : maps) {
                result.putAll(map);
            }
            return result;
        });
```

**완료 기준**

- [ ] `./gradlew :now-cm:now-cm-data:compileJava` 성공
- [ ] `./gradlew :now-cm:now-cm-data-jpa:compileJava` 성공
- [ ] `./gradlew :now-cm:now-cm-graphql-controller:compileJava` 성공
- [ ] 3개 모듈 테스트 0실패
- [ ] 7+ 컨슈머 모듈 `build` SUCCESS
- [ ] `grep "JsonUtil.objectToString(oidList)"` 0건
- [ ] `aiworks/working/task_m100_64_stage1.md` 작성

---

### Stage 2: 최종 보고서 + todo 갱신

**범위**

- `aiworks/working/task_m100_64_stage2.md` 작성
- `aiworks/report/task_m100_64_report.md` 작성
- `aiworks/todos/todo_20261006.md` 상태 갱신
- `git status` 확인 → 미커밋 0건
- merge/close는 작업지시자 별도 승인 대기

**완료 기준**

- [ ] `aiworks/working/task_m100_64_stage2.md` 작성
- [ ] `aiworks/report/task_m100_64_report.md` 작성
- [ ] `aiworks/todos/todo_20261006.md` 상태 갱신
- [ ] `git status --short` 0건
- [ ] **마지막 커밋 ��전** 작업지시자 승인 요청

---

## 3. 단계별 산출물 체크리스트

| 단계 | 산출물 | 위치 | 승인 필요 |
|---|---|---|---|
| 1 | `SearchColumn` 변경 | `now-cm/now-cm-data/src/main/java/com/nowone/cm/data/search/SearchColumn.java` | ✅ |
| 1 | `SearchParam.Builder` 오버로드 | `now-cm/now-cm-data/.../SearchParam.java` | ✅ |
| 1 | `SearchUtil` IN 분기 | `now-cm/now-cm-data/.../SearchUtil.java` | ✅ |
| 1 | `JpaCriteriaSupport` 오버로드 | `now-cm/now-cm-data-jpa/.../JpaCriteriaSupport.java` | ✅ |
| 1 | `getKeyword()` 호출처 6건 | (6개 파일) | ✅ |
| 1 | `GqlBatchLoadHelper` | `now-cm/now-cm-graphql-controller/.../GqlBatchLoadHelper.java` | ✅ |
| 1 | 보강 테스트 | `now-cm/now-cm-graphql-controller/src/test/.../GqlBatchLoadHelperTest.java` | ✅ |
| 1 | 단계별 보고서 | `aiworks/working/task_m100_64_stage1.md` | ✅ |
| 2 | 최종 보고서 | `aiworks/report/task_m100_64_report.md` | ✅ |
| 2 | todo 갱신 | `aiworks/todos/todo_20261006.md` | ✅ |
| **Last** | **마지막 커밋** | `local/task64` | ⚠️ 명시적 승인 필요 |

## 4. 단계별 commit 메시지 규약

```
[Stage 1] task_m100_64 stage1: GqlBatchLoadHelper 최적화/청킹/동시성
- SearchColumn.keyword String→Object (IN List 직접 전달)
- SearchParam.Builder addColumn(String, List<?>, OpType) 오버로드
- SearchUtil IN/NOT_IN 분기 List 직접 처리
- JpaCriteriaSupport.parseListValues(List<?>) 오버로드
- GqlBatchLoadHelper: IN 직접 전달, 청크 500, context consumed 플래그
- getKeyword() 호���처 6건 캐스팅
- GqlBatchLoadHelperTest 보강 (3-4 케이스)
- 영향 7+ 모듈 build SUCCESS
```

```
[Stage 2] task_m100_64 stage2: 최종 보고서·todo 갱신
```

## 5. 단계별 보고서 템플���

```markdown
# Stage {N} 완료 보고서 — #64 (task_m100_64)

| 항목 | 값 |
|---|---|
| 단계 | Stage {N} |
| 작업 | (단계 요약) |
| 산출물 | (커밋 해시·파일 목록) |
| 검증 | (gradlew 명령 + 결과) |
| 회�� | (기존 테스트 0건 실패) |
| 특이사항 | (있으면) |
```

---

**작성일**: 2026-10-06

**작성자**: AI Agent

**상태**: 사용자 승인 (2단계, SearchColumn=Object)
