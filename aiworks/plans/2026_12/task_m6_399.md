---
mode: INTERACTIVE
---
# [#399](https://github.com/NowOne/now-msa/issues/399) 기존 설정을 사용하는 업무 사용자와 부서

Full HIGH. 공식 마일스톤이 없어 #398과 같은 m6로 기록한다. 공통 폼, 저장 계약과 Zod 의존성이 관리자 앱·SPA·선택기·배포에 미치는 영향을 확인한다. c796d96ec에서 UI 187건, Chrome verify-locales와 전체 baseline 1,131건 통과. 검사 원본은 aiworks/.scratch/399와 aiworks/quiality/2026-12-21/hyper-waterfall/18-37-19_all에 둔다.

|기능|기존 WebUI|변경 전 SPA|적용 기준|
|---|---|---|---|
|업무 사용자|설정 기반 목록·검색·등록·편집·삭제 옵션|ID 정확 일치 20건, 상세·활성 소속과 메모|검색·소속 보존, 등록·수정 추가. 서버 금지 삭제 차단|
|사용자 메타|사용자별 모달과 숨긴 부모 키|없음|선택 사용자로 제한한 목록과 등록·수정·삭제|
|부서|트리와 끌어 놓기|부서 트리·이름·메모·상위 이동|그룹 설정 사용, 선택 이동과 순환 차단 유지|

1. A. now-ui/now-js에서 AC-01~03과 AC-06 사용자 부분을 검사한다. WebUI 원본에서 설정·입력기·규칙과 팩토리 및 개별 연산을 추출하고 SDL 투영·Codegen과 연결한다. 원본 변형이 실제 화면·오류·요청에 반영되는지 확인한다. 사용자 검색·페이지·저장 후 재조회, 부모 불일치, 숨김값 주입, 잘못된 입력의 변경 0건, 한영 전환과 중복 제출을 검사한다. 기존 부서 쌍을 제외하고 직접 접근 불가와 사용자 독립 실행을 대조한다.
2. B. AC-04~06. hr-dept.html과 hr-dept.ts만 추가한다. 전체 diff와 미추적 파일, 단독 설치·빌드, DEPT 관계·수정·이동·이탈·늦은 응답, 사용자 회귀를 대조한다. pnpm typecheck, lint, format:check, test, build, test:consumer, build:spa와 Chrome 반복, 격리 H2 관리자 JAR의 저장 전후와 복원, waterfall all HIGH stage·final 및 독립 FINAL을 확인한다.

서버·DB·SDL·기존 번들·메뉴·권한과 A2UI 허용 목록은 유지한다. 변경 결과가 불명확하면 자동 재전송을 차단한다. 복구는 이전 앱과 매니페스트를 함께 복원한다. 승인 범위는 이 대화의 구현·검증과 완료 후 local/devel, devel 통합 및 devel push이다. 이슈 종료는 제외한다.

### 공통 계층 이전 기준

`CmBaseUI → CmRemoteUI → CmRead → CmCrud`의 화면 수명·조회·입력 노출·저장·삭제 확인은 기존 PageContext, recordEditor, 공통 CRUD와 폼에 둔다. `CmGrid → CmDataTable`의 검색 조건·열·정렬·쪽 크기·건수와 선택 변경은 Grid에, `CmTree → CmWubTree`의 키·상하위·경로·형제 순서·깊이·검색·전체 펼침과 접기·끌어서 상위 변경은 Tree에 둔다. 고정 부모·서버의 마스킹·삭제 금지는 HR 계층에서 적용한다. 이번 두 화면에 쓰이지 않는 다른 공급자, 팝업과 일괄 작업의 전면 전환은 제외한다.
