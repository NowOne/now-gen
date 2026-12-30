# 구현계획서 v1 — #217 SLF4J 런타임 의존성과 암호 단위 테스트 복구

| 항목 | 내용 |
|---|---|
| 공식 작업 | [GitHub #217](https://github.com/NowOne/now-msa/issues/217) · V1.0.0 (`m100`) · `local/task217` |
| 기준 | `bd2a744295b954f1c9b0316012c7e6d7db946cfc` · [수행계획 v1](task_m100_217.md) 승인 확인(2026-12-07) |
| 절차 | Full / Interactive · HIGH · 3개 Stage 제안 |
| 상태 | **구현계획 v1 승인 대기. 소스·빌드 설정 수정, Stage 1 착수, 커밋은 미승인.** |

## 1. 구현 방침과 범위

- 기본 `now-cm-crypto`의 `build.gradle:26`에서 기존 `${slf4jVersion}`의 `slf4j-api` 선언 한 줄을 `compileOnly`에서 `implementation`으로 바꾼다. 루트 공통 의존성은 그대로 둔다. `CryptoService`의 공개 타입은 SLF4J를 노출하지 않으므로 `api`나 로깅 구현체를 추가할 이유가 없다.
- 계약은 **독립 런타임에서 `LoggerFactory`를 로딩할 수 있고, 기본 모듈을 가져오는 BC 소비자에게 API가 전이되는 것**이다. 앱에 로깅 구현체가 없다는 진단과 SLF4J API 자체의 클래스 로딩 실패를 구분한다.
- 획득 실패나 제공자 문제를 숨기기 위해 테스트 런타임 전용으로만 추가하거나 별도 클래스패스로 우회하지 않는다. 프로젝트가 관리하는 Gradle/Maven 런타임 메타데이터를 확인하되 원격/Maven Local publish는 하지 않는다.
- AES-GCM 알고리즘 매핑·IV(#219), #146의 기존 BC 테스트 일괄 복구, #216 입력 로직, 루트 공통 로깅 정책, 의존성 버전 교체, DB·운영·외부 서비스는 범위 밖이다. #216의 기존 워크트리를 편집하거나 그 테스트를 복사하지 않는다.

## 2. Stage 및 수락 조건

| Stage | 작업 | 통과 조건 |
|---|---|---|
| 1. 모듈 런타임 계약 복구 | 기본 모듈의 Gradle 선언을 조정하고, BC 소비자 쪽에 독립 초기화 테스트 `CryptoRuntimeSmokeTest`를 추가한다. 테스트는 신규 로그 구현체나 외부 서비스 없이 기본 JDK 및 BC 구현을 초기화하고 메모리 범위의 정상 출력을 확인한다. | 기본 모듈의 제품/테스트 런타임 및 BC 테스트 런타임에 API가 확인된다. 지정 스모크 테스트 본문이 실제로 통과한다. 로컬 생성 POM/메타데이터에서 API는 런타임 의존성이며 새 로깅 구현체는 추가되지 않는다. |
| 2. 단위 테스트 단언 및 비노출 | **기존** `EnumTest`의 AES 타입·모드·패딩을 단언한다. **기존** `PasswordHashTest`에 공개 문서의 PBKDF2-HMAC-SHA256 벡터 또는 독립 검증된 고정 합성 벡터, 동일 입력 결과 일치 및 다른 비밀번호 결과 불일치 단언을 넣는다. 기존 단순 출력은 제거한다. | AES 테스트는 열거형 계약을 검증하며 GCM 동작 검증으로 확대하지 않는다. PBKDF2의 출력이 기대값과 일치하고 오답은 불일치한다. 단위 테스트 실행 로그와 실패 메시지에 입력·키·파생 결과를 출력하지 않는다. |
| 3. 최종 회귀 및 안내 | 두 기본 테스트 클래스와 BC 스모크의 검증 근거를 최종 변경 상태에서 정리한다. 로컬 런타임·스모크 테스트 실행 방법 및 #216 재개 조건을 문서화한다. | 정확한 명령·종료 코드·실행 건수·스킵 및 XML 근거가 있다. #216의 정식 해결분 반영과 해당 지정 테스트 재실행은 별도 승인된 후속으로 남긴다. |

기존 `hashPassword` 기본 알고리즘·키 길이·반복 정책은 변경하지 않는다. 공개 벡터가 다른 출력 길이를 지정하면 벡터 검사는 길이를 명시하는 `hashPBKDF2`에 적용하고, `hashPassword`는 고수준 기본 매핑을 별도로 단언한다. 낮은 반복 횟수는 **해당 테스트 입력**으로만 제한한다. 비교 실패에는 원문이나 바이트 배열 전체 대신 조건만 보여 주는 메시지를 쓴다.

각 단계 보고서는 `aiworks/working/2026_12/task_m100_217_stage{N}.md`에 기록한다. 단계 승인과 커밋은 별도 근거를 확인한다. 구현계획 승인이 다음 단계·최종 통합·Issue 종료 승인을 대신하지 않는다.

## 3. 허용 파일 제안

| 파일 | 범위 |
|---|---|
| `now-cm/now-cm-crypto/build.gradle` | Stage 1: SLF4J API 의존성 범위만 조정 |
| `now-cm/now-cm-crypto-bc/src/test/java/com/nowone/cm/crypto/CryptoRuntimeSmokeTest.java` | Stage 1: 신규 단독 스모크. 운영 설정·실제 키·DB·HTTP 없음 |
| `now-cm/now-cm-crypto/src/test/java/com/nowone/cm/crypto/EnumTest.java` | Stage 2: AES 열거형 계약 단언 |
| `now-cm/now-cm-crypto/src/test/java/com/nowone/cm/crypto/PasswordHashTest.java` | Stage 2: 합성 고정 벡터, 일치/불일치 및 기본 정책 검증 |
| `docs/manual/security/crypto-verification.md` | Stage 3: 기본/BC 런타임 계약과 안전한 실행 명령 |
| `aiworks/todos/2026_12/todo_20261207.md`, `aiworks/working/2026_12/task_m100_217_stage{N}.md`, `aiworks/report/2026_12/task_m100_217_report.md`, `.scratch/workflow/state/task_github_217.md` | 절차 기록 |

추가 파일·루트 Gradle·다른 테스트 스위트의 변경이 필요하면 영향과 이유를 먼저 보고하고 재승인받는다. Java 작성에는 명시적 타입, 합성 데이터 정리, 테스트 주석, 저장소의 Palantir 포맷 규칙을 적용한다. 전체 자동 재포맷은 하지 않는다.

## 4. 검증과 복구 계획

예정 실행은 **오프라인이며 대상만** 선택한다. 업무 테스트 명령은 먼저 같은 인자에 `--dry-run`을 붙여 생성과 무관함을 확인한다. 신규 스모크는 생성된 이후 정확한 클래스 이름으로만 실행한다.

```bash
./gradlew --offline --console=plain :now-cm:now-cm-crypto:dependencyInsight --dependency slf4j-api --configuration runtimeClasspath
./gradlew --offline --console=plain :now-cm:now-cm-crypto:dependencyInsight --dependency slf4j-api --configuration testRuntimeClasspath
./gradlew --offline --console=plain :now-cm:now-cm-crypto-bc:dependencyInsight --dependency slf4j-api --configuration testRuntimeClasspath
./gradlew --offline --console=plain :now-cm:now-cm-crypto:generatePomFileForMavenJavaPublication :now-cm:now-cm-crypto:generateMetadataFileForMavenJavaPublication
./gradlew --offline --console=plain :now-cm:now-cm-crypto-bc:test --tests "com.nowone.cm.crypto.CryptoRuntimeSmokeTest"
./gradlew --offline --console=plain :now-cm:now-cm-crypto:test --tests "com.nowone.cm.crypto.EnumTest" --tests "com.nowone.cm.crypto.PasswordHashTest"
```

- 라이브러리 측 검증 담당은 `build/publications/mavenJava/` 아래 생성된 POM의 `runtime` 범위와 Gradle 메타데이터의 `runtimeElements` 포함·`apiElements` 미포함을 확인한다. 단위 테스트 담당은 두 기존 클래스의 결과와 출력 범위를 검증한다. 최종 상태에서는 오케스트레이터가 변경·정확한 명령·종료 코드·XML을 확인하고 재검증할 부분만 실행한다.
- 이전 `dependencyInsight`의 종료 0(미포함)과 이후 종료 0(정상 선언)은 다르게 기록한다. 테스트 검색만 성공한 상태나 `UP-TO-DATE`를 최초 실실행 증거로 사용하지 않는다. Graphify는 소스 변경이 승인·수행된 후 HTML 없이 갱신한다.
- 런타임 버전 충돌이나 다른 로깅 구현체가 유입되면 전이 경로를 확인하고 선언 범위를 재검토한다. 기존 런타임 제공을 망가뜨리거나 관련 테스트가 실패하면 Stage를 보류한다. 데이터 이관이 없으므로 롤백은 국소 선언·테스트 변경 단위로 검토하되, 별도 승인 없이 커밋이나 브랜치를 조작하지 않는다.
- 이번 구현계획 문서 작성에서는 소스·설정 수정, 빌드·테스트, Graphify 갱신, 커밋·통합을 하지 않았다.
