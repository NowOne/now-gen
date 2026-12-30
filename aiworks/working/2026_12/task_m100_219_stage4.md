# #219 Stage 4 결과 — 암호 런타임 가이드와 지정 회귀

- 마일스톤·브랜치: `m100`, `local/task219`. Stage 3 부모 커밋 `b8433847c8af67b4cc3627f9852091ce2c329e1f`, 트리 `a1593f48218212592f95c911eee0aa7a36ca4a31`에서 시작했다.
- 실행 근거: [수행계획서 v2](../../plans/2026_12/task_m100_219_v2.md) §4·§5 사전 일괄 승인 및 [구현계획서 v2](../../plans/2026_12/task_m100_219_impl_v2.md) Stage 4. Stage 3에서 사본 반환 구현을 지원한다는 명시적 재개 승인, 부모 검토, 저장된 Java 3개 바이트 및 테스트 XML 8개 42건, 커밋을 확인한 뒤 Stage 3에 사전 일괄 승인을 적용했다.
- 현재 상태: `STAGE_IMPLEMENTING`, Stage 4/4, `current_stage: PENDING`, `hold: NONE`. 부모 검토 및 Stage 4 커밋 전이다.

## 변경 및 범위 검토

[암호 런타임 검증 가이드](../../../docs/manual/security/crypto-verification.md)에 기본 JDK AES-GCM, 명시적 12바이트 쓰기와 정적 키 문자열의 IV 수명, 인증된 BC 레거시 16바이트와 정적 키 IV 필드 생략 읽기, 직접 읽기의 암묵적 키 유래 IV 배제, 기존 CBC 유지 및 배포 보류 조건을 정리했다. #216 관리자 BC ARIA-GCM과 SDK ARIA-CBC의 경계, 16바이트 직렬화 재료와 실제 12바이트 GCM IV의 차이, 사본 반환 `StaticKey` 지원 범위와 미확인 외부 구현에 대한 주의도 명시했다.

기준 `3c66aa319556e65f7d74975ce93a1af0c6eba209`에서 Stage 3 커밋까지의 변경 경로 13개를 수행계획서 v2 §5의 Stage 1~3 허용 경로와 대조했다. 모두 일치했다. Stage 4는 검증 가이드와 이 보고서만 추가 변경했다. 소스, 계획서·todo 및 기존 중단 결과보고서 초안은 변경하지 않았다.

## 검증

아래 세 명령에 각각 동일 인수와 `--dry-run`을 사용해 먼저 확인했다. 이전에 검토한 Stage 3 그래프와 동일했다(코어 11개, BC 19개, SDK 31개 태스크). 생성 테스트나 범위 밖 테스트 태스크는 없었다.

```bash
./gradlew --offline --console=plain :now-cm:now-cm-crypto:test --rerun --tests com.nowone.cm.crypto.EnumTest --tests com.nowone.cm.crypto.PasswordHashTest --tests com.nowone.cm.crypto.DefaultAesGcmContractTest
./gradlew --offline --console=plain :now-cm:now-cm-crypto-bc:test --rerun --tests com.nowone.cm.crypto.CryptoRuntimeSmokeTest --tests com.nowone.cm.crypto.LegacyClientSecretInputTest --tests com.nowone.cm.crypto.BouncyCastleGcmContractTest --tests com.nowone.cm.crypto.StaticKeyCryptorIvContractTest
./gradlew --offline --console=plain :now-cm:now-cm-client:test --rerun --tests com.nowone.cm.client.ClientSecretImportTest
```

| 범위 | dry-run / 본 실행 / 신규 XML 확인 종료 코드 | 신규 XML / 테스트 / 실패 / 오류 / 건너뜀 |
|---|---|---|
| 코어 | 0 / 0 / 0 | 3 / 13 / 0 / 0 / 0 (`EnumTest` 1, `PasswordHashTest` 3, `DefaultAesGcmContractTest` 9) |
| BC | 0 / 0 / 0 | 4 / 22 / 0 / 0 / 0 (`CryptoRuntimeSmokeTest` 2, `LegacyClientSecretInputTest` 5, `BouncyCastleGcmContractTest` 6, `StaticKeyCryptorIvContractTest` 9) |
| SDK | 0 / 0 / 0 | 1 / 7 / 0 / 0 / 0 (`ClientSecretImportTest` 7) |
| 합계 | 모든 해당 명령 0 | 8 / 42 / 0 / 0 / 0 |

`git diff --check` 및 읽기 전용 통합 범위 검토도 종료 0이었다. 정확한 명령·종료 코드·Gradle 로그·새 XML·범위 대조: `/private/var/folders/2_/cyts3lsd4lqbfljwvzt13z6r0000gn/T/opencode/task219-stage4.o1gwjkbf`.

문서만 수정했으므로 Graphify 및 Palantir는 실행하지 않았다. 전체 빌드, 생성 테스트, 운영 데이터·설정, 배포 검증은 범위 밖이다. 검증 결과는 운영 환경이나 #216의 서로 다른 모드 간 상호 운용성에 대한 주장이 아니다.

## 예산과 다음 게이트

Stage 4는 약 2분, Batch 실행 승인 기록부터 약 39분이 경과했다(120분 한도). 이번 Stage 버전 관리 대상은 문서 2개이며 Stage 1~4 고유 변경 경로는 합계 15개다. 기존 계획·todo·중단 초안 6개를 포함해도 파일 한도 30개 이내다. Stage 커밋은 이전 3건뿐이다(6건 한도). 로컬 WSM과 증거는 커밋 대상이 아니다.

다음 항목은 부모의 Stage 4 검토 및 승인 범위의 Stage 커밋이다. 최종 결과 승인·최종 보고서 수정 및 커밋, 통합·push·Issue 종료는 이 단계가 수행한 작업이 아니다.
