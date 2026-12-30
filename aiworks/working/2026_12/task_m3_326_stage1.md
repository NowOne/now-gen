# #326 M3-01 단계 결과

#278 원복 최신 기준 f22bc8e87의 실제 M2AuthorizationTest(정상·빈·직접 거부·세션·CSRF 및 언어/역순 응답) 재검증 PASS 및 단위 21/21. 전체 baseline 1115/1115 PASS. 기존 base는 #278 원복 후 535개다.

- RED 실제 기준 JAR에서 검색 도움말 Dialog 초기화 없음으로 timeout(생성 코드의 기능 부재). `build/326/style-red.log`, `run-11043489106013322142/app.log`.
- GREEN 390px/1280px 실제 관리자 Context Path `/nowjs-check`에서 기존/신규 셸 헤더의 색·배경·글꼴·패딩·위치 일치. 신규 루트 너비/스크롤 350/350, 832/832. Dialog는 body에 생성되고 화면 내 배치, Escape 및 초점 복귀 PASS. 페이지 hide/show 복귀 후 재연결 PASS. `build/326/run-17501667989504158616/app.json`, legacy/app/dialog PNG 각 2개.
- 실제 셸 bootstrap-icons 글꼴 요청 200 및 `bootstrap-icons` 적용, 재방문 transferSize 0. 대체 `base/extlib/css/fonts/bootstrap-icons.woff` 직접 GET 404는 기존 CSS 경로, 정상 첫 경로 사용. 키릴/확장 키릴 입력 시스템 `.SF NS`, custom font 없음, 두 키릴 파일 요청 0. 신규 CSS 외부 웹폰트 없음.
- typecheck/lint/test/build/build:sample/consumer/format PASS. 초기 DOM 선택자 타입 검사 실패를 HTMLElement 타입 좁히기로 수정했다.
