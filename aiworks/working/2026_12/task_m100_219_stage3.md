# #219 Stage 3 결과 — 정적 키 GCM IV 쓰기와 레거시 읽기

> **부모 검토 및 재개 결정:** CBC 문자열 쓰기에서 `StaticKey#getIValue()` 반환 배열을 지우는 변경 때문에, 저장 버퍼를 직접 반환하는 구현에 대한 정적 호환성 반례로 Stage 3을 보류했다. `2026-12-07T18:59:19+09:00` 작업지시자 메시지 `승인`으로 키·IV 사본 반환을 지원 계약으로 확정하고 소스 변경이나 Stage 3 재실행 없이 재개했다. 부모의 소스 검토에서 `DefaultStaticKey.java` 60~66행, `InputStaticKey.java` 51~57행, `PropertyStaticKey.java` 68~74행은 모두 사본을 반환하며 관리자 구성은 `PropertyStaticKey`를 사용한다. 검토한 저장소 구현에서는 그 반례가 성립하지 않는다. 인터페이스 Javadoc에 소유권이 명시돼 있지 않으므로 미확인 외부 구현이나 실제 운영 실행에 대해서는 단정하지 않는다. 현재 Java 3개는 당시 Palantir 출력과 바이트 단위로 같고, 기존 XML 42건과 계획서 네 파일 해시를 확인했다. Stage 3 커밋 확인 전까지 `current_stage: PENDING`이며 Stage 4는 미착수다.

- 마일스톤·브랜치: `m100`, `local/task219`. 부모 검토를 마친 Stage 2 커밋 `9144e0497b115f87b0e6b0c305d391496d7a1fa9`에서 시작했다.
- 실행 근거: [수행계획서 v2](../../plans/2026_12/task_m100_219_v2.md) §4·§5 사전 일괄 승인 및 [구현계획서 v2](../../plans/2026_12/task_m100_219_impl_v2.md) Stage 3. Stage 2 검증 33건 통과와 부모 커밋을 확인하고 Stage 2에 사전 일괄 승인을 적용했다.
- 현재 상태: `STAGE_IMPLEMENTING`, Stage 3/4, `current_stage: PENDING`, `hold: NONE`. 부모 검토와 커밋 전이며 Stage 4는 시작하지 않았다.

## 변경 사항

| 파일 | 내용 |
|---|---|
| `DefaultStaticKeyCryptor.java` | GCM 문자열 쓰기마다 12바이트 IV를 한 번 생성하고, 암호화 과정에서 버퍼가 정리되기 전에 IV를 인코딩한다. 성공 시 기존 `ciphertext:IV` 형식으로 사용한 IV를 반환하고 성공·실패 모두에서 소유 버퍼를 정리한다. 바이트 쓰기는 명시적 12바이트만 허용한다. |
| `DefaultStaticKeyCryptor.java` | GCM 문자열 읽기에서 필드 생략과 명시적 빈 값·디코딩 실패를 구별한다. 필드 생략 또는 레거시 바이트 읽기의 `null`에만 등록 IV를 사용한다. 명시적 IV와 인증 가능한 BC 레거시 16바이트를 그대로 읽으며 인증 실패 후 재시도하지 않는다. |
| `StaticKeyCryptor.java` | API 시그니처를 바꾸지 않고 각 문자열·바이트 메서드의 IV 계약을 설명했다. |
| `StaticKeyCryptorIvContractTest.java` | 결정적인 대역으로 생성·사용·직렬화 일치, 성공·실패 정리 및 잘못된 바이트 쓰기 거부를 검증했다. 독립 JCA 합성 자료로 JDK AES 및 BC ARIA 왕복, BC 16바이트 레거시 읽기·명시적 빈 필드 거부·인증 실패 후 재시도 금지, CBC 레거시 동작을 검증했다. |

CBC의 등록 IV 및 문자열 파싱 규칙, 포맷·사용자 지정 구분자 동작, BC 운영 소스, CRY-11은 변경하지 않았다. 실제 자산이나 악용 재현을 사용하지 않았다.

## 검증

아래 Gradle 명령은 같은 인수에 `--dry-run`을 붙여 먼저 실행했다. 각 그래프는 Stage 2의 승인된 태스크 집합과 동일했고, `GenTest` 및 범위 밖 테스트는 없었다.

```bash
./gradlew --offline --console=plain :now-cm:now-cm-crypto:test --rerun --tests com.nowone.cm.crypto.EnumTest --tests com.nowone.cm.crypto.PasswordHashTest --tests com.nowone.cm.crypto.DefaultAesGcmContractTest
./gradlew --offline --console=plain :now-cm:now-cm-crypto-bc:test --rerun --tests com.nowone.cm.crypto.CryptoRuntimeSmokeTest --tests com.nowone.cm.crypto.LegacyClientSecretInputTest --tests com.nowone.cm.crypto.BouncyCastleGcmContractTest --tests com.nowone.cm.crypto.StaticKeyCryptorIvContractTest
./gradlew --offline --console=plain :now-cm:now-cm-client:test --rerun --tests com.nowone.cm.client.ClientSecretImportTest
GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .
```

| 범위 | dry-run / 본 실행 / 새 XML 확인 종료 코드 | 테스트 / 실패 / 오류 / 건너뜀 |
|---|---|---|
| 코어 | 0 / 0 / 0 | 13 / 0 / 0 / 0 (`EnumTest` 1, `PasswordHashTest` 3, `DefaultAesGcmContractTest` 9) |
| BC | 0 / 0 / 0 | 22 / 0 / 0 / 0 (`CryptoRuntimeSmokeTest` 2, `LegacyClientSecretInputTest` 5, `BouncyCastleGcmContractTest` 6, `StaticKeyCryptorIvContractTest` 9) |
| SDK | 0 / 0 / 0 | 7 / 0 / 0 / 0 (`ClientSecretImportTest` 7) |

- Palantir Java Format 2.100.0 `Main --palantir`: Java 파일 3개 각각 종료 0, 최종 파일이 포맷 출력과 일치했다. Java 코딩 표준에 따른 명시적 타입과 설명을 적용하고 `spotlessApply`는 실행하지 않았다.
- Graphify: 종료 0. Git 무시 경로의 그래프·보고서 및 로컬 캐시만 갱신했고 HTML은 생성하지 않았다. 기존 SQL 파서 부재 및 일부 파일의 추출 제한 경고는 남아 있다.
- `git diff --check`, HEAD·계획서 네 파일 SHA-256·허용 범위 확인: 종료 0. 계획서·todo의 기존 변경을 보존했다.
- 증거(명령·종료 코드·로그·신규 XML·건수): `/private/var/folders/2_/cyts3lsd4lqbfljwvzt13z6r0000gn/T/opencode/task219-stage3.cfiiwwre`.

## 예산과 다음 게이트

Stage 3는 약 6분, Batch 실행 승인 기록부터 약 23분이 경과했다(120분 한도). 이번 단계의 버전 관리 대상은 Java 3개와 보고서 1개다. Stage 1~3 합산 고유 코드·테스트·보고서 경로 13개이며 기존 계획·todo 5개를 포함해도 30개 한도 이내다. Stage 커밋은 이전 두 건만 있다(6건 한도). WSM과 Graphify는 로컬 무시 경로이며 커밋 대상이 아니다.

다음 항목은 부모의 Stage 3 검토 및 승인 범위 로컬 커밋이다. Stage 4, 전체 빌드·생성 테스트·운영 검증, Git 쓰기·원격 작업은 수행하지 않았다.
