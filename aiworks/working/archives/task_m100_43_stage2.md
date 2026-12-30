# task_m100_43 Stage 2 완료 보고서

## 1. 단계 개요

- 이슈: `#43`
- 단계: Stage 2 - 테스트 시나리오 정의 및 기존 테스트 구조 확인
- 대상: GraphQL 작업 단위 인가 정책 테스트 설계
- 선행 단계: `aiworks/working/task_m100_43_stage1.md`

## 2. 수행 내용

### 2.1 기존 테스트 구조 확인

#### now-am 테스트 현황

- `now-am/now-am-inter-default/src/test` 디렉터리는 현재 존재하지 않는다.
- `now-am/now-am-graphql-service-default-controller/src/test` 디렉터리도 현재 존재하지 않는다.
- `now-am` 영역에는 `@ExtendWith(MockitoExtension.class)` 기반 테스트가 확인되지 않았다.

따라서 `#43` 검증을 위해서는 신규 테스트 디렉터리와 테스트 클래스를 추가하는 방향이 적합하다.

#### 공통 GraphQL controller 테스트 현황

- `now-cm/now-cm-graphql-controller/src/test/java/com/nowone/cm/graphql/controller/GqlBatchLoadHelperTest.java`가 존재한다.
- 해당 테스트는 JUnit 5와 Mockito를 사용한다.
- `@ExtendWith(MockitoExtension.class)`, `@Mock`, `ArgumentCaptor`, `verify`, `when`, `never` 패턴을 사용한다.
- root `build.gradle`에서 모든 subproject에 JUnit Jupiter, Mockito, JUnit Platform Launcher를 공통 test dependency로 추가한다.

#### 타 도메인 GraphQL controller 테스트 패턴

- `now-cms/now-cms-graphql-service-default-controller/src/test/java/com/nowone/cms/mvc/graphql/controller/CmsContentTaxonMutationGqlControllerTest.java`는 controller를 직접 생성하고 mock service 호출 여부를 검증한다.
- `now-cms/now-cms-graphql-service-default-controller/src/test/java/com/nowone/cms/mvc/graphql/controller/CmsTaxonGqlControllerTest.java`도 동일하게 Mockito 기반 직접 생성 및 delegation 검증 패턴을 사용한다.
- 공통 Query 메서드 변경에 따라 `queryController.list(searchInput, null)`처럼 GraphQL context 또는 environment 인자를 `null`로 전달하는 패턴이 이미 적용되어 있다.
- 이 계층의 테스트는 GraphQL 런타임 실행보다 controller 메서드의 delegation, 인자 변환, service 호출 검증에 초점이 있다.
- 확인된 GraphQL 테스트에서는 `@SpringBootTest`, `@WebMvcTest`, `@MockBean`, `@SpyBean` 기반 통합/슬라이스 테스트 패턴은 확인되지 않았다.

#### 타 도메인 GraphQL service 테스트 패턴

- `now-cms/now-cms-graphql-service-default/src/test/java/com/nowone/cms/mvc/graphql/service/impl/DefaultCmsContentGqlServiceTest.java`
- `now-cms/now-cms-graphql-service-default/src/test/java/com/nowone/cms/mvc/graphql/service/impl/DefaultCmsContentPreviewGqlServiceTest.java`
- `now-cms/now-cms-graphql-service-default/src/test/java/com/nowone/cms/mvc/graphql/service/impl/DefaultContentCntPubEventGqlServiceTest.java`
- `now-cms/now-cms-graphql-service-default/src/test/java/com/nowone/cms/mvc/graphql/service/impl/DefaultCmsPreviewTokenGqlServiceTest.java`

위 테스트들은 `LoggedInfoInterService`를 mock으로 주입하고 로그인 사용자 OID가 하위 서비스에 전달되는지 검증한다.

## 3. 테스트 대상 확정

### 3.1 1차 테스트 대상

| 대상 | 제안 테스트 파일 | 목적 |
|---|---|---|
| `DefaultAmAccessChecker` | `now-am/now-am-inter-default/src/test/java/com/nowone/am/inter/impl/DefaultAmAccessCheckerTest.java` | 권한 판단의 허용/거부 정책을 단위 테스트로 검증 |
| `GqlSchemaMappingAspect` | `now-cm/now-cm-graphql-controller/src/test/java/com/nowone/cm/graphql/controller/GqlSchemaMappingAspectTest.java` | GraphQL 경로 생성, 로그인 검사, 접근 허용/거부, 예외 변환을 단위 테스트로 검증 |

### 3.2 2차 테스트 대상

| 대상 | 제안 테스트 파일 | 목적 |
|---|---|---|
| `AmResourceQueryGqlController` | `now-am/now-am-graphql-service-default-controller/src/test/java/com/nowone/am/graphql/controller/AmResourceGqlControllerTest.java` | `listPerms`와 공통 Query 메서드 delegation 확인 |
| `AmResourceMutationGqlController` | `now-am/now-am-graphql-service-default-controller/src/test/java/com/nowone/am/graphql/controller/AmResourceGqlControllerTest.java` | `changeParentOrder`, `changeUseYn`, `addPermList`, `removePerm` delegation 확인 |

2차 대상은 Aspect 자체의 인가 정책보다는 `now-am` GraphQL 작업 단위 목록이 테스트로 고정되어 있는지 확인하기 위한 보조 검증이다.

## 4. 테스트 시나리오

### 4.1 `DefaultAmAccessChecker` 허용 시나리오

| ID | 조건 | 기대 결과 | 검증 포인트 |
|---|---|---|---|
| AC-ALLOW-01 | 리소스 존재, `useYn = Y`, `permHashOid` 공백 | `true` | 로그인 사용자 공용 리소스로 허용 |
| AC-ALLOW-02 | 리소스 존재, `useYn = Y`, 사용자 퍼미션과 리소스 퍼미션 교집합 존재 | `true` | `listPerms(userOid)`, `amPermHashService.listPerms(permHashOid)` 호출 후 허용 |

### 4.2 `DefaultAmAccessChecker` 거부 시나리오

| ID | 조건 | 기대 결과 | 검증 포인트 |
|---|---|---|---|
| AC-DENY-01 | `userOid` 없음 | `false` | 리소스 조회 전 거부 |
| AC-DENY-02 | `requestPath` 없음 | `false` | 리소스 조회 전 거부 |
| AC-DENY-03 | `AmResourceService#getByResUrl` 결과 없음 | `false` | 미등록 GraphQL 경로 거부 |
| AC-DENY-04 | 리소스 존재, `useYn != Y` | `false` | 비활성 리소스 거부 |
| AC-DENY-05 | `permHashOid` 존재, 사용자 퍼미션 없음 | `false` | 사용자 권한 없음 거부 |
| AC-DENY-06 | `permHashOid` 존재, 리소스 퍼미션 없음 | `false` | 리소스 권한 목록 없음 거부 |
| AC-DENY-07 | 사용자 퍼미션과 리소스 퍼미션 교집합 없음 | `false` | 권한 불일치 거부 |

### 4.3 `GqlSchemaMappingAspect` 허용 시나리오

| ID | 조건 | 기대 결과 | 검증 포인트 |
|---|---|---|---|
| GQL-ALLOW-01 | 로그인 상태이고 `CmAccessChecker#check`가 `true` | 원래 메서드 진행 | `joinPoint.proceed()` 호출 결과 반환 |
| GQL-ALLOW-02 | class `@SchemaMapping(typeName="AmResourceMutation")`, method `@SchemaMapping(field="addPermList")` | `GQL:AmResourceMutation.addPermList` 전달 | `accessChecker.check(userOid, gqlPath)` 인자 검증 |

### 4.4 `GqlSchemaMappingAspect` 거부 시나리오

| ID | 조건 | 기대 결과 | 검증 포인트 |
|---|---|---|---|
| GQL-DENY-01 | `LoggedInfoInterService#isLogin()`이 `false` | `CmGraphQLException` | `CmErrorCode.NOT_LOGIN` 기반 예외 |
| GQL-DENY-02 | 로그인 상태지만 `CmAccessChecker#check`가 `false` | `CmGraphQLException` | `CmErrorCode.ACCESS_DENIED` 기반 예외 |
| GQL-DENY-03 | method `@SchemaMapping.field`가 비어 있거나 누락되는 케이스 | 메서드명 fallback 확인 | 현재 구현의 fallback 기대값 고정 |
| GQL-DENY-04 | class `@SchemaMapping.typeName`이 없는 케이스 | class simple name fallback 확인 | 리소스 경로 불일치 위험을 테스트로 가시화 |

### 4.5 `now-am` GraphQL controller delegation 시나리오

| ID | 대상 | 조건 | 기대 결과 |
|---|---|---|---|
| AM-GQL-01 | `AmResourceQueryGqlController#listPerms` | `oid`, `SearchInput.Param`, `null context` 전달 | `amResourceGqlService.listPerms(oid, searchParam)` 호출 |
| AM-GQL-02 | `AmResourceMutationGqlController#changeParentOrder` | `oid`, `parentOid`, `preOid` 전달 | service delegation |
| AM-GQL-03 | `AmResourceMutationGqlController#changeUseYn` | `oid`, `useYn` 전달 | service delegation |
| AM-GQL-04 | `AmResourceMutationGqlController#addPermList` | `oid`, `permList` 전달 | service delegation |
| AM-GQL-05 | `AmResourceMutationGqlController#removePerm` | `oid`, `permOid` 전달 | service delegation |

## 5. 테스트 우선순위

1. `DefaultAmAccessCheckerTest`를 우선 작성한다. 실제 허용/거부 정책의 핵심이며 외부 런타임 의존성이 가장 적다.
2. `GqlSchemaMappingAspectTest`를 작성한다. GraphQL 경로 생성과 예외 변환을 고정한다.
3. `AmResourceGqlControllerTest`를 작성한다. `now-am` GraphQL 작업 단위 목록과 delegation을 고정한다.

## 6. 확인된 고려사항

| 항목 | 내용 | Stage 3 대응 |
|---|---|---|
| 테스트 디렉터리 없음 | `now-am` 대상 모듈의 `src/test`가 없다. | 필요한 테스트 디렉터리와 테스트 파일을 신규 생성 |
| Aspect 단위 테스트 난이도 | `ProceedingJoinPoint`, `MethodSignature`, reflection 기반 annotation 조회가 필요하다. | 테스트용 내부 class와 Mockito mock을 사용 |
| `@SchemaMapping` 전역 적용 | now-am 외 nested field resolver까지 대상이 될 수 있다. | Stage 3에서는 경로 생성/거부 정책만 고정하고, 전역 적용 범위 조정은 별도 승인 없이는 하지 않음 |
| LSP 불안정 | Java LSP 초기화가 실패한 이력이 있다. | Stage 3/4에서 Gradle 테스트와 compileJava로 보완 |

## 7. Stage 2 결론

`#43` 검증은 `DefaultAmAccessChecker` 단위 테스트, `GqlSchemaMappingAspect` 단위 테스트, `AmResource` GraphQL controller delegation 테스트의 3축으로 진행하는 것이 적절하다. 특히 허용/거부 정책은 `DefaultAmAccessChecker`에 집중되어 있으므로 Stage 3에서는 이 테스트를 먼저 작성하고, 이후 Aspect의 `GQL:{typeName}.{field}` 경로 생성과 예외 변환을 검증해야 한다.

## 8. 다음 단계 승인 요청

Stage 2 완료 결과 승인을 요청한다. 승인 후 Stage 3 - 최소 구현 보완 및 테스트 작성을 진행한다.
