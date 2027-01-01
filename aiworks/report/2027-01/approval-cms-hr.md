# CMS·HR 공통 전자결재 연동

2027-01-01 · `local/approval` · 이전 장애 수정 기준 커밋 `fb1c1c8`

[회사별 설정과 설치 방법](../../../docs/design/approval.md)에 따라 관리자 앱 조립 시 공통 원장과 두 업무 연동을 선택한다. 회사별 설정이 없는 경우 기존 업무를 유지한다. 실제 운영 설정이나 DB는 변경하지 않았다.

## 확인한 동작

- [CMS](../../../components/content/approval/src/main/java/com/nowone/cms/approval/CmsPublicationAction.java)에서 공식 콘텐츠 심사 요청을 공통 결재함에 등록한다. 두 단계 중 첫 승인에서는 공개하지 않고 마지막 결정만 CMS 심사 결과로 저장한다. 기존 CMS 심사 API도 같은 요청에서 권한과 결재선을 검사한다. 미승인 직접 발행, 자기 심사, 예약 시각 변경, 심사 중 삭제를 차단한다.
- 예약을 승인한 뒤에도 공개본을 유지한다. 기존 CMS 발행 이벤트 한 건으로 실패·재시도·성공 상태를 공통 원장과 맞추고 예약 취소와 신청 회수 시 업무 상태도 함께 정리한다.
- [HR](../../../components/organization/approval/src/main/java/com/nowone/hr/approval/HrAliasAction.java) 별칭은 내 프로필에서 신청하고 공통 결재함에서 결정한다. 제안한 별칭은 목록에 싣지 않고 상세 권한이 있을 때만 표시한다. 승인 대상이 아닌 회사의 기존 저장과 연락처 인증 경로를 유지한다.

## 검증 근거

| 시험 | 통과 | 확인 범위 |
|---|---:|---|
| [CMS](../../../components/content/application/src/test/java/com/nowone/cms/service/impl/CmsApprovalIntegrationTest.java) | 103 | 신규 연동 10건, 콘텐츠 서비스·트랜잭션, 예약 서비스·작업자 |
| [HR](../../../components/organization/application/src/test/java/com/nowone/hr/service/impl/HrAliasApprovalIntegrationTest.java) | 19 | 프로필 및 별칭 결재 API, 공통 결재함, 직접 변경 차단 |
| [공통 결재](../../../components/approval/application/src/test/java/com/nowone/approval/service/impl/ApprovalIntegrationTest.java) | 66 | 결재선, 권한, 기한, 반영과 장애 회귀 |
| 관리자 서버 | 55 | 프로필 API, 공통 결재함, 화면 등록과 저장, 실제 Chrome·H2 58개 화면과 서버 재시작 |
| UI 단위 시험 | 76 | 화면 등록과 런타임 동작 |

통합 시험은 H2와 JPA를 사용한다. 관리자 서버에서는 두 연동 모듈을 포함해 조립하고 시험 업무로 결재함과 설정 화면을 확인했다. CMS·HR별 승인과 업무 반영은 각각의 서비스 통합 시험으로 검증했다. 브라우저의 [프로필 시험](../../../ui/runtime/test/lifecycle.mjs)은 시험 응답으로 기존 저장과 별칭 결재 신청의 요청 경로 및 입력값을 확인했다. 공통 결재함과 설정 화면 시험, UI 프로덕션 빌드도 통과했다.

## 적용 시 확인 사항

- [CMS 연결 테이블](../../../database/dbml/cms.dbml)의 `now_cms_approval`은 공통 요청과 CMS 리비전·예약·심사 이력을 연결한다. 운영 설치 시 회사별 DB에 적용해야 한다.
- 연동 대상은 공식 콘텐츠 발행과 본인 프로필 별칭이다. 두 업무에서 사용할 결재 후보는 현재 사용자 OID로 지정한다. 게시판 즉시 발행은 기존 경로를 유지한다.
- 공통 실행 방식에 `EXTERNAL`이 추가됐다. 별도 `ApprovalJobs` 구현은 업무 예약 결과를 받는 `external` 계약을 구현해야 한다. 실제 운영 DB, 외부 발송, Native Image는 검증하지 않았다.
