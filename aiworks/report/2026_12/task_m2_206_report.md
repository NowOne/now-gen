# #206 중단 보고 — Stage 1 검증 실패

**중단 사유:** Stage 1 집중 검증이 종료 코드 1로 실패했다. `DefaultCryptoService` 초기화에 필요한 `org.slf4j.LoggerFactory`가 이 모듈의 테스트 런타임 클래스패스에 없었다. 기존 SLF4J API를 테스트 런타임에만 포함하는 조치가 필요하지만 `now-cm/now-cm-web/build.gradle`은 승인된 허용 파일 목록에 없다. 조치를 적용하거나 재시도하지 않았다.

- Issue: [NowOne/now-msa #206](https://github.com/NowOne/now-msa/issues/206) · `m2` (V1.0.0) · `local/task206` · HEAD `a6a6f0f87e650958403eabfe1d2ed68529834617`
- 상태: `STAGE_IMPLEMENTING`, `stage: 1`, `hold: BLOCKED`. 사전 일괄 승인 범위는 Stage 1~4지만 자동 승인된 Stage는 0건이다.
- 허용된 Stage 1 초안(`AbstractWebScriptCrypto.java`, `WebScriptCryptoContractTest.java`)은 Worktree에 미커밋으로 보존했다. Stage 1 완료보고서와 커밋은 없다. Stage 2~4·최종 검증·통합·Issue 조작은 미실행이다.

## 검증 근거

```powershell
./gradlew.bat --offline --console=plain :now-cm:now-cm-web:test --tests com.nowone.web.cm.service.WebScriptCryptoContractTest :now-cm:now-cm-web:spotlessJavaCheck
```

- 운영 및 테스트 Java 컴파일 성공. 테스트 초기화에서 `NoClassDefFoundError: org/slf4j/LoggerFactory`와 `ClassNotFoundException` 확인. XML은 7건 실행 기록, 7건 실패, 오류·건너뜀 0건이다. 계약의 단언은 실행되지 않았고 Spotless 검사는 미도달이다.
- 로그: OpenCode 임시 디렉터리 `task206-stage1-test-spotless.log`. 테스트 결과: `now-cm/now-cm-web/build/test-results/test/TEST-com.nowone.web.cm.service.WebScriptCryptoContractTest.xml`.
- `build.gradle:300`, `now-cm/now-cm-crypto/build.gradle:26`의 기존 SLF4J API 선언은 `compileOnly`다. 기준선의 `NO-SOURCE`는 이 실행 조건을 검증하지 못했다. Graphify와 실제 운영 검증은 미실행이다.

## 재개 조건

`now-cm/now-cm-web/build.gradle` 한 파일을 Stage 1 허용 목록에 추가하고 기존 `slf4jVersion`을 그대로 쓰는 `slf4j-api` 테스트 런타임 선언으로 범위를 제한할 것을 권고한다. 운영 의존성이나 버전은 변경하지 않는다. 범위와 승인 문서를 갱신해 명시적 승인을 받은 뒤 같은 집중 검증을 재실행한다. 실패하면 커밋 없이 중단한다.
