# 구현 계획서 - now-am AM 보안·캐시 회귀 테스트

## 1. 기본 정보

| 항목 | 내용 |
|---|---|
| 이슈 번호 | #51 |
| 이슈 제목 | [AM]AM 보안·캐시 회귀 테스트 |
| 대상 도메인 | now-am, now-admin-mvc-server |
| 작업 브랜치 | local/task51 |
| 우선순위 | P1 |
| 마일스톤 | V1.0.0 (m100) |

## 2. 목표

HTTP 요청 단위 인가, GraphQL 작업 단위 인가, 권한 캐시 무효화가 정책대로 동작하는지 회귀 테스트를 작성하여 향후 변경 시 회귀를 방지한다.

## 3. 참조 문서

| 문서 | 경로 | 내용 |
|---|---|---|
| 수행 계획서 | `aiworks/plans/task_m100_51.md` | 전체 작업 계획 |
| HTTP 요청 단위 인가 정책 | `aiworks/manual/issues/am_issue_01.md` | 관리자 서버 보안 정책 |
| GraphQL 작업 단위 인가 정책 | `aiworks/manual/issues/am_issue_02.md` | 작업 단위 보안 정책 |
| 1차 캐시 무효화 | `aiworks/manual/issues/am_issue_03.md` | 전체/거친 캐시 삭제 |
| 역할·그룹·사용자 정밀 무효화 | `aiworks/manual/issues/am_issue_08.md` | 영향 사용자 역산 |
| 리소스·permHash·메뉴 정밀 무효화 | `aiworks/manual/issues/am_issue_09.md` | 정밀 삭제 + fallback |
| 권한 산정 회귀 테스트 | `aiworks/report/task_m100_50_report.md` | 테스트 인프라 및 fixture |
| 캐시 정밀 무효화 | `aiworks/report/task_m100_49_report.md` | #49 구현 상세 |

## 4. 단계별 계획

### 단계 1: 테스트 인프라 및 픽스처 확장

**목표**: 보안·캐시 회귀 테스트에 필요한 공통 데이터와 헬퍼를 구성한다.

**작업 내용**:
1. `AmSecurityCacheTestFixture.java` 작성
   - 관리자 사용자, 일반 사용자 상수 (`ADMIN_USER_OID`, `NORMAL_USER_OID`, `NO_ROLE_USER_OID`)
   - 역할, 그룹, 퍼미션, 리소스 OID 상수 (기존 `AmAuthorityCalculationTestFixture` 재사용 및 확장)
   - `CmAccessChecker`, `CmSolidCache` Mock 빌더 헬퍼
   - GraphQL Query/Mutation 이름 상수 (`ROLE_QUERY`, `ROLE_MUTATION`, `PERM_MUTATION` 등)
2. 테스트 데이터 문서 초안 작성
   - `docs/reference/now-am/security-cache-test-data.md` 구조 잡기
   - 각 시나리오별 사용자·역할·퍼미션·메뉴 구성표

**산출물**:
- `AmSecurityCacheTestFixture.java`
- `docs/reference/now-am/security-cache-test-data.md` (초안)

**수용 기준**:
- 관리자/일반/무역할 사용자 3명 이상의 fixture가 준비되어야 한다.
- 캐시 키 생성 헬퍼가 제공되어야 한다.

---

### 단계 2: HTTP 요청 단위 인가 회귀 테스트 구현

**목표**: `now-admin-mvc-server`의 HTTP 요청 단위 인가가 정책대로 동작하는지 검증한다.

**작업 내용**:
1. `SecurityConfigAuthorizationTest.java` 작성 (`now-admin-mvc-server`)
   - Spring Security `@WebMvcTest` 또는 `MockMvc` 기반 설정
   - `SecurityConfig`의 `addRolesUrls()`, `getRoles()` 정책 검증
   - 비권한 사용자가 `/hi/**`, `/api/hi/**` 호출 시 403/302 응답 확인
   - 관리자(ADMIN 역할) 사용자가 동일 요청 호출 시 정상 접근 확인
   - `permitAll` URL (`/server/alive`, `/api/server/alive`) 접근 확인
   - 로그인/로그아웃 URL 접근 확인
2. `AbstractSecurityConfig` 확장 지점 검증
   - `authorizeHttpRequests` 순서(role matcher vs permitAll) 확인

**산출물**:
- `SecurityConfigAuthorizationTest.java`

**수용 기준**:
- 비권한 사용자가 보호 URL 호출 시 거부된다.
- ADMIN 역할 사용자가 보호 URL 호출 시 허용된다.
- `permitAll` URL은 인증 없이 접근 가능하다.

---

### 단계 3: GraphQL 작업 단위 인가 회귀 테스트 구현

**목표**: `now-am-graphql-service-default-controller`의 GraphQL 작업 단위 인가가 정책대로 동작하는지 검증한다.

**작업 내용**:
1. `AmGraphQLAuthorizationTest.java` 작성
   - `GqlSchemaMappingAspect`와 `CmAccessChecker` Mock 기반 테스트
   - 관리 Query(`roleQuery`, `permQuery`) 호출 시 인가 검증
   - 관리 Mutation(`roleMutation`, `permMutation`) 호출 시 인가 검증
   - 비관리자 사용자가 관리 Mutation 호출 시 거부 확인
   - 읽기 권한만 있는 사용자가 Mutation 호출 시 거부 확인
   - 관리자 사용자가 동일 작업 호출 시 허용 확인
2. 컨트롤러별 인가 지점 식별
   - `AmRoleMutationGqlController`, `AmPermMutationGqlController` 등 주요 Mutation 대상
   - `@SchemaMapping` 메서드별 인가 규칙 적용 여부 확인

**산출물**:
- `AmGraphQLAuthorizationTest.java`

**수용 기준**:
- 비권한 사용자가 역할/퍼미션 Mutation 호출 시 거부된다.
- 읽기 권한만 있는 사용자가 Mutation 호출 시 거부된다.
- 관리자 사용자가 동일 작업 호출 시 허용된다.

---

### 단계 4: 캐시 무효화 회귀 테스트 및 통합 검증

**목표**: 권한 변경 후 캐시 무효화(1차·정밀·fallback)가 정책대로 동작하는지 검증한다.

**작업 내용**:
1. 1차 캐시 무효화 테스트 작성 (`DefaultAmCacheInvalidationServiceTest` 확장)
   - 역할 변경 후 `ROLE_LIST_` 캐시 miss 확인
   - 역할 권한 변경 후 `PERM_LIST_` 캐시 miss 확인
   - 리소스 변경 후 `MENU_LIST_` 캐시 miss 확인
2. 정밀 캐시 무효화 테스트 작성
   - 특정 사용자 역할 변경 → 해당 사용자 캐시만 삭제 확인
   - 특정 그룹 역할 변경 → 그룹 소속 사용자 캐시만 삭제 확인
   - 특정 역할 권한 변경 → 해당 역할 보유 사용자 캐시만 삭제 확인
   - 특정 메뉴 리소스 변경 → 영향 사용자 메뉴 캐시만 삭제 확인
3. fallback 테스트 작성
   - 역산 실패 시 전체 삭제 fallback 확인
   - 50% 임계값 초과 시 전체 삭제 fallback 확인
   - 예외 발생 시 전체 삭제 fallback 확인
4. 통합 테스트 작성
   - `DefaultAmModelInterService` 기반 캐시 hit → 권한 변경 → cache miss 흐름 검증
5. 테스트 실행 및 전체 통과 확인
   - `./gradlew :now-am:now-am-service-default:test`
   - `./gradlew :now-am:now-am-inter-default:test`
6. 테스트 데이터 문서 완성
   - `docs/reference/now-am/security-cache-test-data.md` 최종 완성

**산출물**:
- 확장된 `DefaultAmCacheInvalidationServiceTest.java`
- `DefaultAmModelInterServiceCacheInvalidationTest.java` (통합)
- `docs/reference/now-am/security-cache-test-data.md` (최종)
- 단계별 완료 보고서

**수용 기준**:
- 1차·정밀·fallback 시나리오가 모두 포함되어야 한다.
- 전체 테스트가 `./gradlew test`에서 통과해야 한다.
- 캐시 hit → 변경 → cache miss 흐름이 검증되어야 한다.

---

### 단계 5: 최종 검증 및 문서화

**목표**: 전체 테스트 실행 및 최종 결과 보고서를 작성한다.

**작업 내용**:
1. 전체 모듈 빌드 및 테스트 실행
   - `./gradlew build`
   - `./gradlew test`
2. 테스트 커버리지 확인
   - HTTP 인가, GraphQL 인가, 캐시 무효화 시나리오 전체 통과 여부
3. 최종 결과 보고서 작성
   - `aiworks/report/task_m100_51_report.md` 작성
   - 테스트 묶음별 시나리오 수, 통과/실패, 커버리지 요약
4. `aiworks/todos/todo_20260624.md` 상태 갱신
   - #51 상태를 "완료"로 변경

**산출물**:
- `aiworks/report/task_m100_51_report.md`
- 갱신된 `aiworks/todos/todo_20260624.md`

**수용 기준**:
- `./gradlew build`가 통과해야 한다.
- 모든 신규 테스트가 통과해야 한다.
- 최종 보고서가 테스트 결과를 명확히 요약해야 한다.

## 5. 확인 대상 소스

| 구분 | 경로 또는 대상 | 확인 내용 |
|---|---|---|
| 관리자 서버 보안 설정 | `now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/spring/config/SecurityConfig.java` | HTTP 요청 단위 인가 정책 |
| 공통 보안 설정 | `now-inter/security-impl/src/main/java/com/nowone/web/mvc/spring/config/AbstractSecurityConfig.java` | SecurityFilterChain 확장 지점 |
| GraphQL 컨트롤러 | `now-am/now-am-graphql-service-default-controller/src/main/java/com/nowone/am/graphql/controller` | 작업 단위 인가 지점 |
| 캐시 서비스 | `DefaultAmCacheInvalidationService` | 1차·정밀·fallback 무효화 구현 |
| 인터서비스 | `DefaultAmModelInterService` | 캐시 hit/miss 및 권한 산정 |

## 6. 제외 범위

- 역할·퍼미션·메뉴 산정 자체는 #50(am_issue_10)에서 다룬다.
- 보안 정책 설계 자체는 am_issue_01, am_issue_02에서 다룬다.
- 캐시 무효화 구현 자체는 #49(am_issue_09)에서 다룬다.

## 7. 의존 관계

- 선행: am_issue_01~03, am_issue_08~09, #49, #50
- 후속: 최종 운영 전 검증 보고서로 연결한다.

## 8. 리스크

| 리스크 | 영향 | 대응 |
|---|---|---|
| 보안 테스트와 캐시 테스트 fixture가 복잡해짐 | 테스트 작성 지연 | #50 fixture 클래스 재사용, 필요시 확장 |
| endpoint 인가만 검증하고 작업 단위 인가 누락 | 보안 공백 | HTTP와 GraphQL 테스트를 별도 묶음으로 작성 |
| Spring Security 테스트 설정이 복잡함 | 테스트 실패 | `MockMvc` + `@WithMockUser` 또는 커스텀 SecurityContext 사용 |

## 9. 다음 단계

구현 계획서 승인 후 단계 1부터 순차 진행.
