# AM 이슈 04: 권한 기간 기본값 및 SQL 계약 정리

## 1. 이슈 개요

- 대상 도메인: `now-am`
- 우선순위: P1
- 작업 유형: 도메인 정책 정리 및 결함 후보 검증 이슈
- 참조 문서: `aiworks/tech/now_am_authority_permission_gap_refactor_analysis.md`

역할 대상과 역할 권한 등록 시 `endTime` 미입력 데이터가 SQL 권한 산정에서 제외될 가능성을 검증하고, 서비스 기본값과 SQL 계약을 일치시킨다.

## 2. 문제 배경

SQL은 `end_time >= now_ms` 조건을 사용한다. `endTime`이 `null`로 저장되면 일반 SQL 비교에서 참이 아니므로 권한 산정에서 제외될 수 있다.

## 3. 작업 범위

### 3.1 분석 범위

- 역할 대상 등록/수정 DTO의 기간 입력 정책 확인
- 역할 권한 등록/수정 DTO의 기간 입력 정책 확인
- DB 스키마와 엔티티 기본값 확인
- 사용자별 권한 산정 SQL의 기간 조건 확인

### 3.2 정책 결정 범위

| 항목 | 권장 기준 |
| --- | --- |
| `startTime` 미입력 | 즉시 시작으로 보정 |
| `endTime` 미입력 | 무기한 종료값으로 보정 |
| `endTime = null` 저장 | 원칙적으로 금지 |
| 기간 역전 | 저장 전 거부 |

## 4. 제외 범위

- 기존 `end_time IS NULL` 데이터 마이그레이션은 필요 시 별도 이슈로 분리한다.
- `subjectType` 검증은 `am_issue_05.md`에서 다룬다.

## 5. 확인 대상 소스

| 구분 | 경로 또는 대상 | 확인 내용 |
| --- | --- | --- |
| 역할 대상 서비스 | `DefaultAmRoleSubjectService` | 기간 보정 로직 |
| 역할 권한 서비스 | `DefaultAmRolePermService` | 기간 보정 로직 |
| 권한 산정 SQL | `nowone.query.common.xml` | 기간 조건 |

## 6. 수용 기준

- `startTime`, `endTime`, `useYn` 입력 정책이 정의되어야 한다.
- 서비스 기본값과 SQL 조건이 모순되지 않아야 한다.
- 기간 만료와 무기한 권한 테스트 시나리오가 포함되어야 한다.

## 6.1 검증 시나리오

| 시나리오 | 기대 결과 |
| --- | --- |
| `endTime` 없이 역할 대상 등록 | 정책값으로 보정된다. |
| `endTime` 없이 역할 권한 등록 | 정책값으로 보정된다. |
| `startTime > endTime` 입력 | 저장 전 거부된다. |

## 7. 의존 관계

- 선행: P0 보안·캐시 안정화 이후 진행 권장
- 병행 가능: `am_issue_05.md`

## 8. 리스크

- 기존 데이터에 `end_time IS NULL`이 있으면 별도 마이그레이션이 필요할 수 있다.
