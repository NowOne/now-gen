---
mode: INTERACTIVE
---

# [#397](https://github.com/NowOne/now-msa/issues/397) SPA 페이지 조합과 두 파일 검증

작업지시자가 #397 착수와 사용자 우선 적용, 부서 두 파일 검증을 승인했다. 기준은 local/devel 1050ad72f, 작업은 local/task397이다. 관리자 메뉴·세션과 공통 화면 실행 경로가 바뀌어 Full HIGH로 진행한다. 통합·배포·이슈 종료는 별도다.

## A · 공통 처리와 업무 사용자

- AC-01, 05. now-ui/now-js의 Vite 빌드와 개발 서버, SPA 주소·인증·화면 수명, now-admin-mvc-server의 메뉴·GET을 같은 등록 목록과 기존 업무 권한에 맞춘다. JAR의 기존 Vite manifest를 사용한다. 미등록 404, 미허가 403, 다른 업무 권한 없이 진입을 확인한다.
- AC-01, 04, 06. 사용자 목록·검색·상세·소속·메모를 HTML과 TS로 분리한다. Router와 게시 문서·MVC 경로를 보존하고 요청 취소와 이탈 확인을 검사한다. 누락과 중복 등록 및 주소 검사를 먼저 실패시킨다. 이 단계에 scripts/test의 브라우저 검사와 화면 작성 가이드를 포함한다.
- 기준선은 Node 24.24.0, pnpm 10.34.10의 pnpm test 177건, Java 25의 컨트롤러 10건, 기본 bootJar, waterfall now-mvc-server HIGH Gate PASS다. 격리 H2와 Chrome에서 실제 메뉴로 사용자 검색과 저장을 확인한 후 A를 고정한다.

## B · 부서 두 파일

- AC-02, 03. pages/hr/hr-dept.html과 hr-dept.ts만 추가한다. 부모·자식, 상세·수정·이동과 복원을 확인한다. git diff --name-status A B가 추가 두 건인지 대조한다. 공통 수정이 필요하면 A부터 재검증한다.
- AC-04~06. 동일 옵션으로 깨끗한 B를 재빌드하고 브라우저 이력·중복 이벤트·이탈과 회귀를 반복 확인한다. pnpm typecheck, lint, format:check, test, build, build:spa, MVC 테스트와 JAR, waterfall stage·final·report, 문서 검사 및 독립 verify로 누적 검증한다. PRD REQ-172·173 진행 근거와 최종 결과는 비교 이후 기록한다.
- 회사·권한 변경 후 이전 응답 노출과 미저장 입력 소실을 중점 검사한다. 복구는 기존 MVC 및 이전 JAR로 한다. DB·스키마·권한 시드와 업무 API는 유지한다.
