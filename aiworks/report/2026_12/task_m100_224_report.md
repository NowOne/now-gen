# #224 최종 결과보고서 — Spring Boot 설정값 인증 암호화

> **Stage1~4 및 최종 결과 승인 완료.** 모듈27건·Boot9건 성공, 독립 소비/메타데이터·가이드 예시 컴파일·Graphify를 확인했다. 운영 키 공급·실제 소비자 배포는 별도 작업이다.

## 1. 작업 및 승인 상태

- 공식 Issue: [GitHub NowOne/now-msa #224](https://github.com/NowOne/now-msa/issues/224), 마일스톤 `V1.0.0 (m100)`.
- 브랜치/Worktree: `local/task224`, `D:/now_works/wt/task224/now-msa`.
- 기준 HEAD: `02610cd14a31403d9f2b553656447df205721707`. 결과 HEAD: `2fa89fadf`.
- 분류: Full / HIGH, BUG_FIX·SECURITY·TEST·DOCUMENTATION·ARCHITECTURE.
- 현재 상태: `FINAL_APPROVED / hold=NONE`, stage 4, 승인된 총 단계 4.
- [수행계획 v2](../../plans/2026_12/task_m100_224_v2.md), [구현계획 v1](../../plans/2026_12/task_m100_224_impl.md), 소스·검증·Stage 로컬 커밋 4건은 사용자 승인됐다.
- 최초 승인 범위에는 온라인 다운로드가 없었다. 최초 환경 준비와 S2는 각각 별도 승인된1회로 실행했고 현재 fixture는 hard-offline guard다. 최종 결과 및 문서5개 로컬 커밋1건은 승인됐으며 통합·push·Issue 종료는 미승인이다.
- 성공·자동 승인 완료 Stage: 1~4, 단계 커밋4건. 수행계획 v2 §4 및 S1/S2 명시 승인을 근거로 진행했다.
- #224는 OPEN을 유지하며 통합된 #225/#226의 종료를 구현 완료 근거로 쓰지 않는다.

## 2. 단계별 결과

| 단계 | 결과 | 단계 커밋·보고서 |
|---|---|---|
| 1 | 출처 미입증 fixture·원문 출력 제거, 합성/독립 CBC 대조8건, 직접 BC 테스트 의존성 | `9a7f2d9c5`, [Stage1](../../working/2026_12/task_m100_224_stage1.md) |
| 2 | 신규 AuthenticatedJaspytStringEncryptor·보안 계약19건, 기존 포함27건 | `74c2572e3`, [Stage2](../../working/2026_12/task_m100_224_stage2.md) |
| 3 | Jasypt api·독립 소비·발행 메타데이터·Boot 실제 설정9건 | `afc54dc82`, [Stage3](../../working/2026_12/task_m100_224_stage3.md) |
| 4 | 기존 클래스 Javadoc·사용/운영 한계 가이드·예시2개 컴파일 | `2fa89fadf`, [Stage4](../../working/2026_12/task_m100_224_stage4.md) |

새 경로는 raw32 키의 AES/ARIA-256-GCM·IV12·tag16·엄격 HEX ciphertext:IV만 지원한다. 키 스냅샷·close·고정 무원인 CmException·형식 사전검사·무폴백을 구현했다. 원본 키/공유 서비스는 정리하지 않는다. 기존 클래스 런타임·코어/BC·루트 버전은 불변이다.

Hyper-Waterfall/Skill Router의 승인·중단 규칙, Java 규칙, TDD의 public seam/독립 기대값, verification-planning의 독립 소비/실제 Starter 검증을 적용했다. 정상 실패를 무시하는 RED/GREEN 루프는 수행하지 않았다. 작성 담당과 Orchestrator가 산출물을 대조했고 oracle은 구현/가이드의 보안 계약을 읽기 검토했다.

## 3. 최종 유효 검증·증거

정확 명령·직접 종료 코드·실행 시각·XML 해시는 각 Stage 보고서와 `build/task224/evidence/`에 있다. 아래 집계는 유효 증거를 재사용한다.

| 검증 | 결과 | 근거 |
|---|---|---|
| 모듈3클래스 누적 타깃 | exit0, 27/0/0/0 | stage3-unit-run.log, stage3-unit-xml/ |
| Starter 없는 최소 소비 compile | exit0 | stage3-consumer-run.log, TypeConsumer.class |
| file 저장소 지정3모듈 발행 | exit0 | stage3-publish.log, Worktree 내 repo/ |
| POM/module metadata | Jasypt compile 및 apiElements/runtimeElements 확인 | stage3-jasypt-pom-default.xml, stage3-jasypt-module.json |
| 실제 Boot 설정 로딩 | exit0, 9/0/0/0 | stage3-final-boot.log, stage3-boot-xml/ |
| 실제 runtime 버전 | Boot4.0.0·Spring7.0.1·Starter5.0.0 | stage3-runtime-run.log |
| 비노출 | 키/평문 표식 assertion 성공, 검사한 ciphertext 전체 문자열9건 미관측 | stage3-ciphertext-findings.txt, Boot9건 |
| 가이드 Java예시2개 compile | exit0 | stage4-guide-run.log, guide-examples/ |
| Stage별 파일 한정 Palantir·Graphify | 각 exit0, HTML 없음 | stage1~4-format/graphify 로그 |

최종 Boot XML SHA-256: `9c935867ef2e07b261d29fc2462f4789430730a572678f8880f2db9439d429a2`.

주요 성공 로그10개와 XML4개의 해시는 `build/task224/evidence/final-evidence-manifest.json`에 집계했다. 기준선/중단 실패 이력은 아래에 별도로 보존하며 성공 집계에서 숨기지 않는다.

최종 읽기 전용 독립 대조에서도 manifest14개의 존재·해시 불일치0, 모듈27/Boot9, 허용17파일·4단계 커밋·루트 버전/코어/BC 불변을 확인했다. 추가 재실행이 필요한 변경이나 보고서의 상태 모순은 발견되지 않았다.

### 중단/기준선 이력

| 명령 | 직접 종료 코드 | 근거 |
|---|---:|---|
| `./gradlew.bat --offline --console=plain -p build/task224/fixture :boot:resolveExternalVerification --dry-run` | 0 | `build/task224/evidence/preflight-dryrun.log`, 2026-12-08T22:48:26+09:00~22:48:54+09:00 |
| `./gradlew.bat --offline --console=plain -p build/task224/fixture :boot:resolveExternalVerification` | 1 | `build/task224/evidence/preflight-resolve.log`, 2026-12-08T22:49:03+09:00~22:49:07+09:00 |
| `./gradlew.bat --console=plain -p build/task224/fixture :boot:resolveExternalVerification -Ptask224OnlinePreparation=true` | 0 | `online-preparation.log`, 22:56:15~22:56:40 KST, 승인된1회 |
| 같은 fixture의 offline 재검증 dry-run / resolve | 0 / 0 | `offline-recheck-dryrun.log`, `offline-recheck-resolve.log`, 22:56:50~22:57:02 KST |
| `./gradlew.bat --offline --console=plain -I build/task224/verify.init.gradle :now-cm:now-cm-crypto-jasypt:test --tests "com.nowone.cm.crypto.jaspyt.JaspytStringEncryptorTest" --dry-run` | 0 | `baseline-dryrun.log`, 22:59:35~23:00:09 KST |
| 같은 원본 타깃의 `--rerun-tasks` | 1 | `baseline-test.log`, `baseline-test.xml`, 23:00:29~23:00:51 KST. tests2/failure1/error0/skip0, 기존 pad block corrupted만 확인 |
| 지정 테스트2개만 대상으로 Palantir dry-run / 적용 | 0 / 0 | `stage1-format-dryrun.log`, `stage1-format.log` |
| Stage1 두 FQCN 타깃 test dry-run | 0 | `stage1-test-dryrun.log` |
| `./gradlew.bat --offline --console=plain -I build/task224/verify.init.gradle :now-cm:now-cm-crypto-jasypt:test --tests "com.nowone.cm.crypto.jaspyt.JaspytStringEncryptorTest" --tests "com.nowone.cm.crypto.jaspyt.JaspytLegacyCompatibilityTest" --rerun-tasks` | 1 | `stage1-test.log`, 23:08:04~23:08:21 KST. compileTestJava에서 오류2건, 새 테스트 실행/XML 없음 |
| S1 후 동일 타깃 dry-run/실행 | 0/0 | `stage1-s1-test-dryrun.log`, `stage1-s1-test.log`, 새 XML2개 8/0/0/0 |
| `$env:GRAPHIFY_VIZ_NODE_LIMIT='0'; graphify update .` | 0 | `stage1-graphify.log`, graph.json/GRAPH_REPORT.md·HTML 부재. SQL parser/기존 syntax 경고는 Stage1 보고서에 기록 |

실패 로그의 `No cached version ... available for offline mode` 대상:

- `org.springframework.boot:spring-boot-dependencies:4.0.0`
- `com.github.ulisesbocchio:jasypt-spring-boot-starter:5.0.0`
- BOM이 해석되지 않아 버전이 정해지지 않은 `org.springframework.boot:spring-boot-starter-test`
- 같은 이유의 `org.junit.platform:junit-platform-launcher`

이는 **라이브러리 구현이나 암호화 테스트 실패가 아니라 검증 환경 미준비**다. dry-run 성공은 의존성 해석·테스트 통과의 증거가 아니다. native-access 경고는 로그에 있으나 직접 실패 원인은 위 캐시 부재다.

위 문단은 최초 preflight 실패의 원인이다. 추가 승인 뒤 해당 캐시는 준비됐으며, 그 후 원본 기준선의 복호 fixture 실패는 별개의 기존 테스트 결함이다. 기준선 XML SHA-256: `2c68927ff70039372c8bd2d701d099da32b8b4e75ba1bd318b2101c9e51ebd7c`. XML system-out/err 및 콘솔 스트림에서 원본 값은 노출하지 않았다.

## 4. 변경 범위·보장 한계·미실행

- Stage 커밋은 테스트3개 추가/기존1개 수정, 안전 클래스 추가, Gradle 공개/테스트 의존성, 기존 클래스 Javadoc, 가이드 및 Stage 보고서다. 정확 파일은 Git 이력으로 확인한다.
- 최종 문서 커밋 대상: 수행계획v1(미승인 초안 이력)/v2·구현계획v1·TODO·이 보고서. 승인 계획 해시는 불변이다.
- 전체 버전 관리 변경은 최종 문서 포함17파일로30파일 예산 이내다. 단계4커밋이며 최종 문서 승인 시 총5커밋으로6커밋 상한 이내다.
- WSM·fixture·file 저장소·로그·그래프는 Git 무시 로컬 산출물이다. com.nowone은 전용 file 저장소로만 해석하며 mavenLocal/Nexus는 사용하지 않았다.
- Graphify는 모든 Stage exit0이나 SQL17개 parser 부재·기존180개 syntax·236개 무심볼 경고가 남는다. 전체 의미/문서 추출을 보장하지 않는다.
- 소거는 어댑터 소유 배열과 접근 가능한 코어 정리 경로에 한정한다. String·캐시·제공자 내부/전체 JVM 완전 소거를 보장하지 않는다.
- 로그 비노출은 최소 Boot 컨텍스트의 관측이다. 실제 운영의 Binder 진단·Actuator·로그 설정 전체에 확대 적용하지 않는다.
- **미실행:** 전체 suite·운영 키/외부 소비자 설정 변경·운영 재암호화·키 공급/회전 시스템·원격 발행·push/merge·Issue 변경.
- 기존 평가/macOS 결과나 오래된 XML을 새 Windows 검증 결과로 사용하지 않았다.

## 5. 최초 중단의 해소 이력과 다음 단계

다음 **환경 준비 예외**는 별도 사용자 “승인”으로 허용됐고 완료했다.

1. Git 무시 fixture의 오프라인 강제를 외부 의존성 캐시 준비 태스크에 한해서만 일시적으로 완화한다.
2. Maven Central에서 승인된 Boot 4.0.0·Starter 5.0.0 및 BOM 관리 테스트 의존성과 그 전이 의존성만 받아 Gradle 캐시를 준비한다.
3. 준비가 끝나면 원래 오프라인 검증을 다시 수행하고 성공 증거를 확인한 뒤 기존 승인 범위의 변경 전 기준선·Stage 1로 재개한다.

실제 온라인 준비 명령은 위 표에 기록했다. 성공 후 임시 guard 예외를 제거해 **현재 fixture는 다시 온라인 실행을 거부한다.** 소스·운영 설정·의존성 버전·Nexus·외부 발행·전체 빌드/테스트는 준비 범위에 포함하지 않았다.

사용자가 준비를 직접 수행하는 경우에도 동일 좌표/버전 및 접근 범위를 확인하고 오프라인 재검증 전에는 Stage를 시작하지 않는다. 원래 구현계획·Batch 승인은 보존하지만 이 문서 자체가 다운로드나 재시도 승인은 아니다.

최초 환경 준비 승인은 완료됐다. 뒤의 S1/S2는 당시 추가 승인 계약과 그 해소 이력이다.

## 6. Stage1 실패 분석 및 추가 승인 S1 이력

### 확인한 실패와 근거

- `stage1-test.log:22–31`에서 `org.bouncycastle.jce.provider.BouncyCastleProvider`의 import/type 오류2건이 발생했다.
- `now-cm/now-cm-crypto-bc/build.gradle:26`은 bcprov를 implementation으로 선언한다. jasypt 테스트의 project 의존성은 BC 서비스 클래스는 보여 주지만 BC provider 타입을 컴파일 경계에 공개하지 않는다.
- 원본 baseline에서 BC 런타임은 사용 가능했다. 이번 실패는 provider를 직접 사용하는 신규 독립 JCA 테스트에 필요한 **직접 테스트 의존성 누락**이다. 제공자 전역 등록·reflection 우회·BC 모듈의 api 변경으로 해결하지 않는다.
- 같은 작성 담당이 로그와 두 Gradle 파일을 읽어 아래 수정의 범위를 확인했으며 실제 수정·재실행하지 않았다.

### 승인받을 정확한 보완

수행계획 v2 §5에 이미 포함된 `now-cm/now-cm-crypto-jasypt/build.gradle`의 dependencies에 다음 1줄만 Stage1 시점에 추가한다.

```gradle
testImplementation "org.bouncycastle:bcprov-jdk18on:${bouncycastleVersion}"
```

기존 버전 변수를 재사용한다. 생산 의존성·공개 API·루트 버전·발행 메타데이터는 변경하지 않는다. Jasypt api 변경과 Boot 테스트 분리는 원래대로 Stage3에서 수행한다.

원래 구현계획의 Stage1 파일은 테스트2개였지만 이 보완에서는 위 Gradle의 테스트 의존성1줄도 Stage1 커밋에 포함한다. 승인된 계획 본문·해시는 바꾸지 않고 이 S1과 사용자의 추가 승인 메시지를 실행 근거로 기록한다. 허용 경로 밖 파일·새 버전·외부 다운로드·운영 작업은 추가하지 않는다.

승인 후 이 보완만 적용하고 동일한 offline dry-run·정상 타깃 검증을 재수행한다. 성공 시 Graphify·리뷰·보고·Stage1 커밋을 완료한 뒤 기존 사전 승인된 Stage2~4로 진행한다. 다시 실패하면 즉시 중단한다.

S1은 사용자의 “승인”으로 실행됐고 Stage1 검증·커밋까지 완료됐다. 위 보완 계약은 현재 승인 요청이 아니라 당시 승인 범위의 보존이다.

## 7. Stage3 컴파일 캐시 부재 중단 및 보완안 S2

- 모듈 누적 테스트·지정 file 저장소 발행·Starter 없는 독립 소비 컴파일은 각각 exit0이다. 근거: `build/task224/evidence/stage3-unit-run.log`, `stage3-publish.log`, `stage3-consumer-run.log`. 각 dry-run도 exit0이다.
- Boot 타깃 dry-run은 exit0, 실제 `:boot:test --tests com.nowone.cm.crypto.jaspyt.JaspytBootPropertyLoadingTest --rerun-tasks`는 23:52:14~23:52:18 KST에 exit1이다. `stage3-boot.log`의 compileTestJava에서 중단됐으며 새 Boot 테스트 XML은 없다.
- 미캐시 좌표: `org.apiguardian:apiguardian-api:1.1.2`, `com.github.spotbugs:spotbugs-annotations:4.8.6`, `org.osgi:org.osgi.resource:1.0.0`.
- 기존 사전 준비는 runtime 속성의 외부 구성만 해석했으므로 compile classpath의 추가 전이 의존성을 포함하지 못했다. 캐시 준비 성공을 컴파일 가능성 전체로 확대 해석한 검증 설계의 누락이다. 생산 소스 오류로 단정하지 않는다.
- S2 제안: 격리 fixture에 같은 Boot4.0.0/Starter5.0.0의 **외부 전용 compile 구성**을 추가하고 기존 runtime 구성과 함께 해석한다. Maven Central 캐시 준비1회에만 offline guard를 제한적으로 완화하고 즉시 복원한 뒤 offline 사전 해석·Boot 타깃을 재검증한다.
- 허용은 fixture 보조 구성과 지정 검증 의존성의 다운로드뿐이다. 생산 버전 변경·테스트 비활성화·Nexus·운영 자료·외부 발행·push/merge·Issue 변경은 포함하지 않는다. 온라인 단계에는 소스 컴파일/테스트/발행을 실행하지 않는다.
- 성공 시 기존 예산·파일·Stage 범위 안에서 Batch Stage3~4를 재개하며, 새 실패나 예산 초과 시 다시 중단한다. 승인된 계획 본문·해시는 변경하지 않는다.

S2는 사용자의 “승인”으로 허용됐다(2026-12-09T00:15:29+09:00 확인). 지정 online1회·guard 복원·offline compile/runtime 및 Boot9건 성공을 확인해 보류를 해제했다. Stage3~4도 완료됐으며 원 Batch 예산 종료00:58 KST를 연장하지 않았다.

## 8. 최종 승인 기록

사용자는 이 최종 결과와 **최종 문서5개**(수행계획v1/v2·구현계획v1·TODO·이 보고서)의 로컬 커밋1건 승인 질문에 “승인”했다(2026-12-09T00:39:37+09:00 확인). 계획 본문/해시는 변경하지 않으며 총5커밋으로 문서를 보존한다. 실제 커밋 해시는 Git 이력과 WSM에 기록한다.

merge·push·Issue 종료·Worktree 정리는 이번 요청에 포함하지 않으며 별도 승인 전 수행하지 않는다.
