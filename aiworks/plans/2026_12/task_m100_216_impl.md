# 구현계획서 v1 — #216 클라이언트 비밀 전달 규칙 정비

| 항목 | 내용 |
|---|---|
| 공식 작업 | [GitHub #216](https://github.com/NowOne/now-msa/issues/216) · V1.0.0 (`m100`) · `local/task216` |
| 기준 | `c89dac624a6f2244f26795fc3b91526cd6bcb779` · [수행계획 v2](task_m100_216_v2.md) 승인 확인(2026-12-07) |
| 절차 | Full / Interactive · HIGH · 3개 Stage 제안 |
| 상태 | **구현계획 v1 승인 대기. 소스 수정·Stage 1·커밋은 아직 승인되지 않았다.** |

## 1. 변경 계약

- 확인된 기존 조합에 대해서는 신규 발급 문자열, 정상 복원 결과, 기존 CT 저장·변경·인증을 유지한다. 이번 작업은 **발급 규칙 변경이 아니라 입력 검증 및 비밀 취급 보완**이다.
- 비밀 가져오기를 명시적으로 요청한 입력이 잘렸거나 불완전하면 입력 데이터를 포함하지 않는 공통 오류로 실패한다. 실패 시 이미 유효한 설정을 덮어쓰거나 다른 암호 모드·형식 또는 평문으로 자동 폴백하지 않는다. 사용자가 기존 평문 기반 설정을 명시적으로 선택한 정상 흐름은 이 작업으로 폐지하지 않는다.
- 원문, 휴대용 묶음 전체, 키 재료를 로그·사용자 오류·진단 화면에 노출하지 않는다. 검증은 형식 무결성 범위이며, 자격증명의 현재 유효성이나 발급자 인증을 추가하지 않는다.
- 출력 포맷 변경, KEK/KMS, 환경 귀속, 운영 발급 제한이나 데이터 이관, #217의 런타임 의존성 정비는 범위 밖이다.

## 2. 최소 적용 지점

| 지점 | 설계 |
|---|---|
| 휴대용 읽기 | `DefaultPortableKeyCryptor.java:59–70`에서 공유 복호 서비스에 위임하기 전에 **지원이 확인된 조합**의 구조를 확인한다. 대소문자·공백·별도 IV 허용 여부는 기존 계약을 먼저 확인한다. 완성 묶음과 별도 IV가 함께 제공되는 등 모호한 조합을 새 지원 형태로 만들지 않는다. `encode` 로직과 출력은 변경하지 않는다. |
| SDK 설정 적용 | `AbstractClientApiManager.java:146–184,242–262,313–326`에서 명시적인 휴대 입력의 읽기·검증·복호가 모두 성공한 경우에만 내부 설정에 적용한다. 파일을 명시했으나 읽기 실패나 필수 입력 누락이 발생하면 인라인·평문 경로로 자동 전환하지 않는다. 파일·인라인을 모두 제공하는 기존 정상 조합이 확인되면 우선순위를 유지하고, 확인할 수 없으면 호환 결정에서 멈춘다. 진단은 오류 코드와 비민감한 문맥에 한정한다. |
| 변경하지 않는 조립 | 관리 서버 `CryptoConfig.java:64–85`, CT `DefaultCtClientService.java:154–175`, 저장 키 부트스트랩을 공유하는 `SecretInitKeyService.java:127–155,221–270`은 영향 검증만 한다. SDK의 확인된 레거시 ARIA-CBC와 관리 서버의 ARIA-GCM 발급을 같은 조합으로 간주하지 않는다. |

제공자 오류 문구나 입력을 담을 수 있는 원인 예외를 그대로 로그·사용자 응답에 전달하지 않는다. 해당 경계에서 기존의 `CmErrorCode.CRYPTO_ERROR`를 우선 사용하고, 실제 오류 매핑 계약을 Stage 1에서 확인한다. 새 공개 파서 타입·암호 인터페이스·의존성을 추가하지 않는다.

**중단 조건:** 형식 자체에 길이·무결성을 확정할 충분한 정보가 없는 구형 조합은 모든 잘림을 탐지한다고 약속할 수 없다. 정당한 구형 입력과 손상된 입력을 구분할 수 없거나 기존 정상 입력이 거부될 경우, 폴백·포맷 변경·지원 제거를 적용하지 않고 제한 및 선택지를 보고해 재승인을 받는다.

## 3. Stage 및 승인 단위

| Stage | 작업과 산출물 | 통과 조건 |
|---|---|---|
| 1. 입력 기준 확정 및 휴대용 읽기 보완 | 승인된 읽기 조합을 추적하고 합성 입력으로 계약 행렬을 고정한다. `DefaultPortableKeyCryptor.decode`의 입력 경계만 보완한다. | 정상 지원 입력의 발급 포맷·내부 복원 결과 유지. 잘림·빈값·형식 오류를 입력값 없는 오류로 거부. 저장 키 부트스트랩 코드는 무변경. 판별 불가능한 구형 조합이나 범위 밖 변경 발견 시 작업 중단. |
| 2. SDK의 설정 적용·진단 검증 | 파일/직접 설정의 명시적 가져오기 실패를 내부 적용과 분리하고, 기존 명시적 평문 경로를 보호한다. | 실패 입력에서 기존 설정 교체·자동 폴백 없음. 합성 비밀·묶음·키가 성공/실패·디버그 진단과 오류 메시지에 나타나지 않음. |
| 3. 호환 회귀 및 전달 문서 | 최종 상태에서 Stage 1·2 검증을 재사용하거나 변경된 범위만 재실행한다. CT·서버 조립 영향과 공개 취급 안내를 정리한다. | DB·외부 서비스·생성 부작용 없이 재현 가능한 검증 증거를 남기고, 실제로 미확인인 상호 운용을 명시. 롤백 방안과 별도 범위 목록 확정. |

각 Stage는 구현계획 승인과 해당 작업 범위 확인 이후에만 착수한다. 완료 시 `aiworks/working/2026_12/task_m100_216_stage{N}.md`에 명령·상태·검증 증거를 기록하고 다음 단계 승인을 요청한다. 단계 커밋은 별도 허용 범위에서만 한다. 최종 보고·통합·Issue 종료는 별도 승인 대상이다.

## 4. 허용 파일 제안

| 경로 | 범위 |
|---|---|
| `now-cm/now-cm-crypto/src/main/java/com/nowone/cm/crypto/service/impl/DefaultPortableKeyCryptor.java` | 필요할 때만 읽기 입력 조합 검증; 쓰기 변경 금지 |
| `now-cm/now-cm-client/src/main/java/com/nowone/cm/client/AbstractClientApiManager.java` | 명시적 가져오기 실패와 내부 설정 업데이트·오류 출력 경계 |
| `now-cm/now-cm-crypto-bc/src/test/java/com/nowone/cm/crypto/LegacyClientSecretInputTest.java` | 신규; 합성 자료만으로 실제 제공자별 읽기 계약, 정상·오류의 단언 |
| `now-cm/now-cm-client/src/test/java/com/nowone/cm/client/ClientSecretImportTest.java` | 신규; SDK 설정·진단을 대역 또는 격리 임시 파일로 확인. HTTP 호출 없음 |
| `docs/manual/security/client-secret.md` | 신규; 전달 형식의 의미, 취급, 지원 조합 및 오류 처리 |
| `aiworks/todos/2026_12/todo_20261207.md`, `aiworks/working/2026_12/task_m100_216_stage{N}.md`, `aiworks/report/2026_12/task_m100_216_report.md`, `.scratch/workflow/state/task_github_216.md` | 절차 문서와 상태 갱신 |

읽기에서 확인한 다른 엔드포인트나 예외 처리기, 테스트 클래스패스 변경이 필요해지면 파일 허용 목록을 넓히지 말고 영향과 근거를 보고해 재승인받는다. 신규 Java 코드는 `var`를 쓰지 않고, 프로젝트 문서화·테스트 주석·Palantir 포맷을 따르며, 전체 자동 재포맷은 실행하지 않는다.

## 5. 검증·복구

다음은 **예정 명령**이다. 구현 시 테스트가 만들어진 뒤 한정된 작업 그래프가 GenTest·외부 서비스·DB를 포함하지 않는지 먼저 확인한다.

```bash
./gradlew --offline --console=plain :now-cm:now-cm-crypto-bc:test --tests "com.nowone.cm.crypto.LegacyClientSecretInputTest" --dry-run
./gradlew --offline --console=plain :now-cm:now-cm-client:test --tests "com.nowone.cm.client.ClientSecretImportTest" --dry-run
./gradlew --offline --console=plain :now-cm:now-cm-crypto-bc:test --tests "com.nowone.cm.crypto.LegacyClientSecretInputTest"
./gradlew --offline --console=plain :now-cm:now-cm-client:test --tests "com.nowone.cm.client.ClientSecretImportTest"
```

- 검증 책임: Stage 1은 제공자에서 휴대용 읽기, Stage 2는 SDK 설정과 무노출, Stage 3은 오케스트레이터가 최종 변경·결과 XML을 교차 확인한다. 오류·디버그 로그의 메시지뿐 아니라 구조화 인자와 노출 가능한 예외 원인도 검사한다. 테스트 실패 메시지와 검증 로그·증거 문서에는 합성 비밀값도 적지 않는다. 기존 SDK 테스트의 원격 HTTP 흐름과 기존 BC 테스트의 비밀성 입력·출력에 의존하는 부분은 이번 검증 명령에서 제외한다.
- 기준선: `now-cm-crypto` 기존 PBKDF2 테스트의 SLF4J 오류는 별도 #217이다. 관련 검증이 이 문제로 막히면 정확한 명령·종료 코드·실패를 기록하고 #216에서 의존성을 우회 변경하지 않는다. 테스트 미실행을 통과로 기록하지 않는다.
- 회귀 시 저장 데이터·포맷은 유지하고 확인된 정상 입력의 호환을 먼저 복구한다. 비밀의 로그·화면 출력은 롤백 대상으로 복원하지 않는다. 운영 재배포·키 교체·가용성 조치는 별도 승인으로 분리한다.
- 이 문서 작성 시 소스 수정, 빌드·테스트, Graphify 갱신, 커밋·원격 조작은 실행하지 않았다.
