# 구현 계획서 - GqlSchemaMappingAspect path/권한 캐싱 (H-3 + M-9 + L-6) — #62

## 1. 기본 정보

| 항목 | 내용 |
|---|---|
| 이슈 번호 | #62 |
| 수행 계획서 | `aiworks/plans/task_m100_62.md` |
| 작업 브랜치 | `local/task62` |
| 단계 수 | 2 |

## 2. 단계별 산출물

### Stage 1: 소스 변경 + 단위 테스트 + 영향 모듈 빌드

**범위**

1. `GqlSchemaMappingAspect.java` 수정
   - import 추가: `java.util.concurrent.ConcurrentHashMap`, `java.util.concurrent.ConcurrentMap`, `org.springframework.core.annotation.AnnotationUtils`
   - 필드 추가: `private final ConcurrentMap<Method, String> fieldCache = new ConcurrentHashMap<>();`, `private final ConcurrentMap<Class<?>, String> pathCache = new ConcurrentHashMap<>();`
   - `aroundSchemaMapping()`은 접근 제어만 담당하도록 슬림화
   - 신규 `private String resolveGqlPath(ProceedingJoinPoint jp)` 추출
   - `targetClass.getAnnotation(SchemaMapping.class)` → `AnnotationUtils.findAnnotation(targetClass, SchemaMapping.class)`

2. `GqlSchemaMappingAspectTest.java` 보강
   - TC1: 동일 타겟 100회 호출 시 리플렉션 호출 1회만 (캐시 hit)
   - TC2: 슈퍼클래스에 `@SchemaMapping(typeName=...)` → 자식 클래스에서도 인식
   - TC3: 인터페이스에 `@SchemaMapping(typeName=...)` → 구현체에서도 인식
   - 기존 TC 5건은 그대로 통과 (회귀 검증)

3. 영향 컨슈머 7+ 모듈 `build -x test` 검증

**Before/After 코드 스케치**

```java
// Before: 캐시 없음 + getAnnotation() (자기 자신만)
public Object aroundSchemaMapping(ProceedingJoinPoint joinPoint) throws Throwable {
    MethodSignature signature = (MethodSignature) joinPoint.getSignature();
    Method method = signature.getMethod();
    SchemaMapping methodMapping = method.getAnnotation(SchemaMapping.class);
    String field = (methodMapping != null) ? methodMapping.field() : method.getName();
    Class<?> targetClass = joinPoint.getTarget().getClass();
    SchemaMapping classMapping = targetClass.getAnnotation(SchemaMapping.class);
    String typeName = (classMapping != null) ? classMapping.typeName() : targetClass.getSimpleName();
    String gqlPath = "GQL:" + typeName + "." + field;
    // ... 권한 체크 ...
    return joinPoint.proceed();
}

// After: 캐시 + findAnnotation() (슈퍼클래스·인터페이스 재귀)
private final ConcurrentMap<Method, String> fieldCache = new ConcurrentHashMap<>();
private final ConcurrentMap<Class<?>, String> pathCache = new ConcurrentHashMap<>();

public Object aroundSchemaMapping(ProceedingJoinPoint joinPoint) throws Throwable {
    String gqlPath = resolveGqlPath(joinPoint);
    if (!loggedInfoInterService.isLogin()) {
        throw new CmGraphQLException(new CmException(CmErrorCode.NOT_LOGIN));
    }
    CmUserInfo userInfo = loggedInfoInterService.loginUser();
    if (!accessChecker.check(userInfo.getCompOid(), userInfo.getOid(), gqlPath)) {
        CmException e = new CmException(CmErrorCode.ACCESS_DENIED);
        log.error("error gqlpath :{} ", gqlPath, e);
        throw new CmGraphQLException(e);
    }
    return joinPoint.proceed();
}

private String resolveGqlPath(ProceedingJoinPoint jp) {
    MethodSignature signature = (MethodSignature) jp.getSignature();
    Method method = signature.getMethod();

    String field = fieldCache.computeIfAbsent(method, m -> {
        SchemaMapping mapping = m.getAnnotation(SchemaMapping.class);
        return (mapping != null && !mapping.field().isEmpty()) ? mapping.field() : m.getName();
    });

    Class<?> targetClass = jp.getTarget().getClass();
    String typeName = pathCache.computeIfAbsent(targetClass, c -> {
        SchemaMapping classMapping = AnnotationUtils.findAnnotation(c, SchemaMapping.class);
        return (classMapping != null && !classMapping.typeName().isEmpty())
                ? classMapping.typeName()
                : c.getSimpleName();
    });

    return "GQL:" + typeName + "." + field;
}
```

**완료 기준**

- [ ] `./gradlew :now-cm:now-cm-graphql-controller:compileJava` 성공
- [ ] `./gradlew :now-cm:now-cm-graphql-controller:test` 모든 테스트 통과 (기존 5 + 신규 3 = 8)
- [ ] 7+ 컨슈머 모듈 `build -x test` SUCCESS
- [ ] `aiworks/working/task_m100_62_stage1.md` 작성

---

### Stage 2: 최종 보고서 + todo 갱신

**범위**

- `aiworks/working/task_m100_62_stage2.md` 작성
- `aiworks/report/task_m100_62_report.md` 작성
- `aiworks/todos/todo_20261006.md` 상태 갱신
- `git status` 확인 → 미커밋 0건
- merge/close는 작업지시자 별도 승인 대기

**완료 기준**

- [ ] `aiworks/working/task_m100_62_stage2.md` 작성
- [ ] `aiworks/report/task_m100_62_report.md` 작성
- [ ] `aiworks/todos/todo_20261006.md` 상태 갱신
- [ ] `git status --short` 0건
- [ ] **마지막 커밋 직전** 작업지시자 승인 요청

---

## 3. 단계별 산출물 체크리스트

| 단계 | 산출물 | 위치 | 승인 필요 |
|---|---|---|---|
| 1 | 소스 변경 | `now-cm/now-cm-graphql-controller/.../GqlSchemaMappingAspect.java` | ✅ |
| 1 | 보강 테스트 | `now-cm/now-cm-graphql-controller/src/test/.../GqlSchemaMappingAspectTest.java` | ✅ |
| 1 | 단계별 보고서 | `aiworks/working/task_m100_62_stage1.md` | ✅ |
| 2 | 최종 보고서 | `aiworks/report/task_m100_62_report.md` | ✅ |
| 2 | todo 갱신 | `aiworks/todos/todo_20261006.md` | ✅ |
| **Last** | **마지막 커밋** | `local/task62` | ⚠️ 명시적 승인 필요 |

## 4. 단계별 commit 메시지 규약

```
[Stage 1] task_m100_62 stage1: GqlSchemaMappingAspect path 캐싱 + AnnotationUtils
- pathCache, fieldCache ConcurrentHashMap 필드 추가
- resolveGqlPath(ProceedingJoinPoint) private 메소드 추출
- targetClass.getAnnotation → AnnotationUtils.findAnnotation (슈퍼클래스·인터페이스 재귀)
- GqlSchemaMappingAspectTest 보강 (3 케이스: 캐시 hit, 슈퍼클래스, 인터페이스)
- 영향 7+ 모듈 build SUCCESS
```

```
[Stage 2] task_m100_62 stage2: 최종 보고서·todo 갱신
- aiworks/report/task_m100_62_report.md
- aiworks/working/task_m100_62_stage2.md
- aiworks/todos/todo_20261006.md 상태 갱신
```

> Stage 2 커밋이 **마지막 커밋**. commit 직전 추가 승인 요청.

## 5. 단계별 보고서 템플릿

```markdown
# Stage {N} 완료 보고서 — #62 (task_m100_62)

| 항목 | 값 |
|---|---|
| 단계 | Stage {N} |
| 작업 | (단계 요약) |
| 산출물 | (커밋 해시·파일 목록) |
| 검증 | (gradlew 명령 + 결과) |
| 회귀 | (기존 테스트 0건 실패) |
| 특이사항 | (있으면) |
```

---

**작성일**: 2026-10-06

**작성자**: AI Agent

**상태**: 사용자 사전 승인 (2단계, AC 3케이스)
