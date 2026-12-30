# 단계별 완료 보고서 - now-am AM 보안·캐시 회귀 테스트

## 1. 기본 정보

| 항목 | 내용 |
|---|---|
| 이슈 번호 | #51 |
| 단계 | 단계 1: 테스트 인프라 및 픽스처 확장 |
| 브랜치 | local/task51 |
| 완료일 | 2026-06-24 |

## 2. 작업 내용

### 2.1 테스트 픽스처 작성

- **파일**: `now-am/now-am-service-default/src/test/java/com/nowone/am/service/impl/AmSecurityCacheTestFixture.java`
- **내용**:
  - 관리자/일반/무역할/그룹 소속 사용자 OID 상수 (`ADMIN_USER_OID`, `NORMAL_USER_OID`, `NO_ROLE_USER_OID`, `GROUP_MEMBER_USER_OID`)
  - 기존 `AmAuthorityCalculationTestFixture` OID 상수 재사용 (`USER_OID_1`, `ROLE_OID_1`, `PERM_OID_1`, `MENU_PUBLIC_OID` 등)
  - 캐시 키 생성 헬퍼 (`roleListCacheKey()`, `permListCacheKey()`, `menuListCacheKey()`)
  - GraphQL 작업 이름 상수 (`ROLE_QUERY`, `ROLE_MUTATION`, `PERM_MUTATION`, `RESOURCE_MUTATION` 등 13개)
  - HTTP 보호/공개 URL 패턴 상수 (`PROTECTED_URLS`, `PUBLIC_URLS`, `ADMIN_LOGIN_URL`, `ADMIN_LOGOUT_URL`)

### 2.2 테스트 데이터 문서 작성

- **파일**: `docs/reference/now-am/security-cache-test-data.md`
- **내용**:
  - 사용자 구성 (6명)
  - 역할·그룹·퍼미션 구성 (7개)
  - 리소스(메뉴) 구성 (4개)
  - 캐시 키 패턴
  - 테스트 시나리오별 데이터:
    - HTTP 요청 단위 인가 (4개 시나리오)
    - GraphQL 작업 단위 인가 (4개 시나리오)
    - 1차 캐시 무효화 (3개 시나리오)
    - 정밀 캐시 무효화 (4개 시나리오)
    - fallback (3개 시나리오)

## 3. 검증 결과

| 항목 | 결과 | 비고 |
|---|---|---|
| 픽스처 클래스 컴파일 | 통과 | `AmConst` 의존성 확인 |
| 문서 구조 | 완성 | 7개 섹션, 18개 시나리오 데이터 |

## 4. 다음 단계

- **단계 2**: HTTP 요청 단위 인가 회귀 테스트 구현
- **대상**: `now-admin-mvc-server`
- **산출물**: `SecurityConfigAuthorizationTest.java`

## 5. 참조

- 픽스처: `AmSecurityCacheTestFixture.java`
- 데이터 문서: `docs/reference/now-am/security-cache-test-data.md`
- 기존 픽스처: `AmAuthorityCalculationTestFixture.java`
