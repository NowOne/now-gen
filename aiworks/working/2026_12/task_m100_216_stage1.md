# #216 Stage 1 — 휴대용 비밀 입력 검증

## 1. 작업 기준 및 승인

| 항목 | 내용 |
|---|---|
| Issue | [GitHub #216](https://github.com/NowOne/now-msa/issues/216) · V1.0.0 (`m100`) |
| 작업 위치 | `local/task216` · 최초 기준 `c89dac624` → #217 반영 기준 `43cc863c3` |
| 절차 | Full / Interactive · HIGH · Stage 1/3 |
| 승인 근거 | 수행계획 v2 승인 이후, 구현계획 v1과 Stage 1 착수 승인 요청에 작업지시자가 “승인” 회신 |
| 근거 문서 | [수행계획 v2](../../plans/2026_12/task_m100_216_v2.md), [구현계획 v1](../../plans/2026_12/task_m100_216_impl.md) |
| 상태 | **#217 반영 후 Stage 1 지정 검증 통과 · 결과 및 해당 파일의 로컬 커밋 승인 확인** |

이번 단계의 허용 범위는 공통 휴대용 입력 읽기와 해당 단위 테스트다. SDK 설정 적용·진단(Stage 2), 신규 발급과 브리지 설정, 공유 초기키 부트스트랩, CT 저장·인증, 실제 운영 시스템은 변경 범위가 아니다. 완료 승인과 커밋은 착수 승인에 포함되지 않는다.

## 2. 변경 및 영향 범위

- 정적 기준: 관리 서버의 휴대용 발급 조합은 BC와 `SecretInitKeyService` ARIA-GCM이며, SDK는 `SecretInitKeyService` ARIA-CBC를 별도로 호출한다. Stage 1 결과만으로 두 조합의 상호 운용을 주장하지 않는다.
- 보존해야 할 경계: 휴대용 발급의 출력, 확인된 임베디드/별도 IV 선택 방식, 기반 초기키 서비스의 일반 복호 계약. `InitKeyService`는 공개 확장 지점이므로 알려지지 않은 구현의 포맷을 일괄 제한하지 않는다.
- `now-cm/now-cm-crypto/src/main/java/com/nowone/cm/crypto/service/impl/DefaultPortableKeyCryptor.java`: 정확히 기본 `SecretInitKeyService`가 연결된 읽기에만 형식 검사를 적용한다. 조각 구분과 유효한 Hex 바이트 형태를 확인하고, 빈 명시적 IV·중복 IV·여분 필드를 입력과 원인 예외가 없는 `CRYPTO_ERROR`로 처리한다. 길이·문자 유형을 모든 IV에 일괄 강제하지 않는다. 발급 `encode`, 사용자 정의 구현으로의 위임, 공유 초기키 서비스는 유지했다.
- `now-cm/now-cm-crypto-bc/src/test/java/com/nowone/cm/crypto/LegacyClientSecretInputTest.java`: 합성 입력으로 관리자 조립의 GCM 왕복, 레거시 CBC 읽기 옵션, 공백 IV 호환, 오류 메시지 무노출, 사용자 정의 구현 위임을 단언하는 5개 테스트를 추가했다. 소스와 테스트의 두 경로만 변경했다.

## 3. 검증 결과

| 명령 | 종료 코드 | 근거 |
|---|---:|---|
| `./gradlew --offline --console=plain :now-cm:now-cm-crypto-bc:test --tests "com.nowone.cm.crypto.LegacyClientSecretInputTest" --dry-run` | `0` | 대상 테스트와 의존 모듈 컴파일·JAR만 포함. GenTest 없음. 선택 클래스에는 외부 HTTP·DB 호출 없음. |
| `./gradlew --offline --console=plain :now-cm:now-cm-crypto-bc:test --tests "com.nowone.cm.crypto.LegacyClientSecretInputTest"` | `1` | 제품·테스트 컴파일 성공. JUnit 5개 중 0개 통과, 5개 실패, 0개 스킵. 모두 `org/slf4j/LoggerFactory` 초기화 오류로 **테스트 본문에는 도달하지 못함**. |
| `./gradlew --offline --console=plain :now-cm:now-cm-crypto-bc:dependencyInsight --dependency slf4j-api --configuration testRuntimeClasspath` | `0` | 조회 성공; 테스트 런타임에서 `slf4j-api` 일치 없음. |
| `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .` | `0` | 작업 워크트리의 무시 경로에 `graph.json`, `GRAPH_REPORT.md` 생성 확인. HTML 없음. 일부 Gradle·SQL 추출 경고는 코드 테스트와 별개다. |
| `git diff --check` | `0` | 추적 변경에서 공백 오류 없음. 신규 테스트 및 허용 파일은 별도로 대조했다. |

JUnit 근거: `now-cm/now-cm-crypto-bc/build/test-results/test/TEST-com.nowone.cm.crypto.LegacyClientSecretInputTest.xml`. 5건의 예외 유형과 `LoggerFactory` 누락을 확인했고, XML의 표준 출력·표준 오류는 비어 있었다. 실행 로그는 세션의 승인된 임시 경로에 `task216-stage1-dry.XlMOlITp`, `task216-stage1-test.lp7U3Pll`, `task216-stage1-graphify.w7Hk42`로 보존했다.

적용 기준은 Hyper-Waterfall·Skill Router의 Stage 1 승인 범위, Java Coding Standards, Verification Planning이다. #217과 같은 런타임 의존성 문제에 대해 #216 의존성 설정을 우회 변경하지 않았다. Stage 2 SDK 테스트와 전역 테스트는 실행하지 않았다.

### 정식 의존성 반영 후 재검증

작업지시자의 승인에 따라 `git merge --ff-only local/devel`을 실행해 `c89dac624`에서 `43cc863c3`으로 기준을 갱신했다(종료 `0`). 같은 날짜의 todo는 기존 #216 사본을 보관한 뒤 #216과 #217 항목을 합쳤다. 사전·사후 해시를 대조해 #216의 기존 Java 두 파일과 계획 문서가 바뀌지 않았음을 확인했다. `build.gradle`은 통합된 기준 그대로이며 별도의 로컬 덮어쓰기는 없다.

| 명령 | 종료 코드 | 결과 |
|---|---:|---|
| `./gradlew --offline --console=plain :now-cm:now-cm-crypto-bc:test --rerun --tests 'com.nowone.cm.crypto.LegacyClientSecretInputTest' --dry-run` | `0` | 정확한 대상 테스트 태스크만 포함, 생성·게시 태스크 없음 |
| `./gradlew --offline --console=plain :now-cm:now-cm-crypto-bc:dependencyInsight --dependency slf4j-api --configuration testRuntimeClasspath` | `0` | 기본 모듈의 API가 전이되어 BC 규칙에서 `2.0.20`으로 해석 |
| `./gradlew --offline --console=plain :now-cm:now-cm-crypto-bc:test --rerun --tests 'com.nowone.cm.crypto.LegacyClientSecretInputTest'` | `0` | **5개 새로 실행·통과, 실패·오류·스킵 0개**. 표준 출력 없음, 표준 오류에는 SLF4J NOP 안내만 있음. |
| `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .` | `0` | 새 기준에서 그래프·보고서 갱신, HTML 없음 |

JUnit XML 시각은 `2026-12-07T06:11:46.062Z`다. 근거는 같은 JUnit XML 경로와 승인된 임시 디렉터리의 `task216-stage1-formal.whibY4/`, `task216-formal-graphify.18poio`에 있다. 임시 반영 시험이 아닌, 정식 fast-forward 이후 새로 실행한 결과다.

## 4. 남은 위험 및 승인

- 지정된 합성 케이스에서 지원 입력 호환, 구조적 오류 거부 및 예외 데이터 비노출을 확인했다. 형식상 정상으로 보이는 모든 손상·잘림을 검출한다고 주장하지 않으며, SDK 조합 간 호환과 설정·로그 경계는 이 단계에서 확인하지 않았다.
- 2026-12-07 작업지시자가 Stage 1 결과와 Java 두 파일·보고서의 로컬 커밋을 승인했다. Stage 2 진입은 이 승인에 포함되지 않는다.
