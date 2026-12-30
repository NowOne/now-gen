# #206 Stage 1 완료 — 암호화 오류 계약과 정상 형식 검증

- `m2` · `local/task206` · 수행·구현계획서 v3 및 단계별 로컬 커밋 승인. 검증 후 Batch Stage 1 자동 승인 대상.
- `AbstractWebScriptCrypto`는 암호화 필드·세션의 형식 오류를 안전한 도메인 오류로 분류하고 기존 만료 식별자를 유지한다. 정상 형식·IV 호환 규약을 유지하며 임시 배열의 정리를 보완했다.
- 테스트는 합성 입력과 관리자 서버가 사용하는 공급자로 구성했다. `build.gradle`의 새 의존은 테스트 전용이다. 운영 배선 및 알고리즘은 변경하지 않았다.

## 검증

```powershell
./gradlew.bat --offline --console=plain :now-cm:now-cm-web:test --tests com.nowone.web.cm.service.WebScriptCryptoContractTest :now-cm:now-cm-web:spotlessJavaCheck
```

- v3 최초 실행: JUnit 7/7, 실패·오류·건너뜀 0. Spotless만 줄바꿈 혼용으로 실패(전체 종료 1).
- 별도 승인으로 테스트 한 파일의 LF 4개만 CRLF로 바꾸고, 줄바꿈을 제외한 파일 내용이 동일함을 비교했다. 동일 명령 재실행 종료 0(`BUILD SUCCESSFUL in 4s`). `test UP-TO-DATE`, Spotless 실제 실행·통과. Gradle이 재사용한 기존 XML: 테스트 7, 실패·오류·건너뜀 0, `2026-12-06T04:24:56.810Z`.
- 로그: OpenCode 임시 디렉터리 `task206-stage1-v3-test-spotless.log`, `task206-stage1-v3-eol-test-spotless.log`. 생성 테스트, 서버 기동, 실제 브라우저 및 운영 환경은 미실행. Graphify는 소스 변경이 끝난 뒤 별도 확인한다.
