# 구현계획서 v1 초안 — #218 서명 타입 매핑과 RSA-PSS 제공자 호환 개선

- GitHub `NowOne/now-msa` #218 · `V1.0.0 (m100)` · `local/task218` (기준 `4d686144a`).
- 기준: [승인된 수행계획서 v1](task_m100_218.md), SHA-256 `49186e1e976458800cff5518de57156c7fa3a1006cd84f4198358acf6736851e`. [소스 생성·수정 매뉴얼](../../../docs/manual/source-generation-workflow.md)을 준수한다.
- 수행계획서 v1 및 Batch Stage 1~3은 승인되었다. 이 구현계획서는 초안이며, 소스·검증·단계 커밋은 §7의 별도 승인 전 실행하지 않는다.

## §1. 구현 계약

| 요청 타입 | JCA 알고리즘 | PSS 파라미터 |
|---|---|---|
| `RS256` / `RS384` / `RS512` | `SHA256withRSA` / `SHA384withRSA` / `SHA512withRSA` | 해당 없음 |
| `PS256` / `PS384` / `PS512` | `RSASSA-PSS` | SHA-256/384/512, MGF1에 같은 해시, 솔트 32/48/64바이트, 트레일러 1 |

- 공통 매핑을 사용하고 서명과 검증에는 동일한 프로필을 적용한다. JDK·BC 제공자 경로는 유지하고 제공자 우선순위나 전역 설정은 변경하지 않는다. 공개 API와 enum 이름을 유지하며 별도 `Mac` 경로는 변경하지 않는다.
- `HS*`, `RS_SHA1`, 미지정·알 수 없는 타입은 키 또는 `Signature`를 처리하기 전에 명시적으로 거부한다. 다른 타입으로 재시도하지 않으며 비밀·토큰·키를 출력하지 않는다.
- JWT의 보호 헤더 `alg`는 호출자가 명시적으로 설정한 `Check.sign.signType`과 일치해야 한다. 두 서명 설정 필드에는 기본값을 두지 않는다. 누락·불일치는 닫힌 방향으로 실패시키되 `throwError=false` 및 기존 `TOKEN_INVALID` 동작을 유지하고 제공자 오류는 삼키지 않는다. `getData`, 클레임·만료 처리, 키 선택은 유지한다.
- 라이선스 운영 구현, 3분할 형식, `PS256` 기본값 및 외부 공개키 사용은 변경하지 않는다. 기존 JWT·라이선스는 실제 서명과 정확히 일치하는 지원 RSA SHA-2 프로필로만 읽고 SHA-1·잘못된 표기 예외는 두지 않는다. 배포와 재발급은 별도로 다룬다.

## §2. 단계별 변경 범위

정확한 경로는 승인된 수행계획서 §5만을 기준으로 한다. Gradle 설정 및 다른 Issue 파일은 변경하지 않는다.

| 단계 | 승인된 §5 범위와 산출물 |
|---|---|
| Stage 1 | §5의 54~61행과 Stage 1 보고서. 공통 매핑과 JDK·BC 구현을 두 서명 계약 테스트와 함께 단일 커밋으로 남긴다. |
| Stage 2 | §5의 62~65행과 Stage 2 보고서. JWT 검증 경계를 적용하고 기존 테스트를 JDK 생성 픽스처로 재작성한다. 라이선스 운영 구현을 건드리지 않고 `LicenseSignatureCompatibilityTest`를 추가하며 코어·BC 서명 계약을 재검증한다. |
| Stage 3 | Stage 3 보고서만 변경한다. 지정 검증 매트릭스와 인접 모듈 컴파일을 재실행하고 보안·파일 범위를 검토해 배포·롤백 절차를 기록한다. |

- 승인 및 검증 게이트를 충족한 단계마다 로컬 커밋 1개만 만든다. 계획서·todo와 최종 문서의 커밋은 별도 승인 대상이다. 승인 범위의 예산은 120분·30파일·6커밋이다. WSM과 Graphify 출력은 Git 무시 경로이며 커밋하지 않는다.
- `java-coding-standards`를 적용하고 타입을 명시하며 필요한 인터페이스·구현·테스트 주석을 작성한다. Palantir 포맷은 변경 범위에서만 적용하며 모듈 전체 `spotlessApply`는 실행하지 않는다.

## §3. 검증 계약 및 실행 전제

- 합성 테스트 전용 RSA 2048 키를 생성한다. JDK와 BC 각각에서 지원 타입 6개 모두를 독립 JCA 서명 → 제품 검증, 제품 서명 → 독립 JCA 검증으로 확인한다. 파라미터는 테스트에서 독립적으로 정의하고 제품 매핑을 재사용하거나 무작위 서명 바이트를 비교하지 않는다.
- 실제 선택된 제공자는 초기화 **후** 확인한다. JDK 25 테스트 워커 및 실제 BC 1.80 의존성을 확인한다. 독립 BC 검증에는 명시적 제공자 인스턴스를 쓰고 전역 등록하지 않는다.
- JWT·라이선스의 정상과 무해한 거부 계약을 검증한다. 누락·미지원·기대 타입 불일치 및 잘못된 키를 거부하는지 확인하고, 정확한 레거시 `PS256` 호환과 라이선스 형식 유지를 확인한다. 악용, 실자산 사용, 약한 레거시 발급물 재현은 하지 않는다.
- Gradle Wrapper 9.1.0 배포본, JDK 25 툴체인 및 BC 1.80이 로컬에 준비되어 있어야 한다. `--offline`은 Wrapper 배포본 다운로드까지 막지 않는다. 배포본이 없으면 Wrapper를 시작하지 않으며 네트워크 사용이나 환경 우회도 하지 않는다.

## §4. Stage 1 이전 기준선 및 실패 처리

- §7의 명시적 승인 후에만 제품 변경 없이 기준선을 실행한다. 대상 3개 모듈의 `compileJava`와 코어·BC 선별 테스트는 모두 종료 코드 0이어야 한다. JWT는 `compileTestJava --rerun`만 실행하며 기존 JWT 테스트 스위트나 고정 발급물을 실행하지 않는다. JWT 테스트 컴파일이 0이면 해당 기준선은 성공이다.
- [#112 Stage 1 보고서 56행](../../working/2026_11/task_m100_112_stage1.md#L56)에 과거 JWT 테스트 컴파일 실패가 기록되어 있다. 현재 기준 커밋에서는 아직 검증하지 않았다.
- 기준선의 유일한 기존 실패로 분류할 수 있는 것은 기존 JWT 테스트가 직접 참조한 BC 클래스를 `testCompileClasspath`에서 찾지 못하는 경우다. 기존 테스트 소스와 컴파일·런타임 양쪽 `dependencyInsight`를 대조한다. 이 경우에도 정확한 종료 코드와 진단을 기준선 `FAIL`로 기록하며 `PASS` 또는 Stage 테스트 근거로 쓰지 않는다. 이 처리와 Stage 2의 기존 테스트 JDK 픽스처 복구가 명시적으로 승인된 경우에만 진행할 수 있다.
- 다른 실패, 추가 실패, 원인 불명 또는 미결 설계가 있으면 중단한다. Gradle·클래스패스 우회나 대체안을 임의 적용하지 않는다. 모든 단계 명령은 종료 코드 0이어야 하고 Stage 2의 실제 JWT 테스트 통과는 필수다.

## §5. 제안 실행 명령과 증거

아래는 실행 전 승인 대상이며 실행하지 않았다. 각 `gradle` 호출 전에 동일 인수에 `--dry-run`을 추가한 호출을 먼저 수행한다. 작업 그래프에 `GenTest`, 루트 빌드, 서버·DB·네트워크 작업이나 생성 작업이 없는지 확인한 뒤에만 실제 호출한다.

```bash
core=:now-cm:now-cm-crypto
bc=:now-cm:now-cm-crypto-bc
jwt=:now-cm:now-cm-token-jwt
gradle() { ./gradlew --offline --console=plain --no-build-cache "$@"; }

# Stage 1 전 기준선
gradle "${core}:compileJava" "${bc}:compileJava" "${jwt}:compileJava"
gradle "${bc}:dependencyInsight" --configuration testRuntimeClasspath --dependency bcprov-jdk18on
gradle "${jwt}:dependencyInsight" --configuration testCompileClasspath --dependency now-cm-crypto-bc
gradle "${jwt}:dependencyInsight" --configuration testRuntimeClasspath --dependency now-cm-crypto-bc
gradle "${jwt}:compileTestJava" --rerun
gradle "${core}:test" --rerun --tests com.nowone.cm.crypto.EnumTest --tests com.nowone.cm.crypto.PasswordHashTest
gradle "${bc}:test" --rerun --tests com.nowone.cm.crypto.CryptoRuntimeSmokeTest

# Stage 1
gradle "${core}:test" --rerun --tests com.nowone.cm.crypto.EnumTest --tests com.nowone.cm.crypto.PasswordHashTest --tests com.nowone.cm.crypto.DefaultSignatureContractTest
gradle "${bc}:test" --rerun --tests com.nowone.cm.crypto.CryptoRuntimeSmokeTest --tests com.nowone.cm.crypto.BouncyCastleSignatureContractTest

# Stage 2 및 Stage 3에서 각각 실행
gradle "${core}:test" --rerun --tests com.nowone.cm.crypto.EnumTest --tests com.nowone.cm.crypto.PasswordHashTest --tests com.nowone.cm.crypto.DefaultSignatureContractTest
gradle "${bc}:test" --rerun --tests com.nowone.cm.crypto.CryptoRuntimeSmokeTest --tests com.nowone.cm.crypto.BouncyCastleSignatureContractTest --tests com.nowone.cm.crypto.LicenseSignatureCompatibilityTest
gradle "${jwt}:test" --rerun --tests com.nowone.cm.token.jwt.JwtTokenGeneratorTest

# Stage 3 추가 컴파일
gradle "${core}:compileJava" "${bc}:compileJava" "${jwt}:compileJava" \
  :now-cm:now-cm-client:compileJava :now-cm:now-cm-graphql:compileJava :now-cm:now-cm-passwd:compileJava
```

- 기준선과 단계별로 각 명령·종료 코드·로그 근거를 보관한다. 새로 생성된 대상 XML의 테스트 수를 기록하고 건너뜀·오류가 없음을 확인한다. 승인된 작업 트리·문서 해시·파일 범위와 `git diff --check`를 검증하고 단계별 보고서에 남긴다.
- Stage 1·2의 소스 변경 뒤 `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .`를 실행한다. 로컬 Git 무시 출력만 허용하고 HTML은 생성하지 않는다. 실패하면 해당 단계에서 중단하며 소스 변경이 없는 Stage 3에서는 다시 실행하지 않는다.

## §6. 강제 중단, 배포 및 롤백

다음 일곱 가지는 즉시 중단 조건이다.

1. 단계 검증 실패 또는 승인된 기준선 범위를 벗어난 실패
2. 허용 범위 밖 파일·모듈·공개 API 변경 필요
3. 미결 설계 결정 또는 승인된 호환 가정 변경
4. 시간·파일·커밋 예산 초과
5. 파괴적 조작 필요
6. 외부 시스템 작업 필요
7. 사용자 미커밋 변경과 충돌

중단 시 WSM을 `hold: BLOCKED`로 기록하고 실패 단계는 커밋하지 않는다. 마지막 성공 단계를 보존하고 파괴적 조작은 하지 않는다. 롤백은 별도 승인 뒤 단계 커밋의 역순으로만 하며, 운영에서 결함 있는 매핑을 다시 활성화하지 않는다.

배포 전 인벤토리 항목은 서명자·검증자, 제공자, 기존 타입, 키 버전 식별자, 만료 및 재발급 책임이다. 실제 발급물이나 운영 환경에 접근하지 않는다. 최종 승인, 통합·push, Issue 종료는 각각 별도 승인 대상으로 남긴다.

## §7. 승인 요청

- 이 구현계획서 v1과 §2 범위의 소스 변경을 명시적으로 승인해 달라.
- §3~5의 사전 점검·테스트 실행을 명시적으로 승인해 달라. 특히 **기존 JWT 테스트의 `testCompileClasspath` BC 클래스 해석 실패만 기준선 `FAIL`로 분류**하고, 소스와 양쪽 의존성 확인 후에 한해 Stage 2에서 기존 테스트를 JDK 생성 픽스처로 복구하는 처리를 포함한다. 단계 검증에는 이 예외가 적용되지 않는다.
- 기존 Batch 승인 범위에서 모든 단계 게이트가 충족된 경우 Stage 1~3의 로컬 단계 커밋을 각 1개씩 만드는 것을 명시적으로 승인해 달라.

위 항목은 아직 승인되지 않았다. 기존 수행계획서 v1 및 Batch Stage 1~3 승인은 유지되며 재승인을 요청하지 않는다.
