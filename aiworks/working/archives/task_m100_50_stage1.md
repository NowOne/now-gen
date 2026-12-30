# 단계별 완료 보고서 - now-am AM 권한 산정 핵심 회귀 테스트

## 기본 정보

| 항목 | 내용 |
|---|---|
| 이슈 번호 | #50 |
| 단계 | 1 |
| 단계 제목 | 테스트 인프라 및 픽스처 구성 |
| 작업 브랜치 | local/task50 |

## 작업 내용

### 1. 테스트 픽스처 작성

- **파일**: `now-am/now-am-inter-default/src/test/java/com/nowone/am/inter/impl/AmAuthorityCalculationTestFixture.java`
- **내용**: 권한 산정 테스트에 필요한 공통 데이터와 헬퍼 메서드
  - 사용자, 그룹, 역할, 퍼미션, 메뉴 OID 상수
  - `publicMenu()`, `permissionMenu()`, `inactiveMenu()`, `menuWithIconAndI18n()` 헬퍼

### 2. 역할 산정 및 기간 산정 테스트 작성

- **파일**: `DefaultAmModelInterServiceRoleCalculationTest.java`
- **시나리오**:
  - 사용자 직접 역할 산정
  - 그룹 소속 사용자 역할 상속
  - 비활성 역할 제외
  - 캐시 미스/히트 동작
  - 기간 산정(시작 전, 만료, 무기한) - SQL 조건 기반 문서화

### 3. 퍼미션 산정 테스트 작성

- **파일**: `DefaultAmModelInterServicePermCalculationTest.java`
- **시나리오**:
  - 역할에 연결된 퍼미션 산정
  - 비활성 퍼미션 제외
  - 퍼미션 대상 조건 불충족 시 제외
  - 거부 대상(DENY_USER) 제외
  - 캐시 미스/히트 동작

### 4. 메뉴 산정 테스트 작성

- **파일**: `DefaultAmModelInterServiceMenuCalculationTest.java`
- **시나리오**:
  - 공개 메뉴 포함
  - 퍼미션 메뉴 포함
  - 공개 + 퍼미션 메뉴 동시 포함
  - 비권한 메뉴 제외
  - 비활성 메뉴 제외
  - AmResource.DTO → CmPathNode 변환 검증
  - listPerms 선호출 검증
  - 캐시 미스/히트 동작
  - null 처리

## 테스트 실행 결과

```
./gradlew :now-am:now-am-inter-default:test --tests "com.nowone.am.inter.impl.DefaultAmModelInterService*"
BUILD SUCCESSFUL
```

- 총 27개 신규 테스트 추가 (역할 9개, 퍼미션 8개, 메뉴 10개)
- `./gradlew :now-am:now-am-service-default:test` 기존 테스트 전체 통과

## 참고 사항

- `DefaultAmAccessCheckerTest.check_shouldDeny_whenResourceIsMissing` 테스트는 **선행 이슈**로, 구현상 리소스 미등록 시 `true`를 반환하나 테스트는 `false`를 기대함. 본 작업과 무관한 기존 결함.
- LSP 오류(`builder() undefined`)는 Lombok 어노테이션 처리기 미인식으로 인한 것이며, 실제 컴파일 및 테스트 실행에는 영향 없음.

## 다음 단계

단계 2: 역할 산정 및 기간 산정 테스트 추가 검증 (필요 시 서비스 레이어 단위 테스트 보강)
