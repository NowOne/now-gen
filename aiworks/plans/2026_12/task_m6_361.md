---
mode: BATCH
batch:
  scope: '아래 허용 경로'
  budget: {max_minutes: 120, max_files: 35, max_commits: 6}
  forbidden: '원격 변경, 통합, 소스 생성, 운영 접근, 스키마·의존성 변경, 삭제'
---
# #361 게시 문서 조회와 동적 진입

2026-12-20 요청 “#361 이슈 전체 작업 batch 모드로 진행해줘.” 선행 #351·#357 통합 후 919f5cec9 기준, 인가와 공개 응답 변경으로 Full HIGH. 기본 예산을 적용한다.

## 허용 경로와 순서

한 단계로 검증하고 복구한다. 먼저 관리자 서버 controller 아래 A2uiPageController, AdminMenuController, AdminSpaController와 해당 테스트·A2uiPageStoreTest에서 게시 전용 GET과 SPA 진입의 회사·권한·미게시 경계를 검증한다. 기존 MVC GET·POST는 유지한다. 공개 응답은 source·revision·spec으로 제한한다.
다음으로 now-ui/now-js의 src/main.ts, session/access.ts, application/start.ts, spa의 게시 화면과 테스트, examples의 브라우저 검사에서 기존 메뉴와 게시 목록을 대조한다. 등록된 부서 사용자 실행기에 연결하고 직접 URL·새로고침·메뉴에서 매번 같은 최신 게시본을 읽는다. 메뉴 해제와 게시 취소를 구분한다. 두 편집자의 충돌·복원과 권한 회수, 동일 JS를 확인한다. docs/prd/now-msa/STATUS.md에 근거를 연결한다.

## 검증과 복구

변경 전후 now-mvc-server waterfall HIGH, MockMvc·저장소와 Vitest 실패 후 통과, 전체 UI 테스트·타입·린트·SPA 빌드와 브라우저, 문서 검사 및 독립 검증을 수행한다. 메뉴 연결 해제 후 이전 버전을 복원하며 코드 복구는 별도 승인 후 단계 커밋을 되돌린다. 결과는 aiworks/report/2026_12/task_m6_361_report.md에 남긴다.
