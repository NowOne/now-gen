# #325 M2-02 단계 결과

- RED 12/12 실패, GREEN 16/16 전체 PASS. 정상 빈 목록·누락·부분 오류·403·401·500·GraphQL 권한 및 세션·취소·JSON 오류를 별도 코드로 전달하고 응답 원문은 노출하지 않는다.
- 실제 선택 JAR SHA256 `993cc70e606c75d6d45dcb1b5aee5046f90c0addaa4c90cdea6c4eb6f7c122b3`. 격리 #322 계정/회사·ko-KR·H2, `build/325/run-12085812553581205461/app.json`.
- ADMIN 직접 GraphQL HTTP 200, 6행 및 빈 0행, 오류 0. 실제 앱 6행. 세션 제거 후 HTTP 200 NOT_LOGIN, 데이터 없음. DENIED GET 500·표본 루트 0·접근 거부 표시, 직접 부서·소속 GraphQL 각각 HTTP 200 ACCESS_DENIED, 목록 누락. 대역 역순 응답 최신 1행·이전 0행·로딩 없음.
- 기존 GET 500 원인: AbstractTemplateHttpService.processForbiddenHtml GET은 ACCESS_DENIED CmException을 던지며 CmException 기본 상태는 500. AbstractGlobalExceptionHandler.applyErrorStatus에서 그 상태를 응답에 적용한다. 일반 HTTP 500은 전송 오류로 유지하고 GraphQL의 공개 errorId로 인가를 확인한다. 서버 변경 불필요.
- 테스트 프로필의 GraphQL CSRF 면제는 AbstractSecurityConfig.getCsrfIgnoringUrls에 선언되어 있다. 실제 세션의 CSRF 헤더 전달은 모의 검사로 확인했으며, 시험 서버의 무헤더 허용을 운영 규격으로 사용하지 않는다. 프로덕션 설정/암호화 전송 전환은 후속 범위.
- 타입·린트·단위·선택 빌드 통과. 브라우저 첫 역순 검사의 비정확 텍스트 매칭을 보완 후 재실행 PASS.
