# 단계별 완료 보고서 - now-am AM 보안·캐시 회귀 테스트

## 1. 기본 정보

| 항목 | 내용 |
|---|---|
| 이슈 번호 | #51 |
| 단계 | 단계 3: GraphQL 작업 단위 인가 회귀 테스트 구현 |
| 브랜치 | local/task51 |
| 완료일 | 2026-06-24 |

## 2. 작업 내용

### 2.1 의존성 추가

- `now-am-graphql-service-default-controller/build.gradle`에 `aspectjweaver` 추가
- AOP Aspect 테스트 지원 활성화

### 2.2 GraphQL 작업 단위 인가 테스트 작성

- **파일**: `now-am-now-am-graphql-service-default-controller/src/test/java/com/nowone/am/graphql/controller/AmGraphQLAuthorizationTest.java`
- **방식**: `GqlSchemaMappingAspect` 직접 단위 테스트
- **테스트 시나리오** (10개):

| # | 시나리오 | 기대 결과 |
|---|---|---|
| 1 | 미로그인 사용자 역할 Query | `NOT_LOGIN` 예외 |
| 2 | 미로그인 사용자 역할 Mutation | `NOT_LOGIN` 예외 |
| 3 | 미로그인 사용자 퍼미션 Mutation | `NOT_LOGIN` 예외 |
| 4 | 권한 없는 사용자 역할 Mutation | `ACCESS_DENIED` 예외 |
| 5 | 권한 없는 사용자 퍼미션 Mutation | `ACCESS_DENIED` 예외 |
| 6 | 권한 없는 사용자 리소스 Mutation | `ACCESS_DENIED` 예외 |
| 7 | 관리자 사용자 역할 Query | 정상 접근 |
| 8 | 관리자 사용자 역할 Mutation | 정상 접근 |
| 9 | 관리자 사용자 퍼미션 Query | 정상 접근 |
| 10 | gqlPath 형식 검증 | `GQL:{typeName}.{field}` |

## 3. 검증 결과

| 항목 | 결과 | 비고 |
|---|---|---|
| 컴파일 | 통과 | `./gradlew :now-am:now-am-graphql-service-default-controller:compileTestJava` |
| 테스트 실행 | 통과 | 10개 테스트 전체 통과 |

## 4. 다음 단계

- **단계 4**: 캐시 무효화 회귀 테스트 및 통합 검증
- **대상**: `now-am-service-default`, `now-am-inter-default`
- **산출물**: 확장된 `DefaultAmCacheInvalidationServiceTest`, 통합 테스트

## 5. 참조

- 테스트 파일: `AmGraphQLAuthorizationTest.java`
- Aspect: `GqlSchemaMappingAspect.java`
- 컨트롤러: `AmRoleQueryGqlController.java`, `AmRoleMutationGqlController.java`
