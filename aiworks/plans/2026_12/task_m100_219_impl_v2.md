# 구현계획서 v2 초안 — #219 AES-GCM 기본 구현과 IV 계약 정비 (CRY-03·10)

## 1. 승인 근거와 작업 순서

| 항목 | 내용 |
|---|---|
| 공식 Issue / 마일스톤 | [NowOne/now-msa #219](https://github.com/NowOne/now-msa/issues/219) / `V1.0.0` (`m100`, GitHub 마일스톤 번호 `2`) |
| 분류 / 브랜치 | Full / `HIGH` (`BUG_FIX`, `SECURITY`, `TEST`) / `local/task219` |
| 기준 커밋 | `3c66aa319556e65f7d74975ce93a1af0c6eba209` |
| 수행계획 / 이전 승인 | [수행계획서 v2 초안](task_m100_219_v2.md). [Interactive 수행계획서 v1](task_m100_219.md) 및 [구현계획서 v1](task_m100_219_impl.md)의 승인은 이전 버전에 한정한다. |
| 모드 / 현재 게이트 | Batch Stage 1~4 제안, 현재 비활성. 두 v2 계획 및 사전 일괄 승인, 소스 수정·검증, Stage별 커밋 권한은 별도 확인 대상이다. |

범위는 CRY-03·10으로 한정한다. Interactive v1에서 승인된 쓰기·읽기 정책을 그대로 구현하며, BC 제공자 구현·관리 서버·CT·HR·SDK·암호문 형식·빌드 설정·DB를 변경하지 않는다. BC와 SDK는 지정 테스트만 실행한다. 이 문서는 검토된 구현 순서를 기록하며 별도의 설계 결정이나 범위 변경을 추가하지 않는다.

## 2. 단계별 구현

### Stage 1 — 기본 JDK AES-GCM 변환과 미지원 조합 거부

- `AbstractCryptoService` 매핑에 `AES_GCM_NOPAD` → `AES/GCM/NoPadding`을 추가한다. JDK 구현의 블록 암호 지원 조합은 기존 AES-CBC 변형과 AES-GCM으로 제한한다. 미지원 조합은 제공자 호출이나 키 초기화 전에 거부한다.
- JDK GCM의 12바이트 IV·128비트 인증 태그와 기존 AES-CBC 동작을 유지한다.
- 신규 `DefaultAesGcmContractTest`에서 공개 기지 벡터, 인증 태그 변조 시 예외 및 평문 미반환, 미지원 조합 조기 거부, 합성 AES-CBC 기준선을 검증한다.

### Stage 2 — 공통 GCM 쓰기 검사와 레거시 읽기 분리

- `AbstractBaseCryptoService`의 공개 `encrypt`·`decrypt` 진입점에서 보호된 `doCrypt` 호출 전에 검사한다. BC는 공개 진입점이 아닌 보호된 `doCrypt`를 재정의하므로 BC 운영 소스는 수정하지 않는다.
- 신규 GCM 쓰기는 명시적이고 비어 있지 않은 12바이트 IV만 허용한다. 일반 GCM 읽기는 명시적이고 비어 있지 않은 IV가 필요하지만, 공통 읽기에 12바이트 제한을 강제하지 않아 인증 가능한 BC 레거시 16바이트 IV를 유지한다. JDK AES-GCM은 12바이트만 보장한다.
- `CryptoParam.Builder`는 `useIvFromKey` 옵션 자체와 구별하여, 현재 IV가 실제로 키에서 유래했는지 비공개로 추적한다. 복사·재사용에도 출처를 보존한다. GCM 모드로 바꿀 때 상속된 키 유래 값은 제거하되 정당한 명시적 IV는 제거하지 않는다. 이후 새로 명시한 IV는 검사 후 사용할 수 있다. 기존 파라미터 배열은 수정하지 않는다.
- CBC와 MAC 동작은 바꾸지 않는다. 직접 호출의 키별 IV 유일성은 호출자 책임이며, 저수준에서 호출자가 얻을 수 없는 IV를 생성하지 않는다. `CryptoResult`에 숨은 IV를 만들거나 암호 관련 값을 로그에 남기지 않는다.
- `DefaultAesGcmContractTest`를 확장하고 `BouncyCastleGcmContractTest`를 추가한다. 각각 독립적인 AES 기지 벡터, 12바이트 IV로 JDK→BC 및 BC→JDK, BC ARIA-GCM, 명시/누락/빈 값/길이 오류와 복사·모드 변경, 제공자 진입 전 거부, 변조 태그 평문 미반환, BC CBC 및 인증된 레거시 GCM 12/16바이트 읽기, #216 지정 회귀를 확인한다.

### Stage 3 — 정적 키 GCM IV 생성·전달 및 레거시 읽기

- `DefaultStaticKeyCryptor`의 문자열 GCM 쓰기는 작업당 무작위 12바이트 IV를 한 번 생성한다. 암호화 과정에서 버퍼가 지워질 수 있으므로 전달할 IV를 호출 전에 인코딩하고, 암호화가 성공한 경우에만 기존 `ciphertext:IV` 형식으로 반환한다. 소유한 바이트 버퍼는 성공 여부와 관계없이 정리한다.
- 바이트 GCM 쓰기는 명시적 12바이트 IV만 받는다. 등록 IV 대체 경로나 보이지 않는 IV 생성은 허용하지 않는다.
- 문자열 GCM 읽기는 `:`가 없어 IV 필드가 생략된 경우와 필드는 있지만 빈 경우를 구별한다. 등록 IV 대체는 필드가 생략된 레거시 문자열 또는 바이트 읽기 API의 레거시 `null` 입력에만 허용한다. 명시적으로 빈 IV는 실패하며, 명시된 비어 있지 않은 IV는 그대로 사용한다(인증 가능한 BC 레거시 16바이트 포함). 태그 실패는 대체 경로나 재시도를 일으키지 않는다. 형식 변경이나 사용자 정의 구분자 결함 수정은 범위 밖이다.
- `StaticKeyCryptorIvContractTest`에서 결정적 테스트 대역으로 생성·사용·직렬화된 IV가 정확히 같은지 확인한다. 실제 JDK/BC 제공자와 합성 픽스처로 왕복, 과거 레코드의 생략/명시 IV 읽기, CBC 유지, 빈 IV·잘못된 쓰기 길이·변조 태그 거부를 검증한다.

### Stage 4 — 최종 회귀와 가이드

- 이 단계의 변경은 `docs/manual/security/crypto-verification.md`와 Stage 보고서에 한정한다. §4의 최종 지정 회귀를 다시 실행한다.
- 가이드에 이식 가능한 16바이트 직렬화 재료와 실제 GCM IV의 차이, 신규 쓰기와 레거시 읽기 범위, 암묵적 키 유래 IV를 사용하는 외부 호출자가 있다면 전환 방안 확인 전 배포를 보류한다는 조건을 기록한다. #216 관리 서버 GCM과 SDK CBC는 별개이며, 상호 운용성 또는 운영 데이터에 대해 단정하지 않는다.

## 3. 허용 파일과 단계별 보고

[수행계획서 v2 §5 허용 파일 목록](task_m100_219_v2.md#5-허용-파일-목록)의 정확한 경로와 Stage 소유권을 적용한다. v2 계획 문서 두 경로 외에는 v1에서 승인된 경로에 추가가 없다. 아래는 그 목록의 요약이며 새 경로를 허용하지 않는다.

| 단계 | 수행계획 §5의 소유 범위 | 단계 보고 |
|---|---|---|
| Stage 1 | 코어 JDK 매핑·구현 및 공통 기반 클래스, 신규 JDK 계약 테스트 | `aiworks/working/2026_12/task_m100_219_stage1.md` |
| Stage 2 | 코어 공통 기반 클래스·파라미터·서비스 계약, JDK 및 신규 BC GCM 계약 테스트 | `aiworks/working/2026_12/task_m100_219_stage2.md` |
| Stage 3 | 정적 키 구현·서비스 계약, 신규 정적 키 IV 계약 테스트 | `aiworks/working/2026_12/task_m100_219_stage3.md` |
| Stage 4 | 암호 런타임 검증 가이드 | `aiworks/working/2026_12/task_m100_219_stage4.md` |

Stage 1~3 중간 결과는 배포하거나 통합하지 않는다. WSM과 Graphify 출력은 수행계획서 §5에 기재된 로컬 무시 경로에만 남기고 커밋하지 않는다.

## 4. 단계별 검증 명령 — 제안, 미실행

사전에 로컬에 캐시된 Gradle 9.1.0 래퍼·JDK 25·의존성이 필요하다. 다운로드나 네트워크 연결이 필요하면 중단한다. 승인된 각 명령은 동일한 인수 끝에 `--dry-run`을 붙여 먼저 실행한다. 작업 그래프에 `GenTest`나 범위 밖 태스크가 없는지 확인한 뒤에만 `--dry-run`을 제거한다. 각 실행의 종료 코드와 해당 실행에서 생성된 테스트 XML의 테스트·실패·오류·건너뜀 수를 로그에 남긴다.

Stage 1 착수 및 소스 변경 전 기준선 명령(별도 검증 승인 후):

```bash
./gradlew --offline --console=plain :now-cm:now-cm-crypto:test --rerun --tests com.nowone.cm.crypto.EnumTest --tests com.nowone.cm.crypto.PasswordHashTest
./gradlew --offline --console=plain :now-cm:now-cm-crypto-bc:test --rerun --tests com.nowone.cm.crypto.CryptoRuntimeSmokeTest --tests com.nowone.cm.crypto.LegacyClientSecretInputTest
./gradlew --offline --console=plain :now-cm:now-cm-client:test --rerun --tests com.nowone.cm.client.ClientSecretImportTest
```

Stage 1~4 코어 명령:

```bash
./gradlew --offline --console=plain :now-cm:now-cm-crypto:test --rerun --tests com.nowone.cm.crypto.EnumTest --tests com.nowone.cm.crypto.PasswordHashTest --tests com.nowone.cm.crypto.DefaultAesGcmContractTest
```

Stage 2 BC 명령과 Stage 2~4 SDK 명령:

```bash
./gradlew --offline --console=plain :now-cm:now-cm-crypto-bc:test --rerun --tests com.nowone.cm.crypto.CryptoRuntimeSmokeTest --tests com.nowone.cm.crypto.LegacyClientSecretInputTest --tests com.nowone.cm.crypto.BouncyCastleGcmContractTest
./gradlew --offline --console=plain :now-cm:now-cm-client:test --rerun --tests com.nowone.cm.client.ClientSecretImportTest
```

Stage 3~4 BC 명령:

```bash
./gradlew --offline --console=plain :now-cm:now-cm-crypto-bc:test --rerun --tests com.nowone.cm.crypto.CryptoRuntimeSmokeTest --tests com.nowone.cm.crypto.LegacyClientSecretInputTest --tests com.nowone.cm.crypto.BouncyCastleGcmContractTest --tests com.nowone.cm.crypto.StaticKeyCryptorIvContractTest
```

공개 벡터와 독립 합성 자료만 사용한다. 악용 재현, 운영·실사용 데이터, `GenTest`, 네트워크, 전체 빌드는 범위 밖이다. 변경된 Java 파일에는 Palantir Java 스타일을 적용하되 `spotlessApply`는 실행하지 않는다. 소스 변경 후에만 `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .`를 실행하며, Git이 무시하는 출력만 남기고 HTML은 생성하지 않는다.

## 5. 중단, 승인 및 완료 조건

- 예상 밖의 실패 또는 [수행계획서 v2 §6](task_m100_219_v2.md#6-검증과-중단복구)의 일곱 중단 조건 중 하나라도 나타나면 즉시 중단하고 WSM에 `hold: BLOCKED`와 원인을 기록한다. 판단이 필요한 항목을 재확인하기 전에는 대안을 적용하거나 자동 롤백하지 않는다.
- Stage 번호와 허용 파일 범위가 명시적으로 승인된 경우에만, 지정 테스트를 통과한 소스와 그 Stage 보고서를 함께 예산(120분·30파일·6커밋) 안에서 로컬 커밋한다. 실패·미완료 Stage는 커밋하지 않는다. Stage 4를 포함한 실행 범위를 명시적으로 사전 승인받고, 해당 Stage 검증·로컬 커밋·범위 및 예산 준수·중단 조건 없음이 모두 확인된 경우에만 승인된 다음 Stage로 자동 전이한다.
- 마지막 Stage가 끝나도 최종 결과 승인, 최종 보고서 커밋, 로컬 통합, push 및 Issue 종료는 각각 별도 승인 범위다.

**현재 승인 게이트:** 수행계획서 v2 및 Stage 1~4 사전 일괄 승인과 별도로 이 구현계획서 v2의 승인이 필요하다. 이 승인만으로 착수할 수 없다. Stage 소스 수정과 범위가 제한된 검증, Stage별 커밋 권한은 별도로 요청한다. 이 초안 작성까지 소스 수정·Gradle·테스트는 수행하지 않았다.
