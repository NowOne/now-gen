# #219 Stage 2 결과 — GCM 쓰기·읽기 분리 및 IV 출처 보존

- 마일스톤·브랜치: `m100`, `local/task219`. 작업 시작점은 부모가 검토·커밋한 Stage 1 `a7df5fd2beb59709f59968f069c3f8d075199099`이다.
- 실행 근거: [수행계획서 v2](../../plans/2026_12/task_m100_219_v2.md) §4·§5 사전 일괄 승인 및 [구현계획서 v2](../../plans/2026_12/task_m100_219_impl_v2.md) §2~4의 Stage 2 범위. Stage 1은 지정 검증 9건 통과와 커밋 확인 후 사전 일괄 승인을 적용했다.
- 현재 상태: `STAGE_IMPLEMENTING`, Stage 2/4, `current_stage: PENDING`, `hold: NONE`. 부모 검토와 커밋 전이므로 다음 단계는 시작하지 않았다.

## 변경 사항

| 파일 | 내용 |
|---|---|
| `AbstractBaseCryptoService.java` | 공개 암복호화가 `doCrypt`에 진입하기 전에 GCM IV를 검사한다. 쓰기는 명시적 12바이트만 허용하고, 읽기는 명시적·비어 있지 않은 IV의 길이 판정을 제공자에 맡긴다. JDK의 기존 12바이트 읽기 제한과 BC의 인증된 과거 16바이트 읽기는 유지한다. |
| `CryptoParam.java` | `useIvFromKey` 옵션과 실제 키 유래 IV를 구분한다. 출처를 복사·재사용 시 유지하고 GCM 전환 시 키 유래 참조만 제거한다. 원본 배열과 명시적 IV를 덮어쓰지 않으며 새 명시적 바이트·문자열 IV를 입력할 수 있다. |
| `CryptoService.java` | GCM 쓰기의 명시적 IV 및 키별 재사용 금지, 읽기의 실제 IV 요구를 문서화했다. 공개 시그니처는 그대로다. |
| `DefaultAesGcmContractTest.java` | 누락·빈 IV, 잘못된 쓰기 길이, 기존 JDK 읽기 길이 제한, 빌더 복사·모드 변경·명시적 IV 유지를 검증한다. |
| `BouncyCastleGcmContractTest.java` | 독립 공개 AES 벡터, JDK↔BC 12바이트 IV 교차 읽기, ARIA 및 AES/ARIA 16바이트 레거시 읽기, 인증 실패와 조기 입력 거부, BC CBC 기준값을 검증한다. |

CBC·MAC 경로, BC 운영 소스, 정적 키 쓰기 및 암호문 형식은 변경하지 않았다. 공개 벡터와 합성 자료만 사용했으며 운영 데이터나 악용 재현은 사용하지 않았다.

## 검증

다음 세 명령은 동일 인수 끝에 `--dry-run`을 붙여 먼저 실행했다. 각 작업 그래프는 착수 전 기준선과 동일했고 `GenTest`·범위 밖 테스트는 없었다.

```bash
./gradlew --offline --console=plain :now-cm:now-cm-crypto:test --rerun --tests com.nowone.cm.crypto.EnumTest --tests com.nowone.cm.crypto.PasswordHashTest --tests com.nowone.cm.crypto.DefaultAesGcmContractTest
./gradlew --offline --console=plain :now-cm:now-cm-crypto-bc:test --rerun --tests com.nowone.cm.crypto.CryptoRuntimeSmokeTest --tests com.nowone.cm.crypto.LegacyClientSecretInputTest --tests com.nowone.cm.crypto.BouncyCastleGcmContractTest
./gradlew --offline --console=plain :now-cm:now-cm-client:test --rerun --tests com.nowone.cm.client.ClientSecretImportTest
GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .
```

| 범위 | dry-run / 본 실행 / 새 XML 확인 종료 코드 | 테스트 / 실패 / 오류 / 건너뜀 |
|---|---|---|
| 코어 | 0 / 0 / 0 | 13 / 0 / 0 / 0 (`EnumTest` 1, `PasswordHashTest` 3, `DefaultAesGcmContractTest` 9) |
| BC | 0 / 0 / 0 | 13 / 0 / 0 / 0 (`CryptoRuntimeSmokeTest` 2, `LegacyClientSecretInputTest` 5, `BouncyCastleGcmContractTest` 6) |
| SDK | 0 / 0 / 0 | 7 / 0 / 0 / 0 (`ClientSecretImportTest` 7) |

- Palantir Java Format 2.100.0 `Main --palantir`: Java 파일 5개 모두 종료 0, 포맷 결과와 변경 파일 일치. `spotlessApply`는 실행하지 않았다. `java-coding-standards`의 명시적 타입 및 설명 기준을 적용했다.
- Graphify: 종료 0. Git 무시 경로의 로컬 그래프·보고서와 도구 캐시만 갱신했다. HTML은 생성되지 않았다. SQL 파서 부재와 기존 일부 파일의 추출 제한 경고는 남아 있다.
- `git diff --check`, HEAD·계획서 네 파일 SHA-256·허용 파일 범위 점검: 종료 0. 기존 계획서·todo 변경에 손대지 않았다.
- 증거(정확한 인수, 종료 코드, 로그, 신규 XML 및 수치): `/private/var/folders/2_/cyts3lsd4lqbfljwvzt13z6r0000gn/T/opencode/task219-stage2.1hqcupqr`.

## 예산과 다음 게이트

Stage 2는 약 6분, Batch 착수 전 승인 기록부터 약 16분이 경과했다(120분 한도). 이번 단계의 버전 관리 대상은 Java 5개와 보고서 1개이며, Stage 1과 합쳐 코드·테스트·보고서는 고유 경로 9개다. 기존 계획·todo 다섯 경로를 포함해도 파일 한도 30개 이내다. WSM과 Graphify는 로컬 무시 경로이며 커밋 대상이 아니다. 현재 Stage 커밋은 Stage 1 한 건(6건 한도)이다.

부모 검토 후 승인 범위의 Stage 2 커밋이 다음 항목이다. Stage 3·4, 전체 빌드, 생성 테스트, 운영 검증 및 원격 작업은 수행하지 않았다.
