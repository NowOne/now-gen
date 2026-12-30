# task_m100_43 Stage 1 완료 보고서

## 1. 단계 개요

- 이슈: `#43`
- 단계: Stage 1 - 현행 변경사항 및 GraphQL 인가 적용 지점 인벤토리
- 대상: `now-am` GraphQL 작업 단위 인가 정책 및 공통 GraphQL controller 계층
- 브랜치: `local/task43`

## 2. 수행 내용

### 2.1 변경 파일 분류

현재 작업트리에 이월된 변경사항을 다음 기준으로 분류했다.

#### #43 GraphQL 작업 단위 인가 직접 대상

| 파일 | 분류 | 확인 내용 |
|---|---|---|
| `now-cm/now-cm-graphql-controller/src/main/java/com/nowone/cm/graphql/controller/GqlSchemaMappingAspect.java` | 신규 | `@SchemaMapping` 메서드 호출을 감싸고 `GQL:{typeName}.{field}` 경로를 생성해 로그인 및 접근 권한을 검사한다. |
| `now-cm/now-cm-graphql-controller/src/main/java/com/nowone/cm/graphql/controller/AbstractBaseQueryGqlController.java` | 수정 | 공통 Query 메서드에 `DataFetchingEnvironment` 인자를 추가했다. |
| `now-cm/now-cm-graphql-controller/build.gradle` | 수정 | Aspect 적용 및 GraphQL 공통 의존성 사용을 위한 의존성이 추가됐다. |
| `now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/spring/config/SecurityConfig.java` | 수정 | `GqlSchemaMappingAspect` Bean을 등록한다. |
| `now-mvc-server/now-admin-mvc-server/build.gradle` | 수정 | Spring AOP starter 의존성이 추가됐다. |
| `build.gradle` | 수정 | `aspectjVersion` 버전 값이 추가됐다. |

#### 공통 접근 판단 계약 및 now-am 구현

| 파일 | 분류 | 확인 내용 |
|---|---|---|
| `now-cm/now-cm-service/src/main/java/com/nowone/cm/service/CmAccessChecker.java` | 신규 | `check(String userOid, String requestPath)` 공통 접근 판단 계약을 제공한다. |
| `now-am/now-am-inter-default/src/main/java/com/nowone/am/inter/impl/DefaultAmAccessChecker.java` | 신규 | `CmAccessChecker` 구현체로 `AmResource`, `AmPermHash`, 사용자 퍼미션 목록을 이용해 접근 가능 여부를 판단한다. |
| `now-am/now-am-inter/src/main/java/com/nowone/am/inter/AmModelInterService.java` | 수정 | 기존 `checkAccess` 계약이 주석 처리되어 접근 판단 책임이 `CmAccessChecker`로 이동했다. |
| `now-am/now-am-inter-default/src/main/java/com/nowone/am/inter/impl/DefaultAmModelInterService.java` | 수정 | 기존 접근 판단 로직이 제거되고 사용자 역할/퍼미션/메뉴 조회 책임만 유지된다. |

#### 로그인 사용자 정보 공통화

| 파일 | 분류 | 확인 내용 |
|---|---|---|
| `now-inter/common/src/main/java/com/nowone/common/inter/LoggedInfoInterService.java` → `now-cm/now-cm-service/src/main/java/com/nowone/cm/service/LoggedInfoInterService.java` | rename + package 변경 | GraphQL controller 계층과 서비스 계층에서 공통 로그인 사용자 계약을 참조할 수 있도록 `now-cm-service`로 이동했다. |
| `now-inter/security-impl/src/main/java/com/nowone/web/mvc/spring/security/SecurityLoggedInfoInterService.java` | 수정 | 이동된 `LoggedInfoInterService` 패키지로 import를 변경했다. |
| `now-cms/*GqlService*.java`, `now-login/*GqlService*.java` | 수정 | GraphQL 서비스 구현체의 `LoggedInfoInterService` import가 `com.nowone.cm.service`로 변경됐다. |
| 관련 테스트 파일 | 수정 | 테스트 import 또는 공통 Query 메서드 인자 변경에 맞춰 조정됐다. |

#### #42 HTTP 요청 단위 인가와 공유되는 변경

| 파일 | 분류 | 확인 내용 |
|---|---|---|
| `aiworks/working/task_m100_42_stage2.md` | 수정 | `AmModelInterService#checkAccess` 중심 설명을 `CmAccessChecker#check`와 `DefaultAmAccessChecker` 중심 설명으로 정정했다. |
| `now-inter/web-admin-impl/src/main/java/com/nowone/web/admin/http/action/impl/DefaultAdminTemplateHtmlHttpAction.java` | 수정 | HTTP template 접근 판단도 `CmAccessChecker#check`로 위임하도록 변경됐다. |
| `now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/controller/DefaultHtmlActionController.java` | 수정 | HTML action 접근 판단이 `CmAccessChecker#check`로 이동했다. |
| `now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/controller/DefaultRestActionController.java` | 수정 | REST action 접근 판단이 `CmAccessChecker#check`로 이동했다. |
| `now-inter/security-impl/build.gradle` | 수정 | `CmAccessChecker`, `LoggedInfoInterService` 사용을 위해 `now-cm-service` 의존성이 추가됐다. |

#### #43 작업 문서

| 파일 | 분류 | 확인 내용 |
|---|---|---|
| `aiworks/plans/task_m100_43.md` | 신규 | 수행 계획서 작성 완료 및 승인됨. |
| `aiworks/plans/task_m100_43_impl.md` | 신규 | 구현 계획서 작성 완료 및 승인됨. |
| `aiworks/todos/todo_20260620.md` | 신규 | `#43` 오늘 할일 항목이 존재하며 상태는 `진행`이다. |

## 3. GraphQL 인가 적용 지점

### 3.1 공통 진입점

`GqlSchemaMappingAspect`가 `@Around("@annotation(org.springframework.graphql.data.method.annotation.SchemaMapping)")`으로 모든 `@SchemaMapping` 메서드를 감싼다.

처리 흐름은 다음과 같다.

1. 대상 메서드의 `@SchemaMapping.field` 값을 읽는다.
2. 대상 클래스의 `@SchemaMapping.typeName` 값을 읽는다.
3. `GQL:{typeName}.{field}` 형식의 `gqlPath`를 만든다.
4. `LoggedInfoInterService#isLogin()`으로 로그인 여부를 검사한다.
5. 로그인 사용자의 OID와 `gqlPath`를 `CmAccessChecker#check`에 전달한다.
6. 실패 시 `CmGraphQLException`으로 `NOT_LOGIN` 또는 `ACCESS_DENIED`를 반환한다.
7. 성공 시 원래 GraphQL resolver 메서드를 진행한다.

### 3.2 now-am 직접 적용 대상

AST 구조 검색 결과, `now-am` GraphQL controller에는 다음 커스텀 작업 단위 `@SchemaMapping`이 확인됐다.

- `AmResourceQueryGqlController#listPerms`
- `AmResourceMutationGqlController#changeParentOrder`
- `AmResourceMutationGqlController#changeUseYn`
- `AmResourceMutationGqlController#addPermList`
- `AmResourceMutationGqlController#removePerm`

또한 공통 Query/Mutation controller의 기본 작업도 Aspect 적용 대상이다.

- Query: `get`, `list`, `listWithPage`, `count`, `countAll`
- Mutation: `add`, `edit`, `remove`

## 4. 접근 판단 흐름

`DefaultAmAccessChecker#check(userOid, requestPath)`의 현재 판단 기준은 다음과 같다.

1. `userOid` 또는 `requestPath`가 비어 있으면 거부한다.
2. `AmResourceService#getByResUrl(requestPath)`로 리소스를 조회한다.
3. 리소스가 없거나 `useYn != "Y"`이면 거부한다.
4. 리소스의 `permHashOid`가 비어 있으면 로그인한 사용자 공용 접근으로 보고 허용한다.
5. `AmModelInterService#listPerms(userOid)`로 사용자 퍼미션 목록을 조회한다.
6. `AmPermHashService#listPerms(permHashOid)`로 리소스 퍼미션 목록을 조회한다.
7. 두 목록에 교집합이 있으면 허용하고, 없으면 거부한다.

따라서 GraphQL 작업 단위 인가 리소스 URL은 `GQL:{typeName}.{field}` 형식으로 `now_am_resource.res_url`에 등록되어야 한다.

## 5. 확인된 위험 요소

| 위험 요소 | 내용 | 후속 단계 |
|---|---|---|
| `@SchemaMapping` 전역 적용 범위 | Aspect가 모든 도메인의 `@SchemaMapping`에 적용되므로 `now-am` 외 GraphQL 작업도 영향받는다. | Stage 2에서 테스트 범위와 예외 필요 여부 확인 |
| typeName fallback | 클래스에 `@SchemaMapping(typeName=...)`이 없으면 class simple name을 사용한다. 리소스 등록 경로와 불일치할 수 있다. | Stage 2에서 주요 controller의 typeName/field 매핑 목록화 |
| DataLoader field resolver 영향 | `typeName = "HrUser"`, `typeName = "HrGroup"` 같은 nested field resolver도 Aspect 대상이다. | Stage 2에서 작업 단위 인가 대상/비대상 기준 확인 |
| #42/#43 변경 혼재 | HTTP 요청 단위 인가와 GraphQL 작업 단위 인가가 `CmAccessChecker`를 공유한다. | 단계 보고서와 커밋 범위에서 분리 기록 |
| LSP 확인 실패 | Java LSP 초기화가 timeout 또는 즉시 종료되어 진단을 확인하지 못했다. | Stage 3 또는 Stage 4에서 Gradle 컴파일로 보완 |

## 6. 검증 및 조사 결과

- `git diff --name-status`, `git diff --stat`, 주요 파일 diff를 확인했다.
- `graphify query "GraphQL authorization access checker schema mapping controller"`로 `GqlSchemaMappingAspect`, `CmAccessChecker`, `DefaultAmAccessChecker`, `LoggedInfoInterService` 연결을 확인했다.
- `ast-grep`으로 `@SchemaMapping` 메서드 패턴을 검색했고, 전체 47개 매핑이 확인됐다.
- 별도 explore background task는 aborted 상태로 실패했고, 결과를 조회할 수 없었다. 직접 조사 결과가 충분하여 재시도하지 않았다.
- Markdown 및 Java LSP 진단은 환경상 실패했다.

## 7. Stage 1 결론

GraphQL 작업 단위 인가의 핵심 적용 지점은 `GqlSchemaMappingAspect`이며, 실제 접근 판단은 `CmAccessChecker` 계약과 `DefaultAmAccessChecker` 구현이 담당한다. `now-am` 리소스 권한 모델은 `GQL:{typeName}.{field}` 경로를 `AmResource.resUrl`로 등록하고, 리소스의 `permHashOid` 및 사용자 퍼미션 목록으로 허용/거부를 판단하는 구조다.

Stage 2에서는 이 경로 규칙을 기준으로 허용/거부 테스트 시나리오와 테스트 대상 파일을 확정해야 한다.

## 8. 다음 단계 승인 요청

Stage 1 완료 결과 승인을 요청한다. 승인 후 Stage 2 - 테스트 시나리오 정의 및 기존 테스트 구조 확인을 진행한다.
