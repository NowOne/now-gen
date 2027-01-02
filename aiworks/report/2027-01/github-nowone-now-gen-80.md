# [#80 · 역할과 개인별 반응형 대시보드 조립하기](https://github.com/NowOne/now-gen/issues/80)

2027-01-02 · [REQ-155](../../../docs/requirements/coverage.md#req-155) · local/task80 작업 트리

관리자 메뉴에서 업무 현황과 나의 업무를 전환하고 A2UI Studio로 크기와 위치를 편집한다. 공통·솔루션·회사·Client·역할별 기본 배치 위에 개인 변경분을 적용한다. 지표·바로가기·공지·일정·목록과 상태 분포를 제공하며 결재 대기와 알림은 현재 사용자의 업무 API를 사용한다.

## 검증

배치 모듈과 Client 설정 조회가 없어 실패한 시험을 구현 후 재실행했다. UI 94건, 타입·빌드·카탈로그, Java 화면 설정 2건과 형식 검사 통과. Chrome에서 320·390·768·1,280px, 복수 배치, 모듈 미설치·설치·권한 거절, 회사 변경과 기존 설정 보존을 확인했다. 실제 H2 관리자 서버에서는 사용자 수, 허용된 바로가기와 승인함을 조회했다. 관리자·결재 컨트롤러 7건, Chrome 미리보기와 실서버 58개 화면, 저장 후 재조회 21개와 재기동 후 권한 회수가 통과했다.

검사 대상은 ui/runtime/test/widgets.test.ts, ui/runtime/test/dashboard.mjs, ui/runtime/test/js/a2ui-e2e.cjs, DefaultAdminHttpModelServiceTest, A2uiBrowserTest, AdminStateControllerTest, ApprovalInboxControllerTest이다.

## 적용 범위

승인·알림 유무와 화면 크기 조합은 서버 응답을 대체한 Chrome 시험이다. 공지와 일정은 서버의 화면 설정을 사용하고 차트는 최근 콘텐츠 조회 표본을 사용한다. AI 위젯은 명시적으로 허용하고 솔루션에서 공급자를 등록한 경우만 사용한다. 외부 모델 호출과 실기기 시험은 수행하지 않았다. 설정 방법은 docs/design/web.md의 업무 대시보드 절을 참조한다.
