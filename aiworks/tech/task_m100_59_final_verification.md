# #59 최종 affected build·기준선 delta·graph 갱신 검증

## 1. 범위와 최종 결과

- 작성일: 2026-10-02. 작업 위치: `D:\now_works\now-msa`. 사용자 전달 브랜치: `local/task59`.
- 단계 4 및 단계 5 pipeline 증거의 상위 reconcile 이후, 지정된 최종 7모듈 build와 기준선 비교 및 AST graph 갱신만 수행했다.
- **지정 build: exit 1 / BUILD FAILED**. 실패 task는 parser-default/chunker-default/processing의 `test` 3개이며, JUnit 실패는 **8개**다. 현재 #59 기준선 문서의 동일 실패 식별자·원인과 일치한다. **신규 테스트 실패 0, 컴파일 task 실패 0, Spotless check 실패 0**.
- 최종 유효 XML: **59suite, tests 554 / 통과 546 / failures 8 / errors 0 / skipped 0**. 이 중 이번 build에서 실제 재실행한 테스트는 **285개(통과 277 / 실패 8)**이며, **269개 성공 결과는 Gradle UP-TO-DATE로 이전 유효 실행을 재사용**했다. 554개를 모두 이번에 새로 실행했다고 쓰지 않는다.
- 기준선 295개(통과 287 / 실패 8) 대비 **+259개 테스트, 통과 +259, 실패 증감 0**이다. 신규 실패는 발견되지 않았지만 기존 실패가 남으므로 전체 build 성공 또는 전체 테스트 통과라고 판정하지 않는다.
- `graphify update .`: **exit 0**, AST-only 갱신 완료. **22,203 nodes / 39,554 edges / 2,096 communities**. 현재 now-ncf 소스와 신규 FLM codec/pipeline 테스트의 source_file 노드를 확인했다.
- 이 lane은 source/test/build.gradle을 수정하지 않았다. CLI 갱신 전후 **2,407개 Java/Gradle 파일의 SHA-256 변화 0**이다. Git mutation/commit/push/merge/issue close 및 formatter apply는 실행하지 않았다.
- **최종 수락·최종 보고서 소유자는 상위 담당자**다. 이 문서는 실행 증거만 제공한다.

참조: [현재 #59 기준선](task_m100_59_baseline.md), [codec](task_m100_59_codec.md), [pipeline](task_m100_59_pipeline.md), [chunker](task_m100_59_chunker.md), `aiworks/plans/task_m100_59_impl.md` 단계 5 및 repository AGENTS/매뉴얼/DB 규칙. 과거 #58 보고를 현재 실행 증거로 대체하지 않았다.

## 2. 실제 실행 명령·exit·로그

실행 전 `Test-Path -LiteralPath "D:\now_works\now-msa\build"` 및 `Test-Path -LiteralPath "D:\now_works\now-msa\aiworks\tech"`는 모두 True였다.

### 2.1 지정 affected build

```powershell
.\gradlew.bat :now-ncf:now-ncf-cmm:build :now-ncf:now-ncf-parser:build :now-ncf:now-ncf-parser-default:build :now-ncf:now-ncf-chunker:build :now-ncf:now-ncf-chunker-default:build :now-ncf:now-ncf-processing:build :now-flm:now-flm-service-default:build --continue --console=plain
```

- timeout 1,800,000ms, 시간 초과 없이 **1m 49s / exit 1**로 종료했다. 88 actionable tasks: 26 executed / 62 up-to-date.
- 출력은 `2>&1 | Tee-Object -FilePath "D:\now_works\now-msa\build\task_m100_59_final_build.log"`로 저장했다. `$LASTEXITCODE`를 즉시 보존하고 `FINAL_BUILD_EXIT=1` 출력 후 `exit $code`로 전달했다.
- `--continue`로 세 실패 task 이후에도 남은 모듈 assemble/format check/FLM build까지 진행했다. 추가 `clean`, global apply, source fix 또는 테스트 기대값 완화는 하지 않았다.

### 2.2 진단·graph·읽기 전용 Git

| 실제 명령 | exit / 결과 |
|---|---|
| `git status --short && git diff --check` | exit 0. 작업 시작 상태 확인, whitespace error 없음. 기존 CRLF 전환 경고만 관찰 |
| `graphify update --help` | 설치된 CLI가 `--help`를 path로 해석하여 `error: path not found: --help`. 초기 진단 후 같은 명령의 exit를 명시 캡처한 재확인에서 **exit 1**. 갱신 성공으로 취급하지 않음 |
| `python -X utf8 "build/task_m100_59_final_diagnostics.py" results` | **exit 0**. 지정 7모듈 XML 및 build task 상태 집계. stdout은 `build/task_m100_59_final_xml.log`, 구조화 결과는 `build/task_m100_59_final_xml.json` |
| `python -X utf8 "build/task_m100_59_final_diagnostics.py" snapshot` | **exit 0**. CLI 갱신 전 Java/Gradle 및 graph 해시 확보. `build/task_m100_59_before_graph.json` / `.log` |
| `graphify update .` | **exit 0**, AST extraction 및 code graph rebuild 완료. `build/task_m100_59_graphify_update.log` |
| `python -X utf8 "build/task_m100_59_final_diagnostics.py" compare` | **exit 0**, source SHA 변화 0 및 graph 변경 경로 전체 기록. `build/task_m100_59_after_graph.log`, `build/task_m100_59_graph_changes.json` |
| `git status --short`, `git diff --check` | 둘 다 정상. 마지막 diff-check **exit 0**, `FINAL_DIFF_CHECK_EXIT=0`. `build/task_m100_59_final_git_status.log`, `build/task_m100_59_final_diff_check.log` |
| `git check-ignore "graphify-out/graph.json" "graphify-out/GRAPH_REPORT.md" "graphify-out/manifest.json"` | **exit 0**, 세 generated 경로 모두 ignored임을 확인 |
| `python -X utf8 -c ...` graph delta 집계 | **exit 0**, added 2,096 / modified 3 / deleted 0, 변경 cache 경로 2,096 |

`graphify update .` 실행 프로세스에 `$env:PYTHONUTF8='1'`, `$env:PYTHONIOENCODING='utf-8'`만 적용했다. package 설치, semantic extraction/LLM/API 호출, 전체 skill 실행 또는 수동 graph 편집은 하지 않았다. shell 진단 스크립트는 허용된 build artifact 위치에만 두었으며 Git 명령은 조회용이다.

## 3. compile·test·check·build task 상태

| 모듈 | compileJava | compileTestJava | test | Spotless Java check | assemble | check / build |
|---|---|---|---|---|---|---|
| now-ncf-cmm | UP-TO-DATE | UP-TO-DATE | UP-TO-DATE | 실제 실행·통과 | 완료 | 완료 |
| now-ncf-parser | UP-TO-DATE | UP-TO-DATE | UP-TO-DATE | 실제 실행·통과 | 완료 | 완료 |
| now-ncf-parser-default | UP-TO-DATE | UP-TO-DATE | **실제 실행·FAILED(6)** | 실제 실행·통과 | 완료 | test 실패로 미실행 |
| now-ncf-chunker | UP-TO-DATE | NO-SOURCE | **NO-SOURCE** | 실제 실행·통과 | 완료 | 완료. 테스트 성공 의미 아님 |
| now-ncf-chunker-default | UP-TO-DATE | UP-TO-DATE | **실제 실행·FAILED(1)** | 실제 실행·통과 | 완료 | test 실패로 미실행 |
| now-ncf-processing | UP-TO-DATE | **실제 실행·성공** | **실제 실행·FAILED(1)** | 실제 실행·통과 | 완료 | test 실패로 미실행 |
| now-flm-service-default | UP-TO-DATE | UP-TO-DATE | UP-TO-DATE | 실제 실행·통과 | 완료 | 완료 |

- 모든 production compileJava는 현재 입력에 대한 Gradle UP-TO-DATE 결과다. 이번 명령에서 production javac를 새로 실행한 증거로 표시하지 않는다.
- processing은 기존 클래스패스 결과를 그대로 재사용하지 않고 **compileTestJava와 test가 실제 실행**되었으므로 별도 강제 test 재실행은 필요하지 않았다.
- 일곱 모듈 모두 build에 포함된 **전체 spotlessJavaCheck/spotlessCheck가 정상 완료**했다. 기존 untouched 파일의 formatter 실패도 이번에는 없었다. 추가 변경 파일 scoped check 또는 global apply를 실행할 필요가 없었다.
- sourcesJar는 일곱 모듈에서 실제 실행되었다. FLM jar도 실제 생성되었다. assemble 성공과 테스트/check/build 전체 성공은 구분한다.

## 4. 최종 유효 XML 수치와 기준선 delta

| 모듈 | suite 수 | 기준선 tests / 실패 | 최종 tests / 통과 / 실패 | tests delta | 이번 테스트 실행 여부 |
|---|---:|---|---|---:|---|
| now-ncf-cmm | 2 | 11 / 0 | 78 / 78 / 0 | +67 | UP-TO-DATE 재사용 |
| now-ncf-parser | 11 | 92 / 0 | 137 / 137 / 0 | +45 | UP-TO-DATE 재사용 |
| now-ncf-parser-default | 27 | 108 / 6 | 131 / 125 / 6 | +23 | 실제 실행 |
| now-ncf-chunker | 0 | NO-SOURCE | NO-SOURCE | — | XML 0, 검증 공백 유지 |
| now-ncf-chunker-default | 13 | 71 / 1 | 141 / 140 / 1 | +70 | 실제 실행 |
| now-ncf-processing | 4 | 13 / 1 | 13 / 12 / 1 | 0 | 실제 실행 |
| now-flm-service-default | 2 | NO-SOURCE | 54 / 54 / 0 | +54 | UP-TO-DATE 재사용 |
| **합계** | **59** | **295 / 8** | **554 / 546 / 8** | **+259** | **실제 285 + 재사용 269** |

모든 suite의 errors/skipped는 0이다. NO-SOURCE의 0은 빈 XML 집합이지 JUnit 통과 또는 skip 수가 아니다. 기준선 40suite → 최종 59suite(+19)이며, count 증가는 core metadata/structure/format/chunk/codec/pipeline 검증 추가 범위와 일치한다. 기준선 실패 8개의 동일 원인이 남고 신규 실패가 없으므로 테스트 수 증가 +259는 통과 수 증가 +259와 같다. 전체 259개를 이 final build에서 새로 실행한 것으로 표현하지 않는다.

| 모듈 | 최종 XML suite timestamp 범위(UTC) |
|---|---|
| cmm | `2026-10-01T14:01:40.440Z` ~ `14:01:40.854Z` (재사용) |
| parser | `2026-10-01T14:21:08.273Z` ~ `14:21:09.418Z` (재사용) |
| parser-default | `2026-10-01T21:54:00.144Z` ~ `21:55:14.388Z` (이번 실행) |
| chunker-default | `2026-10-01T21:55:19.305Z` ~ `21:55:20.439Z` (이번 실행) |
| processing | `2026-10-01T21:55:26.110Z` ~ `21:55:28.001Z` (이번 실행) |
| FLM | `2026-10-01T21:48:21.859Z` ~ `21:48:23.024Z` (직전 pipeline 전체 실행 재사용) |

결과 경로는 각 모듈 `build/test-results/test/TEST-*.xml` 및 `build/reports/tests/test/index.html`이다. 최종 전체 집계의 상세 실패 message/stack은 XML과 `build/task_m100_59_final_xml.json`에 보존했다.

## 5. 실제 8개 실패와 현재 #59 기준선 대조

| 실제 실패 식별자 | 현재 원인 / 위치 | 기준선 대조 |
|---|---|---|
| `DocxDocumentParserTest.parsesMixedDocumentPreservingOrder()` | TableRow cells 기대/실제 불일치, `DocxDocumentParserTest.java:157`, 호출 `:154` | 기준선의 표1/표2 기대값 불일치와 동일 메서드·위치. 현재 한국어 메시지 일부는 XML 자체에서도 손상되어 원문 문자열을 새로 복원했다고 주장하지 않음 |
| `DocxDocumentParserTest.parsesRealFixtureDocx()` | Expected size 9 / actual 10, `:391` | 동일 Block 수 기대값 실패. fixture 파일 부재 아님 |
| `DocxDocumentParserTest.parsesMetadata()` | expected `2026-01-02T03:04:05Z`, actual `1767323045000L`, `:77` | 동일 Instant/epoch-millis 표현 불일치 |
| `PdfGoldenCorpusTest.aiSecurityGuidebookPreservesSemanticBlocks()` | page=9, HEADING 기대값 목록 비어 있음, `PdfGoldenCorpusTest.java:94` | 동일 Golden heading 미확보 실패 |
| `PdfGoldenCorpusTest.aiSecurityGuidebookPassesSemanticQualityGate()` | precision 0.8333333333333334 < 1.0; TP=5/FP=1/FN=1; HEADING expected=3/actual=2, LIST expected=3/actual=4, `:104` | 기준선 수치와 동일 |
| `PdfTextNormalizerTest.restoresBrokenTocLeader()` | 기대 점선 `...`과 실제 U+FFFD 반복값 불일치, `PdfTextNormalizerTest.java:14` | 동일 목차 leader 정규화 실패 |
| `ParentChildSyncStreamingEquivalenceTest.chunkerNameAndVersionMatchSynchronous()` | expected `ParentChildDocumentChunker`, actual `ParentChildStreamingChunker`, `:140` | 동일 SPI name assertion 실패 |
| `DefaultDocumentProcessingServiceTest.processAsyncWithWhenComplete()` | ExecutionException → UncheckedIOException → **NoSuchFileException: docs\test.docx**, `:166`, PathResource `:54` | 동일 processing 상대경로 fixture 환경 실패 |

앞 3개 class package는 `com.nowone.ncf.parser.docx`, 다음 2개는 `com.nowone.ncf.parser.golden`, PDF normalizer는 `com.nowone.ncf.parser.pdf`, 청커는 `com.nowone.ai.chunk`, processing은 `com.nowone.ncf.processing`이다. @DisplayName 문자열 손상이 있는 사례는 stack의 실제 메서드명·파일·line으로 식별했다. UTF-8 Python 실행은 출력 encoding 오류를 막았지만 이미 손상된 테스트 message 자체를 고치지 않는다.

**이번 실패는 기준선의 동일 6+1+1이며 예상 밖 새 blocker는 없다.** 다른 원문 품질 실패를 codec/metadata 손실 또는 청크 provenance 실패로 확대 해석하지 않는다.

## 6. graphify AST 갱신 증거

| 항목 | 갱신 전 | 갱신 후 |
|---|---:|---:|
| graph nodes | 19,615 | **22,203** |
| graph edges | 34,082 | **39,554** |
| 고유 source_file 값 | 3,051 | **3,535** |
| `now-ncf/` source_file 노드 | 0 | **3,230** |
| `now-flm/` source_file 노드 | 1,032 | **1,236** |

CLI는 2,148 uncached file을 8 workers로 AST 추출하고 전체 2,885/2,885 files 처리 후 2,096 communities로 rebuild했다고 출력했다. `graph.json` 및 `GRAPH_REPORT.md` 갱신 메시지와 `GRAPHIFY_UPDATE_EXIT=0`을 확보했다. graph 크기가 HTML 시각화 한도 5,000 nodes보다 커 `graph.html` 생성은 **SKIPPED**였으며 graph JSON/보고서 갱신 실패는 아니다. docs/paper/image semantic 갱신은 별도 skill 대상이라는 CLI 안내를 그대로 제한으로 남긴다.

`graph.json`의 node `source_file`을 진단 스크립트로 확인한 현재 경로 및 노드 수:

| 현재 경로(저장소 기준) | nodes |
|---|---:|
| `now-ncf/now-ncf-cmm/src/main/java/com/nowone/ncf/dto/BlockDTO.java` | 27 |
| `now-ncf/now-ncf-parser/src/main/java/com/nowone/ncf/parser/structure/BlockHierarchyValidator.java` | 5 |
| `now-ncf/now-ncf-chunker/src/main/java/com/nowone/ncf/chunker/support/ChunkAccumulator.java` | 40 |
| `now-ncf/now-ncf-chunker-default/src/main/java/com/nowone/ncf/chunk/impl/ParentChildStreamingChunker.java` | 18 |
| `now-ncf/now-ncf-parser-default/src/main/java/com/nowone/ncf/parser/hwpx/HwpxSourceCoordinates.java` | 3 |
| `now-ncf/now-ncf-parser-default/src/main/java/com/nowone/ncf/parser/pptx/PptxShapeMetadata.java` | 5 |
| `now-flm/now-flm-service-default/src/test/java/com/nowone/flm/service/ncf/FlmBlockJsonCodecTest.java` | 22 |
| `now-flm/now-flm-service-default/src/test/java/com/nowone/flm/service/ncf/FlmCanonicalIrPipelineIntegrationTest.java` | 29 |

해시 기준 generated 변경 경로는 **2,099개**다.

- 수정 3개: `graphify-out/graph.json`, `graphify-out/GRAPH_REPORT.md`, `graphify-out/manifest.json`.
- 추가 2,096개: `graphify-out/cache/**` AST cache 파일.
- 삭제 0개. `.graphify*` 파일의 hash 변경은 관찰되지 않았다.
- 모든 경로는 `build/task_m100_59_graph_changes.json`에 생략 없이 저장했다. Git에서는 generated 3개가 ignored라 `git status`에 보이지 않으며, CLI 전후 해시 비교로 실제 변화를 추적했다.
- 일부 기존 다른 도메인/과거 source_file 값도 graph에 유지된다. 이번 AST update가 모든 stale semantic node 제거 또는 문서 의미 재분석을 보장한다고 주장하지 않는다. 현재 핵심 source_file 포함 여부를 직접 확인한 범위만 수락한다.

## 7. 변경 안전성 및 남은 상위 판정

- 시작/종료 read-only Git 상태에서 기존 구현·테스트·매뉴얼의 미커밋 변경을 확인했다. 이 lane은 이를 되돌리거나 커밋하지 않았다. source/test/build.gradle 신규 편집은 없다.
- graph 갱신 전후 tracked/untracked Java·Gradle 파일 2,407개를 해시 비교해 변화 0을 확인했다. 전체 build에서도 apply task가 실행되지 않았고 final `git diff --check`는 exit 0이다. diff-check는 tracked diff 대상이므로 untracked 전체 lint 성공으로 확대하지 않는다.
- 이 lane의 문서 쓰기는 본 파일 하나이며, 추가 생성물은 build 로그/진단 JSON·스크립트 및 CLI graph/cache 산출물뿐이다.
- 런타임·DB/JPA/schema/CLOB·새 SPI 변경, streaming 저장 sink end-to-end 기동 또는 대용량 corpus 검증을 수행하지 않았다. pipeline은 실제 native parser 이벤트를 수집한 뒤 동기 청커에 전달하는 계약이며 [pipeline 문서](task_m100_59_pipeline.md)의 granularity/ID 차이와 제한은 그대로다.
- **남은 판정**: 기존 8개 실패를 포함한 전체 build 실패 상태, 유효 554개 결과와 +259 통과 delta, AST graph 갱신 증거를 상위 담당자가 최종 보고·수락 결정에 반영한다. 이 lane은 전체 테스트 성공·이슈 close·Git 작업을 선언하지 않는다.
