# #206 Stage 1 v3 중단 보고 — 포맷 검사 실패

**현재 중단(2026-12-06, Stage 4):** 승인 기준점 대비 커밋된 26개와 Stage 4 미커밋 6개를 합해 변경 파일이 32개다. 계획 개정·중단 보고 이력을 보존하면서 승인 상한 30개를 초과했다. 대상 세 모듈 빌드와 Spotless, 테스트 14/14, 두 JAR의 한·영 자원 검사에는 성공했지만 Stage 4는 커밋하거나 자동 승인하지 않았다. 마지막 성공 커밋 `4b0fb2d3f`를 유지한다. 추가 파일 삭제나 보고서 제외로 예산을 우회하지 않는다.

**중단 사유:** Stage 1 v3의 JUnit 계약 테스트 7건은 모두 통과했으나 테스트 파일 한 개의 LF/CRLF 혼용으로 Spotless가 실패했다. Batch 정책에 따라 정규화·재실행·커밋 없이 즉시 중단했다.

- [GitHub #206](https://github.com/NowOne/now-msa/issues/206) · `m2` · `local/task206` · HEAD `a6a6f0f87e650958403eabfe1d2ed68529834617` · `STAGE_IMPLEMENTING / BLOCKED`
- 승인된 테스트 전용 의존성과 테스트 공급자 변경을 미커밋 상태로 보존했다. 이번 재시도에서 운영 Java와 단언은 바꾸지 않았다. Stage 2~4, Graphify, 통합과 Issue 변경은 미실행이다.

## 검증 결과

```powershell
./gradlew.bat --offline --console=plain :now-cm:now-cm-web:test --tests com.nowone.web.cm.service.WebScriptCryptoContractTest :now-cm:now-cm-web:spotlessJavaCheck --dry-run
./gradlew.bat --offline --console=plain :now-cm:now-cm-web:test --tests com.nowone.web.cm.service.WebScriptCryptoContractTest :now-cm:now-cm-web:spotlessJavaCheck
```

- Dry-run 종료 0: 생성·서버·게시 작업 없음. 본 실행 종료 1: `spotlessJavaCheck FAILED`. XML `2026-12-06T04:24:56.810Z`, 테스트 7, 실패·오류·건너뜀 0.
- Spotless 위반 파일은 `now-cm/now-cm-web/src/test/java/com/nowone/web/cm/service/WebScriptCryptoContractTest.java` 한 개다. 파일의 줄바꿈은 LF 4개·CRLF 226개다.
- 로그: OpenCode 임시 디렉터리 `task206-stage1-v3-dry-run.log`, `task206-stage1-v3-test-spotless.log`. XML: `now-cm/now-cm-web/build/test-results/test/TEST-com.nowone.web.cm.service.WebScriptCryptoContractTest.xml`.

## 재개 요청

이 테스트 파일만 CRLF로 정규화하고 동일 명령을 재실행한다. 계약 테스트 7건과 Spotless가 모두 통과하면 기존 승인 범위 내 Stage 1을 커밋하고 Batch를 재개한다. 소스 로직·테스트 단언·의존성은 변경하지 않는다.

## 후속 결과 — 2026-12-06

사용자 승인으로 테스트 파일의 줄바꿈만 정규화했다. 재검증은 종료 0, Spotless 통과. JUnit은 `UP-TO-DATE`이며 기존 XML 7/7을 재사용했다. [Stage 1 완료 기록](../../working/2026_12/task_m2_206_stage1.md)에 근거를 남겼다.
