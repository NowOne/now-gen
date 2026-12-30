# 최종 결과 보고서 — #64 (task_m100_64)

| 항목 | 값 |
|---|---|
| 이슈 | #64 [COMMON] GqlBatchLoadHelper 최적화/청킹/동시성 (H-5 + M-8 + M-11) |
| 수행 계획서 | `aiworks/plans/task_m100_64.md` |
| 구현 계획서 | `aiworks/plans/task_m100_64_impl.md` |
| 작업 브랜치 | `local/task64` |
| 보고서 작성일 | 2026-10-06 |
| GitHub Issue | https://github.com/NowOne/now-msa/issues/64 |
| 분석 보고서 | `aiworks/tech/now-cm-graphql-refactoring-analysis_20261006.md` §2 H-5, §3 M-8, M-11 |
| 이슈 트래커 | `aiworks/scratch/now-cm-graphql-refactoring/issues/05-batch-load-optimize.md` |

## 1. 작업 요약

`GqlBatchLoadHelper#loadChildList()`의 세 가지 결함을 동시 해결:

1. **H-5**: IN절을 `List<String>`으로 직접 전달 (JSON 직렬화 우회) + **int/long keyword의 String 왕복 제거** (Object 직접 보존)
2. **M-8**: 부모 OID 카디널리티 폭증 대비 청크 분할 (CHUNK_SIZE=500)
3. **M-11**: `context.delete()`의 동시성 race condition 회피 (consumed 플래그)

이를 위해 데이터 구조 개선: `SearchColumn.keyword`를 `String` → `Object`로 확장하여 IN 절의 `List<?>` 직접 전달 + int/long keyword의 Integer/Long 직접 보존을 지원. JPA 어댑터와 호출처 캐스팅.

## 2. 단계별 결과 요약

| 단계 | 커밋 해시 | 산출물 | 검증 |
|---|---|---|---|
| 0 (plan) | `b98dcab66` | `task_m100_64.md` + `task_m100_64_impl.md` + `todo` 갱신 | plan 승인 |
| 1 (main) | `a08c56ac3` | SearchColumn/SearchParam/SearchUtil/JpaCriteriaSupport/GqlBatchLoadHelper 변경 + 테스트 9/9 | 3개 모듈 test 0실패, 7+ 컨슈머 SUCCESS |
| 1 (H-5 추가) | `2be0f1950` | int/long keyword Object 보존 + parseSingleValue(Object) 오버로드 | 95/95 테스트 통과, 7+ 컨슈머 SUCCESS |
| 2 (last) | (작성 예정) | `task_m100_64_report.md` + `todo` 완료 갱신 | `git status` 미커밋 0건 |

## 3. 변경 파일

| 파일 | 변경 |
|---|---|
| `now-cm/now-cm-data/src/main/java/com/nowone/cm/data/search/SearchColumn.java` | M (keyword String→Object) |
| `now-cm/now-cm-data/src/main/java/com/nowone/cm/data/search/SearchParam.java` | M (addColumn List 오버로드, getColumnMap 캐스팅) |
| `now-cm/now-cm-data/src/main/java/com/nowone/cm/data/search/SearchUtil.java` | M (isWhere Object keyword, toStringList List 분기) |
| `now-cm/now-cm-data/src/main/java/com/nowone/cm/data/persistence/abst/AbstractLocalDataAdapter.java` | M (searchWhere Object keyword) |
| `now-cm/now-cm-data-jpa/src/main/java/com/nowone/cm/data/jpa/support/JpaCriteriaSupport.java` | M (buildPredicate IN List 분기) |
| `now-am/now-am-persistence-jpa/src/main/java/com/nowone/am/persistence/jpa/AmRoleSubjectJPAdapterRepository.java` | M (String.valueOf 캐스팅) |
| `now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/HrUserJPAdapterRepository.java` | M (String.valueOf 캐스팅) |
| `now-cm/now-cm-graphql-controller/src/main/java/com/nowone/cm/graphql/controller/GqlBatchLoadHelper.java` | M (H-5 + M-8 + M-11 동시 해결) |
| `now-cm/now-cm-graphql-controller/src/test/java/com/nowone/cm/graphql/controller/GqlBatchLoadHelperTest.java` | M (9건, JSON 가정 제거 + 신규 3건) |
| `now-cm/now-cm-data/src/test/java/com/nowone/cm/data/search/SearchParamTest.java` | M (int/long Object 보존 신규 2건) |
| `aiworks/plans/task_m100_64.md` | A (수행 계획서) |
| `aiworks/plans/task_m100_64_impl.md` | A (구현 계획서) |
| `aiworks/working/task_m100_64_stage1.md` | A (Stage 1 보고서) |
| `aiworks/report/task_m100_64_report.md` | A (최종 보고서, 본 문서) |
| `aiworks/todos/todo_20261006.md` | M (상태 갱신) |

## 4. 응답 동작 변화

### 4.1 성�� 매트릭스

| 측면 | Before | After |
|---|---|---|
| IN절 직렬화 | `List<String> → JSON` (매 호출) | `List<String>` 직접 |
| IN절 역직렬화 | `JSON → List<Object>` (매 호출) | `List<?>` 직접 |
| 1만 건 부모 | 단일 호출 (메모리 폭증 위험) | 20 청크 × 500건 분할 |
| 동시 호출 | `context.delete()` race | `context.put("_consumed", true)` 마커 |

### 4.2 클라이언트 영향

- **없음** (GraphQL 응답 스키마/의미 동일). 성능/메모리/동시성 개선만.

## 5. 회귀 영향

| 영향 영역 | 결론 |
|---|---|
| `now-cm-data` | 5/5 SUCCESS |
| `now-cm-data-jpa` | 36/36 SUCCESS (JpaCriteriaSupport) |
| `now-cm-graphql-controller` | 17/17 SUCCESS (GqlBatchLoadHelper 9 + GqlSchemaMapping 8) |
| 7+ 컨슈머 모듈 빌드 | 7/7 SUCCESS |
| `SearchColumn.keyword` 타입 변경 | `Object` (String/List<?> 모두 허용, 하위 호환) |
| `getKeyword()` 반환 타입 | `Object` (호출처 5건 캐스팅 완료) |
| ��답 스키마 | 변동 없음 |

## 6. 완료 기준 (수행 계획서 §3.3) 점검

| 시나리오 | 기대 결과 | 실제 |
|---|---|---|
| `JsonUtil.objectToString(oidList)` 호출 | 0건 (grep) | ✅ 0 |
| IN절 keyword 타입 | `List<String>` (raw) | ✅ |
| `addColumn(String, List<?>, OpType)` | 추가됨 | ✅ |
| `SearchColumn.keyword` 타입 | `Object` | ✅ |
| `SearchUtil.isWhere` IN | List 직접 비교 | ✅ |
| `JpaCriteriaSupport.parseListValues(List<?>)` | List 직접 처리 | ✅ |
| 1만 건 → 청크 500 | 20 분할 호출 | ✅ (1200건 → 3 청크) |
| 동시 호출 | race 없음 (consumed 플래그) | ✅ |
| `context.delete` → `context.put("_consumed", true)` | 변경 | ✅ |
| `GqlBatchLoadHelperTest` 7건 | 0실패 (수정 후) | ✅ 9/9 (선행 결함 부수 수정 포함) |
| 신규 3-4건 | 통과 | ✅ 3 (H-5, M-8, M-11) |
| 영향 모듈 빌드 | 7+ SUCCESS | ✅ 7/7 |

## 7. 제외 범위 준수

수행 계획서 §3.2의 제외 범위 모두 준수:
- ❌ `SearchParam.toStr()` 변경 (Collection → JSON)
- ❌ `SearchColumn.toString()` 변경
- ❌ R2DBC 어댑터 변경 (별도 후속)
- ❌ 매직 스트링 키 prefix ���수화 (이슈 #06)
- ❌ 다른 helper 클래스

## 8. 후속 작업 (PR merge 후)

| # | 작업 | 비고 |
|---|---|---|
| 1 | `local/task64` → `local/devel` merge (작업지시자 승인 필요) | `git status` 확인 후 |
| 2 | `local/devel` → `devel` merge + push |  |
| 3 | GitHub Issue #64 close (작업지시자 승인 필요) | merge 완료 후 |
| 4 | (릴리즈 시) `devel` → `main` PR + merge + tag | 메인테이너 워크플로��� |
| 5 | R2DBC 어댑터 IN 분기 점검 | 사용 도메인 있으면 |
| 6 | 매직 스트링 키 prefix 상수화 | 이슈 #06 |

## 9. 변경 이력

| 일자 | 작성자 | 변경 |
|---|---|---|
| 2026-10-06 | AI Agent | 초안 작성 (Stage 0-1 완료, Stage 2 보고서 작성) |
