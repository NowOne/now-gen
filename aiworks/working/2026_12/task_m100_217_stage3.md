# #217 Stage 3 — 최종 지정 회귀 및 실행 안내 문서

| 항목 | 내용 |
|---|---|
| Issue | [GitHub #217](https://github.com/NowOne/now-msa/issues/217) · V1.0.0 (`m100`) |
| 작업 위치 | `local/task217` · Stage 2 기준 `2e6577261090ae837c0c35eb44eb996ede70ad9f` |
| 절차 | Full / Interactive · HIGH · Stage 3/3 |
| 승인 근거 | 직전 Stage 3 착수 승인 요청에 작업지시자 “승인” 회신 |
| 근거 문서 | [구현계획 v1](../../plans/2026_12/task_m100_217_impl.md), [Stage 1 보고](task_m100_217_stage1.md), [Stage 2 보고](task_m100_217_stage2.md) |
| 상태 | **최종 지정 회귀 통과 · Stage 3 결과 및 문서의 로컬 커밋 승인 확인** |

## 1. 변경 범위

[공통 암호 모듈 런타임 검증 가이드](../../../docs/manual/security/crypto-verification.md)에 SLF4J API와 로깅 제공자의 차이, 모듈별 안전한 검증 명령, #216 재개 전제를 기록한다. 운영 코드와 빌드 설정은 변경하지 않는다.

## 2. 최종 지정 검증

다음 명령은 모두 종료 코드 `0`이다. dry-run에서 GenTest, 대상 외 테스트, 게시 태스크가 없음을 확인한 후 테스트 태스크만 새로 실행했다.

```bash
./gradlew --offline --console=plain :now-cm:now-cm-crypto:test --rerun --tests 'com.nowone.cm.crypto.EnumTest' --tests 'com.nowone.cm.crypto.PasswordHashTest' --dry-run
./gradlew --offline --console=plain :now-cm:now-cm-crypto-bc:test --rerun --tests 'com.nowone.cm.crypto.CryptoRuntimeSmokeTest' --dry-run
./gradlew --offline --console=plain :now-cm:now-cm-crypto:test --rerun --tests 'com.nowone.cm.crypto.EnumTest' --tests 'com.nowone.cm.crypto.PasswordHashTest'
./gradlew --offline --console=plain :now-cm:now-cm-crypto-bc:test --rerun --tests 'com.nowone.cm.crypto.CryptoRuntimeSmokeTest'
```

| 대상 | 결과 |
|---|---|
| 기본 모듈 | `EnumTest` 1개, `PasswordHashTest` 3개 통과 |
| BC 소비자 | `CryptoRuntimeSmokeTest` 2개 통과 |
| 합계 | **6개 실제 실행·통과, 실패·오류·스킵 0개**. 테스트 태스크에 `UP-TO-DATE`·`FROM-CACHE` 표시가 없고 XML이 새로 갱신됐다. |
| 출력 | 세 XML의 표준 출력은 비어 있다. 표준 오류는 `PasswordHashTest`와 BC 스모크의 예상된 SLF4J NOP 안내뿐이었다. |

근거는 `now-cm/now-cm-crypto/build/test-results/test/TEST-com.nowone.cm.crypto.{EnumTest,PasswordHashTest}.xml`, `now-cm/now-cm-crypto-bc/build/test-results/test/TEST-com.nowone.cm.crypto.CryptoRuntimeSmokeTest.xml` 및 승인된 임시 경로의 `task217-stage3.bKqiym/` 로그다.

- 관련 빌드 선언은 Stage 1 이후 변경되지 않았다. Stage 1의 의존성 조회 증거(기본 제품·테스트 `2.0.18`, BC 테스트 `2.0.20`으로 해석)를 재사용하고, 현재 워크트리의 생성 POM `runtime` 및 Gradle 메타데이터 `runtimeElements`만 포함하는 것을 교차 확인했다. 로깅 구현체 강제 추가나 게시 작업은 없다.
- 이번 단계는 문서만 수정했기에 Graphify 재갱신은 하지 않았다. Stage 2 그래프가 있고 HTML은 없다. `git diff --check`를 수행했다. 운영 환경·외부 서비스·전역 테스트, #216 테스트는 실행하지 않았다.
- Hyper-Waterfall·Skill Router로 승인 범위를 지켰고 Verification Planning으로 변경되지 않은 메타데이터 증거와 새로 수행한 지정 테스트를 구분했다.

## 3. 다음 승인

2026-12-07 작업지시자가 Stage 3 결과와 실행 안내·보고서의 로컬 커밋을 승인했다. 이 승인으로 최종 결과보고서 초안을 작성하되, 최종 승인과 통합은 별개다. #216 작업공간은 그대로 유지했으며, 승인된 절차로 런타임 수정이 반영되기 전에는 해당 5개 테스트의 실패가 해소됐다고 간주하지 않는다.
