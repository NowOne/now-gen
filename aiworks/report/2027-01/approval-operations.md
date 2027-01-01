# 공통 전자결재 운영 기능 독립 검증

2027-01-01 · `local/approval` · 기존 작업 기준 커밋 `3ac0ce6`

[공통 운영 설정](../../../docs/design/approval.md)에 따라 회사별 승인 조건과 결재선 관리, 기한·예약 작업, 공통 알림함을 연결했다. 기존 회사에는 [설정 이력 테이블](../../../database/dbml/approval.dbml)과 메뉴를 추가해야 한다. 별도 회사 식별 컬럼은 추가하지 않았다.

## 검증 결과

- `python -B project-test domain now-approval`에서 60건 통과, 실패·누락·건너뜀 0건. 시험 실행 의존성에 HR·CMS 프로젝트가 없음을 확인했다. [통합 시험](../../../components/approval/application/src/test/java/com/nowone/approval/service/impl/ApprovalIntegrationTest.java)은 시험용 업무와 H2 회사별 스키마를 사용한다.
- 관리자가 상위 승인 조건을 낮추거나 이전 차수로 덮어쓰지 못한다. 허용된 승인 생략 후 기본값을 복원하면 다시 승인을 기다린다. 권한 없는 업무의 기본값을 먼저 조회하던 순서를 수정했다. 기준 변경으로 기존 설정이 무효가 된 반영 대기 건은 반복 실패하지 않고 차단된다.
- Spring 예약 작업을 별도 스레드에서 실행해 업무가 한 번 반영되고 배정·승인·반영 결과가 JDBC 알림함에 전달되는지 확인했다. 트랜잭션 취소와 회사 간 격리도 확인했다. [작업자 시험](../../../components/approval/application/src/test/java/com/nowone/approval/service/impl/ApprovalWorkerTest.java)은 비활성 설정, 잘못된 회사 매핑, 회사별 장애 분리, 관리자 예약 위임을 검증한다.
- 관리자 서버 관련 시험 51건이 통과했다. 이 중 실제 Chrome과 H2 시험에서 58개 화면을 확인하고 시험용 결재 요청 승인과 결재선 저장·재조회·복원을 수행했다. 이후 공통 서비스의 기준 변경 처리 및 권한 검사 순서 수정은 독립 시험으로 재검증했다.
- UI 단위 시험 76건과 프로덕션 빌드, 개발 서버 화면 58개, [설정 화면 시험](../../../ui/runtime/test/approvalSettings.mjs)이 통과했다. 설정 화면은 시험 응답으로 단계 이동, 재배정, 409 충돌, 권한 거부와 모바일 너비를 확인했다.

## 적용 범위

기본 예약 실행은 꺼져 있다. 관리자 예약 위임은 시험 대역으로 확인했다. 운영 DB 이관, Native Image, 실제 회사 디렉터리와 외부 메시지 발송, CMS·HR 업무 연동은 이번 검증에 포함하지 않았다.
