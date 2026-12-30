# 구현 계획서 - now-am AM 권한 산정 핵심 회귀 테스트

## 1. 기본 정보

| 항목 | 내용 |
|---|---|
| 이슈 번호 | #50 |
| 이슈 제목 | [AM]AM 권한 산정 핵심 회귀 테스트 |
| 대상 도메인 | `now-am` |
| 작업 브랜치 | `local/task50` |
| 우선순위 | P1 |
| 마일스톤 | V1.0.0 |

## 2. 목표

권한 산정(역할, 기간, 퍼미션, 메뉴)의 핵심 회귀 테스트를 작성하여 정책 결정 이후 기대값을 고정하고, 향후 변경 시 회귀를 방지한다.

## 3. 참조 문서

| 문서 | 경로 | 내용 |
|---|---|---|
| 권한·퍼미션 관리 갭 분석 | `aiworks/tech/now_am_authority_permission_gap_refactor_analysis.md` | 현재 구현 분석, 위험 항목, 검증 시나리오 |
| 요구사항 | `docs/manual/arch/reqs/req_now_am_authority_permission.md` | 권한, 역할, 리소스, GraphQL API 요구사항 |
| 공통 SQL | `now-cm/now-cm-webmvc-boot/src/main/resources/dbquery/nowone.query.common.xml` | 사용자별 역할·퍼미션·리소스·메뉴 산정 쿼리 |

## 4. 단계별 계획

### 단계 1: 테스트 인프라 및 픽스처 구성

**목표**: 권한 산정 테스트에 필요한 공통 데이터와 헬퍼를 구성한다.

**작업 내용**:
1. `now-am-service-default/src/test/java/com/nowone/am/service/impl/AmAuthorityCalculationTestFixture.java` 작성
   - 테스트용 사용자, 그룹, 역할, 퍼미션, 리소스, 퍼미션 해시 DTO 빌더
   - `USER`, `GROUP` 대상 타입 상수
   - `useYn = Y/N`, 기간(과거/현재/미래/무기한) 조합 헬퍼
2. `now-am-inter-default/src/test/java/com/nowone/am/inter/impl/AmAuthorityCalculationTestFixture.java` 작성 (InterService 테스트용)
3. SQL 기반 테스트에 사용할 동적 파라미터 매핑 헬퍼 검토

**산출물**:
- 테스트 픽스처 클래스 1~2개
- 테스트 데이터 조합 문서 (해당 단계 완료 보고서에 포함)

**수용 기준**:
- 사용자 2명 이상, 그룹 1개 이상, 역할 2개 이상, 퍼미션 2개 이상, 공개 메뉴와 퍼미션 필요 메뉴를 생성할 수 있어야 한다.
- 시작 전, 유효 기간, 만료 데이터를 쉽게 구성할 수 있어야 한다.

---

### 단계 2: 역할 산정 및 기간 산정 테스트 구현

**목표**: 사용자별 역할 산정 SQL과 서비스 정책이 일치하는지 검증한다.

**작업 내용**:
1. `DefaultAmModelInterService.listRoles(userOid)` 기반 테스트 작성
   - 사용자에게 직접 부여된 역할이 산정되는지 확인
   - 그룹에 부여된 역할이 그룹 소속 사용자에게 상속되는지 확인
   - `useYn = N`인 역할이 산정에서 제외되는지 확인
2. 기간 산정 테스트 작성
   - `startTime`이 미래인 역할이 산정에서 제외되는지 확인
   - `endTime`이 과거인 역할이 산정에서 제외되는지 확인
   - `endTime`이 `CmConst.Data.END_TIME`(무기한)인 역할이 포함되는지 확인
3. `DefaultAmRoleSubjectService`의 기간 기본값 보정 로직이 SQL 조건과 일치하는지 간접 검증

**산출물**:
- `DefaultAmModelInterServiceRoleCalculationTest.java`
- `DefaultAmModelInterServicePeriodCalculationTest.java`

**수용 기준**:
- 직접 역할, 그룹 상속 역할, 비활성 역할 제외 시나리오가 모두 포함되어야 한다.
- 시작 전, 만료, 무기한 기간 시나리오가 모두 포함되어야 한다.

---

### 단계 3: 퍼미션 산정 및 메뉴 산정 테스트 구현

**목표**: 사용자별 퍼미션과 메뉴 산정 SQL과 서비스 정책이 일치하는지 검증한다.

**작업 내용**:
1. 퍼미션 산정 테스트 작성
   - `DefaultAmModelInterService.listPerms(userOid)` 기반
   - 역할에 연결된 퍼미션이 사용자에게 산정되는지 확인
   - 퍼미션 대상 조건(`AmPermSubjectCond`)이 충족될 때만 산정되는지 확인
   - `ATTR` 자기참조 퍼미션 대상의 조건 수 매칭 확인
2. 메뉴 산정 테스트 작성
   - `DefaultAmModelInterService.listMenus(userOid)` 기반
   - `permHashOid`가 `NULL`인 리소스가 공개 메뉴로 포함되는지 확인
   - 사용자 퍼미션에 해당하는 메뉴가 포함되는지 확인
   - 사용자 퍼미션에 해당하지 않는 메뉴가 제외되는지 확인
3. `useYn = N`인 퍼미션/리소스가 산정에서 제외되는지 확인

**산출물**:
- `DefaultAmModelInterServicePermCalculationTest.java`
- `DefaultAmModelInterServiceMenuCalculationTest.java`

**수용 기준**:
- 역할 권한 연결, 퍼미션 대상 조건 충족/불충족 시나리오가 포함되어야 한다.
- 공개 메뉴, 퍼미션 메뉴, 비권한 메뉴 제외 시나리오가 포함되어야 한다.

---

### 단계 4: 통합 검증 및 문서화

**목표**: 전체 시나리오를 통합하여 검증하고, 테스트 데이터 구성을 문서화한다.

**작업 내용**:
1. 통합 시나리오 테스트 작성
   - 한 사용자가 여러 역할, 그룹, 기간, 퍼미션 조건을 동시에 가지는 경우
   - 캐시 TTL이 지난 후 권한 산정 결과가 동일한지 확인 (캐시 무효화는 별도 이슈)
2. 테스트 실행 및 전체 통과 확인
   - `./gradlew :now-am:now-am-inter-default:test`
   - `./gradlew :now-am:now-am-service-default:test`
3. 테스트 데이터 구성 문서화
   - `docs/reference/now-am/authority-test-data.md` 작성
   - 각 시나리오별 입력 데이터, 기대 결과, 검증 SQL 키 정리

**산출물**:
- 통합 테스트 클래스 1개
- 테스트 데이터 문서 1개
- 단계별 완료 보고서

**수용 기준**:
- 전체 테스트가 `./gradlew test`에서 통과해야 한다.
- 테스트 데이터 문서가 신규 개발자도 재현할 수 있도록 작성되어야 한다.

## 5. 확인 대상 소스

| 구분 | 경로 또는 대상 | 확인 내용 |
|---|---|---|
| 권한 산정 SQL | `now-cm/now-cm-webmvc-boot/src/main/resources/dbquery/nowone.query.common.xml` | 역할·퍼미션·메뉴 산정 조건 |
| 서비스 구현 | `now-am-service-default` | 기간, 대상 유형, 공개 메뉴 정책 반영 |
| 인터서비스 구현 | `now-am-inter-default` | 사용자별 역할·퍼미션·메뉴 캐시 및 조회 |
| 테스트 구조 | `now-am` 하위 테스트 경로 | 신규 테스트 위치 |

## 6. 제외 범위

- HTTP/GraphQL 보안 회귀 테스트는 `am_issue_11.md`에서 다룬다.
- 캐시 무효화 회귀 테스트는 `am_issue_11.md`에서 다룬다.
- 관리자 API 인가 정책은 별도 이슈에서 다룬다.

## 7. 의존 관계

- 선행: `am_issue_04.md`, `am_issue_05.md`, `am_issue_06.md`, `am_issue_07.md`
- 후속: 최종 운영 전 검증 근거로 사용한다.

## 8. 리스크

- 선행 정책이 확정되지 않으면 테스트 기대값이 계속 변경될 수 있다.
- SQL 조건과 서비스 기본값 보정 로직 간 불일치가 발견될 수 있다.

## 9. 다음 단계

구현 계획서 승인 후 단계 1부터 순차 진행.
