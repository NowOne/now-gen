# Exception Resolver 재구성 (H-1)

Status: needs-triage

## Parent

`aiworks/scratch/now-cm-graphql-refactoring/PRD.md`

## What to build

`AbstractDataFetcherExceptionResolver#exceptionResolver()`의 `@Bean` 메소드는 추상 클래스 안에 있고 상위 클래스에 `@Configuration`이 없으며, 모든 컨슈머(`GraphQlDataFetcherExceptionResolver` × 10+ 도메인 서버)는 `@Component`로 등록되어 있어 해당 `@Bean` 메��드는 실제로 호출되지 않는다.

`spring-graphql 1.2+`에서 제공하는 `DataFetcherExceptionResolverAdapter`를 상속하도록 변경해 `@Bean` 메소드 없이도 표준 훅(`resolveToSingleError` / `resolveToMultipleErrors`)을 통해 동작하도록 한다.

## 변경 대상

- `com.nowone.cm.graphql.exception.AbstractDataFetcherExceptionResolver`
  - `@Bean exceptionResolver()` 제거
  - `extends DataFetcherExceptionResolverAdapter` 추가
  - `protected GraphQLError resolveToSingleError(Throwable ex, DataFetchingEnvironment env)` 구현
- 컨슈머(`now-am`, `now-flm`, `now-hr`, `now-corp`, `now-ct`, `now-login`, `now-share`, `now-sync`, `now-mvc-server` 하위 `GraphQlDataFetcherExceptionResolver`): 변경 없음. ��존 `@Component`가 그대로 빈으로 등록된다.

## Acceptance criteria

- [ ] `AbstractDataFetcherExceptionResolver`가 `DataFetcherExceptionResolverAdapter`를 상속
- [ ] `@Bean` 메소드(`exceptionResolver()`) 제거됨
- [ ] `resolveToSingleError` 훅이 모든 컨슈머에서 동일하게 동작
- [ ] `application` 시작 시 다국어 메시지·errorId·msgArgs·dataMap�� GraphQL 응답에 포함됨
- [ ] 모든 컨슈머(10+) 모듈 빌드 성공
- [ ] 영향 받는 도메인 서버에 단위 ���스트 또는 통합 테스트 1건 이상 추가

## 의존성

- `spring-graphql` 2.0.4에서 `DataFetcherExceptionResolverAdapter` 사용 가��� (확인 완료)
- JDK 25 / Spring Boot 4.1.1

## Blocked by

- None

## Blocked (후속 작업)

- 이슈 02(이중 인코딩), 이슈 04(deprecated API)와 직접적인 연관. 다만 본 이슈는 그 이전에 단독 진행 가���.

## 참고

- 분석 보고서: `aiworks/tech/now-cm-graphql-refactoring-analysis_20261006.md` §2 H-1
- spring-graphql 공식 문서: `DataFetcherExceptionResolverAdapter` (https://docs.spring.io/spring-graphql/docs/2.0.4/reference/html/)

## Comments
