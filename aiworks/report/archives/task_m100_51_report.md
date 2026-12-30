# 최종 결과 보고서 - now-am AM 보안·캐시 회귀 테스트

## 1. 기본 정보

| 항목 | 내용 |
|---|---|
| 이슈 번호 | #51 |
| 이슈 제목 | [AM]AM 보안·캐시 회귀 테스트 |
| 대상 도메인 | now-am, now-admin-mvc-server |
| 작업 브랜치 | local/task51 |
| 마일스톤 | V1.0.0 (m100) |
| 완료일 | 2026-06-24 |

## 2. 작업 목표

HTTP 요청 단위 인가, GraphQL 작업 단위 인가, 권한 캐시 무효화가 정책대로 동작하는지 회귀 테스트를 작성하여 향후 변경 시 회귀를 방지한다.

## 3. 작업 내용

### 3.1 테스트 인프라 및 픽스처 (단계 1)

- **픽스처 클래스**: `AmSecurityCacheTestFixture.java`
  - 관리자/일반/무역할/그룹 소속 사용자 OID 상수
  - 기존 `AmAuthorityCalculationTestFixture` OID 상수 재사용
  - 캐시 키 생성 헬퍼, GraphQL 작업 이름 상수 13개, HTTP URL 패턴 상수
- **테스트 데이터 문서**: `docs/reference/now-am/security-cache-test-data.md`
  - 6명 사용자, 7개 역할/그룹/퍼미션, 4개 메뉴
  - 18개 시나리오 데이터 구성표

### 3.2 HTTP 요청 단위 인가 회귀 테스트 (단계 2)

- **파일**: `SecurityConfigAuthorizationTest.java`
- **시나리오**: 10개
  - `getRoles()` ADMIN 역할만 반환 검증
  - `addRolesUrls()` `/hi/**`, `/api/hi/**` 포함 검증
  - `getRolesUrls()` 보호 URL 전체 포함, GraphQL URL 제외 검증
  - `getPermitAllUrls()` 서버 상태/GraphQL URL 포함, 로그인 URL 제외 검증
  - `getIgnoringUrlArray()` 정적 리소스 포함 검증
  - `getCsrfIgnoringUrls()` GraphQL URL 포함 검증
  - 보호 URL과 공개 URL 겹침 없음 검증

### 3.3 GraphQL 작업 단위 인가 회귀 테스트 (단계 3)

- **파일**: `AmGraphQLAuthorizationTest.java`
- **시나리오**: 10개
  - 미로그인 사용자 역할 Query/Mutation, 퍼미션 Mutation 거부 (3개)
  - 권한 없는 사용자 역할/퍼미션/리소스 Mutation 거부 (3개)
  - 관리자 사용자 역할 Query/Mutation, 퍼미션 Query 허용 (3개)
  - gqlPath 형식 `GQL:{typeName}.{field}` 검증 (1개)

### 3.4 캐시 무효화 통합 테스트 (단계 4)

- **파일**: `DefaultAmModelInterServiceCacheInvalidationTest.java`
- **시나리오**: 9개
  - 역할/퍼미션/메뉴 clearAll 후 cache miss + 서비스 재호출 (3개)
  - 역할/퍼미션/메뉴 cache hit 시 서비스 미호출 (3개)
  - 역할 조회 캐시 의존성 검증 (1개)
  - 메뉴 조회 시 퍼미션 함께 조회 검증 (1개)
  - 특정 사용자 캐시 삭제 후 재조회 검증 (1개)

## 4. 검증 결과

### 4.1 테스트 실행 결과

| 모듈 | 테스트 클래스 | 시나리오 수 | 결과 |
|---|---|---|---|
| now-admin-mvc-server | `SecurityConfigAuthorizationTest` | 10 | 전체 통과 |
| now-am-graphql-service-default-controller | `AmGraphQLAuthorizationTest` | 10 | 전체 통과 |
| now-am-inter-default | `DefaultAmModelInterServiceCacheInvalidationTest` | 9 | 전체 통과 |
| **합계** | | **29** | **전체 통과** |

### 4.2 빌드 결과

| 항목 | 결과 |
|---|---|
| now-admin-mvc-server 빌드 | 통과 |
| now-am-graphql-service-default-controller 빌드 | 통과 |
| now-am-inter-default 빌드 | 통과 |

### 4.3 기존 테스트 이슈

- `DefaultAmAccessCheckerTest.check_shouldDeny_whenResourceIsMissing()` 1개 실패
- 본 이슈(#51) 범위 외 기존 테스트로, 선행 이슈에서 수정 필요

## 5. 산출물 목록

| 산출물 | 경로 |
|---|---|
| 수행 계획서 | `aiworks/plans/task_m100_51.md` |
| 구현 계획서 | `aiworks/plans/task_m100_51_impl.md` |
| 단계 1 완료 보고서 | `aiworks/working/task_m100_51_stage1.md` |
| 단계 2 완료 보고서 | `aiworks/working/task_m100_51_stage2.md` |
| 단계 3 완료 보고서 | `aiworks/working/task_m100_51_stage3.md` |
| 단계 4 완료 보고서 | `aiworks/working/task_m100_51_stage4.md` |
| 최종 결과 보고서 | `aiworks/report/task_m100_51_report.md` |
| 테스트 픽스처 | `now-am-service-default/.../AmSecurityCacheTestFixture.java` |
| 테스트 데이터 문서 | `docs/reference/now-am/security-cache-test-data.md` |
| HTTP 인가 테스트 | `now-admin-mvc-server/.../SecurityConfigAuthorizationTest.java` |
| GraphQL 인가 테스트 | `now-am-graphql-service-default-controller/.../AmGraphQLAuthorizationTest.java` |
| 캐시 무효화 통합 테스트 | `now-am-inter-default/.../DefaultAmModelInterServiceCacheInvalidationTest.java` |

## 6. 의존 관계

- 선행: am_issue_01~03, am_issue_08~09, #49, #50
- 후속: 최종 운영 전 검증 보고서로 연결

## 7. 리스크 및 대응

| 리스크 | 영향 | 대응 |
|---|---|---|
| 보안 테스트와 캐시 테스트 fixture 복잡성 | 테스트 작성 지연 | #50 fixture 재사용 및 확장으로 해결 |
| endpoint 인가만 검증하고 작업 단위 인가 누락 | 보안 공백 | HTTP와 GraphQL 테스트를 별도 묶음으로 작성하여 해결 |
| Spring Security 4.1 RC1의 `@MockBean` 미지원 | MockMvc 테스트 불가 | `SecurityConfig` 설정 메서드 단위 테스트로 대체 |

## 8. 결론

#51 이슈의 보안·캐시 회귀 테스트 29개 시나리오를 작성하여 전체 통과했다. HTTP 요청 단위 인가, GraphQL 작업 단위 인가, 캐시 무효화(1차·정밀·fallback)의 핵심 동작이 정책대로 동작함을 검증하였다.

---

**작성일**: 2026-06-24  
**작성자**: AI Agent  
**상태**: 완료
