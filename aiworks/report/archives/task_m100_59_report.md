# #59 최종 결과보고 — NCF Block Canonical IR 리팩토링

## 1. 최종 상태 및 승인

| 항목 | 내용 |
|---|---|
| 이슈 / 마일스톤 | [#59](https://github.com/NowOne/now-msa/issues/59) / m100 |
| 작성일 | 2026-10-02 |
| 대상 브랜치 | `local/task59` 미커밋 작업 트리(상위 실행 증거). 이번 문서 lane은 Git 조회·조작 없음 |
| 승인 | 사용자 `/todaytodo #59`, “모든 단계 승인 끝까지 완료” 및 계속 진행 지시. 상위 최종 실행 증거 읽기·reconcile 완료 |
| 구현·관련 검증 | **계획된 5단계 구현·검증·회귀 분류·문서 범위 완료, 신규 회귀 0** |
| 전체 테스트·빌드 | **유효 554개 / 통과 546 / 기존 실패 8 / errors 0 / skipped 0. 지정 build exit 1 / BUILD FAILED** |
| 수락 제한 | **전체 green 및 이슈 ‘기존 Parser 테스트 모두 통과’ 기준 미충족. formal close/merge 가능 판정 아님** |
| 행정 상태 | Git 반영·커밋·push·merge·이슈 close 미요청·미수행. repository 커밋 요구는 행정적으로 대기 |

구현 완료와 전체 수락 기준 충족을 구분한다. 기존 실패를 해결하거나 모든 테스트를 통과했다고 표시하지 않는다. 이번 최종 문서 lane은 소스·테스트·설정·Git·graph를 변경하지 않았고 테스트/build를 재실행하지 않았다. 아래 수치·명령은 담당자들의 실제 실행 증거 및 전달된 상위 판정을 취합한 것이다.

## 2. 5단계 산출물과 변경 요약

| 단계 | 결과·범위 | 증거 |
|---|---|---|
| 1 | 12섹션 분석·최소 계약·구현 전 실제 기준선 확보 | [단계 1](../../working/archives/task_m100_59_stage1.md), [분석](../../tech/task_m100_59_analysis.md), [기준선](../../tech/task_m100_59_baseline.md) |
| 2 | 기존 7 record에 마지막 metadata component/default 추가, 모든 기존 생성자 overload·구조 복사/SPI 보존 | [단계 2](../../working/archives/task_m100_59_stage2.md), BlockMetadataTest 67 신규 + BlocksTest 11 |
| 3 | 기존 hierarchy order 검증·metadata 전달, 수동 JSON renderer, 확인 가능한 포맷 metadata 및 B1/N1 교정 | [단계 3](../../working/archives/task_m100_59_stage3.md), structure/renderer 신규 45 + format 신규 23 |
| 4 | 실제 Gson→Jackson 3 legacy/new 7종 codec 검증, 네 청커 경로 order·경계·provenance·metadata 비간섭 | [단계 4](../../working/archives/task_m100_59_stage4.md), [codec](../../tech/task_m100_59_codec.md), [chunker](../../tech/task_m100_59_chunker.md) |
| 5 | 9포맷/17 context pipeline, 최종 7모듈 build·기준선 delta·AST graph, 매뉴얼·계획 상태·todo·최종 보고 정리 | [단계 5](../../working/archives/task_m100_59_stage5.md), [pipeline](../../tech/task_m100_59_pipeline.md), [최종 실행](../../tech/task_m100_59_final_verification.md) |

- Block은 원본 구조 단위, Chunk는 파생 검색 단위다. FileItem/Document/Fact의 책임을 구분하고 미래 Knowledge/TypeDB adapter API를 구현하지 않았다.
- core metadata 기본값 `Map.of()`, null→empty, `Map.copyOf` 외곽 복사 및 기존 25개 생성자 시그니처를 검증했다. 중첩 JSON-safe 불변 snapshot은 Parser 책임이며 recursive deep freeze나 바이너리 호환 보장은 없다.
- `Blocks.withStructure()`와 기존 custom SPI 검사에서 ID/parent만 바꾸고 payload·metadata를 보존한다. ID는 현재 Document/파싱 결과 내부 identity, parent는 직접 부모/전방 참조다.
- order는 문서-global 비음수·유일·엄격 증가이며 core sparse/nonzero와 공식 Parser/FLM 0부터 연속 정책을 구분한다. 성공 후 lastOrder 갱신·heading reset/flush/cache prune 유지 및 실패 미예약을 검증했다.
- 포맷별 실제 metadata와 인덱스는 [BlockDTO 매뉴얼 §4](../../../docs/archive/content-flow/parser/02-DocumentParser-파싱-결과-및-BlockDTO-구조.md)에 정리했다. PDF line 값/bounds shape, HTML known-only path·unknown 이후 보수적 생략, DOCX bodyIndex, HWPX 1-based 좌표, PPT(X) source shape/명시적 FOOTER, XLS(X) block별 inclusive bounds, TXT/JSON(L)/Markdown 원본 좌표를 보존한다.
- 운영 codec과 DB/CLOB 저장 정책은 변경하지 않았다. 단계 4 FLM build.gradle도 미변경이었으나 단계 5 fixture compile을 위해 기존 parser-default `runtimeElements` test-only 연결 한 줄을 추가했다. 새 외부 library·production runtime/API·역방향 core 의존성은 없다.
- 관련 매뉴얼: [Parser 구현](../../../docs/archive/content-flow/parser/03-DocumentParser-구현-가이드.md), [ParentChild streaming](../../../docs/archive/content-flow/chunker/02-ParentChild-Streaming.md), [개발 매뉴얼](../../../docs/archive/content-flow/parser-chunker-developer-manual.md). 기존 아키텍처 틀·예제를 전면 재작성하지 않았다.

## 3. 통합 pipeline 결과와 경계

필수 PDF·DOCX·HWPX·HTML·PPTX·XLSX·TXT 7개 + JSON/JSONL 2개 = **9포맷**. standard 9, native parser 8 = **17 context**가 통과했다. 일반 JSON native는 없다.

실제 parser→공식 연속 order/ID/hierarchy 검증→Gson writer 함수→2 Block 이하 배치 JSON→Jackson 3 decode→Default/ParentChild 청커를 실행했다. 원본/복원의 전체 payload/metadata·ID/parent/order/location 및 각 청커의 전체 Chunk record·provenance 직접 기대값을 확인했다. metrics는 70 Block·39 배치·Default 27·Parent 17·Child 27이며 경로별 실행 합계다.

**native parser 이벤트를 수집한 Document도 동기 청커에 전달**했다. native 청커 자체의 동등성·true/false opt-out·overlap 경계는 단계 4의 직접 검증으로 보완한다. pipeline을 streaming 저장 sink end-to-end/상수 메모리 기동으로 해석하지 않는다. XLSX sheet/row granularity, PPTX/native ID·문단/shape granularity, JSONL ID/style 차이를 유지하며 서로 다른 입력의 전체 equality를 강요하지 않는다.

최종 pipeline focused **17/17**, FLM 전체 **54/54**(codec 37 + pipeline 17)다. 두 실행을 71개 고유 테스트로 합산하지 않는다. 최초 test compile classpath 실패 및 수정 후 실제 실행 이력은 [pipeline §6·§7](../../tech/task_m100_59_pipeline.md)에 보존했다.

## 4. 실제 명령·최종 유효 테스트 집계

담당자의 주요 실제 명령(이번 문서 lane 재실행 아님):

```powershell
.\gradlew.bat :now-flm:now-flm-service-default:test --tests '*FlmCanonicalIrPipelineIntegrationTest' --console=plain
.\gradlew.bat :now-flm:now-flm-service-default:test --rerun --console=plain
.\gradlew.bat :now-ncf:now-ncf-cmm:build :now-ncf:now-ncf-parser:build :now-ncf:now-ncf-parser-default:build :now-ncf:now-ncf-chunker:build :now-ncf:now-ncf-chunker-default:build :now-ncf:now-ncf-processing:build :now-flm:now-flm-service-default:build --continue --console=plain
graphify update .
```

pipeline 보강 후 focused 및 FLM 전체는 exit 0. affected build는 **exit 1 / BUILD FAILED, 1m 49s**, graph update는 exit 0이다. final build의 7모듈 Spotless checks는 전부 실제 실행·통과했다. production compileJava는 모두 UP-TO-DATE이며 이번 명령의 fresh javac로 표현하지 않는다. processing compileTestJava/test는 실제 실행했다.

| 모듈 | 기준선 tests / failures | 최종 tests / 통과 / failures | 신규 | 최종 build test 상태 |
|---|---|---|---:|---|
| now-ncf-cmm | 11 / 0 | 78 / 78 / 0 | 67 | 유효 결과 재사용 |
| now-ncf-parser | 92 / 0 | 137 / 137 / 0 | 45 | 유효 결과 재사용 |
| now-ncf-parser-default | 108 / 6 | 131 / 125 / 6 | 23 | 실제 재실행 |
| now-ncf-chunker | NO-SOURCE | NO-SOURCE | — | 성공 아님 |
| now-ncf-chunker-default | 71 / 1 | 141 / 140 / 1 | 70 | 실제 재실행 |
| now-ncf-processing | 13 / 1 | 13 / 12 / 1 | 0 | 실제 재실행 |
| now-flm-service-default | NO-SOURCE | 54 / 54 / 0 | 54 | 직전 전체 실행 재사용 |
| **합계** | **295 / 8** | **554 / 546 / 8** | **259** | **이번 285 + 재사용 269** |

- 최종 유효 XML **59 suite / errors 0 / skipped 0**. 이번 fresh 테스트 **285개(통과 277 / 실패 8)** + Gradle UP-TO-DATE로 재사용한 유효 성공 **269개**다. **554개 전부 fresh 실행 주장은 하지 않는다.**
- 신규 **67+45+23+70+54=259 전부 통과**, 통과 수 +259·실패 증감 0. order 30 + metadata 40이 chunk 신규 70, codec 37 + pipeline 17이 FLM 신규 54다.
- NO-SOURCE는 테스트 성공/skip이 아니다. 전체 repo 모든 모듈이 아니라 지정 affected 7모듈 결과다.
- 로그: `build/task_m100_59_final_build.log`, `build/task_m100_59_final_xml.log`, `build/task_m100_59_final_xml.json`. 각 모듈 `build/test-results/test/` 및 `build/reports/tests/test/index.html`은 후속 실행으로 덮어써질 수 있다. timestamp/실행 여부는 [최종 실행 §4](../../tech/task_m100_59_final_verification.md)에 기록되어 있다.

## 5. 기준선과 동일한 기존 실패 8개

| 식별자 | 최종 실패 원인·위치 | 분류 |
|---|---|---|
| `DocxDocumentParserTest.parsesMixedDocumentPreservingOrder()` | TableRow cells 기대/실제 불일치, `:157` | 기존 DOCX payload 기대값 |
| `DocxDocumentParserTest.parsesRealFixtureDocx()` | 기대 Block 수 9 / 실제 10, `:391` | 기존 DOCX fixture 기대값 |
| `DocxDocumentParserTest.parsesMetadata()` | 기대 Instant / 실제 `1767323045000L`, `:77` | 기존 문서 metadata 표현 |
| `PdfGoldenCorpusTest.aiSecurityGuidebookPreservesSemanticBlocks()` | page 9 HEADING 기대 Block 없음, `:94` | 기존 PDF golden |
| `PdfGoldenCorpusTest.aiSecurityGuidebookPassesSemanticQualityGate()` | precision 0.8333333333333334 < 1.0, TP5/FP1/FN1, `:104` | 기존 PDF 품질 gate |
| `PdfTextNormalizerTest.restoresBrokenTocLeader()` | 점선 `...` / U+FFFD leader 불일치, `:14` | 기존 PDF 정규화 |
| `ParentChildSyncStreamingEquivalenceTest.chunkerNameAndVersionMatchSynchronous()` | 기대 ParentChildDocumentChunker / 실제 ParentChildStreamingChunker, `:140` | 기존 SPI name |
| `DefaultDocumentProcessingServiceTest.processAsyncWithWhenComplete()` | ExecutionException→UncheckedIOException→NoSuchFileException `docs\test.docx`, `:166`/PathResource `:54` | 기존 processing 누락 fixture |

현재 #59 [기준선](../../tech/task_m100_59_baseline.md)과 식별자·원인이 동일한 **DOCX 3 + PDF 3 + chunk 1 + processing 1**이다. 과거 #58 기록만으로 재현을 추정하지 않았다. 일부 손상된 한국어 XML 메시지를 새로 복원했다고 주장하지 않으며 정확한 package·stack·timestamp는 [최종 실행 §5](../../tech/task_m100_59_final_verification.md)를 따른다. 무관 실패 수정/기존 기대값 완화는 수행하지 않았다.

## 6. A1~A14 결과 매핑

‘검증’은 표시한 실제 경로·fixture 범위의 검증이지 모든 입력·모든 수락 기준 완전 충족을 뜻하지 않는다.

| 기준 | 결과 | 실제 근거·테스트 및 제한 |
|---|---|---|
| A1 책임·identity | 구현·문서화 | 단계 1 분석·단계 2 Javadoc·매뉴얼. FileItem/Document/Block/Chunk/Fact 구분, document-local ID |
| A2 모델·생성자 | 구현·검증 | 단계 2 BlockMetadataTest 67, 기존 BlocksTest 11. 7종/default/null/외곽 불변/25개 이전 생성자. 바이너리 호환 미검증 |
| A3 구조 복사·SPI | 구현·검증 | 단계 2 copy/custom mutation 검증 + 단계 3 ParserMetadataPreservationTest 6. payload·metadata 유지, 전체 rollback 보장 아님 |
| A4 global order | 구현·검증 | BlockOrderValidationTest 19, ChunkOrderContractTest 30, 공식 연속 order pipeline 17. sparse/nonzero·비정상 거부·성공 후 갱신/비재번호화 |
| A5 parent·전방 참조·완료 | 유지·검증 | 단계 3 관계/완료 계약 및 codec 배치 전방 참조, pipeline hierarchy accept/finish·HTML Table forward parent. native 실제 이벤트 완료 확인; DB streaming sink는 범위 밖 |
| A6 원본 metadata·Location | 구현·검증(지원 범위) | 단계 3 11개 포맷 metadata 클래스 23개 + pipeline 직접 기대값. DOCX/HWPX 좌표 의미 비교. 미확보 좌표 생략·DOC/HWP 직접 fixture 미검증 |
| A7 최소 모델·추론 경계 | 유지·문서화 | 분석·단계 2~5. 신규 enum/중복 SPI/Layout/Knowledge/TextAttrs 중복 속성 미추가. HTML unknown path 보수적 생략 |
| A8 legacy/new 저장 JSON | 검증 | 실제 Gson→Jackson 3 FlmBlockJsonCodecTest 37 및 pipeline 17. 7종 payload/parent/metadata, 누락/null·nullable refs. 운영 codec 미변경 |
| A9 JSON renderer | 구현·검증 | JsonDocumentRendererTest 20. parent/metadata 출력·null storeRef·기존 payload 유지 |
| A10 네 청킹 경로·옵션 | 유지·검증 | 단계 4 ChunkMetadataCompatibilityTest 40, 기본 true/false opt-out·전체 Info 동등성. SPI name 실패는 여전히 존재 |
| A11 provenance·본문 | 유지·검증 | 단계 4 order/metadata 직접값 + 기존 ProvenanceValidationTest 19·구조형 보존 및 pipeline refs/offset/parentIndex. header/overlap/반복 이미지/residual 유지 |
| A12 포맷 회귀·영향 | 실행·분류 완료, 전체 통과 제한 | 단계 3 metadata 23 및 pipeline 9포맷/17 context. 기존 parser-default 6개 실패, DOC/HWP/Tika 직접 fixture 미검증. ‘기존 Parser 테스트 모두 통과’는 미충족 |
| A13 rechunk·미래 책임 | 유지·검증/문서화 | codec legacyDecodeAndRechunkDoNotSynthesizeBlockParents 및 pipeline decode 비추론. 미래 adapter/cross-version matching 미구현. DB 서비스 orchestration 범위 밖 |
| A14 증거·실패 분류 | 완료 | 단계 1~5·기술 증거·본 최종 보고. 신규 259 통과/기존 8 실패/fresh285·재사용269/NO-SOURCE/제약 구분 |

## 7. 이슈 §28 수락 기준 연결과 미충족 항목

이슈 §28의 계약별 기준을 수행·구현계획의 연결에 따라 정리한다. 아래는 formal close 체크리스트의 일괄 성공 표시가 아니다.

| §28 기준 묶음 | 연결 | 결과 |
|---|---|---|
| Canonical IR·객체 책임·문서 내부 ID/parent/order | A1/A4/A5, 단계 1~5 | 구현·문서화 및 직접 검증 |
| depth/children 등 불필요 필드 미추가·BlockType 최소화 | A2/A7, 단계 2·최종 변경 범위 | 기존 enum/7 record 유지, 중복 공통 모델 미추가 |
| 완벽한 구조 분석 비강제·Layout/Resolver 중복 없음 | A5/A6/A7, 분석·단계 3 | 기존 경로 활용·확실한 원본만 기록, 미지원 범위 문서화 |
| Location·parser-specific metadata 보존 | A3/A6/A9, 단계 2·3·pipeline | null 허용·namespace·불변 snapshot·실제 인덱스·구조 복사·JSON 보존 검증 |
| Entity/Relation/Ontology/Embedding 미포함·확장 독립성 | A7/A13, 분석·매뉴얼 | 책임 경계만 유지. 미래 API/adapter 구현 없음 |
| ParentChild 동기/streaming·splitOnParentChange·Streaming 유지 | A5/A10/A11, 단계 4·pipeline | 동일 입력 청커 동등성·true/false·경계 유지. parser granularity 차이 및 수집 후 동기 청킹 제한 명시 |
| 기존 JSON 호환 | A8/A13, codec 37·pipeline 17 | legacy/new 7종 writer→reader 검증, legacy parent 미합성 |
| hierarchy/order 테스트 | A4/A5/A11, structure/chunk/pipeline | 직접 계약 테스트 및 전방 참조·완료 검증 |
| **기존 Parser 테스트 모두 통과** | A12/A14, 최종 build | **미충족**. parser-default 기존 DOCX 3/PDF 3 실패가 남음. 기존 8개 전체 실패 때문에 전체 green도 아님 |

따라서 상위 판정은 **구현·계획된 검증/회귀 분류/문서 범위 완료, 신규 회귀 0**이며 전체 테스트 성공·모든 기준 충족·merge/close 가능 판정은 아니다.

## 8. graph·안전성·미검증 한계

- AST `graphify update .` exit 0, **22,203 nodes / 39,554 edges / 2,096 communities**. API/LLM 비용 없이 current source/test 노드를 갱신했다.
- ignored generated graph.json/GRAPH_REPORT.md/manifest.json 수정 3개와 AST cache 추가 2,096개, 삭제 0. docs semantic 재분석·모든 stale 의미 노드 제거는 미수행/미보장, graph.html은 크기 한도로 SKIPPED다.
- 담당자 graph 전후 Java/Gradle 2,407개 SHA-256 변화 0. 7모듈 Spotless check 통과와 별개로 초기 help path 해석 실패·최종 read-only diff-check 등의 이력은 [최종 실행](../../tech/task_m100_59_final_verification.md)에 보존한다. 문서 lane에서 graph/source hash를 새로 검사하지 않았다.
- DB/JPA/CLOB·실제 저장 sink/batch publisher·processing/rechunk 서비스 전체 기동·대용량 성능/전체 corpus는 이 fixture pipeline 범위 밖이다. processing 누락 fixture 실패도 남아 있다.
- DOC/HWP 직접 fixture 및 Tika 직접 fixture 미실행, 변환 HWP 원본 좌표 미보장, DOCX 특수 wrapper·HWPX 비표준 순서/control은 미검증이다. PDF fixture는 text, XLSX fixture는 cells 중심이며 모든 media/table 엔진을 검증한 것이 아니다.
- HTML 첫 unknown ancestry 이후 문서 끝까지 새 domPath 생략은 의도된 정보량 제한이다. PPTX native는 명시적 placeholder TITLE/CENTERED_TITLE/BODY/SUBTITLE/FOOTER만 대응하며 master/layout 상속을 추측하지 않는다. XLSX sheet/native row 및 PPTX 문단/shape·ID 차이를 유지한다.
- 재귀 deep freeze·모든 숫자 정밀도·임의 객체 JSON 직렬화·바이너리 호환·cross-version identity 및 session/prefix 전체 rollback은 보장하지 않는다.

## 9. 문서 일관성 및 행정 인계

- [수행계획](../../plans/archives/task_m100_59.md), [구현계획](../../plans/archives/task_m100_59_impl.md)의 초기 문서 담당 scope는 **당시의 역사적 범위**로 남기며 현재 결과는 본 보고서를 따른다. 계획의 미래 검증 명령을 실행 증거로 바꾸지 않는다.
- [오늘 할일](../../todos/archives/todo_20261001.md)의 기존 #59 행은 구현·관련 검증 완료 및 신규 회귀 0/기존 실패 8, 전체 green·Git 반영·close 미완료로 갱신했다.
- 사용자 일괄 승인/계속 지시와 별도 Git/이슈 조작 요청을 구분한다. **미커밋 상태**, 단계별 소스·보고서 및 최종 보고/todo 커밋 요구는 **행정적으로 남아 있음**을 명시한다. 커밋·push·merge·close를 수행하거나 이미 요구를 충족했다고 기록하지 않는다.
- 최종 문서 확인 범위는 지정 5파일의 상대 참조·파일명·5단계 보고 연결·집계 수치·whitespace다. 테스트/build 재실행·외부 보고서 복사·미래 API 구현·허용 범위 밖 문서 변경은 없다.
