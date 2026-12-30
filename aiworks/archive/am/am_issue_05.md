# AM 이슈 05: 역할 대상 subjectType 허용값 및 검증

## 1. 이슈 개요

- 대상 도메인: `now-am`
- 우선순위: P1
- 작업 유형: 입력 검증 및 저장 분기 정리 이슈
- 참조 문서: `aiworks/tech/now_am_authority_permission_gap_refactor_analysis.md`

`AmRoleSubjectJPAdapterRepository`는 `subjectType`이 `USER`이면 사용자 역할 엔티티로 저장하고, 그 외 값은 모두 그룹 역할 엔티티로 저장하는 것으로 분석되었다. 본 이슈는 역할 대상 `subjectType` 허용값과 저장 전 검증만 다룬다.

## 2. 문제 배경

입력값이 `USER`, `GROUP`으로 제한되어 있지 않으면 알 수 없는 유형이 그룹 역할 데이터로 저장될 수 있다.

## 3. 작업 범위

### 3.1 분석 범위

- GraphQL 입력 스키마의 `subjectType` 제한 여부 확인
- UI 또는 API 입력 목록 확인
- DB 제약 또는 enum 제약 존재 여부 확인
- `USER`, `GROUP` 외 유형 허용 여부 결정

### 3.2 구현 후보

- `subjectType` enum 또는 공통 상수 도입
- 저장 전 허용 유형 검증 추가
- 미지원 유형 입력 시 예외 처리

## 4. 제외 범위

- `ATTR` 퍼미션 대상 자기참조 규칙은 `am_issue_06.md`에서 다룬다.
- 기간 기본값 정책은 `am_issue_04.md`에서 다룬다.

## 5. 확인 대상 소스

| 구분 | 경로 또는 대상 | 확인 내용 |
| --- | --- | --- |
| 역할 대상 JPA 어댑터 | `AmRoleSubjectJPAdapterRepository` | `USER`와 비 `USER` 저장 분기 |
| GraphQL 스키마 | `now-am` GraphQL schema | 입력값 제한 여부 |
| 요구사항 | `req_now_am_authority_permission.md` | 역할 대상 도메인 규칙 |

## 6. 수용 기준

- 역할 대상 `subjectType` 허용값이 문서화되어야 한다.
- 미지원 `subjectType` 입력 처리 방식이 결정되어야 한다.
- `USER`, `GROUP` 저장 모델 책임이 명확해야 한다.

## 6.1 검증 시나리오

| 시나리오 | 기대 결과 |
| --- | --- |
| `subjectType=USER` 저장 | 사용자 역할 엔티티로 저장된다. |
| `subjectType=GROUP` 저장 | 그룹 역할 엔티티로 저장된다. |
| 미지원 `subjectType` 입력 | 저장 전 거부된다. |

## 7. 의존 관계

- 병행 가능: `am_issue_04.md`
- 후속: `am_issue_10.md`에서 회귀 테스트 포함

## 8. 리스크

- 기존 잘못된 데이터가 있으면 별도 데이터 정리 이슈가 필요할 수 있다.
