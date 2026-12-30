# AM 이슈 02: AM GraphQL 작업 단위 인가 정책

## 1. 이슈 개요

- 대상 도메인: `now-am`
- 우선순위: P0
- 작업 유형: GraphQL 작업 단위 보안 정책 이슈
- 참조 문서: `aiworks/tech/now_am_authority_permission_gap_refactor_analysis.md`

본 이슈는 `now-am` GraphQL controller/service 계층에서 역할, 퍼미션, 리소스, 퍼미션 해시 Query/Mutation별 인가 정책을 정의하는 작업이다.

## 2. 문제 배경

관리자 권한 관리 API는 권한 체계의 루트 관리 기능이다. HTTP 요청 단위 인가만으로는 어떤 GraphQL Query/Mutation이 호출되는지 안정적으로 구분하기 어렵다. 따라서 GraphQL 작업 단위 권한 정책이 별도로 필요하다.

## 3. 작업 범위

### 3.1 분석 범위

- `now-am` GraphQL Query/Mutation controller 목록 식별
- 역할, 퍼미션, 리소스, 퍼미션 해시 관리 작업 분류
- 조회, 등록, 수정, 삭제, 사용 여부 변경, 권한 연결 작업의 위험도 분류
- GraphQL controller와 GraphQL service 중 인가 책임 위치 결정

### 3.2 설계 범위

- 관리자 전용 작업과 읽기 전용 관리자 작업 구분
- 작업별 권한 정책 이름 또는 도메인 권한 서비스 계약 정의
- 공통 controller 상속 구조에서 작업 단위 인가를 표현하는 방식 결정

### 3.3 구현 후보

- GraphQL controller 메서드 또는 GraphQL service 진입점에 인가 규칙 적용
- 작업별 권한 정책 상수 또는 도메인 권한 서비스 도입
- 비권한 사용자 호출 거부 테스트 추가

## 4. 제외 범위

- HTTP 요청 단위 외곽 인가는 `am_issue_01.md`에서 다룬다.
- 캐시 무효화는 `am_issue_03.md`, `am_issue_08.md`, `am_issue_09.md`에서 다룬다.

## 5. 확인 대상 소스

| 구분 | 경로 또는 대상 | 확인 내용 |
| --- | --- | --- |
| 역할 GraphQL | `now-am/now-am-graphql-service-default-controller/src/main/java/com/nowone/am/graphql/controller` | 역할 Query/Mutation 보호 지점 |
| 퍼미션 GraphQL | `now-am/now-am-graphql-service-default-controller/src/main/java/com/nowone/am/graphql/controller` | 퍼미션 Query/Mutation 보호 지점 |
| GraphQL 서비스 | `now-am/now-am-graphql-service-default/src/main/java/com/nowone/am/graphql/service/impl` | controller 위임 경계 |
| 요구사항 | `docs/manual/arch/reqs/req_now_am_authority_permission.md` | 관리 API 요구사항 |

## 6. 수용 기준

- 권한 관리 GraphQL API 목록과 보호 대상이 문서화되어야 한다.
- 관리자 역할 또는 퍼미션 기준이 명확해야 한다.
- Query/Mutation별 권한 정책이 정의되어야 한다.
- HTTP 요청 단위 인가와 GraphQL 작업 단위 인가의 책임이 분리되어야 한다.

## 6.1 검증 시나리오

| 시나리오 | 기대 결과 |
| --- | --- |
| 비권한 사용자가 역할 Mutation 호출 | 거부된다. |
| 비권한 사용자가 퍼미션 Mutation 호출 | 거부된다. |
| 읽기 권한만 있는 사용자가 Mutation 호출 | 거부된다. |
| 관리자 사용자가 동일 작업 호출 | 허용된다. |

## 7. 의존 관계

- 선행: `am_issue_01.md`와 병행 가능
- 후속: `am_issue_03.md` 캐시 무효화 안정화 전에 변경 API 보호 정책을 확정한다.

## 8. 리스크

- 작업 단위 인가를 누락하면 권한 관리 API 자체가 보안 공백이 된다.
- controller에만 인가를 두면 다른 진입점에서 서비스가 직접 호출될 때 보호되지 않을 수 있다.
