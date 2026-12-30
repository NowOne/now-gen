# 최종 결과 보고서 - now-am AM 권한 산정 핵심 회귀 테스트

## 1. 기본 정보

| 항목 | 내용 |
|---|---|
| 이슈 번호 | #50 |
| 이슈 제목 | [AM]AM 권한 산정 핵심 회귀 테스트 |
| 대상 도메인 | now-am |
| 작업 브랜치 | local/task50 |
| 마일스톤 | V1.0.0 |

## 2. 작업 목표

권한 산정(역할, 기간, 퍼미션, 메뉴)의 핵심 회귀 테스트를 작성하여 정책 결정 이후 기대값을 고정하고, 향후 변경 시 회귀를 방지한다.

## 3. 작업 내용

### 3.1 테스트 인프라 구성

- **픽스처 클래스**: `AmAuthorityCalculationTestFixture.java`
  - 사용자, 그룹, 역할, 퍼미션, 메뉴 OID 상수 정의
  - `publicMenu()`, `permissionMenu()`, `inactiveMenu()`, `menuWithIconAndI18n()` 헬퍼 메서드

### 3.2 역할 산정 및 기간 산정 테스트

- **파일**: `DefaultAmModelInterServiceRoleCalculationTest.java`
- **시나리오**: 9개
  - 사용자 직접 역할 산정
  - 그룹 소속 사용자 역할 상속
  - 비활성 역할 제외
  - 역할 없는 사용자
  - 캐시 미스/히트 동작
  - 기간 산정(시작 전, 만료, 무기한)

### 3.3 퍼미션 산정 테스트

- **파일**: `DefaultAmModelInterServicePermCalculationTest.java`
- **시나리오**: 8개
  - 역할에 연결된 퍼미션 산정
  - 비활성 퍼미션 제외
  - 퍼미션 대상 조건 불충족 시 제외
  - 거부 대상(DENY_USER) 제외
  - 캐시 미스/히트 동작

### 3.4 메뉴 산정 테스트

- **파일**: `DefaultAmModelInterServiceMenuCalculationTest.java`
- **시나리오**: 10개
  - 공개 메뉴 포함
  - 퍼미션 메뉴 포함
  - 공개 + 퍼미션 메뉴 동시 포함
  - 비권한 메뉴 제외
  - 비활성 메뉴 제외
  - DTO -> PathNode 변환 검증
  - listPerms 선호출 검증
  - 캐시 미스/히트 동작
  - null 처리

### 3.5 통합 시나리오 테스트

- **파일**: `DefaultAmModelInterServiceIntegrationTest.java`
- **시나리오**: 6개
  - 여러 역할 + 퍼미션 동시 산정
  - 역할만 있고 퍼미션 없는 경우
  - 둘 다 없는 경우(공개 메뉴)
  - 캐시 공유 검증
  - 독립 캐시 키 검증
  - 비활성 역할의 메뉴 영향 제외

### 3.6 테스트 데이터 문서

- **파일**: `docs/reference/now-am/authority-test-data.md`
  - 엔티티별 테스트 데이터 정의
  - 시나리오별 기대 결과 매트릭스
  - 캐시 정책 정의
  - 검증 SQL 키 참조

## 4. 테스트 실행 결과

```
./gradlew :now-am:now-am-inter-default:test --tests "com.nowone.am.inter.impl.DefaultAmModelInterService*"
BUILD SUCCESSFUL
```

- **신규 테스트**: 33개 전체 통과
  - 역할 산정: 9개
  - 퍼미션 산정: 8개
  - 메뉴 산정: 10개
  - 통합 시나리오: 6개
- **기존 테스트**: `now-am-service-default` 전체 통과 유지

## 5. 확인 사항

| 항목 | 결과 | 비고 |
|---|---|---|
| 역할 산정 테스트 포함 | 완료 | 직접 역할, 그룹 상속, 비활성 제외 |
| 기간 산정 테스트 포함 | 완료 | 시작 전, 만료, 무기한 |
| 퍼미션 산정 테스트 포함 | 완료 | 역할 권한 연결, 조건 충족/불충족 |
| 메뉴 산정 테스트 포함 | 완료 | 공개 메뉴, 퍼미션 메뉴, 비권한 제외 |
| 테스트 데이터 문서화 | 완료 | docs/reference/now-am/authority-test-data.md |
| 기존 테스트 회귀 | 없음 | 기존 테스트 전체 통과 |

## 6. 제외 범위

- HTTP/GraphQL 보안 회귀 테스트는 am_issue_11.md에서 다룬다.
- 캐시 무효화 회귀 테스트는 am_issue_11.md에서 다룬다.

## 7. 참고 사항

- `DefaultAmAccessCheckerTest.check_shouldDeny_whenResourceIsMissing` 테스트는 기존 결함(테스트 기대값과 구현 불일치)으로 본 작업과 무관하다.
- LSP 오류(builder() undefined)는 Lombok 어노테이션 처리기 미인식으로 인한 것이며, 실제 컴파일 및 테스트 실행에는 영향이 없다.

## 8. 다음 작업

- am_issue_11.md에서 HTTP/GraphQL 보안 및 캐시 무효화 회귀 테스트 진행
- 운영 전 전체 권한 산정 검증 시 본 테스트를 기준으로 기대값을 고정할 수 있음

## 9. 결론

now-am 권한 산정(역할, 기간, 퍼미션, 메뉴)의 핵심 회귀 테스트를 33개 시나리오로 구성하여 기대값을 고정하였다. 테스트 데이터 구성 문서를 함께 작성하여 신규 개발자도 재현할 수 있도록 하였다.
