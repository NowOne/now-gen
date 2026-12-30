# #270 개인 설정 파일 없는 클라이언트 계약 시험

ClientHttpApiTest 4건과 CmClientApiManagerTest 5건은 루프백 서버의 임의 포트에서 실행한다. 생성한 RSA 테스트 키, 테스트 전용 자격 및 응답 데이터를 사용한다. 로그인·인증서 로그인·토큰 발급·토큰 검사·공개키 조회에 대해 HTTP 요청과 실제 암호화 왕복을 단언한다. 명명 설정의 공개키 초기 조회도 확인한다.

- 기준 `0140a8585`에서 9건 모두 개인 파일을 찾지 못해 실패했다.
- 루프백으로 바꾼 직후 생산 코드에서 서버의 암호문과 IV를 하나의 Base64 값으로 읽는 문제를 9건 모두 재현했다. 작업지시자가 응답 처리 한 파일을 추가 승인했다.
- ClientHttpApi는 암호문과 IV가 포함된 응답을 기존 MsgDecrypt로 처리한다. 구분자가 없는 응답의 기존 복호화 경로를 유지한다.
- Windows Gradle에서 클라이언트 16건, HTTP 전송 15건, BC 암호 모듈 100건이 실행되어 모두 통과했다. 스킵 0건, 클라이언트 Spotless 통과다.
- 사용자 설정 파일과 실제 외부 SSO 서비스 없이 실행했다. 외부 SSO 시험은 기본 검사에서 실행하지 않았다.

Gradle 명령은 `gradlew.bat --offline :now-cm:now-cm-client:test --rerun :now-cm:now-cm-client:spotlessCheck :now-cm:now-cm-web-http-client:test --rerun :now-cm:now-cm-crypto-bc:test --rerun`이다.
