# #218 Stage 3 보고서 — 결합 회귀 검증과 배포·롤백 제약

- GitHub `NowOne/now-msa` #218 · `V1.0.0 (m100)` · `local/task218` · Stage 2 기준 `0425d25846dea95664bf4c66b6b1d8bf27d96a63`.
- 작업지시자 메시지 `수행계획서 v1과 Stage 1~3을 Batch 모드로 승인` (확인 `2026-12-07T16:26:51+09:00`)에 따라 수행계획서 v1 §4·§5의 Stage 3 범위를 적용했다. Stage 2의 범위·계획 해시·새 XML 33건 및 커밋을 상위 세션이 대조한 뒤 진입했다.
- 수행계획서 v1 SHA-256 `49186e1e976458800cff5518de57156c7fa3a1006cd84f4198358acf6736851e`, 구현계획서 v1 SHA-256 `4e4284c1bcefaef98322043fb5ebd5f84d219cd5cf8cdfeb4a5c7170f47f9a85`. 두 문서는 변경하지 않았다.

## 결합 검토

- 기준 `4d686144a` 대비 커밋 `4e1a415ed3e2a43c9cab2c2b2abcc6e7724fdc20` 및 `0425d25846dea95664bf4c66b6b1d8bf27d96a63`의 변경 13개는 수행계획서 §5의 Stage 1·2 허용 경로 안이다. Stage 3의 저장소 변경은 이 보고서뿐이며 WSM은 Git 무시 경로다. `git diff --check 4d686144a HEAD` 및 `git diff --check`는 종료 `0`이다.
- 공통 서명 구현은 RSA SHA-2 6개 프로필만 사용한다. PSS의 메시지 해시와 MGF1 해시, 솔트, 트레일러가 명시되어 있다. 미지정·미지원 타입에 대한 SHA-1 기본 매핑을 제거했고, 공개 시그니처·enum·`Mac`과 제공자 등록 정책은 유지한다.
- JWT 서명 검증은 보호 헤더 `alg`와 명시적 기대 타입의 일치를 요구하고 호출자 타입만 사용한다. `getData`, 기존 클레임·만료 및 키 선택은 유지하며 제공자 오류를 삼키지 않는다. 라이선스 구현·3분할 형식·외부 신뢰 키·기본 PS256은 그대로다. 운영 환경에서의 호환성을 이 검증으로 단정하지 않는다.

## 검증 결과

각 명령은 동일 인수에 `--dry-run`을 추가해 그래프를 먼저 확인했다. 그래프는 지정 검증과 의존 모듈의 필요한 컴파일·리소스·패키징 작업으로 제한되었다.

```bash
./gradlew --offline --console=plain --no-build-cache :now-cm:now-cm-crypto:test --rerun --tests com.nowone.cm.crypto.EnumTest --tests com.nowone.cm.crypto.PasswordHashTest --tests com.nowone.cm.crypto.DefaultSignatureContractTest
./gradlew --offline --console=plain --no-build-cache :now-cm:now-cm-crypto-bc:test --rerun --tests com.nowone.cm.crypto.CryptoRuntimeSmokeTest --tests com.nowone.cm.crypto.BouncyCastleSignatureContractTest --tests com.nowone.cm.crypto.LicenseSignatureCompatibilityTest
./gradlew --offline --console=plain --no-build-cache :now-cm:now-cm-token-jwt:test --rerun --tests com.nowone.cm.token.jwt.JwtTokenGeneratorTest
./gradlew --offline --console=plain --no-build-cache :now-cm:now-cm-crypto:compileJava :now-cm:now-cm-crypto-bc:compileJava :now-cm:now-cm-token-jwt:compileJava :now-cm:now-cm-client:compileJava :now-cm:now-cm-graphql:compileJava :now-cm:now-cm-passwd:compileJava
```

| 검증 | dry-run / 실행 | 결과 |
|---|---|---|
| 코어 | `0 / 0` | `EnumTest` 1, `PasswordHashTest` 3, `DefaultSignatureContractTest` 13건 |
| BC | `0 / 0` | `CryptoRuntimeSmokeTest` 2, `BouncyCastleSignatureContractTest` 6, `LicenseSignatureCompatibilityTest` 2건 |
| JWT | `0 / 0` | `JwtTokenGeneratorTest` 6건. 기존 기준선 컴파일 실패는 재발하지 않았다. |
| 6개 모듈 `compileJava` | `0 / 0` | `crypto`·`crypto-bc`·`token-jwt`는 `UP-TO-DATE`, `client`·`graphql`·`passwd`는 실제 컴파일. 의존성 포함 9개 중 3개 실행, 6개 `UP-TO-DATE`. |

새 XML 7개에서 총 33건(코어 17, BC 10, JWT 6), 실패·오류·건너뜀 각 0을 확인했다. JDK 25.0.2 워커로 `SunRsaSign` 및 `BC 1.80`의 각 6개 프로필을 초기화 후 재확인했다. 증거는 `/private/var/folders/2_/cyts3lsd4lqbfljwvzt13z6r0000gn/T/opencode/task218-stage3.XSyb9F/`의 `commands.log`, `graphs.log`, `core`·`bc`·`jwt`·`compile` 각각의 `.dry.log`와 `.log`, `TEST-*.xml` 7개다.

문서 전용 단계이므로 Graphify를 갱신하지 않았다. 전체 테스트, 소스 생성, 서버·DB·네트워크 검증, 운영 키·발급물, 릴리즈는 실행 범위 밖이다.

## 배포 인벤토리와 롤백 한계

- 배포 전 담당자가 서명자·검증자, 실제 제공자, 기존 서명 타입, 키 버전 식별자, 만료와 재발급 책임을 확인해야 한다. 이번 단계에서는 현황 자료나 운영 자산에 접근하지 않았으므로 확인 완료를 주장하지 않는다. 지원 프로필이 실제 서명과 정확히 일치하는 기존 발급물만 유지하며, 미지원·오표기 또는 기대 타입 미설정 클라이언트는 배포 전에 이관·재발급·설정이 필요하다.
- 장애 시 배포를 중단하고 호환성 가정과 발급 현황을 확인한다. 코드 롤백은 별도 승인 후 실제 생성된 단계 커밋을 역순으로 되돌리는 범위로만 다룬다. 운영에서 결함 있는 매핑을 다시 활성화하거나 미지원 발급물 예외를 추가하는 복구는 허용하지 않는다. 이번 단계에서 운영 배포·재발급·롤백을 수행하지 않았다.
- Stage 3 커밋과 최종 확인은 상위 세션 소관이다. Stage 3 커밋 확인 전에는 최종 보고서를 작성하지 않는다. 최종 승인, 통합·push, Issue 종료는 별도 승인 대상이다.
