# #330 Stage 1 인증·탭 수명(M7-01a·01b) 검증

재개 승인 “이제 최신 의존성을 기준으로 #330 BATCH 모드를 계속 진행해줘.” 기준 48948d13b90466f25789dc8a77edc8ec863711a9. quality baseline PASS(01-43-58_all/2026-12-19_01-46-14_baseline/evidence.json). 최초 전체 도메인 기준 1,128건, 이전 프런트 84건.

- 세션 확인 URL은 동일 출처·컨텍스트의 등록된 HR GET으로 제한한다. 서버 응답의 사용자·회사·로그인 시점과 현재 CSRF를 비교하고 요청 전·응답 후 확인한다. 만료·거부·장애는 구분하며 인증 실패 시 화면·이전 요청을 폐기한다. 주기적 인증 조회를 제거해 서버 유휴 정책을 유지한다.
- 복제 탭은 메모리 기반 고유 ID를 얻는다. 로그아웃·세션 손실 신호는 비밀값 없는 저장소 이벤트로 전달하며 복귀 시 서버를 재확인한다. 동일 세션의 지연 응답도 로그아웃 이후 적용되지 않는다.
- RED: 신규 세션 계약 테스트 모듈 부재로 실패. GREEN 7/7 및 전체 Vitest 91/91, typecheck·lint·format·build PASS. 실제 M7 JAR 미인증 직접 URL 차단·복제 탭 ID·권한 확인·로그아웃 전파·대기 응답 폐기·새 로그인 후 재조회 PASS, 이전 M6 HR 쓰기·Studio·AI 실제 JAR 회귀 PASS. 증거 build/330/stage1-final-{m7,m6}/{m7,m6}.json.
- 기존 회사/세션·비밀번호·SNS 콜백·권한 서버 정책 테스트 32/32 PASS(build/330/stage1-policy.log). 직접 접근 거부는 기존 500을 권한 일반 규격으로 해석하지 않는다.
- 관리자 실제 로그인 및 재인증에서 /webjars/node-forge/1.3.3/dist/forge.min.js, /webjars/nowjs/2.0.0/base/js/remember.me.js 응답 확인. 일반 템플릿(cm/loginForm)을 격리 관리자 JAR에 설정하여 로그인 및 선택 HR 개방 성공, WebCrypto 제공 및 Forge 미로드 확인. SSO 템플릿은 동일 패키지에서 렌더링하여 Forge WebJar 200 및 /base/css/sso/signin.css, /base/js/{sign.form,jquery.cookie,remember.me}.js 404를 관찰했다. base/css/cm/signin.css와 base/js/forge.min.js 사용 근거 없음. 별도 SSO 배포 서버는 이 저장소에 없어 외부 SSO 실제 로그인·재인증은 미검증이다. 증거 build/330/stage1-view-{cm,sso}/login-view.json. 이 운영 경계는 전체 FINAL에 명시하고 SSO 실서버 PASS로 집계하지 않는다.
