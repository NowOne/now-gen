# #218 Stage 1 보고서 — 공통 서명 프로필과 JDK·BC 동등성

- GitHub `NowOne/now-msa` #218 · `V1.0.0 (m100)` · `local/task218` · 기준 `4d686144a`.
- 승인된 수행·구현계획서 v1에 따른 Batch Stage 1이다. 지정 검증을 완료했으며, 상위 세션의 최종 대조 및 단계 커밋 전이다.

## 변경 범위

| 파일 | 변경 |
|---|---|
| `AbstractCryptoService.java` | 지원 타입 6개의 JCA 알고리즘을 명시하고 그 외 타입에 대한 기본 매핑을 제거했다. |
| `AbstractBaseCryptoService.java` | 키 조회 전에 타입을 검증하고, 서명·검증과 두 제공자가 사용하는 공통 PSS 파라미터를 적용한다. |
| `CryptoService.java` | 공개 서명·검증의 지원 프로필 및 거부 계약을 문서화했다. |
| `DefaultCryptoService.java` | JDK 기본 제공자 경로에서 공통 서명 객체 생성을 사용한다. |
| `BouncyCastleCryptoService.java` | 기존 BC 헬퍼에 공통 PSS 설정을 적용한다. 제공자의 등록 상태·우선순위 정책은 변경하지 않았다. |
| `DefaultSignatureContractTest.java`, `BouncyCastleSignatureContractTest.java` | 합성 RSA 2048 픽스처와 제품에서 독립된 JCA 설정으로 6개 프로필의 양방향 계약, 제품 초기화 후 제공자, PSS 실제 파라미터를 검증한다. JDK 테스트는 미지원 타입 조기 거부도 확인한다. |

`CryptoEnum.SignType`과 공개 메서드 시그니처, 별도 `Mac`, JWT·라이선스 및 Stage 2 파일은 변경하지 않았다. 실제 키·발급물 및 약한 레거시 서명은 사용하거나 재현하지 않았다.

## 검증 결과

각 명령은 동일 인수에 `--dry-run`을 추가해 먼저 실행했다. 두 작업 그래프 모두 지정 모듈과 필요한 컴파일·테스트 의존성 안에 있었으며 생성·서버·DB 작업은 없었다.

```bash
./gradlew --offline --console=plain --no-build-cache :now-cm:now-cm-crypto:test --rerun --tests com.nowone.cm.crypto.EnumTest --tests com.nowone.cm.crypto.PasswordHashTest --tests com.nowone.cm.crypto.DefaultSignatureContractTest
./gradlew --offline --console=plain --no-build-cache :now-cm:now-cm-crypto-bc:test --rerun --tests com.nowone.cm.crypto.CryptoRuntimeSmokeTest --tests com.nowone.cm.crypto.BouncyCastleSignatureContractTest
GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .
```

| 검증 | 종료 | 결과 |
|---|---|---|
| 코어 dry-run / 실행 | `0 / 0` | `EnumTest` 1, `PasswordHashTest` 3, `DefaultSignatureContractTest` 13건 |
| BC dry-run / 실행 | `0 / 0` | `CryptoRuntimeSmokeTest` 2, `BouncyCastleSignatureContractTest` 6건 |
| 새 XML 5개 | `0` | 총 25건, 실패·오류·건너뜀 각 0. JDK 25.0.2 테스트 워커에서 실제 초기화 후 각 프로필의 `SunRsaSign` 및 `BC 1.80` 확인 |
| Palantir 2.100.0 | 파일별 `0` | 수정된 Java 범위와 신규 테스트만 포맷. `java-coding-standards` 적용 |
| Graphify | `0` | 로컬 Git 무시 그래프 갱신, HTML 미생성. SQL 파서 미설치 및 일부 파일 추출 경고는 로그에 보존 |
| `git diff --check` 및 해시·경로 대조 | `0` | 두 계획서 해시 그대로, Stage 1 범위 외 코드 변경 없음. 기존 todo 변경과 두 계획서는 이번 변경에 포함하지 않음 |

로컬 증거: `/private/var/folders/2_/cyts3lsd4lqbfljwvzt13z6r0000gn/T/opencode/task218-stage1.2LypsX/`의 `commands.log`, `graphs.log`, `core.dry.log`, `core.log`, `bc.dry.log`, `bc.log`, `palantir.log`, `graphify.log`, `TEST-*.xml` 5개.

필수 아키텍처·소스 생성 매뉴얼과 용어집 지도, Java 코딩 표준을 확인했다. 정식 `now-cm/GLOSSARY.md`, `now-inter/GLOSSARY.md`는 없었다. 스키마 변경이나 소스 생성은 없고, JWT 기준선의 기존 실패는 Stage 1 검증으로 재실행하지 않았다. Stage 2 및 Git 쓰기는 수행하지 않았다.
