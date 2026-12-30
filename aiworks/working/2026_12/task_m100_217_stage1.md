# #217 Stage 1 — 공통 암호 모듈의 SLF4J 런타임 계약

| 항목 | 내용 |
|---|---|
| Issue | [GitHub #217](https://github.com/NowOne/now-msa/issues/217) · V1.0.0 (`m100`) |
| 작업 위치 | `local/task217` · 기준 `bd2a744295b954f1c9b0316012c7e6d7db946cfc` |
| 절차 | Full / Interactive · HIGH · Stage 1/3 |
| 승인 근거 | 작업지시자가 구현계획 v1 및 Stage 1 착수 승인 요청에 “승인” 회신 |
| 근거 문서 | [수행계획 v1](../../plans/2026_12/task_m100_217.md), [구현계획 v1](../../plans/2026_12/task_m100_217_impl.md) |
| 상태 | **Stage 1 지정 검증 통과 · 결과 및 해당 파일의 로컬 커밋 승인 확인** |

## 1. 변경 범위

기본 모듈의 SLF4J API 범위와 신규 격리 스모크 테스트만 Stage 1에 포함한다. 기존 AES·PBKDF2 단언은 Stage 2 대상이다. 루트 로깅 정책, 로깅 구현체, 운영 설정, #216의 워크트리는 범위 밖이다.

- `now-cm/now-cm-crypto/build.gradle:26`: 기존 `slf4j-api` 선언 한 줄만 `compileOnly`에서 `implementation`으로 변경했다. 선언 버전과 로깅 구현체는 바꾸지 않았다.
- `now-cm/now-cm-crypto-bc/src/test/java/com/nowone/cm/crypto/CryptoRuntimeSmokeTest.java`: 기본 JDK·BC 구현을 공개 초기화 경로로 실행해, 생성한 임시 바이트 배열의 길이만 단언한다. 배열 값은 출력하지 않고 마지막에 소거하며, 외부 I/O나 운영 설정을 사용하지 않는다.

## 2. 검증 결과

다음 명령은 모두 종료 코드 `0`이다.

```bash
./gradlew --offline --console=plain :now-cm:now-cm-crypto-bc:spotlessJavaApply "-PspotlessIdeHook=$PWD/now-cm/now-cm-crypto-bc/src/test/java/com/nowone/cm/crypto/CryptoRuntimeSmokeTest.java" --dry-run
./gradlew --offline --console=plain :now-cm:now-cm-crypto-bc:spotlessJava "-PspotlessIdeHook=$PWD/now-cm/now-cm-crypto-bc/src/test/java/com/nowone/cm/crypto/CryptoRuntimeSmokeTest.java"
./gradlew --offline --console=plain :now-cm:now-cm-crypto-bc:test --tests 'com.nowone.cm.crypto.CryptoRuntimeSmokeTest' --dry-run
./gradlew --offline --console=plain :now-cm:now-cm-crypto-bc:test --tests 'com.nowone.cm.crypto.CryptoRuntimeSmokeTest'
./gradlew --offline --console=plain :now-cm:now-cm-crypto:dependencyInsight --dependency slf4j-api --configuration runtimeClasspath
./gradlew --offline --console=plain :now-cm:now-cm-crypto:dependencyInsight --dependency slf4j-api --configuration testRuntimeClasspath
./gradlew --offline --console=plain :now-cm:now-cm-crypto-bc:dependencyInsight --dependency slf4j-api --configuration testRuntimeClasspath
./gradlew --offline --console=plain :now-cm:now-cm-crypto:generatePomFileForMavenJavaPublication :now-cm:now-cm-crypto:generateMetadataFileForMavenJavaPublication --dry-run
./gradlew --offline --console=plain :now-cm:now-cm-crypto:generatePomFileForMavenJavaPublication :now-cm:now-cm-crypto:generateMetadataFileForMavenJavaPublication
GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .
git diff --check
```

| 확인 대상 | 결과·근거 |
|---|---|
| 대상 스모크 | JDK·BC **2건 통과, 실패·오류·스킵 0건**. 작업 그래프에 GenTest와 다른 테스트 태스크가 없다. 표준 출력은 비어 있고 표준 오류에는 SLF4J 제공자 미설치로 NOP가 사용된다는 안내만 있다. |
| 클래스패스 | 기본 제품·테스트 런타임 `2.0.18`. BC 테스트 런타임에 기본 모듈 의존성이 전이됐으며, BC의 기존 Gradle 규칙에 따라 `2.0.20`으로 해석됐다. 선언 버전 변경은 없다. |
| 배포 메타데이터 | 로컬 POM에는 `slf4j-api`가 `runtime`, Gradle 메타데이터에는 `runtimeElements`에만 포함됨을 확인했다. 별도 로깅 구현체 추가 없음. 실제 publish는 하지 않았다. |
| 포맷·정적 범위 | 신규 Java 단일 파일 `IS CLEAN`, 승인된 두 파일만 변경, 공백 오류 없음. `spotlessJavaApply`는 dry-run만 했다. |
| Graphify | 작업 워크트리에서 그래프와 보고서가 생성됐고 HTML은 없다. 일부 SQL 파서 누락·Gradle 부분 추출 경고는 실행 테스트와 별개다. |

- JUnit XML: `now-cm/now-cm-crypto-bc/build/test-results/test/TEST-com.nowone.cm.crypto.CryptoRuntimeSmokeTest.xml`.
- 메타데이터: `now-cm/now-cm-crypto/build/publications/mavenJava/pom-default.xml`, `now-cm/now-cm-crypto/build/publications/mavenJava/module.json`.
- 로그는 승인된 임시 디렉터리의 `task217-stage1.nEbKQt/`와 `task217-stage1-graphify.Us61Nt`에 보존했다.
- 적용 근거: Hyper-Waterfall, Skill Router, Java Coding Standards, Verification Planning. 기존 AES/PBKDF2 테스트, 전역 빌드·테스트, 운영 DB·HTTP, 외부 게시, #216 테스트는 실행하지 않았다.

## 3. 다음 승인

2026-12-07 작업지시자가 Stage 1 결과 및 로컬 커밋을 승인했다. 이 승인은 Stage 2 착수나 #216 작업공간 반영을 포함하지 않는다. Stage 2는 기존 AES/PBKDF2 테스트의 단언 보강만 진행할 예정이며, 별도 착수 승인 전에는 변경하지 않는다.
