# #218 Stage 2 보고서 — JWT 보호 헤더와 라이선스 호환 계약

- GitHub `NowOne/now-msa` #218 · `V1.0.0 (m100)` · `local/task218` · Stage 1 기준 `4e1a415ed3e2a43c9cab2c2b2abcc6e7724fdc20`.
- 승인된 수행계획서 v1 §4·§5 및 구현계획서 v1에 따른 Batch Stage 2다. 지정 검증을 완료했으며 상위 세션의 대조와 Stage 2 커밋 전이다.

## 변경 파일

| 파일 | 변경 |
|---|---|
| `JwtTokenGenerator.java` | 호출자가 지정한 기대 타입과 보호 헤더 알고리즘의 일치 계약을 문서화했다. |
| `DefaultJwtTokenGenerator.java` | 지원되는 명시적 `Check.sign.signType`을 요구하고 보호 헤더 `alg`와 정확히 대조한다. 서명 검증에는 호출자 타입만 사용하며 서명 불일치의 `false`/`TOKEN_INVALID` 계약과 제공자 예외 전파를 유지한다. `getData`, 만료·클레임 검사, 키 선택은 변경하지 않았다. |
| `JwtTokenGeneratorTest.java` | JDK에서 생성한 테스트 전용 RSA 키로 기존 테스트를 재작성했다. 정상 서명·조회, 누락·미지원·불일치 타입, 잘못된 키, 만료와 제공자 오류 전파를 확인하며 BC 직접 참조와 고정 발급물을 제거했다. |
| `LicenseSignatureCompatibilityTest.java` | 독립 JCA를 사용해 기본 PS256의 기존 3분할 형식과 외부 신뢰 키 계약, 잘못된 키·프로필·형식의 거부를 확인했다. 라이선스 운영 구현은 변경하지 않았다. |

새 의존성, 실제 키·발급물, 약한 레거시 발급물 재현, 소스 생성은 없었다.

## 검증

아래 Gradle 명령 각각에 동일한 인수와 `--dry-run`을 붙여 작업 그래프를 확인한 뒤 본실행했다. 생성·서버·DB 작업은 없었다.

```bash
./gradlew --offline --console=plain --no-build-cache :now-cm:now-cm-crypto:test --rerun --tests com.nowone.cm.crypto.EnumTest --tests com.nowone.cm.crypto.PasswordHashTest --tests com.nowone.cm.crypto.DefaultSignatureContractTest
./gradlew --offline --console=plain --no-build-cache :now-cm:now-cm-crypto-bc:test --rerun --tests com.nowone.cm.crypto.CryptoRuntimeSmokeTest --tests com.nowone.cm.crypto.BouncyCastleSignatureContractTest --tests com.nowone.cm.crypto.LicenseSignatureCompatibilityTest
./gradlew --offline --console=plain --no-build-cache :now-cm:now-cm-token-jwt:test --rerun --tests com.nowone.cm.token.jwt.JwtTokenGeneratorTest
GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .
```

| 검증 | 종료 | 새 XML 결과 |
|---|---|---|
| 코어 dry-run / 실행 | `0 / 0` | `EnumTest` 1, `PasswordHashTest` 3, `DefaultSignatureContractTest` 13건 |
| BC dry-run / 실행 | `0 / 0` | `CryptoRuntimeSmokeTest` 2, `BouncyCastleSignatureContractTest` 6, `LicenseSignatureCompatibilityTest` 2건 |
| JWT dry-run / 실행 | `0 / 0` | `JwtTokenGeneratorTest` 6건. 기존 기준선 BC 컴파일 실패는 Stage 2에서 재발하지 않았다. |
| XML 검증 | `0` | 7개 XML, 총 33건, 실패·오류·건너뜀 각 0. Stage 1 회귀 계약에서 JDK 25.0.2 워커의 초기화 후 `SunRsaSign`·`BC 1.80`을 각각 6개 프로필에서 재확인했다. |
| Palantir 2.100.0 / `git diff --check` / 승인본·범위 대조 | 각 `0` | Stage 2 네 Java 파일에만 포맷 적용, 두 계획서 해시 및 Stage 1 파일 보존 |
| Graphify | `0` | Git 무시 로컬 그래프만 갱신, HTML 미생성. 기존 SQL 파서 및 일부 파일 추출 경고는 로그에 보존 |

증거 위치: `/private/var/folders/2_/cyts3lsd4lqbfljwvzt13z6r0000gn/T/opencode/task218-stage2.QQxmrI/`의 `commands.log`, `graphs.log`, `core.dry.log`, `core.log`, `bc.dry.log`, `bc.log`, `jwt.dry.log`, `jwt.log`, `palantir.log`, `graphify.log`, `TEST-*.xml` 7개. Stage 2 커밋 및 Stage 3 진입은 하지 않았다.
