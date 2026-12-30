# GqlSchemaMappingAspect path/권한 캐싱 (H-3 + M-9)

Status: needs-triage

## Parent

`aiworks/scratch/now-cm-graphql-refactoring/PRD.md`

## What to build

`GqlSchemaMappingAspect#aroundSchemaMapping()`은 매 요청마다 다음을 수행한다.

1. `Method#getAnnotation(SchemaMapping.class)`로 필드명 계산
2. `targetClass#getAnnotation(SchemaMapping.class)`로 typeName 계산
3. `accessChecker.check()` 호출 (DB/원격 lookup 동반)

이를 다음 두 단계로 최적화한다.

1. **정적 메�� 캐시** — `ConcurrentHashMap<Class<?>, String>` (typeName), `ConcurrentHashMap<Method, String>` (field)로 클래스/메서드 단위 1회만 계산
2. **권한 결과 캐시** — `CmAccessChecker#check`에 `@Cacheable` 적용 (또는 Aspect에서 자체 캐시)

추가로 `L-6` 사항(`AnnotationUtils.findAnnotation`으로 인터페이스/슈퍼클래스 메타 재귀 탐색)을 함께 적용한다.

## 변경 대상

- `com.nowone.cm.graphql.controller.GqlSchemaMappingAspect`
  - `pathCache`, `fieldCache` 필드 추가
  - `resolveGqlPath(ProceedingJoinPoint jp)` private 메소드 추출
  - `target.getAnnotation(...)` → `AnnotationUtils.findAnnotation(target, SchemaMapping.class)`로 변경
- `com.nowone.cm.service.CmAccessChecker` (인터페이스)
  - `@Cacheable(cacheNames = "gqlPermission", key = "#compOid + ':' + #userOid + ':' + #requestPath")` 적용
  - 캐시 무효화 정책 결정: TTL 또는 `@CacheEvict(allEntries=true)` 별도 admin API

## Acceptance criteria

- [ ] `pathCache`에 동일 클래스 재진입 시 리플렉션 호출 없음
- [ ] `fieldCache`에 동일 메서드 재진입 시 리플렉션 호출 없음
- [ ] 동일 (회사/사용자/경로) 권한 검사 결과가 캐시 hit
- [ ] `@SchemaMapping(typeName=...)`이 추상 베이스 컨트롤러 상속 시에도 정상 인식 (`AnnotationUtils.findAnnotation`)
- [ ] 권한 정책 변경 시 캐시 무효화 동작 확인 (테스트 1건)
- [ ] `GqlSchemaMappingAspectTest` 보강
  - 동일 클래스/메��드로 100회 호출 시 annotation 조회 1회만 발생
  - `accessChecker.check`가 1회만 호출됨 (캐시 hit)
  - 인터페이스/슈퍼클래스에서 `@SchemaMapping` 인식

## 의존성

- Spring `@Cacheable`을 위해 `CacheManager` 빈 등록 필요 (이미 있는지 확인)
- `org.springframework.core.annotation.AnnotationUtils` (Spring Core, transitive로 사��� 가능)

## Blocked by

- None

## Blocked (후속 작업)

- 이슈 06 (매직 스트링 "GQL:" 상수화)와 함께 진행하면 깔끔

## 참고

- 분석 보고서: `aiworks/tech/now-cm-graphql-refactoring-analysis_20261006.md` §2 H-3, §3 M-9, §4 L-6
- `LoggedInfoService` 캐싱 정책: 사용자 권한�� 회사 정책 변경에 따라 무효화 필요

## Comments
