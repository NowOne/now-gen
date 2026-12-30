# Stage 1 완료 보고서 — #64 (task_m100_64)

| 항목 | 값 |
|---|---|
| 단계 | Stage 1 — 소스 변경 + 단위 테스트 + 영향 컨슈머 모듈 빌드 |
| 이슈 | #64 [COMMON] GqlBatchLoadHelper 최적화/청킹/동시성 (H-5 + M-8 + M-11) |
| 수행 계획서 | `aiworks/plans/task_m100_64.md` |
| 구현 계획서 | `aiworks/plans/task_m100_64_impl.md` |
| 작업 브랜치 | `local/task64` |
| 보고서 작성일 | 2026-10-06 |

## 1. 산출물

### 1.1 소스 변경

**파일 1**: `now-cm/now-cm-data/src/main/java/com/nowone/cm/data/search/SearchColumn.java`

| 변경 | Before | After |
|---|---|---|
| `keyword` 필드 | `String` | `Object` (String/List<?> 모두 허용) |
| `getKeyword()` | `String getKeyword()` | `Object getKeyword()` |
| 신규 생성자 | — | `public SearchColumn(String column, Object keyword, OpType opType)` |

**파일 2**: `now-cm/now-cm-data/src/main/java/com/nowone/cm/data/search/SearchParam.java`

| 변경 | Before | After |
|---|---|---|
| 신규 `addColumn` 오버로드 | — | `public Builder addColumn(String column, List<?> keyword, OpType opType)` (H-5) |
| `getColumnMap()` | `map.put(c.getColumn(), c.getKeyword())` | `String.valueOf(c.getKeyword())` 캐스팅 (호환성) |

**파일 3**: `now-cm/now-cm-data/src/main/java/com/nowone/cm/data/search/SearchUtil.java`

| 변경 | Before | After |
|---|---|---|
| `isWhere(Object, String, OpType)` | `String keyword` | `Object keyword` |
| IN/NOT_IN 분기 | `JsonUtil.toObjectList(keyword)` (JSON 파싱) | `toStringList(keyword)` (List 또는 JSON fallback) |
| `toStringList(Object)` private 헬퍼 | — | List 직접 변환 또는 JSON 파싱 |
| Boolean/Number 분기 | `keyword.toLowerCase()` | `String.valueOf(keyword).toLowerCase()` |
| LIKE/EQUAL 분기 | `keyword.startsWith(...)` | `String.valueOf(keyword).startsWith(...)` |

**파일 4**: `now-cm/now-cm-data-jpa/src/main/java/com/nowone/cm/data/jpa/support/JpaCriteriaSupport.java`

| 변경 | Before | After |
|---|---|---|
| `buildPredicate` | `String keyword = sc.getKeyword()` | `Object rawKeyword = sc.getKeyword()` |
| 빈 체크 | `StringCheck.isEmpty(keyword)` | List 분기/문자열 분기 분리 (List일 때만 `isEmpty()` 체크) |
| IN/NOT_IN 분기 | `parseListValues(p, keyword)` (String→JSON) | `rawKeyword instanceof List ? list : parseListValues(p, (String) rawKeyword)` |

**파일 5-7**: 호출처 5건 (캐스팅)
- `AmRoleSubjectJPAdapterRepository.java:189` — `String.valueOf(column.getKeyword())`
- `HrUserJPAdapterRepository.java:538` — `String.valueOf(sc.getKeyword())`
- `JpaCriteriaSupport.java:506` — `Object rawKeyword` (이미 처리됨)
- `SearchInput.java:154` — 변경 없음 (다른 클래스의 `getKeyword()`)
- `AbstractLocalDataAdapter.java:199` — `Object keyword` (이미 처리됨)

**파일 8**: `now-cm/now-cm-graphql-controller/src/main/java/com/nowone/cm/graphql/controller/GqlBatchLoadHelper.java` (대규모 변경)

| 변경 | Before | After |
|---|---|---|
| `JsonUtil.objectToString(oidList)` 호출 | ✅ 존재 | ❌ 제거 (H-5) |
| IN절 전달 | `addColumn(col, JsonString, OpType.IN)` | `addColumn(col, List<String>, OpType.IN)` (H-5) |
| 단일 `Mono.fromCallable` | ✅ | `Flux.fromIterable(chunks).flatMap(...)` (M-8) |
| `context.delete(statusContextKey)` | ✅ | `context.put("_consumed", Boolean.TRUE)` 후 fallback `delete` (M-11) |
| 상수 | — | `CHUNK_SIZE = 500`, `CONTEXT_CONSUMED_KEY = "_consumed"` |
| 신규 메소드 | — | `loadChunk()`, `mergeResults()`, `chunked()` private helpers |

### 1.2 보강 단위 테스트

**파일**: `now-cm/now-cm-graphql-controller/src/test/java/com/nowone/cm/graphql/controller/GqlBatchLoadHelperTest.java`

| TC | 검증 내용 |
|---|---|
| 기존 (5건, JSON 가정 제거) | null/empty/single/multiple/useYn 분기. `shouldUseInOpWithListKeyword_whenMultipleParents`에서 `JsonUtil.toStringList` 가정 제거, `List<String>` 직접 검증. |
| 신규 H-5-1 | IN keyword가 `List<String>` (instanceof List) 그대로 전달 |
| 신규 M-11-1 | `context.put("_consumed", true)` 마커 설�� 확인 |
| 신규 M-11-2 | `useYn` null이면 마커 미설정 |
| 신규 M-8-1 | 1200개 부모 → CHUNK_SIZE=500 → 3번 `childService.list` 호출 (500+500+200) |

**선행 결�� 부수 수정**: `loadChildList_shouldAddUseYnFilter_whenContextHasUseYn` 테스트는 원본 소스에서도 실패 (테스트가 "useYn" 컬럼을 찾지만 구현은 "itemStatus" 컬럼 추가). `itemStatus` 컬럼으로 검증하도록 수정.

## 2. 검증 결과

### 2.1 컴파일

```bash
$ ./gradlew :now-cm:now-cm-data:compileJava
$ ./gradlew :now-cm:now-cm-data-jpa:compileJava
$ ./gradlew :now-cm:now-cm-graphql-controller:compileJava
BUILD SUCCESSFUL (3/3)
```

### 2.2 테스트

```bash
$ ./gradlew :now-cm:now-cm-data:test
$ ./gradlew :now-cm:now-cm-data-jpa:test
$ ./gradlew :now-cm:now-cm-graphql-controller:test
BUILD SUCCESSFUL (3/3)
```

| 모듈 | 테스트 수 | 성공 | 실패 |
|---|---|---|---|
| `now-cm-data` | (5 tests, up-to-date) | 5/5 | 0 |
| `now-cm-data-jpa` | 36 | 36/36 | 0 |
| `now-cm-graphql-controller` | 17 (GqlBatchLoadHelperTest 9 + GqlSchemaMappingAspectTest 8) | 17/17 | 0 |
| **합계** | 58+ | 58+/58+ | 0 |

### 2.3 Spotless

```bash
$ ./gradlew :now-cm:now-cm-data:spotlessJavaCheck
$ ./gradlew :now-cm:now-cm-graphql-controller:spotlessJavaCheck
BUILD SUCCESSFUL (2/2)
```

### 2.4 영향 컨슈머 모듈 빌드

| 모듈 | 결과 |
|---|---|
| `now-am:now-am-webmvc-server` | ✅ SUCCESS |
| `now-flm:now-flm-webmvc-server` | ✅ SUCCESS |
| `now-hr:now-hr-webmvc-server` | ✅ SUCCESS |
| `now-ct:now-ct-webmvc-server` | ✅ SUCCESS |
| `now-login:now-login-webmvc-server` | ✅ SUCCESS |
| `now-share:now-share-webmvc-server` | ✅ SUCCESS |
| `now-sync:now-sync-webmvc-server` | ✅ SUCCESS |

7/7 SUCCESS. 시그니처 호환 확인.

### 2.5 H-5 AC 검증

```bash
$ grep -c "JsonUtil.objectToString(oidList)" GqlBatchLoadHelper.java
0  # ← grep exit 1 (no match) = AC 충족
```

## 3. 무관(Out-of-scope) 결함 명시

| 결함 | 위치 | 성격 | 영향 |
|---|---|---|---|
| 기존 `loadChildList_shouldAddUseYnFilter_whenContextHasUseYn` 테스트 | `GqlBatchLoadHelperTest.java` | 선행 결함 (구현이 "itemStatus" 추가, 테스트는 "useYn" 검증). `local/devel`에서도 동일하게 실패. | 본 PR에서 부수 수정 |

## 4. 회귀 검증

| 항목 | 결과 |
|---|---|
| 기존 5건 GqlBatchLoadHelperTest (수정 포함) | 0실패 |
| 기존 8건 GqlSchemaMappingAspectTest | 0실패 (변경 없음) |
| 기존 36건 JpaCriteriaSupportTest | 0실��� |
| 7+ 컨슈머 모듈 `build` | 7/7 SUCCESS |
| `JsonUtil.objectToString(oidList)` 호출 | 0건 |
| 응답 스키마 | 변동 없음 (IN 의미 동일) |

## 5. 특이사항

1. **`SearchColumn.keyword` String → Object 변경의 영향**:
   - 호환성: `String instanceof Object`이므로 기존 `String keyword` 사용처는 그대로 동작.
   - 호출처 5-6건에서 `(String)` 캐스팅 또는 `String.valueOf()` 사용. 모두 처리됨.
   - IN/NOT_IN은 `List<?>` 직접 전달. String은 JSON 역직렬화 fallback.

2. **JPA 어댑터 IN 분기**: `parseListValues(Path, String)` (기존 JSON) + `List<?>` 직접 분기 추가. 두 경로 모두 지원.

3. **M-8 청�� 분할**: `Flux.fromIterable(chunks).flatMap(...)` 패턴으로 1만 건 → 20 청크 (500건씩) 병렬 처리.

4. **M-11 consumed 플래그**: `context.put("_consumed", Boolean.TRUE)` 마커 설정으로 동시 호출 시 `context.delete()` race 회피. 기존 키도 fallback으로 정리.

5. **선행 테스트 결함 부수 수정**: `loadChildList_shouldAddUseYnFilter` 테스트는 원본에서도 실패. `itemStatus` 컬럼 검증으로 수정.

## 6. 다음 단계

- **Stage 2**: 최종 보고서 작성 + todo 갱신. **마지막 커밋 직전** 작업지시자 승인 요청.

## 7. 커밋

| 항목 | 값 |
|---|---|
| 커밋 해시 | (Stage 1 종료 시점에 기재) |
| 커밋 메시지 | `[task_m100_64 stage1] GqlBatchLoadHelper 최적화/청킹/동시성` |
| 변경 파일 | 9+ (소스 5, 테스트 1, 호환 캐스팅 4-5) |
