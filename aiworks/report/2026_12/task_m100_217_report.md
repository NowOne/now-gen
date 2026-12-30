# 최종 결과보고서 v1 — #217 SLF4J 런타임 의존성 및 단위 테스트 복구

| 항목 | 내용 |
|---|---|
| Issue | [GitHub NowOne/now-msa #217](https://github.com/NowOne/now-msa/issues/217) · OPEN |
| 담당 / 마일스톤 | NowOne · V1.0.0 (`m100`) |
| 기준 | `local/task217` · 기준 `bd2a744295b954f1c9b0316012c7e6d7db946cfc` |
| 절차·상태 | Full / Interactive · HIGH · **세 단계 로컬 커밋 및 최종 결과 승인 완료, 통합 승인 대기** |

## 1. 결과

`now-cm-crypto`가 `LoggerFactory`를 초기화할 때 필요한 SLF4J API가 컴파일 클래스패스에만 있던 문제를 수정했다. 모듈의 선언을 `implementation`으로 변경하여 기본 모듈과 BC 소비자의 런타임에도 API가 전이된다. SLF4J API 선언 버전, 로깅 구현체, 운영 암호 알고리즘·설정은 변경하지 않았다.

- AES 테스트는 알고리즘·모드·패딩 열거형을 단언한다. 이는 실제 GCM 암복호화 검증(#219)이 아니다.
- PBKDF2 테스트는 공개 고정 벡터의 일치, 다른 입력의 불일치, 운영 기본 알고리즘·길이·반복 횟수와 별도 JCA 계산의 일치를 확인한다. 운영 정책은 바꾸지 않았으며, 테스트 출력에 비밀번호나 파생값을 남기지 않는다.
- [공통 암호 런타임 검증 가이드](../../../docs/manual/security/crypto-verification.md)에 오프라인 검사 명령과 소비자 런타임 계약을 기록했다.

## 2. 단계별 근거

| 단계 | 로컬 커밋 | 결과 |
|---|---|---|
| 1. SLF4J 런타임 | `8a7198eaa` | 기본·BC 스모크 2개 통과, API 런타임 전이·로컬 메타데이터 확인. [단계 보고](../../working/2026_12/task_m100_217_stage1.md) |
| 2. 기본 테스트 단언 | `2e6577261` | AES 1개 및 PBKDF2 3개 통과, 입력·파생값 비출력. [단계 보고](../../working/2026_12/task_m100_217_stage2.md) |
| 3. 최종 회귀·안내 | `d0ffa548e` | 지정 테스트를 새로 실행해 **6개 통과, 실패·오류·스킵 0개**. [단계 보고](../../working/2026_12/task_m100_217_stage3.md) |

Stage 3에서 `./gradlew --offline --console=plain :now-cm:now-cm-crypto:test --rerun --tests 'com.nowone.cm.crypto.EnumTest' --tests 'com.nowone.cm.crypto.PasswordHashTest'` 및 `./gradlew --offline --console=plain :now-cm:now-cm-crypto-bc:test --rerun --tests 'com.nowone.cm.crypto.CryptoRuntimeSmokeTest'`를 각각 실행했다. 두 명령 모두 종료 `0`이며 정확한 dry-run 명령과 신규 JUnit XML 위치는 단계 보고에 있다.

기본 모듈의 제품·테스트 런타임은 `2.0.18`, BC 테스트 런타임은 BC의 기존 Gradle 규칙에 따라 `2.0.20`으로 해석된다. 배포 메타데이터의 Maven `runtime` 및 Gradle `runtimeElements` 전이를 확인했다. 새 로깅 구현체는 추가하지 않았다. 테스트의 NOP 안내는 API 누락으로 인한 초기화 실패와 다르다.

단계별 변경 후 Graphify 갱신은 종료 `0`이었고 HTML은 생성하지 않았다. Stage 3과 최종 보고 작성은 문서만 변경하므로 그래프를 다시 갱신하지 않았다. 운영·외부 시스템, 전체 스위트 및 원격 게시는 실행하지 않았다.

## 3. 남은 작업과 승인

- **#216은 아직 검증 보류다.** #217은 같은 런타임 누락 원인이 해결되었음을 독립 JDK·BC 스모크로 확인했지만, #216 작업공간에는 해결분을 반영하지 않았고 그쪽 지정 테스트 5개도 다시 실행하지 않았다.
- 최종 승인 및 기록 문서의 로컬 커밋 뒤, `local/devel` 통합은 별도 승인을 받아 수행한다. #216 워크트리에는 미커밋 소스와 같은 날짜의 todo가 남아 있다. 통합분을 반영할 때 기존 변경을 덮어쓰지 않는 방법을 승인받은 뒤, [가이드](../../../docs/manual/security/crypto-verification.md)의 정확한 `LegacyClientSecretInputTest`만 다시 실행한다.
- 2026-12-07 작업지시자가 최종 결과와 보고서·계획서·todo의 로컬 커밋을 승인했다. `local/devel` 통합, push, #216 변경, GitHub Issue 종료는 이 승인에 포함되지 않는다.
