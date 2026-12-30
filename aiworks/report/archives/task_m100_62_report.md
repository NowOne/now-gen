# 최종 결과 보고서 �� #62 (task_m100_62)

| 항목 | 값 |
|---|---|
| 이슈 | #62 [COMMON] GqlSchemaMappingAspect path/권한 캐싱 (H-3 + M-9 + L-6) |
| 수행 계획서 | `aiworks/plans/task_m100_62.md` |
| 구현 계획서 | `aiworks/plans/task_m100_62_impl.md` |
| 작업 ���랜치 | `local/task62` |
| 보고서 작성일 | 2026-10-06 |
| GitHub Issue | https://github.com/NowOne/now-msa/issues/62 |
| 분석 보고서 | `aiworks/tech/now-cm-graphql-refactoring-analysis_20261006.md` §2 H-3, §3 M-9, §4 L-6 |
| 이슈 트래커 | `aiworks/scratch/now-cm-graphql-refactoring/issues/03-aspect-performance-cache.md` |

## 1. 작업 요약

`GqlSchemaMappingAspect#aroundSchemaMapping()`이 매 요청마다 `Method#getAnnotation()`과 `targetClass#getAnnotation()`을 호출해 GQL 경로(`GQL:typeName.field`)를 계산하는 비효율(M-9)을 `ConcurrentHashMap` 기반 캐시로 제거했다. 또한, 추상 베이스 컨트롤러나 인터페이스에 정의된 `@SchemaMapping(typeName=...)`이 자식 클래스/구현체에서 인식되지 않는 한계(L-6)를 `AnnotationUtils.findAnnotation`으로 해결했다.

이로써:
- 동일한 Method/Class에 대해 리플렉션 0~1회 (이전 1+1회)
- 베이스 컨트롤러 상속 시 `@SchemaMapping` 정상 인식
- 인터페이스 구현 시 `@SchemaMapping` 정상 인식
- 동시성 안전 (ConcurrentHashMap.computeIfAbsent)

## 2. 단계별 결과 요약

| 단계 | 커밋 해시 | 산출물 | 검증 |
|---|---|---|---|
| 0 (plan) | `303a272f1` | `task_m100_62.md` + `task_m100_62_impl.md` + `todo` 갱신 | plan 승인 |
| 1 | `afe2c6519` | Aspect + 테스트 (3 신규 + 4 선행 결함 부수 수정) | `build` SUCCESS, 8/8 테스트 ��과, 7+ 컨슈머 SUCCESS |
| 2 (last) | (작성 예정) | `task_m100_62_report.md` + `todo` 완료 갱신 | `git status` 미커밋 0건 |

## 3. 변경 파일

| 파일 | ��경 |
|---|---|
| `now-cm/now-cm-graphql-controller/src/main/java/com/nowone/cm/graphql/controller/GqlSchemaMappingAspect.java` | M (캐시 필드 + resolveGqlPath 추출 + AnnotationUtils) |
| `now-cm/now-cm-graphql-controller/src/test/java/com/nowone/cm/graphql/controller/GqlSchemaMappingAspectTest.java` | M (3 신규 + 4 선행 결함 부수 수정) |
| `aiworks/plans/task_m100_62.md` | A (수행 계획서) |
| `aiworks/plans/task_m100_62_impl.md` | A (구현 계획서) |
| `aiworks/working/task_m100_62_stage1.md` | A (Stage 1 보고서) |
| `aiworks/report/task_m100_62_report.md` | A (최종 보고서, 본 문서) |
| `aiworks/todos/todo_20261006.md` | M (상태 갱신) |

## 4. 응답 동작 변화

### 4.1 성능 개선

| 메��릭 | Before | After |
|---|---|---|
| Method 리플렉션 호출/요청 | 1회 | 0~1회 (캐시 hit) |
| Class 리플렉션 호출/요청 | 1회 | 0~1회 (캐시 hit) |
| 동시성 안전 | (불필요) | ✅ ConcurrentHashMap |
| 베이스 컨트롤러 인식 | ❌ | ✅ AnnotationUtils |
| 인터페이스 인식 | ❌ | ✅ AnnotationUtils |

### 4.2 클라이언트 영향

- **없음** (시그니처 동일, 내부 구현만 변경). 권한 결과는 동일하게 `accessChecker.check()`를 통해 조회.

## 5. 회귀 영향

| 영향 영역 | 결론 |
|---|---|
| `now-cm-graphql-controller` 1차 컨슈머 (7+ 모듈) | 7/7 SUCCESS. 시그니처 호환 확인. |
| `accessChecker.check()` 호출 인자 | 변동 없음 (첫 인자 `userInfo.getCompOid()`) |
| `loggedInfoInterService` 호출 | 변동 없음 |
| 권한 거부/비로그인 동작 | 변동 없음 |
| 응답 스키마 | 변동 없음 (GraphQL 응답 동일) |
| Dead code L80-89, L94-124 | 미수정 (이슈 #07에서 별도) |

## 6. 완료 기준 (수행 계획서 §3.3) 점검

| 시나리오 | 기대 결과 | 실제 |
|---|---|---|
| 동일 클래��로 100회 호출 (리플렉션 0~1회) | accessChecker 100회, path 일관 | ✅ |
| 동일 메서드로 100회 호출 (fieldCache hit) | accessChecker 100회 | ✅ |
| 자식�� @SchemaMapping 없음, 부모에 @SchemaMapping(typeName="X") | `AnnotationUtils.findAnnotation`으로 인식 | ✅ |
| 인터페이스에 @SchemaMapping(typeName=...) | 구현체에서 ���식 | ✅ |
| 메서드/클래스에 @SchemaMapping 없음 (fallback) | 메서드명/simpleName 사용 | ✅ (기존 테스트 통과) |
| 권한 거부 시 CmGraphQLException | 던짐 | ✅ |
| 비로그인 시 CmGraphQLException(NOT_LOGIN) | 던짐 | ✅ |
| 기존 5건 테스트 | 0실패 | ✅ (선행 결함 4건 부수 수정 후) |
| 신규 3건 테스트 | 통과 | ✅ |
| 7+ 컨슈��� `build` | SUCCESS | ✅ |

## 7. 제외 범위 준수

수행 계획서 §3.2의 제외 범위 모두 준수:
- ❌ `@Cacheable` 적용 (이슈 본문에서 명시적 제��)
- ❌ 매직 스트링 `"GQL:"` 상수화 (이슈 #06)
- ❌ L94-124 dead code 제거 (이슈 #07)
- ❌ 캐시 무효화 정책

## 8. 후속 작업 (PR merge 후)

| # | 작업 | 비고 |
|---|---|---|
| 1 | `local/task62` → `local/devel` merge (작업지시자 승인 필요) | `git status` 확인 후 |
| 2 | `local/devel` → `devel` merge + push |  |
| 3 | GitHub Issue #62 close (작업지시자 승인 필요) | merge 완료 후 |
| 4 | (릴리즈 시) `devel` → `main` PR + merge + tag | 메인테이너 워크플로우 |
| 5 | 권한 결과 자체 캐시 (`@Cacheable` 또는 Aspect-level) | 별도 이슈 |
| 6 | `GQL:` 매직 스트링 상수화 | 이슈 #06 |
| 7 | L94-124 dead code 제거 | 이슈 #07 |

## 9. 변경 이력

| 일자 | 작성자 | 변경 |
|---|---|---|
| 2026-10-06 | AI Agent | 초안 작성 (Stage 0-1 완료, Stage 2 보고서 작성) |
