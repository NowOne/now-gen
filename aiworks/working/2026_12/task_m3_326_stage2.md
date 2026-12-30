# #326 M3-02 단계 결과

필수 부서 선택, 필터의 준비 전 읽기 전용, 진행 상태 및 취소, 오류 후 재입력, 빈 결과를 실제 검색 UI에 연결했다. 기존 직무 코드는 선택 사항이며 업무값을 변경하지 않는다. 부서 선택은 기존 자동 조회를 유지하고, 부서 미선택 상태에서 검색 요청을 보내기 전에 필수 상태를 안내하고 초점을 선택 필드로 이동한다.

- RED M3-01 실제 JAR의 필수 선택 속성 부재로 M3-02 assertion 실패 (`build/326/input-red.log`, `run-7534287184918703569/app.log`). GREEN 실제 JAR `build/326/run-6440786538837721635/app.json` 필수·읽기 전용·IME 중 요청 0, 명시적 3요청, 취소된 이전 행 0, 오류 재입력·빈 결과·busy 해제 모두 PASS.
- jQuery 없는 Vite 실행 `build/326/standalone.json`: 조합 중 6행 유지, 실제 Chrome CDP 한글 조합 및 Enter 중 6행 유지, 확정·직무 필터 입력 1행, 빈 결과. `typeof window.jQuery === undefined` 확인.
- 실제 `general /cm/login`, 관리자 `/adm` 필수 입력 시 브라우저 invalid 이벤트 각 2회, 제출 유효 false. 두 로그인 화면의 실제 로드 URL은 `/webjars/nowjs/2.0.0/base/js/admin.sign.form.js`, validate.js 또는 jquery-validation 요청 없음. 관리자 기존 HR 및 A2UI HR의 실제 등록 폼에서 확정 클릭 시 jQuery `.valid()` false 및 mutation 0, URL `/webjars/jquery-validation/1.21.0/dist/jquery.validate.min.js` 확인. 기존 일반 로그인 경로는 실제 `/cm/login`을 확인해 검증 URL을 보정했다.
- 실제 기존 관리자·A2UI `share-history` 날짜 범위 입력을 열어 `.flatpickr-calendar` 및 rangeMode, 실제 `/webjars/flatpickr/4.6.13/dist/flatpickr.min.css` 적용 확인. `.datepicker.dropdown-menu`가 일치하지 않고 기존 bootstrap5-datepicker.css는 로드되지 않는다. `build/326/run-6440786538837721635/root.json`.
- 기존 CSS/JS/서버 변경 없음. 원복 기준 JAR SHA256 `a6bd538dd6538b70cf52c4eb0a483da55a08926d78bdf21f8bbbeae43c62351b`, 최종 앱 `4b24cbfd802909689f559f78aef01acf33f29add4156f4b46056ce0760a859c9`. base 535개, 기존 JS 4개, HR 템플릿과 페이지 JS, 설정 해시 일치. 앱 자산 JS/CSS만 별도 갱신.
- 고정 Node/pnpm package 8개 명령, 21/21 단위 및 독립 소비 PASS. Graphify 53111노드·132124엣지 갱신 완료.

- 기존 Context Path 선택 앱 회귀 첫 실행에서 부서 접근 이름 조회가 실패했다. 고유 ID, 명시적 ko/en 접근 이름과 검색 버튼과 구분되는 도움말 이름으로 변경 후 실제 M3 및 기존 NowJsViteJarTest 1/1 PASS. 기존 테스트 변경 없음. `build/326/browser-app-final/jar.json`에서 자산 직접 GET 해시도 일치.
- M2AuthorizationTest 실제 세션/403·언어/역순 재실행 PASS(`build/326/m2-regression.xml`). 최종 후보의 변경된 접근 이름과 조회 UI는 실제 M3 검증에서 재확인했다.
- 공식 HR E2E 1/1 통과, 실패·건너뜀·누락 0. `build/test-evidence/20261218-142957-355411ee/summary.json`. 문서 232페이지·7606링크 오류 0.
- 독립 1회차에서 격리 Java 검증 Runner의 Palantir 줄바꿈 1건 실패를 확인했다. 제품 코드·JAR은 동일하며 동일 식의 줄바꿈을 표준 포맷에 맞춰 수정하고 단계 및 전체 품질·독립 검증을 다시 수행한다.
- 독립 2회차 기능·회귀 전부 PASS, Runner 포맷의 추가 줄바꿈 1곳 FAIL. 동일 격리 사본 전체에 Palantir formatter를 적용한 후 SpotlessJavaCheck 재실행 PASS(독립 `independent-2/runner-spotless-apply-check.log`). 포맷 완료 사본을 그대로 반영했으며 제품 소스·앱 JAR SHA 동일. 3회차 단계·전체 FINAL 및 독립 검증을 수행한다.
