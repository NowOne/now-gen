# #59 구현 전 테스트 기준선 측정

## 1. 확정 결과 및 측정 범위

- 상태: **측정 종료, 기준선 증거 확보 완료**. 지정 Gradle 실행은 **exit 1 / BUILD FAILED**로 종료했다. 타임아웃·중단·실패 수정은 없었다.
- 실행 전후 추적 파일의 `git diff --name-only`는 비어 있었다. 이 lane은 소스·Gradle 설정·Git 상태를 변경하지 않았다.
- 지정 7개 모듈에서 실제 실행된 테스트는 **295개, 통과 287개, failures 8개, errors 0개, skipped 0개**다.
- #58에서 보고한 **parser-default 6개 + chunker-default 1개 + processing 1개**가 실패 이름과 원인까지 재현되었다. `now-ncf-chunker` 자체의 실패가 아니다.
- `now-ncf-chunker`와 `now-flm-service-default`는 **NO-SOURCE**다. 테스트 성공으로 취급하지 않는다. 특히 FLM은 운영 소스 컴파일은 완료했지만 테스트 소스 자체가 없어 동작 검증 기준선을 확보할 수 없다.
- 이 문서는 구현 전 기준선만 소유한다. 구현 후 신규 테스트·실패 증감·최종 delta 비교는 부모 작업자의 책임이다.

## 2. 환경 및 사전 설정 확인

| 항목 | 확인 결과 |
|---|---|
| 작업 디렉터리 | `D:\now_works\now-msa` |
| 브랜치 | `local/task59` |
| HEAD | `d4c1e08ff9a83794bd795068f0097e78c2e470d2` |
| OS / 셸 | Windows 11 10.0 amd64 / PowerShell 7.4.20 |
| Java | OpenJDK Temurin `25.0.3+9-LTS`, 64-bit |
| JAVA_HOME / Gradle Daemon JVM | `D:\project\java\jdk25` |
| Gradle | Wrapper `9.1.0`, Launcher JVM 25.0.3 |
| 측정 시작 | `2026-10-01T22:35:06.1374742+09:00` |
| 측정 종료 | `2026-10-01T22:39:36.3069193+09:00` |
| Gradle 표시 소요 시간 | `4m 29s` |
| timeout | `1,800,000 ms` (30분), 시간 초과 없이 종료 |

읽은 지침·근거: `AGENTS.md`, `docs/manual/architecture.md`, `docs/architecture/webui.md`, `docs/manual/parser-chunker-developer-manual.md`, `aiworks/report/task_m100_58_report.md`, `aiworks/working/task_m100_58_stage3.md`~`stage6.md`의 관련 검증 기록. `docs/db/*` 파일 검색 결과는 없었다.

Gradle 설정 근거:

- `gradle/wrapper/gradle-wrapper.properties:3`: `gradle-9.1.0-bin.zip`.
- `build.gradle:81-85`: Java toolchain 25.
- `build.gradle:103-119`: 모든 Test에 UTF-8 시스템 속성 및 `useJUnitPlatform()` 적용. `:109`의 `//enabled = false`는 **주석**이므로 테스트 비활성화 설정이 아니다. Mockito/Byte Buddy 에이전트 자동 주입 설정이 있다.
- `gradle.properties`: JVM UTF-8 설정. 활성 `org.gradle.java.home` 강제 설정은 없다. 저장소 자격증명은 이 문서에 복사하지 않았다.
- `settings.gradle:175-188,207-216`: 대상 FLM/NCF 모듈 포함 확인.
- 대상 NCF 및 FLM 모듈 `build.gradle`에서 별도 테스트 disable 설정은 발견되지 않았다.
- `now-flm/now-flm-service-default/build.gradle:38`은 processing에 `api` 의존한다. 이번 실행에서 NCF 테스트 실패에도 `--continue`로 FLM 컴파일과 `test NO-SOURCE`까지 도달했다.

## 3. 실행 명령과 종료 상태

모든 터미널 명령은 위 작업 디렉터리에서 실행했다. Git 명령은 읽기 전용 조회뿐이다.

| 실행 명령/진단 | exit / 상태 | 증거 및 비고 |
|---|---|---|
| `java -version` | 0 (별도 재확인에서 명시적으로 캡처) | Temurin 25.0.3 출력. 최초 조회도 동일 출력 |
| `git status --short` | 0 | 최초에는 `?? aiworks/todos/todo_20261001.md`만 존재 |
| `git branch --show-current` | 0 | `local/task59` |
| `.\gradlew.bat --version` | 0 | Gradle 9.1.0 / JVM 25.0.3 / Windows 11 |
| `git rev-parse HEAD` | 0 | 위 HEAD |
| `Test-Path -LiteralPath "D:\now_works\now-msa\build"` | True | 로그 저장 부모 디렉터리 존재 확인 |
| `Test-Path -LiteralPath "D:\now_works\now-msa\aiworks\tech"` | True | 허용 문서 부모 디렉터리 존재 확인 |
| 아래 지정 7모듈 Gradle 명령 | **1** | `BUILD FAILED`, 3개 test task 실패, 64 actionable tasks: 63 executed / 1 up-to-date |
| Python XML 집계 (`python -c ...`) | 1 | cp949 표준 출력에서 U+FFFD를 출력하지 못한 `UnicodeEncodeError`. 테스트 실행 실패와 별개인 증거 출력 도구 문제 |
| 동일 XML 집계 UTF-8 재실행 (`python -X utf8 -c ...`) | **0** | 40개 XML을 파싱하여 모듈별 합계·suite timestamp·정확한 failure 및 cause 출력 완료 |
| `$PSVersionTable.PSVersion`, `$env:JAVA_HOME` 조회 | 정상 | 7.4.20 / 위 JAVA_HOME |
| processing `docs\test.docx` 경로 `Test-Path` | False | `D:\now_works\now-msa\now-ncf\now-ncf-processing\docs\test.docx` 없음 |
| parser-default `docs\test.docx` 경로 `Test-Path` | True | `D:\now_works\now-msa\now-ncf\now-ncf-parser-default\docs\test.docx` 존재 |
| FLM `src\test` 경로 `Test-Path` | False | `D:\now_works\now-msa\now-flm\now-flm-service-default\src\test` 없음; 전용 glob 결과도 없음 |
| 실행 후 `git status --short` | 0 | 다른 lane의 계획서 신규 파일 증가, 아래 범위 기록 참조 |
| 실행 후 `git diff --name-only` | 0 / 출력 없음 | 추적 소스·설정·graph 파일 변경 없음 |

실제로 실행한 테스트 명령:

```powershell
.\gradlew.bat :now-ncf:now-ncf-cmm:test :now-ncf:now-ncf-parser:test :now-ncf:now-ncf-parser-default:test :now-ncf:now-ncf-chunker:test :now-ncf:now-ncf-chunker-default:test :now-ncf:now-ncf-processing:test :now-flm:now-flm-service-default:test --continue --console=plain
```

위 명령의 stdout/stderr를 `2>&1 | Tee-Object -FilePath "D:\now_works\now-msa\build\task_m100_59_baseline.log"`로 저장했다. 파이프라인 직후 `$LASTEXITCODE`를 보존하고 `exit $code`로 셸에도 실패 코드를 전달했다. 시작/종료 시각 및 `BASELINE_EXIT=1`은 터미널 출력에서 캡처했으며 로그 파일에는 Gradle 출력이 들어 있다. 별도 clean, rerun, build, format, fix, 테스트 필터 실행은 하지 않았다.

## 4. XML 기반 모듈별 집계

| 모듈 | Gradle test 상태 | XML 수 | tests | failures | errors | skipped | 통과 |
|---|---|---:|---:|---:|---:|---:|---:|
| now-ncf-cmm | 실행 완료 | 1 | 11 | 0 | 0 | 0 | 11 |
| now-ncf-parser | 실행 완료 | 8 | 92 | 0 | 0 | 0 | 92 |
| now-ncf-parser-default | FAILED | 16 | 108 | 6 | 0 | 0 | 102 |
| now-ncf-chunker | NO-SOURCE | 0 | 0* | 0* | 0* | 0* | 미실행 |
| now-ncf-chunker-default | FAILED | 11 | 71 | 1 | 0 | 0 | 70 |
| now-ncf-processing | FAILED | 4 | 13 | 1 | 0 | 0 | 12 |
| now-flm-service-default | NO-SOURCE | 0 | 0* | 0* | 0* | 0* | 미실행 |
| **실행 XML 합계** | **3개 test task 실패** | **40** | **295** | **8** | **0** | **0** | **287** |

`*`: XML이 없으므로 빈 집합 집계값 0이며, XML에 기록된 테스트 성공 또는 skip 수가 아니다. Gradle의 `NO-SOURCE`와 JUnit XML의 `skipped`는 구별한다. 대상 test task에 `SKIPPED`나 `UP-TO-DATE`는 없었다. 일부 `testClasses UP-TO-DATE`는 테스트 실행 성공의 의미가 아니다.

실행 전 NCF `TEST-*.xml` 검색 결과는 없었고 FLM build 디렉터리도 없었다. 실행 후 40개 suite timestamp는 아래 실행 시간대에 생성되었다. 따라서 이전 XML을 현재 결과로 재사용하지 않았다.

| 모듈 | XML suite timestamp 범위 (UTC) | XML 디렉터리 | HTML 보고서 |
|---|---|---|---|
| cmm | `13:35:49.681Z` | `now-ncf/now-ncf-cmm/build/test-results/test/` | `now-ncf/now-ncf-cmm/build/reports/tests/test/index.html` |
| parser | `13:36:04.125Z`~`13:36:05.185Z` | `now-ncf/now-ncf-parser/build/test-results/test/` | `now-ncf/now-ncf-parser/build/reports/tests/test/index.html` |
| parser-default | `13:36:27.359Z`~`13:37:59.170Z` | `now-ncf/now-ncf-parser-default/build/test-results/test/` | `now-ncf/now-ncf-parser-default/build/reports/tests/test/index.html` |
| chunker-default | `13:38:08.722Z`~`13:38:09.325Z` | `now-ncf/now-ncf-chunker-default/build/test-results/test/` | `now-ncf/now-ncf-chunker-default/build/reports/tests/test/index.html` |
| processing | `13:38:16.777Z`~`13:38:18.905Z` | `now-ncf/now-ncf-processing/build/test-results/test/` | `now-ncf/now-ncf-processing/build/reports/tests/test/index.html` |

모든 suite 날짜는 `2026-10-01`이다. 표의 경로는 저장소 루트 기준이다. 전체 콘솔 로그는 `build/task_m100_59_baseline.log`, Gradle 문제 보고서는 `build/reports/problems/problems-report.html`이다.

## 5. 정확한 실패 식별자·원인 및 #58 대조

### 5.1 Parser-default: 기존 6건 재현

| 클래스 / 메서드 | XML testcase 이름 | 이번 실패 이유 / 위치 | #58 대조 |
|---|---|---|---|
| `com.nowone.ncf.parser.docx.DocxDocumentParserTest.parsesMixedDocumentPreservingOrder()` | 문단·표가 교차하는 문서는 원본 body 순서대로 블록이 생성된다 | `AssertionFailedError`: 기대 셀 `[표1-1, 표1-2]`, 실제 `[표2-1, 표2-2]`. `DocxDocumentParserTest.java:157` (호출 `:154`) | 기존 표 셀 기대값 불일치 재현 |
| `com.nowone.ncf.parser.docx.DocxDocumentParserTest.parsesRealFixtureDocx()` | 모듈 docs/test.docx 실제 Word 파일을 파싱한다 | `AssertionError`: `Expected size: 9 but was: 10`. `DocxDocumentParserTest.java:391` | 기존 Block 수 기대값 불일치 재현. 파일 부재 실패가 아님 |
| `com.nowone.ncf.parser.docx.DocxDocumentParserTest.parsesMetadata()` | Core/Custom 메타데이터를 공통 모델로 변환한다 | `AssertionFailedError`: 기대 `2026-01-02T03:04:05Z`, 실제 `1767323045000L`. `DocxDocumentParserTest.java:77` | 기존 Instant / epoch-millis 타입·값 표현 불일치 재현 |
| `com.nowone.ncf.parser.golden.PdfGoldenCorpusTest.aiSecurityGuidebookPreservesSemanticBlocks()` | AI 보안 가이드북 9페이지를 의미 Block으로 분리한다 | `AssertionError`: pageNo=9, type=HEADING, textContains=`AI시스템 구성요소 및 정의` 기대 Block 목록이 비어 있음. `PdfGoldenCorpusTest.java:94`, `GoldenDocumentAssert.java:68` | 기존 Heading 기대값 누락 재현 |
| `com.nowone.ncf.parser.golden.PdfGoldenCorpusTest.aiSecurityGuidebookPassesSemanticQualityGate()` | AI 보안 가이드북의 Heading/List Quality Gate를 통과한다 | `AssertionError`: precision 실제 `0.8333333333333334`, 기준 `>=1.0`. TOTAL TP=5 FP=1 FN=1, recall/F1=0.8333. HEADING expected=3 actual=2, LIST expected=3 actual=4. `PdfGoldenCorpusTest.java:104`, `GoldenQualityGate.java:54` | 기존 품질 기준 미달 재현 |
| `com.nowone.ncf.parser.pdf.PdfTextNormalizerTest.restoresBrokenTocLeader()` | `restoresBrokenTocLeader()` | `AssertionFailedError`: 기대 `제3절 ... 상용 AI서비스 활용 56`, 실제 `제3절  ������������  상용 AI서비스 활용 56`. `PdfTextNormalizerTest.java:14` | 기존 목차 점선 정규화 불일치 재현. U+FFFD는 XML 자체의 실제값에 포함됨 |

실패 XML (전체 stack/message는 이 파일에 보존):

- `now-ncf/now-ncf-parser-default/build/test-results/test/TEST-com.nowone.ncf.parser.docx.DocxDocumentParserTest.xml` — tests 26 / failures 3.
- `now-ncf/now-ncf-parser-default/build/test-results/test/TEST-com.nowone.ncf.parser.golden.PdfGoldenCorpusTest.xml` — tests 7 / failures 2.
- `now-ncf/now-ncf-parser-default/build/test-results/test/TEST-com.nowone.ncf.parser.pdf.PdfTextNormalizerTest.xml` — tests 5 / failures 1.

### 5.2 Chunker-default: 기존 1건 재현

- 정확한 식별자: `com.nowone.ai.chunk.ParentChildSyncStreamingEquivalenceTest.chunkerNameAndVersionMatchSynchronous()`.
- XML testcase 이름: `chunkerNameAndVersionMatchSynchronous()`.
- `org.opentest4j.AssertionFailedError`: 기대 `"ParentChildDocumentChunker"`, 실제 `"ParentChildStreamingChunker"`.
- 위치: `ParentChildSyncStreamingEquivalenceTest.java:140`.
- XML: `now-ncf/now-ncf-chunker-default/build/test-results/test/TEST-com.nowone.ai.chunk.ParentChildSyncStreamingEquivalenceTest.xml` — tests 5 / failures 1.
- #58의 기존 SPI name 불일치와 일치한다. 이번 실패 증거는 name assertion이며 본문·refs·parentIndex 불일치로 확대 해석하지 않는다.

### 5.3 Processing: 기존 환경 의존 fixture 1건 재현

- 정확한 식별자: `com.nowone.ncf.processing.DefaultDocumentProcessingServiceTest.processAsyncWithWhenComplete()`.
- XML testcase 이름: `processAsyncWithWhenComplete()`.
- 예외 체인: `java.util.concurrent.ExecutionException` → `java.io.UncheckedIOException: Failed to get document size: docs\test.docx` → **`java.nio.file.NoSuchFileException: docs\test.docx`**.
- 위치: `DefaultDocumentProcessingServiceTest.java:166`; 원인 `PathResource.java:54`. 테스트의 상대경로 구성은 같은 소스 `:215`의 `Path.of("docs/test.docx")`다.
- processing 모듈의 `docs/test.docx`는 실제로 없다. parser-default 모듈의 동명 fixture는 존재하지만 이를 복사하거나 작업 디렉터리를 바꾸지 않았다.
- XML: `now-ncf/now-ncf-processing/build/test-results/test/TEST-com.nowone.ncf.processing.DefaultDocumentProcessingServiceTest.xml` — tests 4 / failures 1. 런타임 예외도 Gradle XML에서는 **failure**로 기록되었으므로 errors를 1로 재분류하지 않는다.
- #58 stage6의 상대경로 fixture 환경 의존 실패와 일치한다. `ParseBlockChunkHierarchyIntegrationTest`는 3/3, `StreamingProcessingCoordinatorTest`는 3/3, `StreamingRechunkCoordinatorTest`는 3/3 통과했다.

## 6. FLM 및 환경 blocker 분리

| 항목 | 판정 | 영향 |
|---|---|---|
| FLM 운영 소스 `compileJava` | 완료 | 이번 환경에서 FLM 컴파일 blocker는 관찰되지 않음 |
| FLM `compileTestJava`, `processTestResources`, `test` | 모두 NO-SOURCE | 테스트 소스·리소스·XML이 없어 FLM 테스트 검증 자체의 기준선 공백. 0건 통과로 수락하지 않음 |
| processing 상대경로 fixture | 실제 실패 blocker | 위 `NoSuchFileException` 1건. 구현 회귀와 분리 |
| JDK / Wrapper / 의존성 해결 | 실행 가능 | JDK 버전·Wrapper 다운로드·의존성 해결로 테스트가 차단된 정황 없음 |
| Gradle native access 경고 | 비차단 경고 | `System::load` 경고, 실행은 계속됨 |
| Gradle deprecation 경고 | 비차단 경고 | Gradle 10 호환성 경고. 이 lane에서 별도 진단/수정하지 않음 |
| DOCX 테스트 deprecated API 컴파일 note | 비차단 경고 | `DocxBlockHierarchyTest` 관련 note, 테스트 실행은 계속됨 |
| 콘솔 한국어 표시 깨짐 | 증거 표시 한계 | 실패명은 UTF-8 XML에서 복구하여 기록. 테스트를 재실행하지 않음 |
| Python cp949 집계 출력 실패 | 진단 도구 blocker, 해소 | `-X utf8`로 XML 출력 재실행 성공. 소스·테스트에는 영향 없음 |

## 7. 쓰기 범위 및 동시 작업 관찰

- 이 lane이 작성한 문서는 **`aiworks/tech/task_m100_59_baseline.md` 하나**다. 추가 출력은 Gradle build artifacts와 `build/task_m100_59_baseline.log`에 한정했다.
- 실행 전부터 있던 `aiworks/todos/todo_20261001.md`는 수정하지 않았다.
- 실행 후 다른 lane의 `aiworks/plans/task_m100_59.md`, `aiworks/plans/task_m100_59_impl.md` 신규 파일이 관찰되었다. 충돌·삭제·되돌리기를 하지 않았다.
- 실행 후 조회에서 추적 소스·Gradle 설정·graph 파일의 변경은 관찰되지 않았다. Git commit/stage/checkout/reset, formatter, 실패 fix, 다른 문서 편집은 하지 않았다.
- 소스를 변경하지 않았고 graph 쓰기는 허용 범위 밖이므로 `graphify update .`는 실행하지 않았다.
- 추가 테스트 실행 없이 이 측정 결과를 구현 전 비교 기준으로 인계한다. 후속 Gradle 실행은 XML/HTML 경로를 덮어쓸 수 있으므로 최종 비교 시 이 문서의 수치·실패 식별자·로그를 기준으로 사용한다.
