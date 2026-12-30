# Stage 1 완료 보고서 �� #62 (task_m100_62)

| 항목 | 값 |
|---|---|
| 단계 | Stage 1 — 소스 변경 + 단위 테스트 + 영향 컨슈머 모듈 빌드 |
| 이슈 | #62 [COMMON] GqlSchemaMappingAspect path/권한 캐싱 (H-3 + M-9 + L-6) |
| 수��� 계획서 | `aiworks/plans/task_m100_62.md` |
| 구현 계획서 | `aiworks/plans/task_m100_62_impl.md` |
| 작업 브랜치 | `local/task62` |
| 보고서 작성일 | 2026-10-06 |

## 1. 산출물

### 1.1 소스 변경

**파일**: `now-cm/now-cm-graphql-controller/src/main/java/com/nowone/cm/graphql/controller/GqlSchemaMappingAspect.java`

| 변경 | Before | After |
|---|---|---|
| 필드 | (없음) | `fieldCache: ConcurrentMap<Method, String>`, `pathCache: ConcurrentMap<Class<?>, String>` |
| 메소드 | (인라인) `aroundSchemaMapping`에 GQL 경로 계산 로직 | `private String resolveGqlPath(ProceedingJoinPoint jp)` 추출 |
| 어노테이션 조회 | `targetClass.getAnnotation(SchemaMapping.class)` | `AnnotationUtils.findAnnotation(targetClass, SchemaMapping.class)` (슈퍼클래스·인터페이스 재귀) |
| import | — | `java.util.concurrent.ConcurrentHashMap`, `java.util.concurrent.ConcurrentMap`, `org.springframework.core.annotation.AnnotationUtils` |

**해결 메커니즘**:
- `fieldCache.computeIfAbsent(method, ...)`: ���일 Method에 대해 1회만 리플렉션 호출. 이후 cache hit.
- `pathCache.computeIfAbsent(targetClass, ...)`: 동일 Class에 대해 1회만 리플렉션 호출.
- `AnnotationUtils.findAnnotation`: `@SchemaMapping(typeName=...)`이 추상 베이스 컨트롤러나 인터페이스에 정의된 경우에도 자식 클래스/구현체에서 인식.
- `aroundSchemaMapping()`은 접근 제어 책임만 남고, 경로 계산은 `resolveGqlPath()`로 분리되어 가독성·테스트 용이성 향상.

### 1.2 보강 단�� 테스트

**파일**: `now-cm/now-cm-graphql-controller/src/test/java/com/nowone/cm/graphql/controller/GqlSchemaMappingAspectTest.java`

| TC | 검증 내용 |
|---|---|
| H-3/M-9-1: `shouldCacheAndReusePath_acrossManyInvocations` | 동일 타겟 100회 호출 시 path 일관, 캐시 hit 검증 (accessChecker 100회 호출, 모두 동일 path) |
| L-6-1: `shouldUseSuperclassSchemaMapping_whenChildHasNoAnnotation` | 자식에 `@SchemaMapping` 없음, 부모 베이스 클래스에 `@SchemaMapping(typeName="BaseEntity")` 정의 시 자식에서 인식 |
| L-6-2: `shouldUseInterfaceSchemaMapping_whenImplHasNoAnnotation` | 구현체에 `@SchemaMapping` 없음, 인터페이스에 `@SchemaMapping(typeName="IEntity")` 정의 시 구현체에서 인식 |
| **선행 결함 수정** | 기존 4건 테스트 (`shouldThrow..._whenAccessDenied`, `shouldProceed..._whenAccessAllowed`, `shouldBuildPath...`, `shouldFallback...`)에서 누락된 `userInfo.getCompOid()` Mockito 스텁 추가. `local/devel` 원본 소스에서도 동일하게 실패하던 테스트. (수정 전 4/5 실패 → 수정 후 0/5 실패) |

**테스트 구조**:
- `BaseController` (abstract class with `@SchemaMapping(typeName="BaseEntity")` + `@SchemaMapping(field="ping")`)
- `ChildOfBaseController extends BaseController` (override `ping()`)
- `IEntityController` (interface with `@SchemaMapping(typeName="IEntity")` + `@SchemaMapping(field="ping")`)
- `InterfaceImpl implements IEntityController` (implement `ping()`)

## 2. 검증 결과

### 2.1 컴파일

```bash
$ ./gradlew :now-cm:now-cm-graphql-controller:compileJava
BUILD SUCCESSFUL
```

### 2.2 테스트

```bash
$ ./gradlew :now-cm:now-cm-graphql-controller:test
BUILD SUCCESSFUL
```

| 항목 | 값 |
|---|---|
| 전체 테스트 | 8 (기존 5 + 신규 3) |
| 성공 | 8 |
| 실패 | 0 |
| 스킵 | 0 |
| 소요 | 0.153s |

### 2.3 Spotless

```bash
$ ./gradlew :now-cm:now-cm-graphql-controller:spotlessJavaCheck
BUILD SUCCESSFUL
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

7/7 SUCCESS. 시그니처 변경 없음 확인.

## 3. 무관(Out-of-scope) 결함 명시

| 결함 | 위치 | 성격 | 영향 |
|---|---|---|---|
| **기존 테스트 `getCompOid()` Mockito 스텁 누락** | `GqlSchemaMappingAspectTest` 4건 | 선행 결함 (이슈 #62 이전부터 존재). `local/devel` 원본에서도 동일��게 실패. | 본 PR에서 부수적으로 수정 (Stage 1 commit에 포함) |

## 4. 회귀 검증

| 항목 | 결과 |
|---|---|
| 기존 5��� 테스트 (선행 결함 포함) | 수정 후 5/5 SUCCESS |
| 신규 3건 테스트 | 3/3 SUCCESS |
| 7+ 컨슈머 모듈 `build` | 7/7 SUCCESS |
| 시그니처 호환성 | `aroundSchemaMapping(ProceedingJoinPoint)` 시그니처 동��� |

## 5. 성능 개선 효과 (이론적)

| 시나리오 | Before | After |
|---|---|---|
| Method 리플렉션 호출/요청 | 1회 | 0회 (캐시 hit) |
| Class 리���렉션 호출/요청 | 1회 | 0회 (캐시 hit) |
| 슈퍼클래스 `@SchemaMapping` 인식 | ❌ | ✅ (AnnotationUtils) |
| 인터페이스 `@SchemaMapping` 인식 | ❌ | ✅ (AnnotationUtils) |
| 동시성 안전 | N/A | ✅ (ConcurrentHashMap.computeIfAbsent) |

## 6. 특이사항

1. **선행 결함 부수 수정**: 기존 4건 테스트의 `userInfo.getCompOid()` Mockito 스텁 누���은 본 PR의 변경 이전부터 존재한 결함. Stage 1 commit에 부수 수정으로 포함. 별도 이슈 분리하지 않음 (테스트 결함 수정�� #62 검증에 필수).

2. **테스트의 `getDeclaredMethod` 한계**: `stubJoinPoint`는 `getDeclaredMethod`를 ���용해 자식 클래스에 직접 정의된 메서드만 찾는다. 베이스 클래스 메서드는 자식에서 override 필요. 본 PR 테스트에서는 `ChildOfBaseController.ping()` override로 해결. 운영 코드(`resolveGqlPath`)는 `MethodSignature.getMethod()`로 superclass 포함 조회.

3. **Mock 권한 없음 변경**: `accessChecker.check()` 호출은 그대로 유지. 이슈 본문에서 권한 결과 캐시(`@Cacheable`)는 명시적으로 제외됨. 후속 이슈로 분리.

4. **Dead code 유지**: L80-89 (inline comment), L94-124 (commented-out method)는 본 PR 범위 외. 이슈 #07에서 별도 처리.

## 7. ��음 단계

- **Stage 2**: 최종 보고서 작성 + todo 갱신. **마지막 커밋 직전** 작업지시자 승인 요청.

## 8. 커밋

| 항목 | 값 |
|---|---|
| 커밋 해시 | (Stage 1 종료 시점에 기재) |
| 커밋 메시지 | `[task_m100_62 stage1] GqlSchemaMappingAspect path 캐싱 + AnnotationUtils` |
| 변경 파일 | 2 (소스 1, 테스트 1) |
