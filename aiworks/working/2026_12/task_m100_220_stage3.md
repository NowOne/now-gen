# #220 Stage 3 보고서 — 가이드 및 지정 결합 회귀

- Issue: GitHub NowOne/now-msa #220 · `V1.0.0 (m100)` · `local/task220` · Full / HIGH.
- 기준 HEAD: Stage 2 `eb0626e7fd5e67871f71484c72cf57898dfd8d85`(13:14:22 KST). Batch 승인 출처는 수행계획서 v1 §4의 사용자 “batch 모드 승인”, 구현계획 “승인” 및 Stage 2 복구·재개 “승인”이다. Stage 2 최초 증거 수집 실패와 승인된 복구 이력은 [Stage 2 보고서](task_m100_220_stage2.md)에 보존했다.
- 현재 `STAGE_IMPLEMENTING` 3/3, `hold: NONE`, `current_stage: PENDING`. 부모의 검토·Stage 3 커밋 대기이며 최종 결과 승인과 통합은 별도다.
- Hyper-Waterfall과 Skill Router로 승인·범위를, verification-planning으로 지정 모듈 검사와 증거 경로를 확인했다. Java를 수정하지 않았으므로 Stage 3에서 Java 포맷이나 Graphify 갱신을 재실행하지 않았다.

## 변경

- `docs/manual/security/crypto-verification.md`: #220 절만 추가했다. 단일 IV와 기존 HEX 형식, 세 제공자 프로필의 새 쓰기·읽기 인스턴스, 독립 JCA 및 합성 기존 형식의 인증 결과를 설명한다. 기존 #216·#219 절을 보존했다.
- `aiworks/working/2026_12/task_m100_220_stage3.md`: 지정 회귀와 범위 증거를 기록했다.

## 실행 명령 및 결과

구현계획서 v1 §4의 정확한 명령을 D→E→C 순서로 실행했다. 각 명령에 먼저 `--dry-run`을 추가해 대상 외 테스트 태스크·GenTest가 없음을 확인했다.

```bash
# D: 코어
./gradlew --offline --console=plain :now-cm:now-cm-crypto:test --rerun --tests com.nowone.cm.crypto.EnumTest --tests com.nowone.cm.crypto.PasswordHashTest --tests com.nowone.cm.crypto.DefaultAesGcmContractTest --tests com.nowone.cm.crypto.InputSecretInitKeyServiceIvContractTest
# E: BC
./gradlew --offline --console=plain :now-cm:now-cm-crypto-bc:test --rerun --tests com.nowone.cm.crypto.CryptoRuntimeSmokeTest --tests com.nowone.cm.crypto.LegacyClientSecretInputTest --tests com.nowone.cm.crypto.BouncyCastleGcmContractTest --tests com.nowone.cm.crypto.StaticKeyCryptorIvContractTest --tests com.nowone.cm.crypto.InputSecretInitKeyServiceGcmProviderTest
# C: SDK
./gradlew --offline --console=plain :now-cm:now-cm-client:test --rerun --tests com.nowone.cm.client.ClientSecretImportTest
```

증거 경로: `/private/var/folders/2_/cyts3lsd4lqbfljwvzt13z6r0000gn/T/opencode/task220-stage3.v7hj6dO8`. 모든 ID의 정확한 실행은 `<ID>.command`, 시작·종료 시각은 `<ID>.start`·`<ID>.end`, 직접 종료 코드와 전체 출력은 `<ID>.exit`·`<ID>.log`에 있다. 수집은 승인된 Stage 2 수집기의 동일 바이트 사본을 새 증거 디렉터리에서 `python3 -I`로 실행했다.

| ID | 2026-12-08 KST 시작–종료 | 직접 종료 | 결과 |
|---|---|---:|---|
| D-dry | 13:15:40–13:15:41 | 0 | 코어 테스트만 |
| D | 13:15:54–13:15:56 | 0 | 코어 4클래스 |
| D-collection | 13:15:56–13:15:56 | 0 | 신규 16건 |
| E-dry | 13:16:02–13:16:03 | 0 | BC 테스트만 |
| E | 13:16:13–13:16:16 | 0 | BC 5클래스 |
| E-collection | 13:16:16–13:16:16 | 0 | 신규 25건 |
| C-dry | 13:16:21–13:16:22 | 0 | SDK 테스트만 |
| C | 13:16:29–13:16:30 | 0 | SDK 1클래스 |
| C-collection | 13:16:30–13:16:30 | 0 | 신규 7건 |

각 실행 직후 정확한 클래스 집합과 시작 마커 이후 수정 시각을 확인했고, 다음 모듈 실행 전에 `<ID>-xml/`에 복사하여 원본·복사본 시간 및 SHA-256 일치를 검증했다. `<ID>.xml-summary`에 클래스별 건수·실패·오류·건너뜀·해시·mtime이 있다.

| 요약 | SHA-256 |
|---|---|
| `D.xml-summary` | `7ae4e6d8d29b42ec76cc800ce26db4938cfec0477e66eafbd564666147b04e8e` |
| `E.xml-summary` | `0c62db5e8fc4109696e8c356a043b27883e451905c39e0338e7b8a00eb6ba58c` |
| `C.xml-summary` | `15a4994a6433273420e8395db0915f08018a4ab119ca9d74eecbb9abc6769fd8` |

최종 결합 회귀는 **10클래스 48건, 실패·오류·건너뜀 0**이다. 기존 기준선 42건과 신규 Stage 1 3건·Stage 2 3건으로 구성되며, 이전 단계 결과를 중복 합산하지 않았다. 기존 JDK 네이티브 접근 제한 및 Gradle 10 예정 비호환 경고와 E의 OpenJDK 클래스 공유 경고는 전체 로그에 보존했다.

## 범위·예산·인계

- 소스·테스트가 실행된 Stage 2 HEAD와 동일하며 승인 계획 두 개, todo 및 기존 결과 초안은 변경하지 않았다. `git diff --check`와 미추적 문서 공백 검사, Stage별 경로 대조를 수행했다. Stage 3 위임 경로는 위 두 문서뿐이며, 기존 문서 초안과 무시된 WSM은 Stage 커밋 대상이 아니다.
- Graphify 파일 목록 3,324개와 `graph.json`·`GRAPH_REPORT.md` SHA-256이 Stage 2 스냅샷과 일치했다. Graphify HTML은 없었다. 문서 전용 단계이므로 Graphify·Palantir 재실행은 하지 않았다.
- Batch 착수 11:21:57 KST, 13:16:41 범위 대조 시 114분 44초. 누적 Stage 경로 7개, 기존 초안과 WSM까지 12개, 현재 커밋 2개다. 상한 120분·30파일·6커밋과 마감 13:21:57 KST를 유지한다.
- 운영 레코드·배포·복구, 동일 인스턴스 다중 salt 캐시, 비 GCM 옵션, 전체 테스트·생성 테스트는 검증하지 않았다. 부모가 증거와 범위를 검토하고 두 Stage 3 문서만 커밋한 뒤 별도 최종 결과 절차로 넘어간다.
