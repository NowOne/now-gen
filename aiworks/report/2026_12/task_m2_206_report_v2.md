# #206 재중단 보고 — Stage 1 v2 계약 테스트 실패

**중단 사유:** Stage 1 v2의 집중 검증이 종료 코드 1로 실패했다. 승인된 테스트 런타임 의존성 수정으로 SLF4J 초기화 실패는 해소됐으나, 정상 형식 호환 및 만료 오류 계약 테스트 3건이 실패했다. 테스트 결과에서 근본 원인은 확인되지 않았다. 다음 Stage로 진행하지 않았다.

- [공식 Issue #206](https://github.com/NowOne/now-msa/issues/206) · `m2` · `local/task206` · HEAD `a6a6f0f87e650958403eabfe1d2ed68529834617`
- `STAGE_IMPLEMENTING`, `stage: 1`, `hold: BLOCKED`. 이전 기록: [최초 중단 보고](task_m2_206_report.md).
- 승인된 Stage 1 Java 두 파일과 `now-cm/now-cm-web/build.gradle`의 기존 버전 `slf4j-api` 테스트 런타임 선언을 미커밋으로 보존했다. Stage 커밋·자동 승인 0건, Stage 2~4·Graphify·통합·Issue 변경은 미실행이다.

## 검증 증거

```powershell
./gradlew.bat --offline --console=plain :now-cm:now-cm-web:test --tests com.nowone.web.cm.service.WebScriptCryptoContractTest :now-cm:now-cm-web:spotlessJavaCheck
```

- 종료 코드 1. XML 타임스탬프 `2026-12-06T04:13:46.077Z`. 7건 중 4건 통과, 3건 실패, 오류·건너뜀 0. `spotlessJavaCheck` 미도달.
- `decryptsBrowserFieldsWithSessionBundle`, `keepsUsingBundleIvWhenFieldIvIsOmitted`: 안전한 `CmException`으로 실패. `preservesExpiredSessionError`: 기대 `TIME_EXPIRED`, 실제 `CRYPTO_ERROR`.
- 로그: OpenCode 임시 디렉터리 `task206-stage1-v2-test-spotless.log`. 결과: `now-cm/now-cm-web/build/test-results/test/TEST-com.nowone.web.cm.service.WebScriptCryptoContractTest.xml`.

## 다음 결정

읽기 전용 검토 결과, 테스트의 `DefaultCryptoService`가 사용하는 `AbstractCryptoService.getBlockAlgorithm`은 CBC만 매핑하고 AES-GCM을 거부한다(`now-cm/now-cm-crypto/src/main/java/com/nowone/cm/crypto/service/abst/AbstractCryptoService.java:184–202`). 반면 관리자 서버의 `CryptoConfig`는 GCM을 지원하는 `BouncyCastleCryptoService`를 주입한다(`now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/spring/config/CryptoConfig.java:45–48,75–77`). 이 테스트 공급자 불일치는 소스로 확인했지만, 교체 후 7건 통과 여부는 미검증이다. 만료 정책 자체나 IV 생략 분기가 실패했다는 증거는 없다.

[수행계획서 v3](../../plans/2026_12/task_m2_206_v3.md)와 [구현계획서 v3](../../plans/2026_12/task_m2_206_impl_v3.md)는 테스트 공급자 일치만 제안한다. 승인 전에 수정·재검증·커밋하지 않는다.
